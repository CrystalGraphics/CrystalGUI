// Puts CrystalGraphics into a ModDevGradle dev run -- applied from runtime/mc/modern/forge and runtime/mc/modern/neoforge,
// which are the same mechanism aimed at different Minecraft versions. Fabric is NOT here: Loom's Knot
// classloader does not delegate com.crystalgraphics.*, so that loader bundles jars instead.
//
// Two layers, and which one a module belongs on is decided by whether it touches Minecraft.
//
// LIBRARY -- integration.gradle.kts declares CrystalGraphics compileOnly + runtimeOnly and says in its
// own comment that ModDevGradle dev runs ignore runtimeClasspath, so none of it reached a run:
// CgNetworkChannel's clinit died on NoClassDefFoundError for com/crystalgraphics/platform/CgService.
// build/moddev/clientLegacyClasspath.txt is where to check that. Declared as real dependencies,
// because resolving one BUILDS it -- a bare file path serves whatever happens to sit on disk.
//
// MOD -- CrystalGraphics registers CgPlatform from its own @Mod constructor and nothing in CrystalGUI
// does it, so as a library alone every class resolves and the desktop paints nothing. mods{} cannot
// declare it: sourceSet() takes a SourceSet and CrystalGraphics is a separate build. FML's other door
// is MOD_CLASSES, which is what ModDevGradle fills in from mods{} anyway.
//
// Nothing may appear on both: the exploded directory and the jar export the same packages, and
// BootstrapLauncher fails the launch over the split package.

import java.io.File

val crystalGraphics = gradle.includedBuild("CrystalGraphics")

// CrystalGraphics' nodes of this node's loader AND Minecraft version -- its tree has the same layout.
// Answered by cg-modern-loader through cgbuildlogic.ModernTree; see `cgGraphicsNodes` there.
@Suppress("UNCHECKED_CAST")
val graphicsNodes = extra["cgGraphicsNodes"] as Map<String, Pair<String, File>>
val (graphicsCommonPath, graphicsCommonDir) = graphicsNodes.getValue("common")
val (graphicsLoaderPath, graphicsLoaderDir) = graphicsNodes.getValue("loader")

// ModDevGradle refuses additionalRuntimeClasspath from Minecraft 1.21.10; runtimeOnly takes its place.
// @see cgbuildlogic.devRunLibraries, which this script plugin cannot see
val mcOrdinal = property("mc.version").toString().split('.').map { it.toIntOrNull() ?: 0 }
    .let { v -> v.getOrElse(0) { 0 } * 1_000_000 + v.getOrElse(1) { 0 } * 1000 + v.getOrElse(2) { 0 } }
val devRunLibraries = if (mcOrdinal >= 1_021_010) "runtimeOnly" else "additionalRuntimeClasspath"

dependencies {
    add(devRunLibraries, project(":taffy"))
    add(devRunLibraries, "com.crystalgraphics:core:1.0.0")
    add(devRunLibraries, "com.crystalgraphics:platform:1.0.0")
    add(devRunLibraries, "com.crystalgraphics:freetype-msdfgen-harfbuzz-bindings:1.0.0")
    // The clipboard and drags, found through ServiceLoader; it brings the desktop library and the loader
    add(devRunLibraries, "com.crystalgraphics:desktop-host:1.0.0")
    // AVIF, which core decodes
    add(devRunLibraries, "com.crystalgraphics:media:1.0.0")
    // CrashVariant and LoaderProbe, which every CrystalGUI host names from its own entry point.
    // MISSING UNTIL 2026-09-12: compileOnly through mc1201CompileDeps and on no run at all, so a dev
    // server died at mod construction with NoClassDefFoundError for a class the shipped jar carries.
    // The shipped jar was never affected -- the merge adds this module once -- which is why a
    // dev-run-only hole survived J5's four boots.
    add(devRunLibraries, "com.crystalgraphics:mc-shared:1.0.0")
    // Tier 1 for LWJGL3, which PlatformServiceModern assembles over. Same J9 move, same hole: it left
    // runtime/mc/modern/common -- which IS on the run -- for a module that was on no run at all.
    add(devRunLibraries, "com.crystalgraphics:lwjgl3:1.0.0")
    add(devRunLibraries, "com.crystalgraphics:sdl:1.0.0")
    // Tier 1 for Vulkan: CgShaderToolchain, which GLDeviceModern makes the GL device with, and 26.2's hosted device.
    // Missing until 2026-11-08 below 1.21.10, where nothing transitive brought it: the device never started there.
    add(devRunLibraries, "com.crystalgraphics:vulkan:1.0.0")
    // Minecraft ships JOML from 1.19.3; below it the shipped jar's companion supplies it, and a dev run
    // takes it as a library.
    if (mcOrdinal < 1_019_003) add(devRunLibraries, "org.joml:joml-jdk8:1.10.1")
}

/** Classes and resources are separate roots to FML, and a mod needs both -- mods.toml is a resource. */
fun modClasses(modId: String, roots: Iterable<File>) = roots.map { "$modId%%$it" }

fun modClasses(modId: String, sourceSet: SourceSet) = modClasses(modId,
    sourceSet.output.classesDirs.files + listOfNotNull(sourceSet.output.resourcesDir))

/** The same for a node in another build, where only the output LAYOUT is reachable from here. */
fun modClasses(modId: String, nodeDir: File) = modClasses(modId, listOf(
    File(nodeDir, "build/classes/java/main"), File(nodeDir, "build/resources/main")))

fun mainSourceSet(project: Project) =
    project.extensions.getByType(SourceSetContainer::class.java)["main"]

// The bundled-project list, the service merge and its output directory are the LOADER PLUGIN's:
// `ShadowUtils` needs them for the shipped jar and fabric never applies this script. @see cg-modern-loader
@Suppress("UNCHECKED_CAST")
val bundledProjects = extra["cgBundledProjects"] as List<Project>
val mergedServicesDir = extra["cgMergedServicesDir"] as File
val mergeDevServices = tasks.named("mergeDevServices")
@Suppress("UNCHECKED_CAST")
val devRunClasses = extra["cgDevRunClasses"] as List<FileCollection>
val langDevRunRoots = extra["cgLangDevRunRoots"] as FileCollection
val resourceTasks: List<String> = bundledProjects.map { "${it.path}:processResources" }

// Setting MOD_CLASSES REPLACES what ModDevGradle derived from mods{} rather than adding to it, so the
// crystalgui half names the same source sets that block does. THE TWO LISTS ARE MAINTAINED BY HAND AND
// NOTHING CHECKS THEM AGAINST EACH OTHER: a source set added to mods{} alone is silently dropped here,
// and presents at runtime as a NoClassDefFoundError for a class that is compiled, declared and on disk.
// :language was added to mods{} first and cost four launches proving every other link was sound.
//
// EVERYTHING :language NEEDS AT RUNTIME BELONGS IN THIS MODULE TOO. The library classpath below is a
// different layer and the mod's own classloader does not reach it: LanguageRegistry's ServiceLoader
// found nothing there, and tree-sitter loaded but was invisible to the grammars that call it. What may
// NOT come along is :core, which :language depends on and which is already a root here -- one package
// in two modules and the JVM refuses the layer outright, naming com.crystalgui.core.nav.
/**
 * ONE resource root for the dev run, and the reason it exists rather than naming three.
 *
 * FML answers a resource path from a single root, and which one it picks is not ours to choose --
 * ordering the merged services first did not beat :language's copy. So the collision is removed instead
 * of ranked: every project's resources are staged here with META-INF/services stripped out, and the
 * merged services are laid on top. Exactly one root offers any given path, and nothing depends on the
 * order they are listed in.
 *
 * The classes directories stay separate roots below -- those never collide, and copying 219 files of
 * :core resources is cheap where copying its classes would not be.
 */
val devResourcesDir: File = layout.buildDirectory.dir("dev-resources").get().asFile

/** CrystalGraphics' lifecycle listener files, one per bundled project; a single root offers only one. */
val devListenersFile = "META-INF/crystalgraphics/listeners"
val mergedListenersDir: File = layout.buildDirectory.dir("merged-listeners").get().asFile

val mergeDevListeners = tasks.register("mergeDevListeners") {
    group = "build"
    description = "Unions every bundled project's $devListenersFile."
    val files = bundledProjects.mapNotNull { mainSourceSet(it).output.resourcesDir?.let { dir -> File(dir, devListenersFile) } }
    inputs.files(files).withPropertyName("listenerFiles").optional()
    outputs.dir(mergedListenersDir)
    dependsOn(resourceTasks)
    // Locals, not the script's: an action holding the script cannot be kept by the configuration cache
    val outDir = mergedListenersDir
    val relative = devListenersFile
    doLast {
        val lines = linkedSetOf<String>()
        for (file in files.filter { it.isFile }) {
            file.readLines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.forEach { lines.add(it) }
        }
        val out = File(outDir, relative)
        out.parentFile.mkdirs()
        out.writeText(lines.joinToString("\n", postfix = "\n"))
    }
}

val stageDevResources = tasks.register<Sync>("stageDevResources") {
    group = "build"
    description = "Stages every project's resources into one root, with a single merged META-INF/services."
    dependsOn(mergeDevServices)
    dependsOn(mergeDevListeners)
    // ITS OWN, not inherited: from(File) carries no task dependency, so without these the copy is
    // ordered only by mergeDevServices happening to depend on the same tasks.
    dependsOn(resourceTasks)
    into(devResourcesDir)
    for (owner in bundledProjects) {
        val resources = mainSourceSet(owner).output.resourcesDir ?: continue
        from(resources) { exclude("META-INF/services/**", devListenersFile) }
    }
    from(mergedServicesDir)
    from(mergedListenersDir)
}

/** tree-sitter, which :language needs and which must live in the same module it does. */
val treeSitterJars: List<File> = rootProject.file("lib/tree-sitter").listFiles()
    ?.filter { it.name.endsWith(".jar") }?.sorted() ?: emptyList()

// The example mods forge's build script chose, each a mod of its own as its mods{} block names them. NeoForge sets none.
@Suppress("UNCHECKED_CAST")
val examples: List<String> = if (extra.has("cgExamples")) extra["cgExamples"] as List<String> else emptyList()
val exampleRoots: Map<String, FileCollection> = examples.associate { example ->
    val mod = ":examples:" + example.replace('/', ':')      // a name, or a path such as css/core/starter
    evaluationDependsOn(mod)
    val sets = project(mod).extensions.getByType<SourceSetContainer>()
    (project(mod).extra["modId"] as String) to files(sets.getByName("main").output, sets.getByName("forge").output)
}

val modClassesValue = (
    modClasses("crystalgui", listOf(devResourcesDir))
        + modClasses("crystalgui", mainSourceSet(project))
        + modClasses("crystalgui", mainSourceSet(project(":runtime:mc:forge-stubs")).output.classesDirs.files)
        + devRunClasses.flatMap { modClasses("crystalgui", it.files) }
        + modClasses("crystalgui", treeSitterJars)
        // The language mod's own entry classes and descriptors, which in `crystalgui` would have no
        // mods.toml naming them and be constructed by nobody.
        + modClasses("crystalgui_language", langDevRunRoots.files)
        + exampleRoots.flatMap { (example, roots) -> modClasses(example, roots.files) }
        + modClasses("crystalgraphics", graphicsCommonDir)
        + modClasses("crystalgraphics", graphicsLoaderDir)
        // Its @Mod: one class for every Forge, in a module of its own.
        + modClasses("crystalgraphics", listOf(File(crystalGraphics.projectDir, "runtime/mc/forge-bootstrap/build/classes/java/main")))
    // FML splits MOD_CLASSES on the PLATFORM's path separator, not on a semicolon.
    ).joinToString(File.pathSeparator)

// A directory named in MOD_CLASSES is read at launch with nothing in the task graph behind it, so
// whatever sits there is what runs. prepareClientRun is included because that is the task an IDE
// launch runs -- it then starts the JVM itself, so a dependency only on runClient never fires for it.
tasks.matching {
    it.name in setOf("runClient", "runServer", "prepareClientRun", "prepareServerRun")
}.configureEach {
    // AND THE LIST ITSELF IS AN INPUT, or the prepare tasks stay UP-TO-DATE across a change to it and
    // the launch reads the folder list from the last build that happened to re-run them. Adding a root
    // then costs a `--rerun` nobody knows to type, and the symptom is the change simply not being there:
    // an editor missing every extension whose service file lost, on a build that compiled and copied
    // everything correctly.
    inputs.property("cgModClasses", modClassesValue)
    dependsOn(stageDevResources)
    dependsOn(langDevRunRoots)
    dependsOn(exampleRoots.values)
    dependsOn(crystalGraphics.task("$graphicsCommonPath:classes"))
    dependsOn(crystalGraphics.task("$graphicsLoaderPath:classes"))
    dependsOn(crystalGraphics.task(":runtime:mc:forge-bootstrap:classes"))
    dependsOn(":runtime:mc:forge-stubs:classes")

    // And the jars the runtime classpath is made of. These arrive as substituted coordinates, which
    // ModDevGradle resolves with nothing ordering them before the launch -- so a jar could still be
    // mid-rewrite when the JVM reads it, presenting as a NoClassDefFoundError for a class that is in it.
    dependsOn(crystalGraphics.task(":core:downgradedJar"))
    dependsOn(crystalGraphics.task(":platform:downgradedJar"))
    dependsOn(crystalGraphics.task(":runtime:lwjgl:3:downgradedJar"))
    dependsOn(crystalGraphics.task(":runtime:lwjgl:sdl:downgradedJar"))
    dependsOn(crystalGraphics.task(":runtime:lwjgl:vulkan:downgradedJar"))
    dependsOn(crystalGraphics.task(":freetype-msdfgen-harfbuzz-bindings:jar"))
    dependsOn(crystalGraphics.task(":loader:jar"))
    dependsOn(crystalGraphics.task(":desktop:jar"))
    dependsOn(crystalGraphics.task(":media:jar"))
    dependsOn(crystalGraphics.task(":runtime:lwjgl:desktop-host:downgradedJar"))
}

tasks.matching { it.name in setOf("runClient", "runServer") }.configureEach {
    // RunGameTask is ModDevGradle-internal, so its property is reached by reflection, as
    // integration.gradle.kts reaches RunMinecraftTask's. Loud when the method is gone: a mod that
    // quietly fails to load is indistinguishable from one that loaded and did nothing.
    val environmentProperty = javaClass.methods
        .firstOrNull { it.name == "getEnvironmentProperty" && it.parameterCount == 0 }
        ?: throw GradleException(
            "$path is a ${javaClass.name} with no getEnvironmentProperty(); ModDevGradle has moved "
                + "MOD_CLASSES and CrystalGraphics would launch as a library rather than a mod.")

    @Suppress("UNCHECKED_CAST")
    (environmentProperty.invoke(this) as MapProperty<String, String>)
        .put("MOD_CLASSES", modClassesValue)
}
