# Contributing

Thank you for your interest. The library is young, so bug reports from real apps help most.

For a larger change, please open an issue before you write code, so that we can agree on it first. The library is under the [Apache License 2.0](LICENSE), and so are contributions to it.

## Report a bug

[Open an issue](https://github.com/imranishaq87/kmp-easy-maps/issues) with:

- the platform, its version and the device;
- your Kotlin and Compose Multiplatform versions;
- the smallest code that shows the problem, what you expected and what happened.

**Never include your Google Maps key.** Logs can contain it.

## Folders

| Folder | Content |
|---|---|
| `library` | The library. `commonMain` has the public API and all shared logic, `androidMain` Google Maps and `iosMain` MapKit |
| `sample` | An app that uses the published library, and the device tests for both platforms |
| `docs` | The documentation |

## Build and test

Shared tests:

```bash
./gradlew :kmp-easy-maps:testAndroidHostTest :kmp-easy-maps:iosSimulatorArm64Test
```

The sample uses the **published** library. Publish it again after every change in `library`:

```bash
./gradlew :kmp-easy-maps:publishAllPublicationsToLocalRepository
```

**Android device tests** need a connected phone or emulator, and your own Google Maps key in `sample/local.properties`:

```properties
MAPS_API_KEY=your-key
```

```bash
sample/run-android-tests.sh
```

Git ignores this file. Restrict the key to the package `io.github.imranishaq87.easymaps.sample`, your debug certificate and the Maps SDK for Android. The key is built into the app, so do not share the APK. The environment variable `MAPS_API_KEY` works too, and wins over the file. Without a valid key most of these tests fail.

**iOS tests** need Apple silicon, Xcode 26.4 or later, JDK 21 and `xcodegen`. The simulator has to be in English:

```bash
sample/run-ios.sh test
```

**On an Intel Mac** you can build everything, but the iOS tests need Apple silicon or an iPhone.

After a change in `library/src/iosMain`, also run `./gradlew :kmp-easy-maps:check`. It compiles the iOS code as publishing does, and that can fail when compiling for each device works.

The GitHub workflows are switched off, so please run the tests yourself and say in the pull request what you ran.

## What a change needs

- It works on both platforms, or the difference is documented.
- It has an answer for screen reader users.
- Logic is in `commonMain` where possible, with a test.
- Public declarations have KDoc, and the documentation matches.

## Changes to the public API

The files in `library/api` list everything that apps can call. `./gradlew :kmp-easy-maps:check` fails when the code no longer matches them. If the change is intended, run this and commit the files with it:

```bash
./gradlew :kmp-easy-maps:updateKotlinAbi
```

After version 1.0, a line that disappears there breaks apps and libraries that are already compiled. **That also happens when you only add a parameter,** even one with a default value, to a function, a constructor or a data class. To add one safely:

- Put it at the end, give it a default value, and mark it with `@IntroducedAt("1.1")`, the version of this library that brings it. Kotlin then keeps the old forms. In Kotlin 2.4 this is experimental and needs `@OptIn(ExperimentalVersionOverloading::class)`.
- Or keep the old function, constructor and `copy` yourself, with `@Deprecated("...", level = DeprecationLevel.HIDDEN)`.

Then the files in `library/api` only get new lines.

The check does not see everything: not a changed default value, not a change in behaviour, and not that a new value of an enum stops a `when` without `else` from compiling.
