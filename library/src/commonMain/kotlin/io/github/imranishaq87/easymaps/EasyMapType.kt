package io.github.imranishaq87.easymaps

/** What the map shows. */
public enum class EasyMapType {
    /** Streets and places. */
    Normal,

    /** Photos from above, without names. */
    Satellite,

    /** Photos from above, with streets and names. */
    Hybrid,
}

/** Whether the map is light or dark. It changes [EasyMapType.Normal], not the photos. */
public enum class EasyColorScheme {
    /** As the device is set. */
    System,
    Light,
    Dark,
}
