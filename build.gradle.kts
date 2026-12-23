plugins {
    // Debe coincidir con la versión de Kotlin con la que está compilado WebStorm 2026.3 (2.4.0)
    id("org.jetbrains.kotlin.jvm") version "2.4.0"
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = "com.example"
version = "1.0.0"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        // Producto y versión objetivo: WebStorm 2026.3 (build 263)
        webstorm("2026.3")
    }
}

kotlin {
    jvmToolchain(21)
}

intellijPlatform {
    pluginConfiguration {
        name = "RenPy Support for Cosas de Casa"
        ideaVersion {
            sinceBuild = "263"
            untilBuild = "263.*"
        }
    }
}