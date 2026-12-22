plugins {
    id("org.polyfrost.mod")
    kotlin("jvm")
}

polyfrost {
    publishing {
        // Polydium's Modrinth project also holds the 1.21+ uploads, which share these names
        displayName = "{version}"
        versionNumber = "v{version}"
        modrinth { requires("argentum") }
    }
}

repositories {
    exclusiveContent {
        forRepository { maven("https://maven.taumc.org/releases") { name = "TauMCCeleritas" } }
        filter { includeGroup("org.embeddedt.celeritas") }
    }
}

dependencies {
    val argentum = "dev.rdh:argentum:1.0.2+3609b11"
    modCompileOnly(argentum) { isTransitive = false }
    modLocalRuntime(argentum) {
        // dev-only mods that Argentum's POM lists as runtime dependencies
        exclude(group = "com.terraformersmc")
        exclude(group = "me.djtheredstoner")
    }
    compileOnly("org.embeddedt.celeritas:celeritas-common:2.6.0-dev.2") { isTransitive = false }
    compileOnly("org.joml:joml:1.10.8")
    listOf("resolver", "resolver-dns", "codec-dns").forEach {
        compileOnly("io.netty:netty-$it:4.2.18.Final") { isTransitive = false }
    }
}
