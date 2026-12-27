package io.github.ciznia.hypixelautocomplete.completion

/** The destinations of `/warp` and `/warps`, including the ones a player hasn't unlocked. */
object Warps {
    /** One line per place: its main name, then its other names. */
    private val places =
        """
        home island
        hub village
        castle
        crypts crypt
        carnival
        da
        elizabeth
        museum
        stonks
        taylor
        wizard wiz tower wizard_tower
        dungeon_hub dungeons dhub dh
        barn farming
        desert
        glowing moby
        trapper trap
        park trees foraging
        howl howling_cave wolf_cave
        jungle
        soul
        spirit
        golem golemforge gold
        deep
        dwarves dmines mines deeper
        forge
        basecamp base camp glacite tunnel tunnels gt
        crystals hollows ch
        nucleus nuc cn
        spider spiders
        arachne
        mound nest top
        end
        drag dragon dragons
        void sepulture
        isle crimson nether ci
        skull kuudra
        smoldering smold smoldering_tomb
        wasteland
        garden
        jerry winter workshop
        rift the_rift
        bayou backwater
        moonglade galatea marsh
        murkwater murk murkwater_loch loch
        restless
        torrhus canyon torrhus_canyon
        springs spring torrhus_springs
        safari safari_zone
        lotus atoll
        """.trimIndent().lines().map {
            it.split(" ")
        }

    private val mainNames = places.map { it.first() }
    private val allNames = places.flatten()

    /** The main names, or every name starting with [typed] once there is something to match. */
    fun complete(typed: String): List<String> =
        if (typed.isEmpty()) mainNames else allNames.filter { it.startsWith(typed, ignoreCase = true) }
}
