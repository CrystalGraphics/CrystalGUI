// The `forge` branch — MinecraftForge, one node per Minecraft version (`versions/<version>/`, whose
// gradle.properties pins the toolchain and Parchment). Three toolchains, chosen by those pins
// (cgbuildlogic.useModernMinecraft):
//
//   - below 1.17 the node pins `minecraft.unimined`: Unimined, its dev runs made real by uniminedDevRun.
//
//   - 1.20.1 pins `forge.version` alone: ModDevGradle's legacyForge, Forge's userdev, dev runs included.
//     legacyForge stops at 1.20.1.
//   - 1.20.2+ pins `neoform.version` too: vanilla Minecraft through NeoForm with Forge's own jars
//     compileOnly, and no dev run. @see cgbuildlogic.useForgeApi
//
// Previously used dev.architectury.loom:1.14.473, replaced because:
//   - Architectury-loom's Forge mode eagerly resolves a detachedConfiguration inside the
//     jvmArguments property getter, which is a Gradle 9 hard error.
//   - No fix exists upstream (1.14.473 is the last published build, March 2026).
//   - There is no Gradle 9 property to suppress the exclusive-lock requirement.

import cgbuildlogic.commonNode
import cgbuildlogic.devRunSourceSet
import cgbuildlogic.graphicsDevMixinArgs
import cgbuildlogic.registerSrgReobf
import cgbuildlogic.renderDocRun
import cgbuildlogic.registerThinRename
import cgbuildlogic.stubMode
import cgbuildlogic.useForgeApi
import cgbuildlogic.uniminedDevRun
import cgbuildlogic.useModernMinecraft
import cgbuildlogic.backportedMojmap
import cgbuildlogic.shaderToolchainRun
import cgbuildlogic.usesUniminedMinecraft
import net.neoforged.moddevgradle.dsl.NeoForgeExtension
import net.neoforged.moddevgradle.legacyforge.dsl.LegacyForgeExtension
import net.neoforged.moddevgradle.legacyforge.dsl.ObfuscationExtension
import xyz.wagyourtail.unimined.api.UniminedExtension

plugins {
    id("cg-modern-loader")
    id("com.gradleup.shadow")
    // Declared here and applied only on a node below 1.17, so it loads in this branch alone.
    id("xyz.wagyourtail.unimined") version "1.4.1" apply false
}

useModernMinecraft()
val legacyForge = extensions.findByType<LegacyForgeExtension>()

// Forge below 1.17 through Unimined, which neither ModDevGradle mode reaches: Forge's userdev at
// Mojang's names. Its dev run is on the node's own Java, 8 below 1.17, which the abstract modules'
// Java 8 copies make possible. @see cgbuildlogic.uniminedDevRun
if (!stubMode && usesUniminedMinecraft) {
    apply(plugin = "xyz.wagyourtail.unimined")
    // Its objects are not storable: a build naming any task here runs without the configuration cache, not fails
    tasks.configureEach { notCompatibleWithConfigurationCache("Unimined (Forge below 1.17) cannot be stored") }
    the<UniminedExtension>().minecraft {
        version(property("mc.version").toString())
        mappings {
            searge()
            // Mojang named nothing before 1.14.4: the backported names stand in, under the same namespace.
            val backport = backportedMojmap()
            if (backport != null) mapping(backport, "mojmap") { requires("official"); provides("mojmap" to true) }
            else mojmap()
        }
        minecraftForge { loader(property("forge.version").toString()) }
        // The shipped jar is the thin shadow jar, renamed by SrgReobfJar like the NeoForm nodes'.
        defaultRemapJar = false
    }
    // Unimined attaches Minecraft to `main` alone; the language mod's source set needs it too.
    sourceSets.findByName("lang")?.let { lang ->
        the<UniminedExtension>().minecraft(lang) { combineWith(sourceSets.main.get()) }
    }
    uniminedDevRun()
}

// Adds CrystalGraphics compile-time deps (core, platform, mc1201-common) via composite substitution.
apply(from = rootProject.file("gradle/module_integration/integration.gradle.kts").toURI())

if (!stubMode && legacyForge == null && !usesUniminedMinecraft) {
    useForgeApi()
    configure<NeoForgeExtension> {
        // Parchment publishes nothing for 26.x: a node pinning none gets Mojang's names alone.
        if (findProperty("parchment.version") != null) parchment {
            minecraftVersion = property("parchment.mc").toString()
            mappingsVersion = property("parchment.version").toString()
        }
    }
}

// The example mods on a dev run, the bank on 1.20.1's: -PcgExample=<name>,<name> is others, by name or by path under
// examples/ (css/core/starter); -PcgExample=none is none.
// Both mods {} and crystalgraphics-run.gradle.kts read it. A build embedding CrystalGUI has no examples.
val examples: List<String> = (providers.gradleProperty("cgExample").orNull
    ?: "bank".takeIf { property("mc.version") == "1.20.1" }).orEmpty().split(",").map { it.trim() }
    .filter { it.isNotEmpty() && it != "none" && findProject(":examples") != null }
extra["cgExamples"] = examples

legacyForge?.apply {
    // Parchment publishes nothing for 26.x: a node pinning none gets Mojang's names alone.
    if (findProperty("parchment.version") != null) parchment {
        minecraftVersion = property("parchment.mc").toString()
        mappingsVersion = property("parchment.version").toString()
    }

    // Per NODE: `project.file` resolves under versions/<version>/, so two versions never share a world.
    runs {
        create("client") {
            client()
            // -PcgGameDir=<name>: runs/<name>, with a world, settings and saved windows apart from the usual ones
            gameDirectory = project.file("runs/" + (providers.gradleProperty("cgGameDir").orNull ?: "client"))
            renderDocRun(this)
            shaderToolchainRun(this)
        }
        create("server") {
            server()
            gameDirectory = project.file("runs/server")
        }
        configureEach { programArguments.addAll(graphicsDevMixinArgs(gradle.includedBuild("CrystalGraphics").projectDir)) }
    }

    mods {
        create("crystalgui") {
            sourceSet(sourceSets.main.get())
            // Dev-run classpath: core and the common node are compileOnly for production
            // (shadowJar bundles them via from(zipTree(...))), but ModDevGradle dev runs only see
            // what's declared in this mods{} block. Adding their source sets here puts their
            // compiled classes in the mod's virtual JAR, making them visible to ModuleClassLoader.
            sourceSet(devRunSourceSet(project(":core")))
            sourceSet(project.commonNode.extensions.getByType<SourceSetContainer>()["main"])
            // The @Mod itself: one class for every Forge, compiled apart from any node.
            sourceSet(project(":runtime:mc:forge-stubs").extensions.getByType<SourceSetContainer>()["main"])
        }
        // A SECOND MOD ON THE DEV RUN (J8), because that is what it is in production. `-PcgNoLanguage`
        // leaves it out, which is how the degraded configuration is exercised without building a jar.
        if (!providers.gradleProperty("cgNoLanguage").isPresent) {
            create("crystalgui_language") {
                sourceSet(sourceSets["lang"])
                sourceSet(project.commonNode.extensions.getByType<SourceSetContainer>()["lang"])
                sourceSet(project(":runtime:mc:forge-stubs").extensions.getByType<SourceSetContainer>()["lang"])
            }
        }
        for (example in examples) {
            val mod = ":examples:" + example.replace('/', ':')      // a name, or a path such as css/core/starter
            evaluationDependsOn(mod)
            val sets = project(mod).extensions.getByType<SourceSetContainer>()
            create(project(mod).extra["modId"] as String) {
                sourceSet(sets["main"])
                sourceSet(sets["forge"])
            }
        }
    }
}

// Puts CrystalGraphics on this run: its MC-free jars as libraries, its loader as a mod. BELOW the
// loader block on purpose -- ModDevGradle creates additionalRuntimeClasspath while that extension is
// configured, not when its plugin is applied, so an apply above it fails with "Configuration with
// name 'additionalRuntimeClasspath' not found".
if (legacyForge != null) apply(from = rootProject.file("gradle/module_integration/crystalgraphics-run.gradle.kts").toURI())

// -PcgDevMods: the mods a node's Prism instance carries, and those GS9's gate plays, on its dev run, for
// the crystalgui:recipe-viewers and crystalgui:author-containers gauntlets. modRuntimeOnly remaps their release (SRG) jars to the dev run's names.
// Opt-in: no other build fetches them.
val devMods = mapOf(
    "1.20.1" to listOf("mezz.jei:jei-1.20.1-forge:15.56.0.205", // as 1201forgep42 carries it
        "maven.modrinth:mouse-tweaks:1.20.1-2.25.1-forge"),
)[property("mc.version").toString()].orEmpty()
if (legacyForge != null && providers.gradleProperty("cgDevMods").isPresent && devMods.isNotEmpty()) {
    repositories {
        maven("https://maven.blamejared.com/") { name = "BlameJared"; content { includeGroup("mezz.jei") } }
        maven("https://maven.shedaniel.me/") { name = "Shedaniel"; content { includeGroupByRegex("me\\.shedaniel(\\..+)?") } }
        maven("https://maven.architectury.dev/") { name = "Architectury"; content { includeGroup("dev.architectury") } }
        maven("https://repo.sleeping.town/") { name = "EMI"; content { includeGroup("dev.emi") } }
        maven("https://api.modrinth.com/maven") { name = "Modrinth"; content { includeGroup("maven.modrinth") } }
    }
    dependencies { devMods.forEach { "modRuntimeOnly"(it) } }
}

// Extracts this node's Minecraft + Forge sources and resources into build/mc-src for local navigation.
// Sync (not Copy) removes stale files when the source jar changes between toolchain version bumps.
// A real node only: in stub mode there are no sources to extract.
/** The file and archive services an action takes, injected: a task action cannot use `project` under the configuration cache. */
abstract class McSourceOps @javax.inject.Inject constructor(val archives: ArchiveOperations, val files: FileSystemOperations)

if (!stubMode) {
    val extractMcSources = tasks.register("extractMcSources") {
        description = "Extracts this node's Minecraft + Forge sources and resources into build/mc-src for local navigation."
        group = "crystalgui"

        // dependsOn (not mustRunAfter): mustRunAfter does not cause this task to run on a clean checkout.
        dependsOn("createMinecraftArtifacts")

        // Resolved when the task runs, never while the configuration cache is stored: the jars do not exist before
        // createMinecraftArtifacts has run, and a provider holding `singleFile` fails the store on a node never built.
        val artifacts = layout.buildDirectory.dir("moddev/artifacts")
        val outDir = layout.buildDirectory.dir("mc-src")
        val ops = objects.newInstance<McSourceOps>()
        inputs.files(artifacts.map { dir -> dir.asFileTree.matching { include("*.jar") } }).withPropertyName("artifactJars")
        outputs.dir(outDir)
        doLast {
            val dir = artifacts.get()
            val sourcesJar = dir.asFileTree.matching { include("*-sources.jar") }.singleFile
            // `client-extra-<v>.jar` on 1.20.x, `<loader>-<v>-client-extra-aka-minecraft-resources.jar` on 1.21.
            // 26.x makes none: the resources ride in the merged jar, beside its classes.
            val resourcesJar = dir.asFileTree.matching { include("*client-extra*.jar") }.files.singleOrNull()
                ?: dir.asFileTree.matching { include("*-merged.jar") }.singleFile
            // Sync removes stale files when the sources change between toolchain bumps
            ops.files.sync {
                from(ops.archives.zipTree(sourcesJar)) { into("java") }
                from(ops.archives.zipTree(resourcesJar)) { into("resources"); exclude("**/*.class", "META-INF/**") }
                into(outDir)
            }
        }
    }

    // extractMcSources is cheap (unzips an already-present jar — createMinecraftArtifacts ran first).
    // Wire it into classes so build/mc-src/ is always populated after a normal compile.
    if (!usesUniminedMinecraft) tasks.named("classes") { dependsOn(extractMcSources) }
}

// The SHIPPED jars are reobfuscated where Forge runs SRG, and it is the SHADOW jar that ships.
//
// Forge 1.17–1.20.4 runs SRG member names; a mod is compiled against official ones. ModDevGradle
// reobfuscates `jar` by default, which here is the six-class loader stub -- so `assemble` produced a
// 10 KB jar that was correctly mapped and had no engine in it, beside a 54 MB one that had everything
// and called `Minecraft.getInstance()` under a name production does not have. Both are unusable, and a
// dev run cannot show it: dev is deobfuscated, so official names are the right ones there. From 1.20.6
// Forge runs official names too, and the jars ship as compiled. @see cgbuildlogic.forgeRunsSrg
//
// Through registerThinRename, which runs the committed stub.tsrg instead on a node in stub mode.
val main = sourceSets.main.get()
if (legacyForge != null) {
    // Downgrade, then SHADE, then remap. jvmdg rewrites bytecode and adds a dependency on its own
    // stubs; the remapper only rewrites names, so it runs last, on the class files that ship. Not on
    // `assemble` (J7): `./gradlew reobfShadeDowngradedShadowJar` still produces the fat jar.
    the<ObfuscationExtension>().reobfuscate(tasks.named<AbstractArchiveTask>("shadeDowngradedShadowJar"), main) {
        archiveClassifier.set("srg")
    }
}
// `main` and not `lang` as the second argument: ModDevGradle looks for `<sourceSet>RuntimeElements`,
// which only `main` has, and what it supplies is the REMAPPER's classpath rather than the jar's
// contents. Passing `lang` fails with "langRuntimeElements not found". main's classpath for the same
// reason on the other nodes: the renamer only needs what Minecraft members are overridden, and the
// language libraries (ECJ, Rhino) trip its inheritance scan.
registerThinRename("langThinShadowJar", "lang-thin") {
    if (legacyForge == null) registerSrgReobf("langThinShadowJar", "lang-thin", main.compileClasspath)
    else the<ObfuscationExtension>().reobfuscate(tasks.named<AbstractArchiveTask>("langThinShadowJar"), main) {
        archiveClassifier.set("lang-thin")
    }
}
// The merge's input from this node: its own classes plus its relocated common node, at SRG names.
val thinJar = registerThinRename("thinShadowJar", "thin") {
    if (legacyForge == null) registerSrgReobf("thinShadowJar", "thin", main.compileClasspath)
    else the<ObfuscationExtension>().reobfuscate(tasks.named<AbstractArchiveTask>("thinShadowJar"), main) {
        archiveClassifier.set("thin")
    }
}

// Registered by cg-modern-loader with what a CrystalGUI thin jar may contain; only the jar is ours.
tasks.named<cgbuildlogic.CheckThinJar>("checkThinJar") {
    jar.set(thinJar.flatMap { it.archiveFile })
}
tasks.named("assemble") { dependsOn(thinJar) }


// The per-loader `deployMods` is retired (J7). One artifact installs on every loader now, so the root
// `deploySingleJars` puts that pair into all four instances; a per-loader deploy could only ever
// install the fat jar this module no longer ships.
