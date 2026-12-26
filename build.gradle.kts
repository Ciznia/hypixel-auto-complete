import groovy.json.JsonSlurper

plugins {
    alias(libs.plugins.loom)
    alias(libs.plugins.kotlin)
}

val targetVersion = providers.gradleProperty("minecraft_version").get()

// Each supported version, with the URL of its immutable metadata
val supportedVersions = JsonSlurper().parse(file("minecraft-versions.json")) as Map<*, *>
val minecraftMetadata =
    supportedVersions[targetVersion] as String?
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
}

loom {
    // Skips Mojang's version list, which changes with every release and can't be locked by Nix
    customMinecraftMetadata = minecraftMetadata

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

dependencies {
    minecraft("com.mojang:minecraft:$targetVersion")
    implementation(libs.fabric.loader)
    implementation(libs.fabric.language.kotlin)
    if (useDevAuth) runtimeOnly(libs.devauth)

    // JUnit, running the tests inside Fabric, with the mixins applied
    testImplementation(libs.fabric.loader.junit)
}

kotlin {
    jvmToolchain(25)
}

tasks {
    processResources {
        val version = project.version.toString()
        inputs.property("version", version)
        filesMatching("fabric.mod.json") { expand("version" to version) }
    }

    jar {
        from("LICENSE")
    }

    test {
        useJUnitPlatform()
        // Rejects a mixin that found nowhere to hook, which the game would silently skip
        systemProperty("mixin.debug.countInjections", "true")
    }
}
