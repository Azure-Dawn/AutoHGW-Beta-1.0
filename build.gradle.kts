plugins {
    id("net.labymod.labygradle")
    id("net.labymod.labygradle.addon")
}

val versions = providers.gradleProperty("net.labymod.minecraft-versions").get().split(";")

group = "dev.azure.dawn"
version = providers.environmentVariable("VERSION").getOrElse("1.0.1")

labyMod {
    defaultPackageName = "dev.azure.dawn.autohgw"

    minecraft {
        registerVersion(versions.toTypedArray()) {
            runs {
                getByName("client") {
                    // Set devLogin = true to use a Minecraft account in the development client.
                }
            }
        }
    }

    addonInfo {
        namespace = "autohgw"
        displayName = "AutoHGW"
        author = "gvvv"
        description = "Sends HGW in Minecraft chat when the configured hotkey is pressed."
        minecraftVersion = "*"
        version = rootProject.version.toString()
    }
}

subprojects {
    plugins.apply("net.labymod.labygradle")
    plugins.apply("net.labymod.labygradle.addon")

    group = rootProject.group
    version = rootProject.version

    extensions.findByType(JavaPluginExtension::class.java)?.apply {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}
