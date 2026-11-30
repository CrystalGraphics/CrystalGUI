// The example mods, each as a reader would write it: public API only, and none of it in CrystalGUI's own jars.
// Every folder with a src/main is one, a source set named after it, compiled at Java 8 against core's Java 8 copy.
// Their tests are src/test's. harness-scenes and a dev run take one's source set from here.

import cgbuildlogic.requestJvm

plugins {
    `java-library`
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    mavenCentral()
    maven { url = uri("https://central.sonatype.com/repository/maven-snapshots/") }
}

val crystalgraphics = rootProject.extra["crystalgraphicsVersion"]

projectDir.listFiles().orEmpty().filter { it.resolve("src/main/java").isDirectory }.sorted().forEach { folder ->
    val example = sourceSets.create(folder.name) {
        java.srcDir("${folder.name}/src/main/java")
        resources.srcDir("${folder.name}/src/main/resources")
    }
    dependencies {
        add(example.compileOnlyConfigurationName, project(":core"))
        add(example.compileOnlyConfigurationName, "com.crystalgraphics:core:$crystalgraphics")
        add(example.compileOnlyConfigurationName, "com.crystalgraphics:platform:$crystalgraphics")
        add(example.compileOnlyConfigurationName, "org.joml:joml:${rootProject.properties["jomlVersion"]}")
    }
    configurations.named(example.compileClasspathConfigurationName) { requestJvm(this, 8) }
    tasks.named<JavaCompile>(example.compileJavaTaskName) {
        options.release.set(8)
        options.compilerArgs.addAll(listOf("-Xlint:-options", "-proc:none"))
    }
    dependencies { testImplementation(example.output) }

    // What makes it a mod of its own in a Forge dev run (-PcgExample=<name>): its mods.toml, and no @Mod class
    val forgeMod = tasks.register("${folder.name}ForgeMod") {
        val id = folder.name
        val into = layout.buildDirectory.dir("forge/$id")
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
    sourceSets.create("${folder.name}Forge") { resources.srcDir(forgeMod) }
    tasks.named("check") { dependsOn(example.classesTaskName) }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation(project(":core"))
    testImplementation(project(":taffy"))
    testImplementation("com.crystalgraphics:core:$crystalgraphics")
    testImplementation("com.crystalgraphics:platform:$crystalgraphics")
    testImplementation("org.joml:joml:${rootProject.properties["jomlVersion"]}")
    testImplementation("org.yaml:snakeyaml:2.7")
    testImplementation("org.apache.logging.log4j:log4j-core:2.26.1")
    testImplementation("com.google.code.gson:gson:2.11.0")
    testCompileOnly("com.google.code.findbugs:jsr305:3.0.2")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.withType<Test>().configureEach {
    useJUnit()
    maxHeapSize = "2g"
    systemProperty("crystalgui.download.remote", "false")
}
