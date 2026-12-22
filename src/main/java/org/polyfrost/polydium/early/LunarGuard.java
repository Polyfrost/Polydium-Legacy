package org.polyfrost.polydium.early;

import net.fabricmc.loader.api.FabricLoader;

import java.lang.management.ManagementFactory;
import java.security.CodeSource;
import java.util.Locale;

public final class LunarGuard {
    static final String MESSAGE = "Polydium does not support Lunar Client. We either recommend making your own Fabric mod folder via Modrinth / Prism Launcher, or using OneClient.";

    private LunarGuard() {
    }

    public static void check() {
        if (isLunar())
            throw new IllegalStateException(MESSAGE);
    }

    private static boolean isLunar() {
        FabricLoader fabric = FabricLoader.getInstance();
        for (String id : new String[]{"ichor", "lunarclient"}) {
            if (fabric.isModLoaded(id))
                return true;
        }
        if (lunarPath(fabric.getGameDir().toString()))
            return true;
        for (String arg : ManagementFactory.getRuntimeMXBean().getInputArguments()) {
            if (arg.startsWith("-Dichor.") || arg.startsWith("-Dlunar."))
                return true;
        }
        for (String key : System.getProperties().stringPropertyNames()) {
            if (key.startsWith("ichor.") || key.startsWith("lunar."))
                return true;
        }
        if (System.getenv("LUNARCLIENT_DATA") != null)
            return true;
        for (ClassLoader loader : new ClassLoader[]{ClassLoader.getSystemClassLoader(), Thread.currentThread().getContextClassLoader(), LunarGuard.class.getClassLoader()}) {
            if (loader == null)
                continue;
            for (ClassLoader parent = loader; parent != null; parent = parent.getParent()) {
                if (lunarClass(parent.getClass().getName()))
                    return true;
            }
            if (loader.getResource("com/moonsworth/lunar/genesis/Genesis.class") != null)
                return true;
        }
        for (StackTraceElement[] stack : Thread.getAllStackTraces().values()) {
            for (StackTraceElement frame : stack) {
                if (frame.getClassName().startsWith("com.moonsworth.") || lunarClass(frame.getClassName()))
                    return true;
            }
        }
        CodeSource loaderSource = FabricLoader.class.getProtectionDomain().getCodeSource();
        if (loaderSource != null && loaderSource.getLocation() != null && lunarPath(loaderSource.getLocation().toString()))
            return true;
        for (String prop : new String[]{"sun.java.command", "java.class.path", "user.dir"}) {
            String value = System.getProperty(prop, "").toLowerCase(Locale.ROOT);
            if (value.contains("com.moonsworth.") || lunarPath(value))
                return true;
        }
        return false;
    }

    static boolean lunarClass(String name) {
        return name.startsWith("com.moonsworth.lunar.") || name.startsWith("com.lunarclient.");
    }

    private static boolean lunarPath(String path) {
        String normalized = path.replace('\\', '/').toLowerCase(Locale.ROOT) + "/";
        return normalized.contains("/.lunarclient/") || normalized.contains("/lunarclient/")
                || normalized.contains("/lunar client/") || normalized.contains("/lunar%20client/");
    }
}
