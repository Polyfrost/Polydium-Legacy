package org.polyfrost.polydium.vulkan.test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import org.polyfrost.polydium.vulkan.bridge.GlRedirect;

/** Runs a main class with LWJGL's GL classes redirected, the way the game sees them. */
public final class RedirectedMain {
    private static final List<String> OWN = List.of("dev.rdh.slipstream.", "org.lwjgl.", "org.polyfrost.", "pl.tomgirl.");

    public static void main(String[] args) throws Exception {
        ClassLoader parent = RedirectedMain.class.getClassLoader();
        GlRedirect redirect = new GlRedirect(n -> parent.getResourceAsStream(n + ".class"));
        ClassLoader loader = new ClassLoader(parent) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                synchronized (getClassLoadingLock(name)) {
                    Class<?> c = findLoadedClass(name);
                    if (c != null) return c;
                    if (OWN.stream().noneMatch(name::startsWith)) return super.loadClass(name, resolve);
                    try (InputStream in = parent.getResourceAsStream(name.replace('.', '/') + ".class")) {
                        if (in == null) throw new ClassNotFoundException(name);
                        byte[] b = in.readAllBytes();
                        if (name.startsWith("org.lwjgl.opengl.")) b = redirect.transform(b);
                        return defineClass(name, b, 0, b.length);
                    } catch (IOException e) {
                        throw new ClassNotFoundException(name, e);
                    }
                }
            }
        };
        Thread.currentThread().setContextClassLoader(loader);
        loader.loadClass(args[0]).getMethod("main", String[].class).invoke(null, (Object) Arrays.copyOfRange(args, 1, args.length));
    }
}
