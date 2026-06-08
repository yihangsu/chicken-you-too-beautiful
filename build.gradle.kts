plugins {
    id("org.jetbrains.kotlin.jvm") version "2.0.21"
    id("org.jetbrains.intellij.platform")
}

group = "com.jntm"
version = "0.1.1"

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
              <li>Migrated to ProjectActivity for project startup.</li>
              <li>Replaced deprecated theme detection API with JBColor.isBright().</li>
            </ul>
        """.trimIndent()

        vendor {
            name = "hang"
            email = "1143543316@qq.com"
            url = "https://github.com/yihangsu/chicken-you-too-beautiful"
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
