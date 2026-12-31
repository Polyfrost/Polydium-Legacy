plugins {
    id("org.polyfrost.mod")
    kotlin("jvm")
}

polyfrost {
    // only while the Vulkan renderer is in development: it stays Java, and these checks are about style
    lint {
        javaPackages("org.polyfrost.polydium.api", "org.polyfrost.polydium.early", "org.polyfrost.polydium.vulkan")
        disable(
            "ArrayRecordComponent",
            "AssignmentExpression",
            "IncrementInForLoopAndHeader",
            "MutablePublicArray",
            "OperatorPrecedence",
            "RefactorSwitch",
            "RethrowReflectiveOperationExceptionAsLinkageError",
            "ShortCircuitBoolean",
            "StaticAssignmentOfThrowable",
            "StringSplitter",
            "ThreadPriorityCheck",
            "TypeParameterUnusedInFormals",
        )
    }
    publishing {
        // Polydium's Modrinth project also holds the 1.21+ uploads, which share this name
        displayName = "{version}"
        modrinth {
            requires("argentum", "pylon")
            optional("slipstream")
        }
    }
}

dependencies {
    val argentum = "dev.rdh:argentum:1.1.0+63f3fb4"
    modCompileOnly(argentum) { isTransitive = false }
    modLocalRuntime(argentum) {
        // dev-only mods that Argentum's POM lists as runtime dependencies
        exclude(group = "com.terraformersmc")
        exclude(group = "me.djtheredstoner")
    }
    val slipstream = "maven.modrinth:slipstream:0.3.2-1.8.9-ornithe"
    modCompileOnly(slipstream) { isTransitive = false }
    modLocalRuntime(slipstream) { isTransitive = false }
    compileOnly("org.embeddedt.celeritas:celeritas-common:2.6.0-dev.2") { isTransitive = false }
    compileOnly("org.joml:joml:1.10.8")
    testImplementation("org.joml:joml:1.10.8")
    listOf("resolver", "resolver-dns", "codec-dns").forEach {
        compileOnly("io.netty:netty-$it:4.2.18.Final") { isTransitive = false }
    }

    listOf("vulkan", "vma", "shaderc").forEach { module ->
        val lwjgl = "org.lwjgl:lwjgl-$module:3.4.3"
        include(implementation(lwjgl) { isTransitive = false })
        val platforms = if (module == "vulkan") {
            listOf("macos", "macos-arm64")
        } else {
            listOf("windows", "windows-arm64", "linux", "linux-arm64", "macos", "macos-arm64")
        }
        platforms.forEach { include(runtimeOnly("$lwjgl:natives-$it") { isTransitive = false }) }
    }
}

tasks.test {
    // the mixin test would otherwise look for a GPU and remember the result in the user's own folders
    systemProperty("polydium.vulkanEligible", false)
}

// The renderer suites are main classes that need a Vulkan driver, so `build` only compiles them.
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
