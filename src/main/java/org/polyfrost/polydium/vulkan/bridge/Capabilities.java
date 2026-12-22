package org.polyfrost.polydium.vulkan.bridge;

import java.lang.reflect.Constructor;
import java.nio.ByteBuffer;
import java.util.HashSet;
import java.util.Set;
import java.util.function.IntFunction;
import org.lwjgl.PointerBuffer;
import org.lwjgl.opengl.GLCapabilities;
import org.lwjgl.system.FunctionProvider;
import org.lwjgl.system.MemoryUtil;
import org.polyfrost.polydium.vulkan.gl.GlGet;

/** The one GLCapabilities object of the Vulkan context. */
public final class Capabilities {
    /** Reported address of every function. Only null checks look at it, since all callers are redirected. */
    static final FunctionProvider PROVIDER = new FunctionProvider() {
        @Override
        public long getFunctionAddress(ByteBuffer name) {
            return 1;
        }
    };
    private static final String[] VERSIONS = {"OpenGL11", "OpenGL12", "OpenGL13", "OpenGL14", "OpenGL15", "OpenGL20", "OpenGL21", "OpenGL30", "OpenGL31", "OpenGL32", "OpenGL33"};

    private static GLCapabilities instance;

    private Capabilities() {
    }

    public static synchronized GLCapabilities get() {
        if (instance == null) {
            Set<String> supported = new HashSet<>(Set.of(VERSIONS));
            supported.addAll(Set.of(GlGet.EXTENSIONS));
            try {
                Constructor<GLCapabilities> constructor = GLCapabilities.class.getDeclaredConstructor(FunctionProvider.class, Set.class, boolean.class, IntFunction.class);
                constructor.setAccessible(true);
                instance = constructor.newInstance(PROVIDER, supported, false, (IntFunction<PointerBuffer>) MemoryUtil::memCallocPointer);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("LWJGL's GLCapabilities changed", e);
            }
        }
        return instance;
    }
}
