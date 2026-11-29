plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.1.0"
}

group = "com.utilvo.pdfua"
version = "1.0.0"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        intellijIdeaCommunity("2023.2")
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

intellijPlatform {
    pluginConfiguration {
        id = "com.utilvo.pdfua.inspector"
        name = "PDF/UA Accessibility Inspector"
        version = "1.0.0"
        ideaVersion {
            sinceBuild = "232"
            untilBuild = provider { null }
        }
    }
}
