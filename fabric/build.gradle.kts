import org.gradle.api.tasks.bundling.Jar

plugins {
    id("com.possible-triangle.fabric")
}

val mod_version: String by extra
val minecraft_version: String by extra

// AGENTS.md section 3: the jar is vista-<mod version>+<minecraft version>.jar
base {
    archivesName.set("vista")
}
version = "$mod_version+$minecraft_version"
tasks.matching { it.name == "remapJar" }.configureEach {
    (this as Jar).archiveClassifier.set("")
}

fabric {
    dependOn(project(":common"))
    accessWidener(project(":common"))
}

val moonlight_version: String by extra
val mixin_squared_version: String by extra
val codecui_version: String by extra

dependencies {

    modImplementation("net.mehvahdjukaar:moonlight-fabric:${moonlight_version}")
    modRuntimeOnly("net.mehvahdjukaar:codecui-fabric:${codecui_version}")

    include("com.github.bawnorton.mixinsquared:mixinsquared-fabric:${mixin_squared_version}")
    implementation("com.github.bawnorton.mixinsquared:mixinsquared-fabric:${mixin_squared_version}")
    annotationProcessor("com.github.bawnorton.mixinsquared:mixinsquared-fabric:${mixin_squared_version}")
}
