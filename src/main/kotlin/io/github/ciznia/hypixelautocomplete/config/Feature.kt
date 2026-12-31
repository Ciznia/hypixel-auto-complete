package io.github.ciznia.hypixelautocomplete.config

/** What players can turn on and off: each one completes its [commands]. */
enum class Feature(
    /** Its name in the settings file. */
    val id: String,
    /** Its name on the settings screen. */
    val label: String,
    val commands: List<String>,
) {
    WARPS("warps", "Warps", listOf("warp", "warps")),
    SACK_ITEMS("sackItems", "Sack items", listOf("gfs", "getfromsacks")),
    BAZAAR("bazaar", "Bazaar", listOf("bz", "bazaar")),
    AUCTIONS("auctions", "Auctions", listOf("ahs", "auctionsearch")),
}
