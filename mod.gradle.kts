// This mod's own build logic, applied to every target after its build.<toolchain>.gradle.kts. The other build files
// (build.*.gradle.kts, buildSrc/, settings.gradle.kts, stonecutter.gradle.kts) belong to the template and are replaced
// by a template sync (dev/template.json), so anything only this mod needs goes here or in the gradle.properties files.
//
// Loader plugins have no typed accessors in this file, so name configurations as strings; `t` knows the right ones.

val t = extra["target"] as ModTarget

dependencies {
    if (t.loader == "fabric") {
        // the events are Fabric API events (fabric-api-base); Forge has its own small copy of the class (api/event)
        t.modConfiguration("implementation")("net.fabricmc.fabric-api:fabric-api:${t.prop("deps.fabric_api")}")
    }
}

if (t.loader == "fabric") {
    // only for Forge, where there is no Fabric API
    tasks.withType<JavaCompile>().configureEach { exclude("toni/sodiumoptionsapi/api/event/**") }
}

// ./gradlew :1.19.2-fabric:runClient -Ptestpage  shows the playtest's test page ("Options API Test") in a normal dev run
if (providers.gradleProperty("testpage").isPresent) {
    tasks.withType<JavaExec>().configureEach { systemProperty("sodium_options_api.testpage", "true") }
}
