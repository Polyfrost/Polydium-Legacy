package org.polyfrost.polydium.vulkan.bridge;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** Gives LWJGL's native GL methods Java bodies that call our implementation, so mods reach it without being patched. */
public final class GlRedirect {
    private static final String GL_PACKAGE = "org/lwjgl/opengl/";
    private static final String OURS = "org/polyfrost/polydium/vulkan/";
    private static final String BRIDGE = OURS + "bridge/";
    private static final List<String> IMPLEMENTATIONS = List.of("GlFixed", "Matrices", "GlImmediate", "GlCurrent", "GlLists", "GlAttribs", "GlGet", "GlTextures",
            "GlFramebuffers", "GlPrograms", "GlBuffers", "GlArrays", "GlDraw", "GlQueries", "GlSync", "PixelTransfer", "GlEvaluators");
    private static final String[] SUFFIXES = {"ARB", "EXT", "APPLE", "KHR", "OES", "ATI", "NV"};

    /** Name and descriptor to the class that implements it. */
    private final Map<String, String> targets = new HashMap<>();

    /** @param classes reads a class file by internal name */
    public GlRedirect(Function<String, InputStream> classes) {
        for (String name : IMPLEMENTATIONS) {
            String owner = OURS + "gl/" + name;
            try (InputStream in = classes.apply(owner)) {
                if (in == null) throw new IllegalStateException("Missing " + owner);
                new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override
                    public MethodVisitor visitMethod(int access, String method, String desc, String signature, String[] exceptions) {
                        boolean entry = (access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC)) == (Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC)
                                && (method.startsWith("gl") || method.startsWith("ngl"));
                        if (entry) {
                            String previous = targets.put(method + desc, owner);
                            if (previous != null) throw new IllegalStateException(method + desc + " is defined in " + previous + " and " + owner);
                        }
                        return null;
                    }
                }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    public boolean applies(String internalName) {
        return internalName.startsWith(GL_PACKAGE);
    }

    /** Implementation of a function as {name, owner}, or null. */
    String[] find(String name, String desc) {
        String owner = targets.get(name + desc);
        if (owner != null) return new String[]{name, owner};
        for (String suffix : SUFFIXES) {
            if (!name.endsWith(suffix)) continue;
            String core = name.substring(0, name.length() - suffix.length());
            owner = targets.get(core + desc);
            if (owner != null) return new String[]{core, owner};
        }
        return null;
    }

    public byte[] transform(byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        String owner = reader.getClassName();
        ClassWriter writer = new ClassWriter(reader, 0);
        // WGL, GLX and CGL talk to a window system that has no GL context here; their natives stay as they are.
        boolean windowSystem = owner.startsWith(GL_PACKAGE + "WGL") || owner.startsWith(GL_PACKAGE + "GLX") || owner.startsWith(GL_PACKAGE + "CGL");
        if (windowSystem) return bytes;
        Map<String, String[]> arrayCalls = new HashMap<>();
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                if ((access & Opcodes.ACC_NATIVE) != 0) {
                    MethodVisitor method = super.visitMethod(access & ~Opcodes.ACC_NATIVE, name, desc, signature, exceptions);
                    writeCall(method, name, desc);
                    return null;
                }
                MethodVisitor method = super.visitMethod(access, name, desc, signature, exceptions);
                if (owner.equals(GL_PACKAGE + "GL") && name.equals("createCapabilities")) {
                    writeCapabilities(method, desc);
                    return null;
                }
                if (owner.equals(GL_PACKAGE + "SharedDrawable") && name.equals("<init>")) {
                    writeNoSharedContext(method);
                    return null;
                }
                if (!name.startsWith("gl") && !name.startsWith("ngl")) return method;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override
                    public void visitFieldInsn(int opcode, String fieldOwner, String field, String fieldDesc) {
                        if (opcode == Opcodes.GETFIELD && fieldOwner.equals(GL_PACKAGE + "GLCapabilities") && fieldDesc.equals("J")) {
                            super.visitInsn(Opcodes.POP);
                            super.visitInsn(Opcodes.LCONST_1);
                        } else {
                            super.visitFieldInsn(opcode, fieldOwner, field, fieldDesc);
                        }
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String called, String function, String callDesc, boolean isInterface) {
                        if (called.equals("org/lwjgl/system/JNI")) {
                            String helper = "polydium$" + name;
                            arrayCalls.put(helper + callDesc, new String[]{helper, name, callDesc});
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, owner, helper, callDesc, false);
                        } else {
                            super.visitMethodInsn(opcode, called, function, callDesc, isInterface);
                        }
                    }
                };
            }

            @Override
            public void visitEnd() {
                for (String[] call : arrayCalls.values()) writeArrayCall(writer, call[0], call[1], call[2]);
                super.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }

    private void writeCall(MethodVisitor method, String name, String desc) {
        method.visitCode();
        int size = 0;
        String[] target = find(name, desc);
        if (target != null) {
            for (Type type : Type.getArgumentTypes(desc)) {
                method.visitVarInsn(type.getOpcode(Opcodes.ILOAD), size);
                size += type.getSize();
            }
            method.visitMethodInsn(Opcodes.INVOKESTATIC, target[1], target[0], desc, false);
        } else {
            size = Type.getArgumentsAndReturnSizes(desc) >> 2;
            writeMissing(method, name, desc);
        }
        method.visitInsn(Type.getReturnType(desc).getOpcode(Opcodes.IRETURN));
        method.visitMaxs(Math.max(size, 2), size);
        method.visitEnd();
    }

    private static void writeMissing(MethodVisitor method, String name, String desc) {
        method.visitLdcInsn(name);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE + "Missing", "call", "(Ljava/lang/String;)V", false);
        switch (Type.getReturnType(desc).getSort()) {
            case Type.VOID -> {
            }
            case Type.LONG -> method.visitInsn(Opcodes.LCONST_0);
            case Type.FLOAT -> method.visitInsn(Opcodes.FCONST_0);
            case Type.DOUBLE -> method.visitInsn(Opcodes.DCONST_0);
            default -> method.visitInsn(Opcodes.ICONST_0);
        }
    }

    /**
     * Array overloads call a function pointer with a pinned array as {@code JNI.callX(args..., address)}. The helper has the
     * same descriptor, copies arrays to native memory and calls the pointer version.
     */
    private void writeArrayCall(ClassWriter writer, String helper, String name, String callDesc) {
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, helper, callDesc, null, null);
        method.visitCode();
        Type[] all = Type.getArgumentTypes(callDesc);
        Type result = Type.getReturnType(callDesc);
        int arguments = all.length - 1;
        StringBuilder nativeDesc = new StringBuilder("(");
        for (int i = 0; i < arguments; i++) nativeDesc.append(all[i].getSort() == Type.ARRAY ? "J" : all[i].getDescriptor());
        String targetDesc = nativeDesc.append(')').append(result.getDescriptor()).toString();
        String plain = name.startsWith("n") ? name.substring(1) : name;
        String[] target = find("n" + plain, targetDesc);
        if (target == null) target = find(plain, targetDesc);
        // The JNI signature has no booleans; the function may.
        boolean writesBack = plain.startsWith("glGet") || plain.startsWith("glGen") || plain.startsWith("glCreate") || plain.startsWith("glRead") || plain.startsWith("glAre");
        int locals = 0;
        for (Type type : all) locals += type.getSize();
        if (target == null) {
            writeMissing(method, plain, callDesc);
        } else {
            int next = locals;
            int slot = 0;
            for (int i = 0; i < arguments; i++) {
                if (all[i].getSort() == Type.ARRAY) {
                    method.visitVarInsn(Opcodes.ALOAD, slot);
                    method.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE + "Arrays", "in", "(" + all[i].getDescriptor() + ")J", false);
                    method.visitVarInsn(Opcodes.LSTORE, next);
                    next += 2;
                }
                slot += all[i].getSize();
            }
            slot = 0;
            int copy = locals;
            for (int i = 0; i < arguments; i++) {
                if (all[i].getSort() == Type.ARRAY) {
                    method.visitVarInsn(Opcodes.LLOAD, copy);
                    copy += 2;
                } else {
                    method.visitVarInsn(all[i].getOpcode(Opcodes.ILOAD), slot);
                }
                slot += all[i].getSize();
            }
            method.visitMethodInsn(Opcodes.INVOKESTATIC, target[1], target[0], targetDesc, false);
            slot = 0;
            copy = locals;
            for (int i = 0; i < arguments; i++) {
                if (all[i].getSort() == Type.ARRAY) {
                    method.visitVarInsn(Opcodes.LLOAD, copy);
                    method.visitVarInsn(Opcodes.ALOAD, slot);
                    method.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE + "Arrays", writesBack ? "out" : "free", "(J" + all[i].getDescriptor() + ")V", false);
                    copy += 2;
                }
                slot += all[i].getSize();
            }
            locals = next;
        }
        method.visitInsn(result.getOpcode(Opcodes.IRETURN));
        method.visitMaxs(locals + 8, locals);
        method.visitEnd();
    }

    // shortcut: one context for one thread. Implement sharing when a mod needs it and cannot take LWJGL's own failure.
    private static void writeNoSharedContext(MethodVisitor method) {
        method.visitCode();
        method.visitTypeInsn(Opcodes.NEW, "org/lwjgl/LWJGLException");
        method.visitInsn(Opcodes.DUP);
        method.visitLdcInsn("Shared contexts are not available on Vulkan");
        method.visitMethodInsn(Opcodes.INVOKESPECIAL, "org/lwjgl/LWJGLException", "<init>", "(Ljava/lang/String;)V", false);
        method.visitInsn(Opcodes.ATHROW);
        method.visitMaxs(3, 2);
        method.visitEnd();
    }

    private static void writeCapabilities(MethodVisitor method, String desc) {
        method.visitCode();
        method.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE + "Capabilities", "get", "()Lorg/lwjgl/opengl/GLCapabilities;", false);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(1, Type.getArgumentsAndReturnSizes(desc) >> 2);
        method.visitEnd();
    }
}
