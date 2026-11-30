// The example mods, each as a reader would write it: public API only, and none of it in CrystalGUI's own jars.
// Each folder is a project in a mod's ordinary layout (src/main, src/test), so a dev run finds its source and hot
// reloads it. The code is Java 8 against core's Java 8 copy. A dev run takes a project's main and forge source sets.

import cgbuildlogic.requestJvm

val crystalgraphics = rootProject.extra["crystalgraphicsVersion"]
val joml = rootProject.properties["jomlVersion"]

subprojects {
    apply(plugin = "java-library")

    extensions.configure<JavaPluginExtension> {
        toolchain { languageVersion.set(JavaLanguageVersion.of(25)) }
    }
    repositories {
        mavenCentral()
        maven { url = uri("https://central.sonatype.com/repository/maven-snapshots/") }
    }
    dependencies {
        "compileOnly"(project(":core"))
        "compileOnly"("com.crystalgraphics:core:$crystalgraphics")
        "compileOnly"("com.crystalgraphics:platform:$crystalgraphics")
        "compileOnly"("org.joml:joml:$joml")

        "testImplementation"("junit:junit:4.13.2")
        "testImplementation"(project(":core"))
        "testImplementation"(project(":taffy"))
        "testImplementation"("com.crystalgraphics:core:$crystalgraphics")
        "testImplementation"("com.crystalgraphics:platform:$crystalgraphics")
        "testImplementation"("org.joml:joml:$joml")
        "testImplementation"("org.yaml:snakeyaml:2.7")
        "testImplementation"("org.apache.logging.log4j:log4j-core:2.26.1")
        "testImplementation"("com.google.code.gson:gson:2.11.0")
        "testCompileOnly"("com.google.code.findbugs:jsr305:3.0.2")
    }
    configurations.named("compileClasspath") { requestJvm(this, 8) }
    tasks.named<JavaCompile>("compileJava") {
        options.release.set(8)
        options.compilerArgs.addAll(listOf("-Xlint:-options", "-proc:none"))
    }
    tasks.withType<JavaCompile>().configureEach { options.encoding = "UTF-8" }
    tasks.withType<Test>().configureEach {
        useJUnit()
        maxHeapSize = "2g"
        systemProperty("crystalgui.download.remote", "false")
    }

    // What makes it a mod of its own in a Forge dev run (-PcgExample=<name>): its mods.toml, and no @Mod class
    val id = name
    val forgeMod = tasks.register("forgeMod") {
        val into = layout.buildDirectory.dir("forge")
        outputs.dir(into)
        doLast {
            into.get().file("META-INF/mods.toml").asFile.apply { parentFile.mkdirs() }.writeText("""
                modLoader = "lowcodefml"
                loaderVersion = "[1,)"
                license = "The example's"
                [[mods]]
                modId = "$id"
                version = "1.0.0"
                displayName = "Example: $id"
                [[dependencies.$id]]
                modId = "crystalgui"
                mandatory = true
                versionRange = "[0,)"
                ordering = "AFTER"
                side = "BOTH"
            """.trimIndent() + "\n")
            into.get().file("pack.mcmeta").asFile
                .writeText("{ \"pack\": { \"description\": \"$id\", \"pack_format\": 15 } }\n")
        }
    }
    extensions.getByType<SourceSetContainer>().create("forge") { resources.srcDir(forgeMod) }
}
