plugins {
    java
    id("net.fabricmc.fabric-loom-remap") version("1.17.+")
    id("ploceus") version("1.17.+")
    id("me.modmuss50.mod-publish-plugin") version "2.2.0"
}

group = "org.polyfrost"
version = providers.gradleProperty("mod_version").get()

java.toolchain {
    languageVersion = JavaLanguageVersion.of(25)
}

@Suppress("MayBeConstant")
object Versions {
    val minecraft = "1.8.9"
    val feather = "2"
    val fabric = "0.19.5"
    val netty = "4.2.18.Final"
    val argentum = "1.1.0"
    val lwjgl = "3.4.3"
    val pylon = "0.3.2"
}

loom {
    accessWidenerPath = file("src/main/resources/polydium.accesswidener")
    runs.named("client") {
        jvmArguments.add("-Dmixin.debug.export=true")
    }
}

ploceus {
    setIntermediaryGeneration(2)
}

repositories {
    mavenCentral()
    maven("https://maven.cloverclient.com/releases")
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") }
        filter { includeGroup("maven.modrinth") }
    }
    // Mojang's repository has these modules too, but not the natives for every platform.
    exclusiveContent {
        forRepository { mavenCentral() }
        filter { listOf("vulkan", "vma", "shaderc").forEach { includeModule("org.lwjgl", "lwjgl-$it") } }
    }
}

// Pylon brings LWJGL 3 under the same class names.
listOf("compileClasspath", "runtimeClasspath", "testCompileClasspath", "testRuntimeClasspath").forEach { name ->
    configurations.named(name) { exclude(group = "org.lwjgl.lwjgl") }
}

dependencies {
    minecraft("com.mojang:minecraft:${Versions.minecraft}")
    mappings(ploceus.featherMappings(Versions.feather))

    modImplementation("net.fabricmc:fabric-loader:${Versions.fabric}")
    val argentum = create("maven.modrinth:argentum:${Versions.argentum}")
    modCompileOnly(argentum)
    // Celeritas is only published inside Argentum's jar.
    val argentumJar = configurations.detachedConfiguration(argentum)
    compileOnly(zipTree(argentumJar.elements.map { it.single() }).matching { include("META-INF/jars/celeritas-common-*.jar") })
    compileOnly("org.joml:joml:1.10.8")
    testImplementation("org.joml:joml:1.10.8")

    modImplementation("pl.tomgirl:pylon:${Versions.pylon}") { isTransitive = false }
    listOf("vulkan", "vma", "shaderc").forEach { module ->
        include(implementation("org.lwjgl:lwjgl-$module:${Versions.lwjgl}") { isTransitive = false })
        val platforms = if (module == "vulkan") listOf("macos", "macos-arm64")
            else listOf("windows", "windows-arm64", "linux", "linux-arm64", "macos", "macos-arm64")
        platforms.forEach { include(runtimeOnly("org.lwjgl:lwjgl-$module:${Versions.lwjgl}:natives-$it") { isTransitive = false }) }
    }

    listOf("resolver", "resolver-dns", "codec-dns").forEach {
        compileOnly("io.netty:netty-$it:${Versions.netty}") { isTransitive = false }
    }
}

tasks.assemble {
    dependsOn("remapJar")
}

tasks.processResources {
    val v = project.version
    inputs.property("version", v)

    filesMatching("fabric.mod.json") {
        expand("version" to v)
    }
}

// The renderer suites are main classes that need a Vulkan driver, so `build` only compiles them.
tasks.test {
    enabled = false
}

val vulkanTest = tasks.register("vulkanTest") {
    group = "verification"
    description = "Runs the renderer suites on this machine's Vulkan driver."
}

mapOf(
    "Scenes" to listOf("test.RedirectedMain", "org.polyfrost.polydium.vulkan.test.GlScenes"),
    "Fixed" to listOf("test.FixedMain", "draw"),
    "Textures" to listOf("test.textures.Main", "untimed"),
    "Present" to listOf("test.RedirectedMain", "org.polyfrost.polydium.vulkan.vk.PresentTest"),
    "Window" to listOf("test.RedirectedMain", "org.polyfrost.polydium.vulkan.bridge.WindowTest"),
    "Warmup" to listOf("test.RedirectedMain", "org.polyfrost.polydium.vulkan.gl.WarmupTest"),
).forEach { (suite, command) ->
    val run = tasks.register<JavaExec>("vulkanTest$suite") {
        classpath = sourceSets.test.get().runtimeClasspath
        mainClass = "org.polyfrost.polydium.vulkan.${command.first()}"
        args(command.drop(1))
        javaLauncher = javaToolchains.launcherFor(java.toolchain)
        jvmArgs("--enable-native-access=ALL-UNNAMED")
        systemProperty("polydium.vulkan.validation", true)
        systemProperty("polydium.vulkan.legacyRenderPasses", providers.gradleProperty("legacyRenderPasses").isPresent)
        // Suites run in parallel and would load natives another one is still extracting.
        systemProperty("org.lwjgl.system.SharedLibraryExtractPath", temporaryDir.path)
        workingDir = temporaryDir
    }
    vulkanTest.configure { dependsOn(run) }
}

publishMods {
    val modrinthToken = providers.gradleProperty("publish.modrinth.token")
        .orElse(providers.gradleProperty("modrinth.token"))

    file = tasks.remapJar.flatMap { it.archiveFile }
    displayName = project.version.toString()
    version = "v${project.version}"
    changelog = rootProject.file("CHANGELOG.md").takeIf { it.exists() }?.readText() ?: "No changelog provided."
    type = if ("beta" in project.version.toString()) BETA else STABLE
    modLoaders.add("ornithe")
    dryRun = !modrinthToken.isPresent

    modrinth {
        projectId = "hbSfT032"
        accessToken = modrinthToken
        minecraftVersions.add(Versions.minecraft)
        environment = CLIENT_ONLY
        requires("argentum", "pylon")
    }
}
