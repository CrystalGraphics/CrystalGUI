// A running game keeps reading its jars and class folders, so a later build that rewrites them breaks it: a
// NoClassDefFoundError, or on Windows a jar the build cannot replace. Each run reads a copy of its own instead,
// under build/run-copies/<run>/ with the same paths, which CgDevResourceRoots maps back for hot reload.
// -PcgNoRunCopies runs from the build folders as before.
//
// The harness and modern Forge's runs. NeoForge, Fabric and the older hosts name their mods' folders in other ways,
// which nothing here moves, so their runs read the build folders.

import java.io.File

val runTasks = setOf("runClient", "runServer", "runHarness")
fun covered(task: Task) = task.name in runTasks && (task.name == "runHarness" || task.path.startsWith(":runtime:mc:modern:forge:"))
val repository: File = rootDir
val copies: File = repository.resolve("build/run-copies")
// A run starts reading its copies well within this; after it, a folder nothing holds open is finished with
val minutesKept = 10

/** Removes finished runs' copies. A running game's jars are open, so Windows refuses to move its folder aside. */
fun clearFinished() {
    val old = System.currentTimeMillis() - minutesKept * 60_000L
    for (folder in copies.listFiles().orEmpty()) {
        if (folder.name.endsWith("-done")) folder.deleteRecursively()
        else if (folder.lastModified() < old) {
            val aside = File(copies, folder.name + "-done")
            if (folder.renameTo(aside)) aside.deleteRecursively()
        }
    }
}

// Named once for this invocation: where a path is going has to be known before the task that copies it runs
val into: File = copies.resolve(java.lang.Long.toString(System.currentTimeMillis(), 36))

/** Whether a build in this repository writes {@code file}. */
fun built(file: File) =
    file.toPath().startsWith(repository.toPath()) && "/${file.relativeTo(repository).invariantSeparatorsPath}".contains("/build/")

/** Where this run reads {@code file} from. */
fun place(file: File): File = if (built(file)) into.resolve(file.relativeTo(repository)) else file

fun bring(file: File) {
    if (built(file) && file.exists() && !place(file).exists()) file.copyRecursively(place(file))
}

// ForgeGradle and ModDevGradle name each mod's folders in MOD_CLASSES, as modid%%path
fun entries(mods: String) = mods.split(File.pathSeparator)

fun folder(entry: String) = File(entry.substringAfter("%%"))

fun moved(mods: String) = entries(mods).joinToString(File.pathSeparator) { entry ->
    entry.substringBefore("%%", "").let { mod -> if (mod.isEmpty()) "" else "$mod%%" } + place(folder(entry)).path
}

/** ModDevGradle's run tasks keep their environment in a property of their own, which is final once the task starts. */
@Suppress("UNCHECKED_CAST")
fun environmentOf(task: Task) = task.javaClass.methods
    .firstOrNull { it.name == "getEnvironmentProperty" && it.parameterCount == 0 }
    ?.invoke(task) as MapProperty<String, String>?

if (!providers.gradleProperty("cgNoRunCopies").isPresent) gradle.taskGraph.whenReady {
    for (run in allTasks.filterIsInstance<JavaExec>().filter(::covered)) {
        val originals = mutableListOf<File>()
        val property = environmentOf(run)
        property?.getting("MOD_CLASSES")?.orNull?.let { mods ->
            originals += entries(mods).map(::folder)
            property.put("MOD_CLASSES", moved(mods))
        }
        run.environment["MOD_CLASSES"]?.toString()?.let { mods ->
            originals += entries(mods).map(::folder)
            run.environment("MOD_CLASSES", moved(mods))
        }
        val files = run.project.objects
        val moddev = run.project.layout.buildDirectory.dir("moddev")
        run.doFirst("run from copies") {
            val began = System.currentTimeMillis()
            clearFinished()
            originals.forEach(::bring)
            val classpath = run.classpath.files
            classpath.forEach(::bring)
            run.classpath = files.fileCollection().from(classpath.map(::place))
            // The libraries ModDevGradle hands Forge in a file, which Gradle writes again before the next run
            val side = if (run.name == "runServer") "server" else "client"
            val listed = moddev.get().file("${side}LegacyClasspath.txt").asFile
            if (run.name != "runHarness" && listed.isFile) {
                val named = listed.readLines().map(::File)
                named.forEach(::bring)
                listed.writeText(named.joinToString("\n") { place(it).path })
            }
            run.logger.lifecycle("[run-copies] copied to $into in ${System.currentTimeMillis() - began} ms")
        }
    }
}
