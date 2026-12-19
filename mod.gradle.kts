// This mod's own build logic, applied to every target after its build.<toolchain>.gradle.kts. The other build files
// (build.*.gradle.kts, buildSrc/, settings.gradle.kts, stonecutter.gradle.kts) belong to the template and are replaced
// by a template sync (dev/template.json), so anything only this mod needs goes here or in the gradle.properties files.
//
// Loader plugins have no typed accessors in this file, so name configurations as strings; `t` knows the right ones.

val t = extra["target"] as ModTarget

// Two different mods in one source tree:
//  - 1.21.1 and up (official Sodium 0.8+): only api/options and the bridge to Sodium's config API (impl/sodium).
//  - 1.20.1 (Sodium 0.5 on Fabric, Embeddium on Forge): also the settings screen in newer Sodium's layout (gui/config),
//    the old events, mixins and tab UI. Those files are written for 1.20.1 only and left out of the newer targets here.
val legacy = t.matches("<1.21")
val legacyOnly = listOf(
    "toni/sodiumoptionsapi/api/ExtendedOptionGroup.java",
    "toni/sodiumoptionsapi/api/OptionGUIConstruction.java",
    "toni/sodiumoptionsapi/api/OptionGroupConstruction.java",
    "toni/sodiumoptionsapi/api/OptionPageConstruction.java",
    "toni/sodiumoptionsapi/EmbeddiumEventStub.java",
    "toni/sodiumoptionsapi/gui/**",
    "toni/sodiumoptionsapi/mixin/sodium/**",
    "toni/sodiumoptionsapi/util/**",
    "toni/sodiumoptionsapi/impl/legacy/**",
    "toni/sodiumoptionsapi/playtest/LegacyChecks.java",
)
if (!legacy) {
    tasks.withType<JavaCompile>().configureEach { exclude(legacyOnly) }
    tasks.withType<Javadoc>().configureEach { exclude(legacyOnly) }
}

if (t.matches(">=1.21.9")) {
    // screen input changed there; the mouse checks are only used to compare 1.20.1 with 1.21.1
    tasks.withType<JavaCompile>().configureEach { exclude("toni/sodiumoptionsapi/playtest/MouseChecks.java") }
}

repositories {
    maven("https://maven.bawnorton.com/releases") {
        name = "Bawnorton"
        content { includeGroup("com.github.bawnorton.mixinsquared") }
    }
    maven("https://maven.su5ed.dev/releases") {
        name = "Sinytra"
        content { includeGroup("dev.su5ed.sinytra.fabric-api") }
    }
}

dependencies {
    if (legacy && t.loader == "fabric") {
        // the events are Fabric API events (fabric-api-base), as in every 1.x release of this mod
        t.modConfiguration("implementation")("net.fabricmc.fabric-api:fabric-api:${t.prop("deps.fabric_api")}")
        // MixinSquared: changes a mixin handler of Reese's Sodium Options
        "implementation"("com.github.bawnorton.mixinsquared:mixinsquared-fabric:${t.prop("deps.mixinsquared")}")
        "annotationProcessor"("com.github.bawnorton.mixinsquared:mixinsquared-fabric:${t.prop("deps.mixinsquared")}")
        t.includeConfiguration("com.github.bawnorton.mixinsquared:mixinsquared-fabric:${t.prop("deps.mixinsquared")}")
    }
    if (legacy && t.loader == "forge") {
        // the same Fabric API events on Forge, from the Forgified Fabric API's base module, shipped inside the jar
        t.modConfiguration("implementation")("dev.su5ed.sinytra.fabric-api:fabric-api-base:${t.prop("deps.forgified_fabric_api_base")}")
        t.includeConfiguration("dev.su5ed.sinytra.fabric-api:fabric-api-base:${t.prop("deps.forgified_fabric_api_base")}")
        "compileOnly"("io.github.llamalad7:mixinextras-common:${t.prop("deps.mixinextras")}")
        "annotationProcessor"("io.github.llamalad7:mixinextras-common:${t.prop("deps.mixinextras")}")
        "implementation"("io.github.llamalad7:mixinextras-forge:${t.prop("deps.mixinextras")}")
        t.includeConfiguration("io.github.llamalad7:mixinextras-forge:${t.prop("deps.mixinextras")}")
    }
}

if (legacy && t.loader == "fabric") {
    // Sodium 0.5 refuses to start on any LWJGL but 3.3.1; Loom's dev runs use a 3.3.2 snapshot. Dev runs only.
    tasks.withType<JavaExec>().configureEach { systemProperty("sodium.checks.issue2561", "false") }
}

// ./gradlew :26.4.1-fabric:runClient -Ptestpage  shows the playtest's test page ("Options API Test") in a normal dev run
if (providers.gradleProperty("testpage").isPresent) {
    tasks.withType<JavaExec>().configureEach { systemProperty("sodium_options_api.testpage", "true") }
}
