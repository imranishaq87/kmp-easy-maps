// What Maven Central needs, and the checks before a release. Nothing here can upload anything:
//
//   ./gradlew :kmp-easy-maps:verifyLocalPublication   fills build/repo and checks it, without a signing key
//   ./gradlew :kmp-easy-maps:releaseBundle            the signed and checked zip for central.sonatype.com
//
// The zip is uploaded by hand on that page, and published there with a second click. The signing key
// comes from the environment and must never be in this repository:
//
//   ORG_GRADLE_PROJECT_signingKey        the private key, as text (ASCII armor)
//   ORG_GRADLE_PROJECT_signingPassword   its password
//
// Central's rules: https://central.sonatype.org/publish/requirements/

import groovy.json.JsonSlurper
import java.security.MessageDigest
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.xpath.XPathFactory

apply(plugin = "signing")

val localFolder = rootProject.layout.buildDirectory.dir("repo")
val releaseFolder = rootProject.layout.buildDirectory.dir("release")
val projectUrl = "https://github.com/imranishaq87/kmp-easy-maps"

val publishing = the<PublishingExtension>()

publishing.repositories {
    // From here the sample takes the library as any app would.
    maven(localFolder) { name = "local" }
    // Also only a folder. What is in it goes into the zip.
    maven(releaseFolder) { name = "release" }
}

publishing.publications.withType<MavenPublication>().all {
    val publication = name
    // Central wants a Javadoc file and accepts one that only says where the documentation is. Each
    // publication has its own, because each signs its own.
    artifact(
        tasks.register<Jar>("${publication}JavadocJar") {
            archiveClassifier = "javadoc"
            destinationDirectory = layout.buildDirectory.dir("javadoc/$publication")
            from(resources.text.fromString("The documentation is at $projectUrl#documentation\n")) { rename { "README.md" } }
        },
    )
    pom {
        name = "KMP Easy Maps"
        description = "One Compose Multiplatform map for Android and iOS: Google Maps on Android and Apple Maps on iOS."
        url = projectUrl
        licenses {
            license {
                name = "Apache-2.0"
                url = "https://www.apache.org/licenses/LICENSE-2.0.txt"
            }
        }
        developers {
            developer {
                id = "imranishaq87"
                name = "Muhammad Imran Ishaq"
                url = "https://github.com/imranishaq87"
            }
        }
        scm {
            url = projectUrl
            connection = "scm:git:$projectUrl.git"
            developerConnection = "scm:git:ssh://git@github.com/imranishaq87/kmp-easy-maps.git"
        }
    }
}

configure<SigningExtension> {
    val key = providers.gradleProperty("signingKey").orNull
    if (!key.isNullOrBlank()) useInMemoryPgpKeys(key, providers.gradleProperty("signingPassword").orNull)
    // Without a key a release fails, and publishing to build/repo works.
    setRequired({ gradle.taskGraph.allTasks.any { it is PublishToMavenRepository && it.repository.name == "release" } })
    sign(publishing.publications)
}

// What an earlier run left must not hide that something is missing now.
listOf("Local" to localFolder, "Release" to releaseFolder).forEach { (repository, folder) ->
    val clean = tasks.register<Delete>("clean${repository}Publication") {
        delete(fileTree(folder) { include("**/$version/**") })
    }
    tasks.withType<PublishToMavenRepository>().configureEach {
        if (name.endsWith("To${repository}Repository")) dependsOn(clean)
    }
}

/** Fails, with everything that is wrong, unless [folder] has exactly the files and data for Maven Central. */
abstract class VerifyPublication : DefaultTask() {
    @get:Internal abstract val folder: DirectoryProperty
    @get:Input abstract val groupId: Property<String>
    @get:Input abstract val artifactVersion: Property<String>
    @get:Input abstract val needsSignatures: Property<Boolean>

    private val problems = mutableListOf<String>()

    // Whether a signature is right needs the public key. Central checks that after the upload.
    @TaskAction
    fun verify() {
        problems.clear()
        if (artifactVersion.get().endsWith("-SNAPSHOT")) problems += "The version ${artifactVersion.get()} is a snapshot"
        val parent = folder.get().asFile.resolve(groupId.get().replace('.', '/'))
        MODULES.keys.forEach { verifyModule(parent.resolve("$it/${artifactVersion.get()}"), it) }
        verifyNothingElse(parent)
        if (problems.isNotEmpty()) {
            throw GradleException("Not ready for a release:\n" + problems.joinToString("\n") { "  - $it" })
        }
        val signed = if (needsSignatures.get()) "each file with a signature" else "NOT signed, so not for Maven Central"
        logger.lifecycle("${groupId.get()} ${artifactVersion.get()}: all ${MODULES.size} modules are complete, $signed")
    }

    /** The same files go into the zip. Other versions do not, and may be in the folder. */
    private fun verifyNothingElse(parent: File) {
        val expected = MODULES.keys.flatMap { module ->
            filesOf(module).map { parent.resolve("$module/${artifactVersion.get()}/$it") }
        }
        val allowed = expected.flatMap { file -> listOf("$file", "$file.asc").flatMap { listOf(it) + CHECKSUMS.map { sum -> it + sum } } }.toSet()
        val root = folder.get().asFile
        root.walk().filter { it.isFile && "/${artifactVersion.get()}/" in it.invariantSeparatorsPath && it.path !in allowed }
            .forEach { problems += "${it.relativeTo(root)} is not expected" }
    }

    private fun filesOf(module: String) = MODULES.getValue(module).files.map { "$module-${artifactVersion.get()}$it" }

    private fun verifyModule(folder: File, module: String) {
        val prefix = "$module-${artifactVersion.get()}"
        val pom = folder.resolve("$prefix.pom")
        val metadata = folder.resolve("$prefix.module")
        val listed = if (metadata.isFile) filesIn(metadata, module) else emptyList()
        (filesOf(module) + listed).distinct().filter { folder.resolve(it).length() == 0L }.forEach { problems += "$it is missing" }

        val files = filesOf(module).map(folder::resolve).filter { it.isFile }
        files.forEach { file ->
            verifySum(file, "md5", "MD5")
            verifySum(file, "sha1", "SHA-1")
            val signature = File("$file.asc")
            if (needsSignatures.get() && !(signature.isFile && signature.readText().startsWith("-----BEGIN PGP SIGNATURE-----"))) {
                problems += "${file.name} is not signed"
            }
        }
        if (pom.length() > 0) verifyPom(pom, module)
        val sources = folder.resolve("$prefix-sources.jar")
        if (sources.length() > 0 && ZipFile(sources).use { zip -> zip.entries().asSequence().none { it.name.endsWith(".kt") } }) {
            problems += "${sources.name} has no Kotlin files"
        }
    }

    /** What Gradle's own metadata promises. In the main module it also has to lead to all the others. */
    @Suppress("UNCHECKED_CAST")
    private fun filesIn(metadata: File, module: String): List<String> {
        val variants = (JsonSlurper().parse(metadata) as Map<String, Any>)["variants"] as List<Map<String, Any>>
        if (module == MODULES.keys.first()) {
            val found = variants.mapNotNull { (it["available-at"] as Map<String, Any>?)?.get("module") }
            (MODULES.keys - module - found.toSet()).forEach { problems += "${metadata.name} does not lead to $it" }
        }
        return variants.flatMap { it["files"] as List<Map<String, Any>>? ?: emptyList() }.map { it["url"] as String }
    }

    private fun verifySum(file: File, extension: String, algorithm: String) {
        val sum = File("$file.$extension")
        val actual = MessageDigest.getInstance(algorithm).digest(file.readBytes()).joinToString("") { "%02x".format(it) }
        if (!sum.isFile || sum.readText().trim() != actual) problems += "${sum.name} is missing or wrong"
    }

    private fun verifyPom(pom: File, module: String) {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(pom)
        val xPath = XPathFactory.newInstance().newXPath()
        fun value(path: String) = xPath.evaluate("/project/$path", document).trim()
        POM_FIELDS.filter { value(it).isEmpty() }.forEach { problems += "${pom.name} has no $it" }
        val own = mapOf("groupId" to groupId.get(), "artifactId" to module, "version" to artifactVersion.get())
        own.filter { (field, wanted) -> value(field) != wanted }.forEach { (field, _) -> problems += "${pom.name} has a wrong $field" }

        // Gradle leaves out "jar", because a POM without packaging means that.
        val packaging = value("packaging")
        val wanted = MODULES.getValue(module).packaging
        if (packaging.ifEmpty { "jar" } != wanted) {
            problems += "${pom.name} has ${if (packaging.isEmpty()) "no packaging" else "the packaging $packaging"} instead of $wanted"
        }
    }

    /** [packaging] is also the ending of the main file. */
    private class Module(val packaging: String, vararg others: String) {
        val files = listOf(".pom", ".module", ".$packaging", "-sources.jar", "-javadoc.jar", *others)
    }

    private companion object {
        /** Every module, the main one first, with every file it has besides signatures and checksums. */
        val MODULES = linkedMapOf(
            "kmp-easy-maps" to Module("jar", "-kotlin-tooling-metadata.json"),
            "kmp-easy-maps-android" to Module("aar"),
            "kmp-easy-maps-iosarm64" to Module("klib", "-metadata.jar", "-kotlin_resources.kotlin_resources.zip"),
            "kmp-easy-maps-iossimulatorarm64" to Module("klib", "-metadata.jar", "-kotlin_resources.kotlin_resources.zip"),
        )
        val CHECKSUMS = listOf(".md5", ".sha1", ".sha256", ".sha512")
        val POM_FIELDS = listOf(
            "name", "description", "url", "licenses/license/name", "licenses/license/url",
            "developers/developer/name", "developers/developer/url", "scm/url", "scm/connection", "scm/developerConnection",
        )
    }
}

fun registerVerification(name: String, folder: Provider<Directory>, repository: String, isSigned: Boolean) =
    tasks.register<VerifyPublication>(name) {
        description = "Checks that the publication in the folder of the ${repository.lowercase()} repository is complete."
        dependsOn("publishAllPublicationsTo${repository}Repository")
        this.folder = folder
        groupId = project.group.toString()
        artifactVersion = project.version.toString()
        needsSignatures = isSigned
    }

registerVerification("verifyLocalPublication", localFolder, "Local", isSigned = false)
val verifyRelease = registerVerification("verifyRelease", releaseFolder, "Release", isSigned = true)

tasks.register<Zip>("releaseBundle") {
    description = "Creates the signed and checked zip for Maven Central. Uploads nothing."
    dependsOn(verifyRelease)
    from(releaseFolder) {
        include("**/$version/**")
        exclude("**/*.sha256", "**/*.sha512", "**/*.asc.*") // Central does not ask for them
    }
    includeEmptyDirs = false
    archiveFileName = "kmp-easy-maps-$version-central.zip"
    destinationDirectory = rootProject.layout.buildDirectory.dir("bundle")
}
