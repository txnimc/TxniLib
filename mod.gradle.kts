// This mod's own build logic, applied to every target after its build.<toolchain>.gradle.kts. The other build files
// (build.*.gradle.kts, buildSrc/, settings.gradle.kts, stonecutter.gradle.kts) belong to the template and are replaced
// by a template sync (dev/template.json), so anything only this mod needs goes here or in the gradle.properties files.
//
// Loader plugins have no typed accessors in this file, so name configurations as strings; `t` knows the right ones.

val t = extra["target"] as ModTarget

dependencies {
    // Fabric: networking (ToniPacket) goes through Fabric API. The config classes (ConfigBase) come from Forge Config
    // API Port, which is in deps.compile_mods / deps.dev_mods of every Fabric target. Both are required mods there
    // (fabric.mod.json "depends"); NeoForge and Forge have both built in.
    if (t.loader == "fabric") {
        t.modConfiguration("implementation")("net.fabricmc.fabric-api:fabric-api:${t.prop("deps.fabric_api")}")
    }
}
