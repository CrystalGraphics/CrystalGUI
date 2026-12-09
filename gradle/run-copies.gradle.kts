// A running game keeps reading its jars and class folders, so a later build that rewrites them breaks it: a
// NoClassDefFoundError, or on Windows a jar the build cannot replace. Each run reads a copy of its own instead,
// under build/run-copies/<run>/ with the same paths, which CgDevResourceRoots maps back for hot reload.
// -PcgNoRunCopies runs from the build folders as before.
//
// Every dev run: the harness, and each Minecraft node's runClient and runServer. What a launch names its code by is
// copied: its classpaths, its mod folders and CrystalGUI's engines. Anything else under build/ is left where it is,
// as a game writes into some of it.

import java.io.File

val runTasks = setOf("runClient", "runServer")
fun covered(task: Task) = task.name in runTasks && task.path.startsWith(":runtime:mc:")
val repository: File = rootDir
// A run starts reading its copies well within this; after it, a folder nothing holds open is finished with
val minutesKept = 10

/**
 * One run's copies, under build/run-copies/<run>/, and where each file is. A class of its own, holding no script
 * reference, so the configuration cache can store the action that uses it.
 */
class Copies(val repository: File, val into: File) {
    private val copies: File = repository.resolve("build/run-copies")

    /** Removes finished runs' copies. A running game's jars are open, so Windows refuses to move its folder aside. */
    fun clearFinished(minutesKept: Int) {
        val old = System.currentTimeMillis() - minutesKept * 60_000L
        for (folder in copies.listFiles().orEmpty()) {
            if (folder.name.endsWith("-done")) folder.deleteRecursively()
            else if (folder.lastModified() < old) {
                val aside = File(copies, folder.name + "-done")
                if (folder.renameTo(aside)) aside.deleteRecursively()
            }
        }
    }

    /** Whether a build in this repository writes {@code file}. */
    fun built(file: File) =
        file.toPath().startsWith(repository.toPath()) && "/${file.relativeTo(repository).invariantSeparatorsPath}".contains("/build/")

    /** Where this run reads {@code file} from. */
    fun place(file: File): File = if (built(file)) into.resolve(file.relativeTo(repository)) else file

    // Earlier runs' copies, newest first. A copy is never written to, so a file unchanged since is linked to, not copied again
    private val earlier: List<File> by lazy {
        copies.listFiles { f -> f.isDirectory && f != into && !f.name.endsWith("-done") && !f.name.startsWith("test-") }
            .orEmpty().sortedByDescending { it.lastModified() }.take(2)
    }

    private fun copyFile(file: java.nio.file.Path, attributes: java.nio.file.attribute.BasicFileAttributes, target: java.nio.file.Path) {
        // The copy keeps the original's time, so the same size and time means the same bytes
        val same = earlier.firstNotNullOfOrNull { before ->
            val candidate = before.toPath().resolve(repository.toPath().relativize(file))
            try {
                java.nio.file.Files.readAttributes(candidate, java.nio.file.attribute.BasicFileAttributes::class.java)
                    .takeIf { it.size() == attributes.size() && it.lastModifiedTime() == attributes.lastModifiedTime() }?.let { candidate }
            } catch (_: java.io.IOException) { null }
        }
        if (same != null) try { java.nio.file.Files.createLink(target, same); return } catch (_: java.io.IOException) {}
        java.nio.file.Files.copy(file, target, java.nio.file.StandardCopyOption.COPY_ATTRIBUTES)
    }

    fun bring(file: File) {
        if (!built(file) || !file.exists() || place(file).exists()) return
        java.nio.file.Files.walkFileTree(file.toPath(), object : java.nio.file.SimpleFileVisitor<java.nio.file.Path>() {
            override fun preVisitDirectory(dir: java.nio.file.Path, attributes: java.nio.file.attribute.BasicFileAttributes): java.nio.file.FileVisitResult {
                place(dir.toFile()).mkdirs()
                return java.nio.file.FileVisitResult.CONTINUE
            }

            override fun visitFile(path: java.nio.file.Path, attributes: java.nio.file.attribute.BasicFileAttributes): java.nio.file.FileVisitResult {
                val target = place(path.toFile()).toPath()
                target.parent.toFile().mkdirs()
                copyFile(path, attributes, target)
                return java.nio.file.FileVisitResult.CONTINUE
            }
        })
    }

    /** {@code file}'s copy, made now if this run has none. */
    fun taken(file: File): File {
        bring(file)
        return place(file)
    }
}

/** A run's folder, named for the moment it starts: where a path is going has to be known before the task that copies it runs. */
fun newRun(): Copies = Copies(repository, repository.resolve("build/run-copies/" + java.lang.Long.toString(System.currentTimeMillis(), 36)))

/**
 * The harness's run, read from copies of its own. Its classpath is plain files, so nothing here needs the script, and the
 * configuration cache can keep the action: where the folder is named when the run starts, not when the build is set up.
 */
class HarnessCopies(val repository: File, val minutesKept: Int, val files: ObjectFactory) : Action<Task> {
    override fun execute(task: Task) {
        val run = task as JavaExec
        val began = System.currentTimeMillis()
        val copies = Copies(repository, repository.resolve("build/run-copies/" + java.lang.Long.toString(began, 36)))
        copies.clearFinished(minutesKept)
        run.classpath = files.fileCollection().from(run.classpath.files.map(copies::taken))
        run.systemProperties["crystalgui.engines.dir"]?.let {
            run.systemProperty("crystalgui.engines.dir", copies.taken(File(it.toString())).path)
        }
        run.logger.lifecycle("[run-copies] copied to ${copies.into} in ${System.currentTimeMillis() - began} ms")
    }
}

val copier: Copies by lazy { newRun() }
val into: File get() = copier.into
fun clearFinished() = copier.clearFinished(minutesKept)
fun built(file: File) = copier.built(file)
fun place(file: File) = copier.place(file)
fun bring(file: File) = copier.bring(file)

// ForgeGradle and ModDevGradle name each mod's folders in MOD_CLASSES, as modid%%path
fun entries(mods: String) = mods.split(File.pathSeparator)

fun folder(entry: String) = File(entry.substringAfter("%%"))

fun moved(mods: String) = entries(mods).joinToString(File.pathSeparator) { entry ->
    entry.substringBefore("%%", "").let { mod -> if (mod.isEmpty()) "" else "$mod%%" } + place(folder(entry)).path
}

fun taken(file: File) = copier.taken(file)

/** A JVM option naming code, naming the copies instead; any other option as it is. */
fun option(argument: String): String = when {
    argument.startsWith("-Dfml.modFolders=") -> argument.substringAfter("=").let { mods ->
        entries(mods).forEach { bring(folder(it)) }
        "-Dfml.modFolders=" + moved(mods)
    }
    argument.startsWith("-Dcrystalgui.engines.dir=") -> "-Dcrystalgui.engines.dir=" + taken(File(argument.substringAfter("=")))
    else -> argument
}

/**
 * Loom's run task keeps its classpath in a property that is final once the task starts, and hands the game an argument
 * file it writes as it starts it. Below Java 9 there is no such file, and the run reads the build folders.
 */
fun isLoom(task: Task) = generateSequence<Class<*>>(task.javaClass) { it.superclass }
    .any { it.name == "net.fabricmc.loom.task.AbstractRunTask" }

/** Points an argument file at the copies of {@code named}, as it spells them: plain, or each backslash doubled. */
fun repoint(listed: File, named: Collection<File>) {
    var text = listed.readText()
    // The longest first, so one path that begins another does not take it apart
    for (file in named.filter(::built).sortedByDescending { it.path.length }) {
        val copy = taken(file)
        text = text.replace(file.path, copy.path).replace(file.path.replace("\\", "\\\\"), copy.path.replace("\\", "\\\\"))
    }
    listed.writeText(text)
}

/** ModDevGradle's run tasks keep their environment in a property of their own, which is final once the task starts. */
@Suppress("UNCHECKED_CAST")
fun environmentOf(task: Task) = task.javaClass.methods
    .firstOrNull { it.name == "getEnvironmentProperty" && it.parameterCount == 0 }
    ?.invoke(task) as MapProperty<String, String>?

/**
 * ModDevGradle leaves a run's classpath empty and adds all of it as the task starts, from a property that is final by
 * then. It is taken over before that, and stays an input of the task, so the output locks still see what it reads.
 */
fun takeOver(run: JavaExec): FileCollection? {
    val getter = run.javaClass.methods.firstOrNull { it.name == "getClasspathProvider" && it.parameterCount == 0 } ?: return null
    val property = getter.invoke(run) as ConfigurableFileCollection
    val held = run.project.files(property.from.toList())
    property.setFrom()
    run.inputs.files(held).withPropertyName("cgClasspathBeforeCopies")
    return held
}

/** Everything the launch names its code by, copied and named by its copy. */
fun runFromCopies(run: JavaExec, files: ObjectFactory, moddev: Provider<Directory>, held: FileCollection?) {
    val began = System.currentTimeMillis()
    clearFinished()
    // ModDevGradle's own environment was moved when the graph was ready; only its folders are left to copy
    environmentOf(run)?.getting("MOD_CLASSES")?.orNull?.let { mods ->
        entries(mods).map(::folder).forEach { moved -> if (moved.startsWith(into)) bring(repository.resolve(moved.relativeTo(into))) }
    }
    run.environment["MOD_CLASSES"]?.toString()?.let { mods ->
        entries(mods).forEach { bring(folder(it)) }
        run.environment("MOD_CLASSES", moved(mods))
    }
    val loom = isLoom(run)
    val named = run.classpath.files + (held?.files ?: emptySet())
    if (loom) named.forEach(::bring) else run.classpath = files.fileCollection().from(named.map(::taken))
    run.systemProperties["crystalgui.engines.dir"]?.let {
        run.systemProperty("crystalgui.engines.dir", taken(File(it.toString())).path)
    }
    run.jvmArgs = run.jvmArgs.orEmpty().map(::option)
    val providers = run.jvmArgumentProviders.toList()
    run.jvmArgumentProviders.clear()
    for (each in providers) run.jvmArgumentProviders.add(CommandLineArgumentProvider {
        val given = each.asArguments().map(::option)
        if (loom) given.filter { it.startsWith("@") }.forEach { repoint(File(it.drop(1)), named) }
        given
    })
    // The libraries ModDevGradle hands the game in a file, which Gradle writes again before the next run
    val side = if (run.name == "runServer") "server" else "client"
    val listed = moddev.get().file("${side}LegacyClasspath.txt").asFile
    if (run.name != "runHarness" && listed.isFile) {
        listed.writeText(listed.readLines().joinToString("\n") { taken(File(it)).path })
    }
    run.logger.lifecycle("[run-copies] copied to $into in ${System.currentTimeMillis() - began} ms")
}

/**
 * Puts {@code action} right before the task starts its process, after everything its plugins do first: Unimined's own
 * doFirst writes the classpath and MOD_CLASSES again, and no order of registration reliably runs after it.
 * output-locks' release moves behind it, so the build folders are still locked while they are copied.
 */
fun beforeLaunch(run: JavaExec, action: Action<Task>) {
    val actions = run.actions
    fun named(each: Any) = each.javaClass.methods.firstOrNull { it.name == "getDisplayName" && it.parameterCount == 0 }
        ?.also { it.isAccessible = true }?.invoke(each)?.toString().orEmpty()
    val release = actions.firstOrNull { "hold nothing while it runs" in named(it) }
    if (release != null) actions.remove(release)
    val launch = actions.indexOfFirst { it.javaClass.name.startsWith("org.gradle.api.internal.project.taskfactory.") }
    check(launch >= 0) { "no launch step found in ${run.path}: its game would read the build folders" }
    actions.add(launch, action)
    if (release != null) actions.add(launch + 1, release)
}

if (!providers.gradleProperty("cgNoRunCopies").isPresent) {
    val minutes = minutesKept
    val repo = repository
    allprojects {
        val objectsHere = objects
        tasks.configureEach {
            if (name == "runHarness" && this is JavaExec) doFirst("run from copies", HarnessCopies(repo, minutes, objectsHere))
        }
    }
}

// A modern node's client runs from the configuration cache (client-run-cache.gradle.kts) and so reads the build folders:
// its copy is named when the build is set up, and a later run would find the first one's. The harness's, above, is named
// as it starts.
val cached = gradle.startParameter.isConfigurationCacheRequested
fun fromCache(task: Task) = cached && task.name == "runClient" && task.path.startsWith(":runtime:mc:modern:")
if (!providers.gradleProperty("cgNoRunCopies").isPresent) gradle.taskGraph.whenReady {
    for (run in allTasks.filterIsInstance<JavaExec>().filter { covered(it) && !fromCache(it) }) {
        val property = environmentOf(run)
        property?.getting("MOD_CLASSES")?.orNull?.let { property.put("MOD_CLASSES", moved(it)) }
        val held = takeOver(run)
        val files = run.project.objects
        val moddev = run.project.layout.buildDirectory.dir("moddev")
        beforeLaunch(run) { runFromCopies(run, files, moddev, held) }
    }
}
