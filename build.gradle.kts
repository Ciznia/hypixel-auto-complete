import groovy.json.JsonSlurper
import net.fabricmc.loom.task.prod.ClientProductionRunTask
import java.time.Duration

plugins {
    alias(libs.plugins.loom)
    alias(libs.plugins.kotlin)
}

val targetVersion = providers.gradleProperty("minecraft_version").get()

// Each supported version: the URL of its immutable metadata, and the Fabric API and Mod Menu to build and test with
val supportedVersions = JsonSlurper().parse(file("minecraft-versions.json")) as Map<*, *>
val target =
    supportedVersions[targetVersion] as Map<*, *>?
        ?: error("Minecraft $targetVersion is not in minecraft-versions.json")

val useDevAuth = providers.gradleProperty("devauth").isPresent

repositories {
    // DevAuth only: it handles login tokens, so nothing else may come from here
    exclusiveContent {
        forRepository {
            maven("https://pkgs.dev.azure.com/djtheredstoner/DevAuth/_packaging/public/maven/v1") { name = "DevAuth" }
        }
        filter { includeGroup("me.djtheredstoner") }
    }
    exclusiveContent {
        forRepository {
            maven("https://maven.terraformersmc.com/releases") { name = "TerraformersMC" }
        }
        filter { includeGroup("com.terraformersmc") }
    }
}

loom {
    // Skips Mojang's version list, which changes with every release and can't be locked by Nix
    customMinecraftMetadata = target["metadata"] as String

    runs.named("client") {
        // Worlds and options don't survive going back to an older version
        runDirectory = file("run/$targetVersion")
        jvmArguments.add("-Xmx2G")
        if (useDevAuth) {
            systemProperties.put("devauth.enabled", "true")
            // The first account of the config file DevAuth generates
            systemProperties.put("devauth.account", "main")
        }
    }
}

fabricApi {
    configureTests {
        createSourceSet = true
        modId = "hypixel-auto-complete-test"
        enableGameTests = false
    }
}

val fabricApiModule = "net.fabricmc.fabric-api:fabric-api:${target["fabricApi"]}"
val modMenuModule = "com.terraformersmc:modmenu:${target["modMenu"]}"

dependencies {
    minecraft("com.mojang:minecraft:$targetVersion")
    implementation(libs.fabric.loader)
    implementation(fabricApiModule)
    // Optional for players. Not transitive: it would bring its own Fabric API
    implementation(modMenuModule) { isTransitive = false }
    implementation(libs.fabric.language.kotlin)
    if (useDevAuth) runtimeOnly(libs.devauth)

    // JUnit, running the tests inside Fabric, with the mixins applied
    testImplementation(libs.fabric.loader.junit)

    productionRuntimeMods(fabricApiModule)
    productionRuntimeMods(modMenuModule) { isTransitive = false }
    productionRuntimeMods(libs.fabric.language.kotlin)
}

kotlin {
    jvmToolchain(25)
}

tasks {
    processResources {
        val version = project.version.toString()
        inputs.property("version", version)
        filesMatching("fabric.mod.json") { expand("version" to version) }
        // Only people need the spaces: outside of the quoted texts, they are left out of the jar
        val textOrSpaces = Regex(""""(\\.|[^"\\])*"|\s+""")
        filesMatching("**/completion/items.json") {
            filter { line -> textOrSpaces.replace(line) { if (it.value.startsWith('"')) it.value else "" } }
        }
    }

    jar {
        from("LICENSE")
    }

    test {
        useJUnitPlatform()
        // Rejects a mixin that found nowhere to hook, which the game would silently skip
        systemProperty("mixin.debug.countInjections", "true")
    }

    // Plays the game with the mod: nix run ./nix#client-26_2-test
    val gametestJar =
        register<Jar>("gametestJar") {
            archiveClassifier = "gametest"
            from(sourceSets["gametest"].output)
        }
    register<ClientProductionRunTask>("clientTest") {
        // A jar built elsewhere, to test the released one on every version
        val modJar = providers.gradleProperty("mod_jar").orNull
        mods.setFrom(configurations.productionRuntimeMods, gametestJar, modJar ?: jar)
        jvmArgs.addAll("-Xmx2G", "-Dfabric.client.gametest")
        runDir = layout.buildDirectory.dir("run/clientTest")
        useXVFB = false
        // A startup failure waits forever on an error dialog
        timeout = Duration.ofMinutes(5)
        // Plays every time, even when nothing changed
        outputs.upToDateWhen { false }
    }
}
