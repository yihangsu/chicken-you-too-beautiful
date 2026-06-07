plugins {
    id("org.jetbrains.kotlin.jvm") version "2.0.21"
    id("org.jetbrains.intellij.platform")
}

group = "com.jntm"
version = "0.1.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    intellijPlatform {
        val platformLocalPath = providers.gradleProperty("platformLocalPath")
        if (platformLocalPath.isPresent) {
            local(platformLocalPath.get())
        } else {
            create(providers.gradleProperty("platformType"), providers.gradleProperty("platformVersion"))
        }
        bundledPlugin("com.intellij.java")
    }
}

intellijPlatform {
    pluginConfiguration {
        id = "com.jntm.chickenyoutoobeautiful"
        name = "Chicken You Too Beautiful"
        version = project.version.toString()
        description = """
            A playful IntelliJ IDEA plugin with practice-time stats, build celebrations,
            an IDE background, a progress-bar mascot, and a charge-based basketball mini-game.
        """.trimIndent()
        changeNotes = """
            <ul>
              <li>Added build/run celebration popups.</li>
              <li>Added dark and light IDE background support.</li>
              <li>Added basketball tool window with scoring and compact settings.</li>
              <li>Added progress-bar mascot animation.</li>
            </ul>
        """.trimIndent()

        vendor {
            name = "hang"
        }

        ideaVersion {
            sinceBuild = "243"
        }
    }
}

tasks {
    processResources {
        exclude("**/*.tmp.png")
    }

    withType<JavaCompile> {
        options.encoding = "UTF-8"
    }
}
