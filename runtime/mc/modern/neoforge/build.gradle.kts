// The `neoforge` branch — NeoForge through ModDevGradle, one node per Minecraft version
// (`versions/<version>/`, whose gradle.properties pins mc.version, neoforge.version, Parchment and the
// loader's ASM). Its first node is 1.20.2: NeoForge published no 20.1.x series.
//
// A node that also pins `neoform.version` (1.20.2, 1.20.3 -- NeoForge 20.2/20.3, which ModDevGradle does
// not set up) is built from parts: NeoForm's Minecraft, NeoForge's jars compileOnly, and no dev run.
// @see cgbuildlogic.useNeoForgeApi

import cgbuildlogic.commonNode
import cgbuildlogic.devRunSourceSet
import cgbuildlogic.renderDocRun
import cgbuildlogic.shaderToolchainRun
import cgbuildlogic.stubMode
import cgbuildlogic.useNeoForgeApi
import net.neoforged.moddevgradle.dsl.NeoForgeExtension

plugins {
    id("cg-modern-loader")
    // ModDevGradle is applied below, on a real node only (cgbuildlogic.StubMode); its classes are
    // already on build-logic's classpath, which is how common nodes apply it too.
    id("com.gradleup.shadow")
}

// Adds CrystalGraphics compile-time deps (core, platform, mc1201-common) via composite substitution.
apply(from = rootProject.file("gradle/module_integration/integration.gradle.kts").toURI())

val fromParts = findProperty("neoform.version") != null
if (!stubMode) {
    pluginManager.apply("net.neoforged.moddev")
    if (fromParts) useNeoForgeApi()
}

// ADHOC: Re-declare two Maven repos that net.neoforged.moddev.repositories (settings plugin)
// should provide at project level. The cg-modern-loader convention plugin's repositories block
// runs at project configuration time and takes precedence over settings-level repos in Gradle 9,
// causing moddev's NeoForge/Mojang repos to go missing during dependency resolution.
//
// Removal condition: if ModDevGradle changes its settings plugin to use
// DependencyResolutionManagement (exclusive, settings-owned) instead of per-project repos,
// these declarations can be removed and the dependency resolution failure will confirm it.
// ASM IS THE LOADER'S, AND A MOD MAY NOT UPGRADE IT.
//
// BootstrapLauncher puts NeoForge's own ASM on the MODULE PATH, at whatever version this NeoForge
// shipped (9.8 for 20.4.251). `:language` asks for asm, asm-commons and asm-tree at `asmVersion`, and
// Gradle's conflict resolution promotes those three on the run classpath while asm-util and
// asm-analysis stay at the loader's -- so two jars offer the module `org.objectweb.asm` and the launch
// dies in Configuration.resolveAndBind, before one line of ours runs:
//
//     Module org.apache.logging.log4j.slf4j reads more than one module named org.objectweb.asm
//
// Forgiving nowhere else: 1.7.10 has no modules, fabric's Knot is not modular, and MDG's legacyForge
// does not use the module path this way -- which is why only this loader shows it.
//
// The run is pinned rather than the project: `asmVersion` is what the SHIPPED language jar carries and
// what its `.map` layer is compiled against, and that is a separate decision from what a dev launch
// borrows from its loader. @see CGUI_INVARIANTS.md § building
if (!fromParts) configurations.matching { it.name == "runtimeClasspath" || it.name == "additionalRuntimeClasspath" }
    .configureEach {
        resolutionStrategy.eachDependency {
            if (requested.group == "org.ow2.asm") useVersion(property("asm").toString())
        }
    }

repositories {
    maven("https://maven.neoforged.net/mojang-meta/") { name = "NeoForge Mojang Meta" }
    maven("https://libraries.minecraft.net/") {
        name = "MC Libraries"
        metadataSources { mavenPom() }
    }
}

if (!stubMode) configure<NeoForgeExtension> {
    if (fromParts) neoFormVersion = property("neoform.version").toString()
    else version = property("neoforge.version").toString()

    // Parchment publishes nothing for 26.x: a node pinning none gets Mojang's names alone.
    if (findProperty("parchment.version") != null) parchment {
        minecraftVersion = property("parchment.mc").toString()
        mappingsVersion = property("parchment.version").toString()
    }

    // Per NODE: `project.file` resolves under versions/<version>/, so two versions never share a world.
    if (!fromParts) runs {
        create("client") {
            client()
            gameDirectory = project.file("runs/client")
            renderDocRun(this)
            shaderToolchainRun(this)
        }
        // A server run, so serverSmoke has something to boot here too. Without it this loader is the
        // one that cannot be checked for the server-side class-loading contract.
        create("server") {
            server()
            gameDirectory = project.file("runs/server")
        }
    }

    if (!fromParts) mods {
        create("crystalgui") {
            sourceSet(sourceSets.main.get())
            // Dev-run classpath: core and the common node are compileOnly for production
            // (shadowJar bundles them via from(zipTree(...))), but ModDevGradle dev runs only see
            // what's declared in this mods{} block. Adding their source sets here puts their
            // compiled classes in the mod's virtual JAR, making them visible to ModuleClassLoader.
            sourceSet(devRunSourceSet(project(":core")))
            sourceSet(project.commonNode.extensions.getByType<SourceSetContainer>()["main"])
            // The @Mod itself: one class for every NeoForge, compiled apart from any node.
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
    }
}

// Puts CrystalGraphics on this run: its MC-free jars as libraries, its loader as a mod. BELOW the
// loader block on purpose -- ModDevGradle creates additionalRuntimeClasspath while that extension is
// configured, not when its plugin is applied, so an apply above it fails with "Configuration with
// name 'additionalRuntimeClasspath' not found".
if (!stubMode && !fromParts) apply(from = rootProject.file("gradle/module_integration/crystalgraphics-run.gradle.kts").toURI())

// -PcgDevMods: the mods a node's Prism instance carries, and those GS9's gate plays, on its dev run, for
// the crystalgui:recipe-viewers and crystalgui:author-containers gauntlets. Pinned on unobfuscated nodes only (26.x), whose release jars run as they are.
// Opt-in: no other build fetches them.
val devMods = mapOf(
    "26.2" to listOf("me.shedaniel:RoughlyEnoughItems-neoforge:26.2.820", "dev.architectury:architectury-neoforge:21.1.13",
        "me.shedaniel.cloth:cloth-config-neoforge:26.2.155"), // as 262neoforgep42 carries them
)[property("mc.version").toString()].orEmpty()
if (!stubMode && providers.gradleProperty("cgDevMods").isPresent && devMods.isNotEmpty()) {
    repositories {
        maven("https://maven.blamejared.com/") { name = "BlameJared"; content { includeGroup("mezz.jei") } }
        maven("https://maven.shedaniel.me/") { name = "Shedaniel"; content { includeGroupByRegex("me\\.shedaniel(\\..+)?") } }
        maven("https://maven.architectury.dev/") { name = "Architectury"; content { includeGroup("dev.architectury") } }
        maven("https://repo.sleeping.town/") { name = "EMI"; content { includeGroup("dev.emi") } }
    }
    dependencies { devMods.forEach { "runtimeOnly"(it) } }
}

// Extracts this node's NeoForge + Minecraft sources and resources into build/mc-src for local navigation.
// Sync (not Copy) removes stale files when the source jar changes between toolchain version bumps.
// A real node only: in stub mode there are no sources to extract.
/** The file and archive services an action takes, injected: a task action cannot use `project` under the configuration cache. */
abstract class McSourceOps @javax.inject.Inject constructor(val archives: ArchiveOperations, val files: FileSystemOperations)

if (!stubMode) {
    val extractMcSources = tasks.register("extractMcSources") {
        description = "Extracts this node's NeoForge + Minecraft sources and resources into build/mc-src for local navigation."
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
    tasks.named("classes") { dependsOn(extractMcSources) }
}

// -- The thin jar (J1) ----------------------------------------------------------------------------
//
// NO REMAPPING STEP, for the same reason `assemble` has no reobfuscation here: NeoForge runs official
// Minecraft names, so `thinShadowJar` already IS the production artifact. It therefore takes the
// `thin` classifier directly rather than the `thin-dev` the other two carry until they are mapped.
tasks.named<AbstractArchiveTask>("thinShadowJar") { archiveClassifier.set("thin") }

// Registered by cg-modern-loader with what a CrystalGUI thin jar may contain; only the jar is ours.
tasks.named<cgbuildlogic.CheckThinJar>("checkThinJar") {
    jar.set(tasks.named<AbstractArchiveTask>("thinShadowJar").flatMap { it.archiveFile })
}
tasks.named("assemble") { dependsOn("thinShadowJar") }

// The language half, and the same reasoning: official names, so no remapping step. (J8)
tasks.named<AbstractArchiveTask>("langThinShadowJar") { archiveClassifier.set("lang-thin") }

// The per-loader `deployMods` is retired (J7): the root `deploySingleJars` installs the one artifact
// into all four instances. NeoForge needing no reobfuscation — it runs official Minecraft names, and
// the namespace probe answers "already readable" here — is now a fact about the merge, not this file.
