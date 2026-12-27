// CrystalGUI's scenes for the GL debug harness, which takes CrystalGUI as a library: they reach it as a
// HarnessExtension (CrystalGuiHarness), and this script puts them on `:gl-debug-harness:runHarness`.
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
}

dependencies {
    implementation(project(":gl-debug-harness"))
    implementation(project(":core"))
    // The real parsers. core/ ships word-list lexers so it can load with no natives at all, and they are
    // genuinely fine for keywords, strings and comments -- but a lexer calls any identifier before a "("
    // a function, so a constructor, an enum constant, a declaration and a call are one colour and no
    // scheme can separate them.
    implementation(project(":language"))
    implementation(project(":taffy"))
    implementation("com.google.code.findbugs:jsr305:3.0.2")
}

// -Pharness.bytecode=8: run against the engine modules' Java 8 copies -- the bytecode the shipped jars
// carry -- instead of their Java 25 originals, on the same JVM. Same switch as the harness's own.
(findProperty("harness.bytecode") as String?)?.toInt()?.let { level ->
    configurations.named("runtimeClasspath") {
        attributes { attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, level) }
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

// The harness cannot depend on this module, so this module wires itself into the harness's run.
evaluationDependsOn(":gl-debug-harness")
val harness = project(":gl-debug-harness")

harness.tasks.named<JavaExec>("runHarness") {
    classpath += sourceSets.main.get().runtimeClasspath

    // THE ENGINE BANDS, staged one directory per band. Without this the harness opens no engine and the
    // whole semantic layer is silently absent: no diagnostics, no semantic colouring, no Run command --
    // because `EngineSource.NONE` is a legitimate deployment and nothing anywhere treats it as an error.
    //
    // A DIRECTORY rather than the jars on the classpath, and that is the point: the engines must load in
    // EngineClassLoader's isolation, not beside the application.
    dependsOn(":language:stageEngines")
    systemProperty("crystalgui.engines.dir",
        project(":language").layout.buildDirectory.dir("engines").get().asFile.absolutePath)

    // CrystalGUI's own debug flags (crystalgui.keymap.trace), forwarded as the harness forwards
    // crystalgraphics.*: set on the Gradle daemon they would reach nothing. Read as the run starts, as there.
    val flags = providers.systemPropertiesPrefixedBy("crystalgui.")
    jvmArgumentProviders.add(CommandLineArgumentProvider { flags.get().map { (name, value) -> "-D$name=$value" } })
}

// ./gradlew conformance draws its picture suites on this harness, which it is told how to start: without the language
// engine or the asset folders of other projects, which hold every picture up as they load
evaluationDependsOn(":core")
project(":core").tasks.named<JavaExec>("conformance") {
    val run = harness.tasks.named<JavaExec>("runHarness").get()
    val suite = property("suite") as Property<*>
    // The picture suites: css_pictures, svg_pictures, svg_animations
    val drawn = provider { suite.orNull.let { it == null || it.toString().endsWith("_pictures") || it == "svg_animations" } }
    dependsOn(provider { if (drawn.get()) listOf(run.classpath) else emptyList<Any>() })
    val launch = layout.buildDirectory.file("conformance/launch.txt").get().asFile
    systemProperty("crystalgui.conformance.harness", launch.absolutePath)
    // Plain values: the configuration cache can't keep a task another task holds
    val java = run.javaLauncher.map { it.executablePath.asFile.path }
    val folder = run.workingDir.path
    val classPath = run.classpath
    val main = run.mainClass
    val jvmArgs = providers.provider {
        val unwanted = listOf("crystalgui.engines.dir", "crystalgraphics.resourceOverrideDirs", "crystalgraphics.hotReload.unwatched")
        run.allJvmArgs.filterNot { arg -> unwanted.any { arg.startsWith("-D$it=") } }
    }
    doFirst {
        if (!drawn.get()) return@doFirst
        launch.parentFile.mkdirs()
        launch.writeText((listOf(java.get(), folder) + jvmArgs.get() + listOf("-cp", classPath.asPath, main.get()))
            .joinToString("\n", postfix = "\n"))
    }
}

// -PcgExample=<name>,<name>: the example mods on a run, as on a Minecraft dev run (a path under examples/, or
// studio/<folder> for the picture studio's copies). Their classes and resources join the harness's, so the plugin each
// names registers its applications.
(findProperty("cgExample") as String?)?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() && it != "none" }?.forEach { name ->
    val path = ":examples:" + name.replace('/', ':')
    evaluationDependsOn(path)
    val mod = project(path)
    harness.tasks.named<JavaExec>("runHarness") {
        dependsOn(mod.tasks.named("classes"))
        classpath += mod.extensions.getByType<SourceSetContainer>()["main"].output
    }
}

// ── Raw GL guard ─────────────────────────────────────────────────────────────
//
// A scene draws through the device: no file but none imports org.lwjgl.opengl.
tasks.named<JavaCompile>("compileJava") {
    val srcRoot = layout.projectDirectory.dir("src/main/java").asFile
    doLast {
        val allowed = emptySet<String>()
        val use = Regex("""^import (static )?org\.lwjgl\.opengl""", RegexOption.MULTILINE)
        val using = srcRoot.walkTopDown().filter { it.isFile && it.extension == "java" && use.containsMatchIn(it.readText()) }
            .map { it.relativeTo(srcRoot).invariantSeparatorsPath }.toSet()
        val added = using - allowed
        if (added.isNotEmpty()) error("raw GL imported; draw through the device: ${added.sorted()}")
    }
}
