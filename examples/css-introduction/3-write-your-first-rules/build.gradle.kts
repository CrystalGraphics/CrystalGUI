plugins {
    id("net.neoforged.moddev.legacyforge") version "2.0.147"
    id("com.crystalgui") version "0.0.1"
}

group = "com.example.wolfquest"
version = "1.0.0"

java {
    toolchain.languageVersion = JavaLanguageVersion.of(17)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

legacyForge {
    version = "1.20.1-47.2.0"
    runs {
        create("client") { client() }
    }
    mods {
        create("wolfquest") { sourceSet(sourceSets["main"]) }
    }
}

crystalgui {
    minecraft("1.20.1", "forge")
}
