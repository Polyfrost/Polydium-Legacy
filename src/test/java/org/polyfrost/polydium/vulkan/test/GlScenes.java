package org.polyfrost.polydium.vulkan.test;

import static org.lwjgl.opengl.GL11.GL_ALL_ATTRIB_BITS;
import static org.lwjgl.opengl.GL11.GL_ALPHA_TEST;
import static org.lwjgl.opengl.GL11.GL_ALWAYS;
import static org.lwjgl.opengl.GL11.GL_AMBIENT;
import static org.lwjgl.opengl.GL11.GL_AMBIENT_AND_DIFFUSE;
import static org.lwjgl.opengl.GL11.GL_BACK;
import static org.lwjgl.opengl.GL11.GL_BLEND;
import static org.lwjgl.opengl.GL11.GL_COLOR_ARRAY;
import static org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_COLOR_MATERIAL;
import static org.lwjgl.opengl.GL11.GL_COMPILE;
import static org.lwjgl.opengl.GL11.GL_CULL_FACE;
import static org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_DEPTH_COMPONENT;
import static org.lwjgl.opengl.GL11.GL_DEPTH_TEST;
import static org.lwjgl.opengl.GL11.GL_DIFFUSE;
import static org.lwjgl.opengl.GL11.GL_EQUAL;
import static org.lwjgl.opengl.GL11.GL_FLAT;
import static org.lwjgl.opengl.GL11.GL_FLOAT;
import static org.lwjgl.opengl.GL11.GL_FOG;
import static org.lwjgl.opengl.GL11.GL_FOG_COLOR;
import static org.lwjgl.opengl.GL11.GL_FOG_END;
import static org.lwjgl.opengl.GL11.GL_FOG_MODE;
import static org.lwjgl.opengl.GL11.GL_FOG_START;
import static org.lwjgl.opengl.GL11.GL_FRONT_AND_BACK;
import static org.lwjgl.opengl.GL11.GL_GREATER;
import static org.lwjgl.opengl.GL11.GL_KEEP;
import static org.lwjgl.opengl.GL11.GL_LEQUAL;
import static org.lwjgl.opengl.GL11.GL_LIGHT0;
import static org.lwjgl.opengl.GL11.GL_LIGHT1;
import static org.lwjgl.opengl.GL11.GL_LIGHTING;
import static org.lwjgl.opengl.GL11.GL_LIGHT_MODEL_AMBIENT;
import static org.lwjgl.opengl.GL11.GL_LINE;
import static org.lwjgl.opengl.GL11.GL_LINEAR;
import static org.lwjgl.opengl.GL11.GL_LINES;
import static org.lwjgl.opengl.GL11.GL_LINE_LOOP;
import static org.lwjgl.opengl.GL11.GL_LINE_STRIP;
import static org.lwjgl.opengl.GL11.GL_MAP1_VERTEX_3;
import static org.lwjgl.opengl.GL11.GL_MODELVIEW;
import static org.lwjgl.opengl.GL11.GL_MODELVIEW_MATRIX;
import static org.lwjgl.opengl.GL11.GL_NEAREST;
import static org.lwjgl.opengl.GL11.GL_NEVER;
import static org.lwjgl.opengl.GL11.GL_ONE;
import static org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_POINTS;
import static org.lwjgl.opengl.GL11.GL_POSITION;
import static org.lwjgl.opengl.GL11.GL_PROJECTION;
import static org.lwjgl.opengl.GL11.GL_QUADS;
import static org.lwjgl.opengl.GL11.GL_QUAD_STRIP;
import static org.lwjgl.opengl.GL11.GL_RENDERER;
import static org.lwjgl.opengl.GL11.GL_REPLACE;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_RGBA8;
import static org.lwjgl.opengl.GL11.GL_SCISSOR_TEST;
import static org.lwjgl.opengl.GL11.GL_SMOOTH;
import static org.lwjgl.opengl.GL11.GL_SPECULAR;
import static org.lwjgl.opengl.GL11.GL_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_STENCIL_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_STENCIL_TEST;
import static org.lwjgl.opengl.GL11.GL_TEXTURE;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_COORD_ARRAY;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MAG_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MIN_FILTER;
import static org.lwjgl.opengl.GL11.GL_TRIANGLES;
import static org.lwjgl.opengl.GL11.GL_TRIANGLE_FAN;
import static org.lwjgl.opengl.GL11.GL_TRIANGLE_STRIP;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_SHORT;
import static org.lwjgl.opengl.GL11.GL_VENDOR;
import static org.lwjgl.opengl.GL11.GL_VERSION;
import static org.lwjgl.opengl.GL11.GL_VERTEX_ARRAY;
import static org.lwjgl.opengl.GL11.GL_ZERO;
import static org.lwjgl.opengl.GL11.glAlphaFunc;
import static org.lwjgl.opengl.GL11.glBegin;
import static org.lwjgl.opengl.GL11.glBindTexture;
import static org.lwjgl.opengl.GL11.glBlendFunc;
import static org.lwjgl.opengl.GL11.glCallList;
import static org.lwjgl.opengl.GL11.glCallLists;
import static org.lwjgl.opengl.GL11.glClear;
import static org.lwjgl.opengl.GL11.glClearColor;
import static org.lwjgl.opengl.GL11.glClearDepth;
import static org.lwjgl.opengl.GL11.glClearStencil;
import static org.lwjgl.opengl.GL11.glColor3f;
import static org.lwjgl.opengl.GL11.glColor3ub;
import static org.lwjgl.opengl.GL11.glColor4f;
import static org.lwjgl.opengl.GL11.glColor4ub;
import static org.lwjgl.opengl.GL11.glColorMask;
import static org.lwjgl.opengl.GL11.glColorMaterial;
import static org.lwjgl.opengl.GL11.glColorPointer;
import static org.lwjgl.opengl.GL11.glCopyTexSubImage2D;
import static org.lwjgl.opengl.GL11.glCullFace;
import static org.lwjgl.opengl.GL11.glDeleteLists;
import static org.lwjgl.opengl.GL11.glDeleteTextures;
import static org.lwjgl.opengl.GL11.glDepthFunc;
import static org.lwjgl.opengl.GL11.glDepthMask;
import static org.lwjgl.opengl.GL11.glDisable;
import static org.lwjgl.opengl.GL11.glDisableClientState;
import static org.lwjgl.opengl.GL11.glDrawArrays;
import static org.lwjgl.opengl.GL11.glDrawElements;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL11.glEnableClientState;
import static org.lwjgl.opengl.GL11.glEnd;
import static org.lwjgl.opengl.GL11.glEndList;
import static org.lwjgl.opengl.GL11.glEvalCoord1f;
import static org.lwjgl.opengl.GL11.glEvalMesh1;
import static org.lwjgl.opengl.GL11.glFlush;
import static org.lwjgl.opengl.GL11.glFogf;
import static org.lwjgl.opengl.GL11.glFogfv;
import static org.lwjgl.opengl.GL11.glFogi;
import static org.lwjgl.opengl.GL11.glGenLists;
import static org.lwjgl.opengl.GL11.glGenTextures;
import static org.lwjgl.opengl.GL11.glGetError;
import static org.lwjgl.opengl.GL11.glGetFloatv;
import static org.lwjgl.opengl.GL11.glGetString;
import static org.lwjgl.opengl.GL11.glGetTexImage;
import static org.lwjgl.opengl.GL11.glIsEnabled;
import static org.lwjgl.opengl.GL11.glLightModelfv;
import static org.lwjgl.opengl.GL11.glLightfv;
import static org.lwjgl.opengl.GL11.glLineWidth;
import static org.lwjgl.opengl.GL11.glLoadIdentity;
import static org.lwjgl.opengl.GL11.glMap1f;
import static org.lwjgl.opengl.GL11.glMapGrid1f;
import static org.lwjgl.opengl.GL11.glMatrixMode;
import static org.lwjgl.opengl.GL11.glNewList;
import static org.lwjgl.opengl.GL11.glNormal3f;
import static org.lwjgl.opengl.GL11.glOrtho;
import static org.lwjgl.opengl.GL11.glPointSize;
import static org.lwjgl.opengl.GL11.glPopAttrib;
import static org.lwjgl.opengl.GL11.glPopMatrix;
import static org.lwjgl.opengl.GL11.glPushAttrib;
import static org.lwjgl.opengl.GL11.glPushMatrix;
import static org.lwjgl.opengl.GL11.glReadPixels;
import static org.lwjgl.opengl.GL11.glRotatef;
import static org.lwjgl.opengl.GL11.glScalef;
import static org.lwjgl.opengl.GL11.glScissor;
import static org.lwjgl.opengl.GL11.glShadeModel;
import static org.lwjgl.opengl.GL11.glStencilFunc;
import static org.lwjgl.opengl.GL11.glStencilOp;
import static org.lwjgl.opengl.GL11.glTexCoord2f;
import static org.lwjgl.opengl.GL11.glTexCoordPointer;
import static org.lwjgl.opengl.GL11.glTexEnvi;
import static org.lwjgl.opengl.GL11.glTexImage2D;
import static org.lwjgl.opengl.GL11.glTexParameteri;
import static org.lwjgl.opengl.GL11.glTexSubImage2D;
import static org.lwjgl.opengl.GL11.glTranslatef;
import static org.lwjgl.opengl.GL11.glVertex2f;
import static org.lwjgl.opengl.GL11.glVertex3f;
import static org.lwjgl.opengl.GL11.glVertexPointer;
import static org.lwjgl.opengl.GL11.glViewport;
import static org.lwjgl.opengl.GL12.GL_BGRA;
import static org.lwjgl.opengl.GL12.GL_UNSIGNED_INT_8_8_8_8_REV;
import static org.lwjgl.opengl.GL13.GL_TEXTURE0;
import static org.lwjgl.opengl.GL13.GL_TEXTURE1;
import static org.lwjgl.opengl.GL13.glActiveTexture;
import static org.lwjgl.opengl.GL13.glMultiTexCoord2f;
import static org.lwjgl.opengl.GL14.GL_CONSTANT_ALPHA;
import static org.lwjgl.opengl.GL14.GL_DEPTH_COMPONENT24;
import static org.lwjgl.opengl.GL14.GL_FUNC_ADD;
import static org.lwjgl.opengl.GL14.GL_ONE_MINUS_CONSTANT_ALPHA;
import static org.lwjgl.opengl.GL14.glBlendColor;
import static org.lwjgl.opengl.GL14.glBlendEquation;
import static org.lwjgl.opengl.GL14.glBlendFuncSeparate;
import static org.lwjgl.opengl.GL14.glSecondaryColor3f;
import static org.lwjgl.opengl.GL15.GL_ARRAY_BUFFER;
import static org.lwjgl.opengl.GL15.GL_DYNAMIC_DRAW;
import static org.lwjgl.opengl.GL15.GL_ELEMENT_ARRAY_BUFFER;
import static org.lwjgl.opengl.GL15.GL_QUERY_RESULT;
import static org.lwjgl.opengl.GL15.GL_QUERY_RESULT_AVAILABLE;
import static org.lwjgl.opengl.GL15.GL_STATIC_DRAW;
import static org.lwjgl.opengl.GL15.GL_STREAM_DRAW;
import static org.lwjgl.opengl.GL15.GL_WRITE_ONLY;
import static org.lwjgl.opengl.GL15.glBeginQuery;
import static org.lwjgl.opengl.GL15.glBindBuffer;
import static org.lwjgl.opengl.GL15.glBufferData;
import static org.lwjgl.opengl.GL15.glBufferSubData;
import static org.lwjgl.opengl.GL15.glDeleteBuffers;
import static org.lwjgl.opengl.GL15.glDeleteQueries;
import static org.lwjgl.opengl.GL15.glEndQuery;
import static org.lwjgl.opengl.GL15.glGenBuffers;
import static org.lwjgl.opengl.GL15.glGenQueries;
import static org.lwjgl.opengl.GL15.glGetQueryObjecti;
import static org.lwjgl.opengl.GL15.glMapBuffer;
import static org.lwjgl.opengl.GL15.glUnmapBuffer;
import static org.lwjgl.opengl.GL20.GL_FRAGMENT_SHADER;
import static org.lwjgl.opengl.GL20.GL_LINK_STATUS;
import static org.lwjgl.opengl.GL20.GL_VERTEX_SHADER;
import static org.lwjgl.opengl.GL20.glAttachShader;
import static org.lwjgl.opengl.GL20.glCompileShader;
import static org.lwjgl.opengl.GL20.glCreateProgram;
import static org.lwjgl.opengl.GL20.glCreateShader;
import static org.lwjgl.opengl.GL20.glDeleteProgram;
import static org.lwjgl.opengl.GL20.glDeleteShader;
import static org.lwjgl.opengl.GL20.glDisableVertexAttribArray;
import static org.lwjgl.opengl.GL20.glEnableVertexAttribArray;
import static org.lwjgl.opengl.GL20.glGetAttribLocation;
import static org.lwjgl.opengl.GL20.glGetProgramInfoLog;
import static org.lwjgl.opengl.GL20.glGetProgrami;
import static org.lwjgl.opengl.GL20.glGetShaderInfoLog;
import static org.lwjgl.opengl.GL20.glGetUniformLocation;
import static org.lwjgl.opengl.GL20.glLinkProgram;
import static org.lwjgl.opengl.GL20.glShaderSource;
import static org.lwjgl.opengl.GL20.glUniform1i;
import static org.lwjgl.opengl.GL20.glUniform3f;
import static org.lwjgl.opengl.GL20.glUniform3fv;
import static org.lwjgl.opengl.GL20.glUniform4f;
import static org.lwjgl.opengl.GL20.glUseProgram;
import static org.lwjgl.opengl.GL20.glVertexAttrib4f;
import static org.lwjgl.opengl.GL20.glVertexAttribPointer;
import static org.lwjgl.opengl.GL30.GL_COLOR_ATTACHMENT0;
import static org.lwjgl.opengl.GL30.GL_DEPTH24_STENCIL8;
import static org.lwjgl.opengl.GL30.GL_DEPTH_ATTACHMENT;
import static org.lwjgl.opengl.GL30.GL_DEPTH_STENCIL_ATTACHMENT;
import static org.lwjgl.opengl.GL30.GL_FRAMEBUFFER;
import static org.lwjgl.opengl.GL30.GL_FRAMEBUFFER_COMPLETE;
import static org.lwjgl.opengl.GL30.GL_READ_FRAMEBUFFER;
import static org.lwjgl.opengl.GL30.GL_RENDERBUFFER;
import static org.lwjgl.opengl.GL30.GL_STENCIL_ATTACHMENT;
import static org.lwjgl.opengl.GL30.glBindFramebuffer;
import static org.lwjgl.opengl.GL30.glBindRenderbuffer;
import static org.lwjgl.opengl.GL30.glBlitFramebuffer;
import static org.lwjgl.opengl.GL30.glCheckFramebufferStatus;
import static org.lwjgl.opengl.GL30.glDeleteFramebuffers;
import static org.lwjgl.opengl.GL30.glDeleteRenderbuffers;
import static org.lwjgl.opengl.GL30.glFramebufferRenderbuffer;
import static org.lwjgl.opengl.GL30.glFramebufferTexture2D;
import static org.lwjgl.opengl.GL30.glGenFramebuffers;
import static org.lwjgl.opengl.GL30.glGenRenderbuffers;
import static org.lwjgl.opengl.GL30.glRenderbufferStorage;
import static org.lwjgl.opengl.GL31.GL_COPY_WRITE_BUFFER;
import static org.lwjgl.opengl.GL31.glCopyBufferSubData;
import static org.lwjgl.opengl.GL31.glDrawArraysInstanced;
import static org.lwjgl.opengl.GL31.glPrimitiveRestartIndex;
import static org.lwjgl.opengl.GL32.glClientWaitSync;
import static org.lwjgl.opengl.GL32.glFenceSync;
import static org.lwjgl.opengl.GL32.glMultiDrawElementsBaseVertex;
import static org.lwjgl.opengl.GL33.GL_ANY_SAMPLES_PASSED;
import static org.lwjgl.opengl.GL33.GL_TIMESTAMP;
import static org.lwjgl.opengl.GL33.glGetQueryObjecti64;
import static org.lwjgl.opengl.GL33.glQueryCounter;
import static org.lwjgl.opengl.GL33.glVertexAttribDivisor;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.PointerBuffer;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.Configuration;
import org.lwjgl.system.FunctionProvider;
import org.polyfrost.polydium.vulkan.bridge.Capabilities;
import org.polyfrost.polydium.vulkan.bridge.Missing;
import org.polyfrost.polydium.vulkan.gl.GlFramebuffers;
import org.polyfrost.polydium.vulkan.vk.Frames;
import org.polyfrost.polydium.vulkan.vk.Vk;

/** GL calls as Minecraft 1.8.9 and its mods make them, checked by reading pixels back. */
public final class GlScenes {
    static int failures, checks;
    static final int W = 64, H = 64;

    public static void main(String[] args) {
        Vk.init(0);
        Configuration.OPENGL_EXPLICIT_INIT.set(true);
        GL.create(new FunctionProvider() {
            @Override
            public long getFunctionAddress(ByteBuffer n) { return 1; }
        });
        GL.setCapabilities(Capabilities.get());
        checks++;
        if (!GL.getCapabilities().GL_ARB_compatibility) { failures++; System.out.println("GL_ARB_compatibility missing"); }
        GlFramebuffers.resizeDefault(W, H);
        System.out.println(glGetString(GL_VENDOR) + " | " + glGetString(GL_RENDERER) + " | " + glGetString(GL_VERSION));
        int rounds = args.length > 0 ? Integer.parseInt(args[0]) : 3;
        for (int i = 0; i < rounds; i++) {
            scene("clear", GlScenes::clear);
            scene("immediate", GlScenes::immediate);
            scene("matrix", GlScenes::matrix);
            scene("texture", GlScenes::texture);
            scene("subimage", GlScenes::subimage);
            scene("alphaTest", GlScenes::alphaTest);
            scene("blend", GlScenes::blend);
            scene("list", GlScenes::list);
            scene("clientArray", GlScenes::clientArray);
            scene("vbo", GlScenes::vbo);
            scene("multiDraw", GlScenes::multiDraw);
            scene("indirectDraws", GlScenes::indirectDraws);
            scene("depth", GlScenes::depth);
            scene("scissor", GlScenes::scissor);
            scene("fbo", GlScenes::fbo);
            scene("depthTexture", GlScenes::depthTexture);
            scene("glsl120", GlScenes::glsl120);
            scene("fog", GlScenes::fog);
            scene("lighting", GlScenes::lighting);
            scene("lightmap", GlScenes::lightmap);
            scene("quadStrip", GlScenes::strips);
            scene("mapBuffer", GlScenes::mapBuffer);
            scene("copyTex", GlScenes::copyTex);
            scene("stencil", GlScenes::stencil);
            scene("onePlane", GlScenes::onePlane);
            scene("cull", GlScenes::cull);
            scene("lines", GlScenes::lines);
            scene("pushAttrib", GlScenes::pushAttrib);
            scene("reuploadMidFrame", GlScenes::reupload);
            scene("wideLines", GlScenes::wideLines);
            scene("wideProgramLines", GlScenes::wideProgramLines);
            scene("wideLinesFromCopiedBuffer", GlScenes::wideLinesFromCopiedBuffer);
            scene("instancedLines", GlScenes::instancedLines);
            scene("wideLineGlobals", GlScenes::wideLineGlobals);
            scene("points", GlScenes::points);
            scene("flat", GlScenes::flat);
            scene("secondaryColor", GlScenes::secondaryColor);
            scene("phosphor", GlScenes::phosphor);
            scene("genericZero", GlScenes::genericZero);
            scene("timer", GlScenes::timer);
            scene("manyQueries", GlScenes::manyQueries);
            scene("evaluator", GlScenes::evaluator);
            scene("restart", GlScenes::restart);
            Frames.present();
        }
        hang();
        System.out.println(checks + " checks, " + failures + " failed, validation errors " + Vk.validationErrors + ", missing " + Missing.SEEN);
        Vk.closeWindow();
        if (failures + Vk.validationErrors > 0) System.exit(1);
    }

    static void scene(String name, Runnable r) {
        current = name;
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glViewport(0, 0, W, H);
        glMatrixMode(GL_PROJECTION);
        glLoadIdentity();
        glOrtho(0, W, H, 0, 1000, 3000);
        glMatrixMode(GL_MODELVIEW);
        glLoadIdentity();
        glTranslatef(0, 0, -2000);
        for (int c : new int[]{GL_TEXTURE_2D, GL_BLEND, GL_ALPHA_TEST, GL_DEPTH_TEST, GL_SCISSOR_TEST, GL_LIGHTING, GL_FOG, GL_CULL_FACE, GL_STENCIL_TEST}) glDisable(c);
        glColor4f(1, 1, 1, 1);
        glDepthMask(true);
        glDepthFunc(GL_LEQUAL);
        glColorMask(true, true, true, true);
        glClearColor(0, 0, 0, 1);
        glClearDepth(1);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | GL_STENCIL_BUFFER_BIT);
        try {
            r.run();
        } catch (Throwable t) {
            failures++;
            System.out.println(name + " threw " + t);
            t.printStackTrace(System.out);
        }
        int e = glGetError();
        if (e != 0) { failures++; System.out.println(name + ": GL error 0x" + Integer.toHexString(e)); }
    }

    static String current;
    static final ByteBuffer PIXEL = BufferUtils.createByteBuffer(4);

    /** x, y from the top left, as in Minecraft's GUI. */
    static void expect(int x, int y, int rgb) {
        checks++;
        PIXEL.clear();
        glReadPixels(x, H - 1 - y, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, PIXEL);
        int r = PIXEL.get(0) & 255, g = PIXEL.get(1) & 255, b = PIXEL.get(2) & 255;
        if (Math.abs(r - (rgb >> 16 & 255)) > 2 || Math.abs(g - (rgb >> 8 & 255)) > 2 || Math.abs(b - (rgb & 255)) > 2) {
            failures++;
            System.out.printf("%s: (%d,%d) is %02x%02x%02x, expected %06x%n", current, x, y, r, g, b, rgb);
        }
    }

    static void quad(float x0, float y0, float x1, float y1) {
        glBegin(GL_QUADS);
        glTexCoord2f(0, 1);
        glVertex3f(x0, y1, 0);
        glTexCoord2f(1, 1);
        glVertex3f(x1, y1, 0);
        glTexCoord2f(1, 0);
        glVertex3f(x1, y0, 0);
        glTexCoord2f(0, 0);
        glVertex3f(x0, y0, 0);
        glEnd();
    }

    static void clear() { glClearColor(0.2f, 0.4f, 0.6f, 1); glClear(GL_COLOR_BUFFER_BIT); expect(3, 3, 0x336699); expect(60, 60, 0x336699); }

    static void immediate() {
        glColor3f(1, 0, 0);
        quad(0, 0, 32, 32);
        glColor4ub((byte) 0, (byte) 255, (byte) 0, (byte) 255);
        quad(32, 32, 64, 64);
        expect(5, 5, 0xff0000);
        expect(50, 50, 0x00ff00);
        expect(50, 5, 0);
        expect(5, 50, 0);
    }

    static void matrix() {
        glPushMatrix();
        glTranslatef(32, 32, 0);
        glRotatef(90, 0, 0, 1);
        glScalef(0.5f, 0.5f, 1);
        glColor3f(0, 0, 1);
        quad(0, 0, 32, 32);
        glPopMatrix();
        expect(24, 40, 0x0000ff);
        expect(40, 40, 0);
        glColor3f(1, 1, 0);
        quad(48, 0, 64, 16);
        expect(56, 8, 0xffff00);
    }

    static int tex(int w, int h, int... argb) {
        int t = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, t);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        IntBuffer b = BufferUtils.createIntBuffer(w * h);
        b.put(argb).flip();
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, (IntBuffer) null);
        glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, w, h, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, b);
        return t;
    }

    static void texture() {
        int t = tex(2, 2, 0xffff0000, 0xff00ff00, 0xff0000ff, 0xffffffff);
        glEnable(GL_TEXTURE_2D);
        quad(0, 0, 64, 64);
        expect(10, 10, 0xff0000);
        expect(50, 10, 0x00ff00);
        expect(10, 50, 0x0000ff);
        expect(50, 50, 0xffffff);
        glColor3f(0.5f, 0.5f, 0.5f);
        quad(0, 0, 64, 64);
        expect(50, 50, 0x808080);
        glDeleteTextures(t);
    }

    static void subimage() {
        int t = tex(2, 1, 0xffff0000, 0xffff0000);
        glEnable(GL_TEXTURE_2D);
        quad(0, 0, 64, 32);
        IntBuffer b = BufferUtils.createIntBuffer(1);
        b.put(0, 0xff00ffff);
        glTexSubImage2D(GL_TEXTURE_2D, 0, 1, 0, 1, 1, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, b);
        quad(0, 32, 64, 64);
        expect(50, 10, 0xff0000);
        expect(50, 50, 0x00ffff);
        expect(10, 50, 0xff0000);
        glDeleteTextures(t);
    }

    static void alphaTest() {
        int t = tex(2, 1, 0x00ff0000, 0xff00ff00);
        glEnable(GL_TEXTURE_2D);
        glEnable(GL_ALPHA_TEST);
        glAlphaFunc(GL_GREATER, 0.1f);
        quad(0, 0, 64, 64);
        expect(10, 10, 0);
        expect(50, 10, 0x00ff00);
        glDeleteTextures(t);
    }

    static void blend() {
        glColor3f(1, 0, 0);
        quad(0, 0, 64, 64);
        glEnable(GL_BLEND);
        glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ZERO);
        glColor4f(0, 0, 1, 0.5f);
        quad(0, 0, 32, 64);
        expect(10, 10, 0x800080);
        expect(50, 10, 0xff0000);
        glBlendFunc(GL_ONE, GL_ONE);
        glColor4f(0, 1, 0, 1);
        quad(32, 0, 64, 64);
        expect(50, 10, 0xffff00);
    }

    static void list() {
        int l = glGenLists(2);
        glNewList(l, GL_COMPILE);
        glColor3f(1, 0, 1);
        quad(0, 0, 16, 16);
        glTranslatef(16, 0, 0);
        glEndList();
        expect(5, 5, 0);
        glPushMatrix();
        glCallList(l);
        glCallList(l);
        glPopMatrix();
        expect(5, 5, 0xff00ff);
        expect(20, 5, 0xff00ff);
        expect(40, 5, 0);
        IntBuffer ids = BufferUtils.createIntBuffer(2);
        ids.put(l).put(l).flip();
        glPushMatrix();
        glTranslatef(0, 32, 0);
        glCallLists(ids);
        glPopMatrix();
        expect(20, 40, 0xff00ff);
        glDeleteLists(l, 2);
    }

    /** Tessellator's POSITION_TEX_COLOR layout. */
    static ByteBuffer vertices(float x0, float y0, float x1, float y1, int abgr) {
        ByteBuffer b = BufferUtils.createByteBuffer(4 * 24);
        float[][] v = {{x0, y1, 0, 1}, {x1, y1, 1, 1}, {x1, y0, 1, 0}, {x0, y0, 0, 0}};
        for (float[] p : v) b.putFloat(p[0]).putFloat(p[1]).putFloat(0).putFloat(p[2]).putFloat(p[3]).putInt(abgr);
        return b.flip();
    }

    static void clientArray() {
        ByteBuffer b = vertices(0, 0, 32, 64, 0xff00ff00);
        b.position(0);
        glVertexPointer(3, GL_FLOAT, 24, b);
        glEnableClientState(GL_VERTEX_ARRAY);
        b.position(12);
        glTexCoordPointer(2, GL_FLOAT, 24, b);
        glEnableClientState(GL_TEXTURE_COORD_ARRAY);
        b.position(20);
        glColorPointer(4, GL_UNSIGNED_BYTE, 24, b);
        glEnableClientState(GL_COLOR_ARRAY);
        glDrawArrays(GL_QUADS, 0, 4);
        glDisableClientState(GL_COLOR_ARRAY);
        glDisableClientState(GL_TEXTURE_COORD_ARRAY);
        glDisableClientState(GL_VERTEX_ARRAY);
        expect(10, 10, 0x00ff00);
        expect(50, 10, 0);
    }

    /** One quad per 4x2 block, more than fit into one Vulkan multi draw. Every seventh draw is empty. */
    static void multiDraw() {
        int columns = 32, rows = 64, draws = columns * rows;
        ByteBuffer vertices = BufferUtils.createByteBuffer(draws * 96);
        IntBuffer counts = BufferUtils.createIntBuffer(draws), bases = BufferUtils.createIntBuffer(draws);
        PointerBuffer offsets = BufferUtils.createPointerBuffer(draws);
        for (int i = 0; i < draws; i++) {
            int x = i % columns * 2, y = i / columns;
            vertices.put(vertices(x, y, x + 2, y + 1, 0xff000000 | i % 256 << 8 | i / 256));
            counts.put(i % 7 == 6 ? 0 : 6);
            bases.put(i * 4);
            offsets.put(i % 2 * 12L);
        }
        int v = glGenBuffers(), e = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, v);
        glBufferData(GL_ARRAY_BUFFER, vertices.flip(), GL_STATIC_DRAW);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, e);
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, new short[]{0, 1, 2, 2, 3, 0, 1, 2, 3, 3, 0, 1}, GL_STATIC_DRAW);
        glVertexPointer(3, GL_FLOAT, 24, 0L);
        glColorPointer(4, GL_UNSIGNED_BYTE, 24, 20L);
        glEnableClientState(GL_VERTEX_ARRAY);
        glEnableClientState(GL_COLOR_ARRAY);
        glMultiDrawElementsBaseVertex(GL_TRIANGLES, counts.flip(), GL_UNSIGNED_SHORT, offsets.flip(), bases.flip());
        glDisableClientState(GL_VERTEX_ARRAY);
        glDisableClientState(GL_COLOR_ARRAY);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
        for (int i : new int[]{0, 1, 6, 13, 1023, 1024, 1025, 1194, 1195, 2047}) expect(i % columns * 2 + 1, i / columns, i % 7 == 6 ? 0 : i / 256 << 16 | i % 256 << 8);
        glDeleteBuffers(v);
        glDeleteBuffers(e);
    }

    /** The same draws as drivers without VK_EXT_multi_draw get them. */
    static void indirectDraws() {
        boolean multi = Vk.multiDraw, indirect = Vk.indirectDraws;
        Vk.multiDraw = false;
        try {
            Vk.indirectDraws = true;
            multiDraw();
            Vk.indirectDraws = false;
            multiDraw();
        } finally {
            Vk.multiDraw = multi;
            Vk.indirectDraws = indirect;
        }
    }

    /** Waits for a submission that never gets sent, which looks like a GPU that stopped. */
    static void hang() {
        checks++;
        try {
            Frames.finish(Frames.serial + 1);
            failures++;
            System.out.println("the wait for a stopped GPU came back");
        } catch (IllegalStateException e) {
            if (!Frames.hung) { failures++; System.out.println("hang was not noted: " + e); }
        }
        Frames.hung = false;
    }

    static void vbo() {
        int v = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, v);
        glBufferData(GL_ARRAY_BUFFER, vertices(0, 0, 32, 32, 0xff0000ff), GL_STATIC_DRAW);
        glVertexPointer(3, GL_FLOAT, 24, 0L);
        glColorPointer(4, GL_UNSIGNED_BYTE, 24, 20L);
        glEnableClientState(GL_VERTEX_ARRAY);
        glEnableClientState(GL_COLOR_ARRAY);
        glDrawArrays(GL_QUADS, 0, 4);
        glBufferData(GL_ARRAY_BUFFER, vertices(32, 32, 64, 64, 0xffff0000), GL_STATIC_DRAW);
        glDrawArrays(GL_QUADS, 0, 4);
        glBufferSubData(GL_ARRAY_BUFFER, 0, vertices(0, 32, 32, 64, 0xffffffff));
        glDrawArrays(GL_QUADS, 0, 4);
        int i = glGenBuffers();
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, i);
        ShortBuffer s = BufferUtils.createShortBuffer(6);
        s.put(new short[]{0, 1, 2, 2, 3, 0}).flip();
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, s, GL_STATIC_DRAW);
        glBufferSubData(GL_ARRAY_BUFFER, 0, vertices(32, 0, 64, 32, 0xff00ffff));
        glDrawElements(GL_TRIANGLES, 6, GL_UNSIGNED_SHORT, 0L);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
        glDisableClientState(GL_VERTEX_ARRAY);
        glDisableClientState(GL_COLOR_ARRAY);
        expect(10, 10, 0xff0000);
        expect(50, 50, 0x0000ff);
        expect(10, 50, 0xffffff);
        expect(50, 10, 0xffff00);
        glDeleteBuffers(v);
        glDeleteBuffers(i);
    }

    static void depth() {
        glEnable(GL_DEPTH_TEST);
        glColor3f(1, 0, 0);
        glPushMatrix();
        glTranslatef(0, 0, 10);
        quad(0, 0, 32, 64);
        glPopMatrix();
        glColor3f(0, 1, 0);
        quad(0, 0, 64, 64);
        expect(10, 10, 0xff0000);
        expect(50, 10, 0x00ff00);
        glClear(GL_DEPTH_BUFFER_BIT);
        glColor3f(0, 0, 1);
        glPushMatrix();
        glTranslatef(0, 0, -10);
        quad(0, 0, 64, 64);
        glPopMatrix();
        expect(10, 10, 0x0000ff);
        FloatBuffer d = BufferUtils.createFloatBuffer(1);
        glReadPixels(5, 5, 1, 1, GL_DEPTH_COMPONENT, GL_FLOAT, d);
        checks++;
        if (Math.abs(d.get(0) - 0.505f) > 0.001f) { failures++; System.out.println("depth readback " + d.get(0) + ", expected 0.505"); }
    }

    static void scissor() {
        glEnable(GL_SCISSOR_TEST);
        glScissor(0, 32, 32, 32);
        glColor3f(1, 1, 1);
        quad(0, 0, 64, 64);
        glClearColor(1, 0, 0, 1);
        glScissor(32, 0, 32, 32);
        glClear(GL_COLOR_BUFFER_BIT);
        glDisable(GL_SCISSOR_TEST);
        expect(10, 10, 0xffffff);
        expect(50, 10, 0);
        expect(50, 50, 0xff0000);
        expect(10, 50, 0);
    }

    static void fbo() {
        int t = tex(W, H, new int[W * H]);
        int f = glGenFramebuffers();
        glBindFramebuffer(GL_FRAMEBUFFER, f);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, t, 0);
        int d = glGenRenderbuffers();
        glBindRenderbuffer(GL_RENDERBUFFER, d);
        glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT24, W, H);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, d);
        checks++;
        if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) { failures++; System.out.println("fbo incomplete"); }
        glClearColor(0, 0, 0, 1);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        glColor3f(1, 0.5f, 0);
        quad(0, 0, 32, 32);
        expect(10, 10, 0xff8000);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glColor3f(1, 1, 1);
        glEnable(GL_TEXTURE_2D);
        glBegin(GL_QUADS);
        glTexCoord2f(0, 0);
        glVertex3f(0, H, 0);
        glTexCoord2f(1, 0);
        glVertex3f(W, H, 0);
        glTexCoord2f(1, 1);
        glVertex3f(W, 0, 0);
        glTexCoord2f(0, 1);
        glVertex3f(0, 0, 0);
        glEnd();
        expect(10, 10, 0xff8000);
        expect(50, 50, 0);
        expect(10, 50, 0);
        glBindFramebuffer(GL_READ_FRAMEBUFFER, f);
        glClear(GL_COLOR_BUFFER_BIT);
        glBlitFramebuffer(0, 0, W, H, 0, 0, W, H, GL_COLOR_BUFFER_BIT, GL_NEAREST);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        expect(10, 10, 0xff8000);
        glDeleteFramebuffers(f);
        glDeleteRenderbuffers(d);
        glDeleteTextures(t);
    }

    /** Depth that alternates between being drawn to, sampled, both at once, and copied. */
    static void depthTexture() {
        int color = tex(W, H, new int[W * H]), depth = glGenTextures(), f = glGenFramebuffers();
        glBindTexture(GL_TEXTURE_2D, depth);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH_COMPONENT24, W, H, 0, GL_DEPTH_COMPONENT, GL_FLOAT, (ByteBuffer) null);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glBindFramebuffer(GL_FRAMEBUFFER, f);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, color, 0);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, depth, 0);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        glEnable(GL_DEPTH_TEST);
        for (int i = 0; i < 3; i++) {
            glBindFramebuffer(GL_FRAMEBUFFER, f);
            glEnable(GL_DEPTH_TEST);
            glDepthMask(true);
            glDisable(GL_TEXTURE_2D);
            glPushMatrix();
            glTranslatef(0, 0, 200 + 200 * i);
            quad(i * 16, 0, i * 16 + 16, 64);
            glPopMatrix();
            if (i == 1) Frames.submit();
            glBindFramebuffer(GL_FRAMEBUFFER, 0);
            glDisable(GL_DEPTH_TEST);
            glEnable(GL_TEXTURE_2D);
            quad(0, 0, 64, 64);
            for (int j = 0; j <= i; j++) expect(j * 16 + 8, 30, 0x010101 * Math.round((0.4f - 0.1f * j) * 255));
            expect(60, 30, 0xffffff);
        }
        glBindFramebuffer(GL_FRAMEBUFFER, f);
        glEnable(GL_DEPTH_TEST);
        glDepthMask(false);
        glPushMatrix();
        glTranslatef(0, 0, 500);
        quad(0, 0, 64, 64);
        glPopMatrix();
        expect(8, 30, 0x666666);
        expect(24, 30, 0x4d4d4d);
        expect(40, 30, 0xffffff);
        expect(60, 30, 0xffffff);
        glDepthMask(true);
        glDisable(GL_TEXTURE_2D);
        glColor3f(1, 0, 0);
        glPushMatrix();
        glTranslatef(0, 0, 500);
        quad(0, 0, 64, 64);
        glPopMatrix();
        expect(24, 30, 0xff0000);
        expect(40, 30, 0xffffff);
        glColor3f(1, 1, 1);
        glCopyTexSubImage2D(GL_TEXTURE_2D, 0, 48, 0, 32, 0, 16, H);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glDisable(GL_DEPTH_TEST);
        glEnable(GL_TEXTURE_2D);
        quad(0, 0, 64, 64);
        expect(8, 30, 0x404040);
        expect(60, 30, 0x333333);
        glDeleteFramebuffers(f);
        glDeleteTextures(color);
        glDeleteTextures(depth);
    }

    static void glsl120() {
        int p = glCreateProgram(), v = glCreateShader(GL_VERTEX_SHADER), f = glCreateShader(GL_FRAGMENT_SHADER);
        glShaderSource(v, "#version 120\nvarying vec2 uv; void main(){ gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex; uv = gl_MultiTexCoord0.st; gl_FrontColor = gl_Color; }");
        glShaderSource(f, "#version 120\nvarying vec2 uv; uniform sampler2D tex; uniform vec3 tint; void main(){ gl_FragColor = vec4(texture2D(tex, uv).rgb * tint, 1.0) * gl_Color; }");
        glCompileShader(v);
        glCompileShader(f);
        glAttachShader(p, v);
        glAttachShader(p, f);
        glLinkProgram(p);
        checks++;
        if (glGetProgrami(p, GL_LINK_STATUS) == 0) { failures++; System.out.println(glGetProgramInfoLog(p) + glGetShaderInfoLog(v) + glGetShaderInfoLog(f)); return; }
        int t = tex(1, 1, 0xffffffff);
        glUseProgram(p);
        glUniform1i(glGetUniformLocation(p, "tex"), 0);
        glUniform3f(glGetUniformLocation(p, "tint"), 0, 1, 1);
        quad(0, 0, 32, 64);
        glUniform3fv(glGetUniformLocation(p, "tint"), new float[]{1, 0, 1});
        quad(32, 0, 64, 64);
        glUseProgram(0);
        expect(10, 10, 0x00ffff);
        expect(50, 10, 0xff00ff);
        glDeleteProgram(p);
        glDeleteShader(v);
        glDeleteShader(f);
        glDeleteTextures(t);
    }

    static void fog() {
        glEnable(GL_FOG);
        glFogi(GL_FOG_MODE, GL_LINEAR);
        glFogf(GL_FOG_START, 1000);
        glFogf(GL_FOG_END, 3000);
        FloatBuffer c = BufferUtils.createFloatBuffer(4);
        c.put(new float[]{0, 0, 1, 1}).flip();
        glFogfv(GL_FOG_COLOR, c);
        glColor3f(1, 0, 0);
        quad(0, 0, 64, 64);
        expect(10, 10, 0x800080);
    }

    static void lighting() {
        FloatBuffer b = BufferUtils.createFloatBuffer(4);
        glEnable(GL_LIGHTING);
        glEnable(GL_LIGHT0);
        glDisable(GL_LIGHT1);
        glEnable(GL_COLOR_MATERIAL);
        glColorMaterial(GL_FRONT_AND_BACK, GL_AMBIENT_AND_DIFFUSE);
        glLightfv(GL_LIGHT0, GL_POSITION, b.clear().put(new float[]{0, 0, 1, 0}).flip());
        glLightfv(GL_LIGHT0, GL_DIFFUSE, b.clear().put(new float[]{0.6f, 0.6f, 0.6f, 1}).flip());
        glLightfv(GL_LIGHT0, GL_AMBIENT, b.clear().put(new float[]{0, 0, 0, 1}).flip());
        glLightfv(GL_LIGHT0, GL_SPECULAR, b.clear().put(new float[]{0, 0, 0, 1}).flip());
        glLightModelfv(GL_LIGHT_MODEL_AMBIENT, b.clear().put(new float[]{0.4f, 0.4f, 0.4f, 1}).flip());
        glNormal3f(0, 0, 1);
        glColor3f(1, 1, 0);
        quad(0, 0, 32, 64);
        glNormal3f(0, 0, -1);
        quad(32, 0, 64, 64);
        glDisable(GL_COLOR_MATERIAL);
        expect(10, 10, 0xffff00);
        expect(50, 10, 0x666600);
    }

    static void lightmap() {
        int a = tex(1, 1, 0xffffffff);
        glActiveTexture(GL_TEXTURE1);
        int l = tex(2, 1, 0xff404040, 0xffff0000);
        glEnable(GL_TEXTURE_2D);
        glMultiTexCoord2f(GL_TEXTURE1, 0.75f, 0.5f);
        glActiveTexture(GL_TEXTURE0);
        glEnable(GL_TEXTURE_2D);
        quad(0, 0, 32, 64);
        glMultiTexCoord2f(GL_TEXTURE1, 0.25f, 0.5f);
        quad(32, 0, 64, 64);
        glActiveTexture(GL_TEXTURE1);
        glDisable(GL_TEXTURE_2D);
        glBindTexture(GL_TEXTURE_2D, 0);
        glActiveTexture(GL_TEXTURE0);
        expect(10, 10, 0xff0000);
        expect(50, 10, 0x404040);
        glDeleteTextures(a);
        glDeleteTextures(l);
    }

    static void strips() {
        glColor3f(0, 1, 1);
        glBegin(GL_QUAD_STRIP);
        for (int i = 0; i < 3; i++) { glVertex2f(i * 16, 0); glVertex2f(i * 16, 16); }
        glEnd();
        glColor3f(1, 0, 0);
        glBegin(GL_TRIANGLE_FAN);
        glVertex2f(48, 48);
        glVertex2f(32, 32);
        glVertex2f(32, 64);
        glVertex2f(64, 64);
        glVertex2f(64, 32);
        glVertex2f(32, 32);
        glEnd();
        expect(5, 5, 0x00ffff);
        expect(28, 5, 0x00ffff);
        expect(40, 5, 0);
        expect(60, 48, 0xff0000);
        expect(48, 60, 0xff0000);
    }

    static void mapBuffer() {
        int v = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, v);
        glBufferData(GL_ARRAY_BUFFER, 96, GL_STREAM_DRAW);
        glMapBuffer(GL_ARRAY_BUFFER, GL_WRITE_ONLY, 96, null).put(vertices(0, 0, 64, 32, 0xff123456));
        glUnmapBuffer(GL_ARRAY_BUFFER);
        glVertexPointer(3, GL_FLOAT, 24, 0L);
        glColorPointer(4, GL_UNSIGNED_BYTE, 24, 20L);
        glEnableClientState(GL_VERTEX_ARRAY);
        glEnableClientState(GL_COLOR_ARRAY);
        glDrawArrays(GL_QUADS, 0, 4);
        glDisableClientState(GL_VERTEX_ARRAY);
        glDisableClientState(GL_COLOR_ARRAY);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glDeleteBuffers(v);
        expect(10, 10, 0x563412);
        expect(10, 50, 0);
    }

    static void copyTex() {
        glColor3f(1, 0, 0);
        quad(0, 0, 32, 64);
        int t = tex(W, H, new int[W * H]);
        glCopyTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, 0, 0, W, H);
        glClear(GL_COLOR_BUFFER_BIT);
        glColor3f(1, 1, 1);
        glEnable(GL_TEXTURE_2D);
        quad(0, 0, 64, 64);
        expect(10, 10, 0xff0000);
        expect(50, 10, 0);
        ByteBuffer b = BufferUtils.createByteBuffer(W * H * 4);
        glGetTexImage(GL_TEXTURE_2D, 0, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, b);
        checks++;
        if (b.order(ByteOrder.nativeOrder()).getInt(4 * 5) != 0xffff0000) { failures++; System.out.printf("getTexImage %08x%n", b.getInt(20)); }
        glDeleteTextures(t);
    }

    static void stencil() {
        glEnable(GL_STENCIL_TEST);
        glStencilFunc(GL_ALWAYS, 1, 255);
        glStencilOp(GL_KEEP, GL_KEEP, GL_REPLACE);
        glColorMask(false, false, false, false);
        quad(0, 0, 32, 64);
        glColorMask(true, true, true, true);
        glStencilFunc(GL_EQUAL, 1, 255);
        glStencilOp(GL_KEEP, GL_KEEP, GL_KEEP);
        glColor3f(0, 1, 0);
        quad(0, 0, 64, 64);
        expect(10, 10, 0x00ff00);
        expect(50, 10, 0);
    }

    /** A depth stencil image attached for one plane only: the test on the other plane has to pass and leave it alone. */
    static void onePlane() {
        int color = tex(W, H, new int[W * H]), both = glGenRenderbuffers(), f = glGenFramebuffers();
        glBindRenderbuffer(GL_RENDERBUFFER, both);
        glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH24_STENCIL8, W, H);
        glBindFramebuffer(GL_FRAMEBUFFER, f);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, color, 0);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_STENCIL_ATTACHMENT, GL_RENDERBUFFER, both);
        glClearDepth(0);
        glClearStencil(3);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | GL_STENCIL_BUFFER_BIT);
        glClearDepth(1);
        glClearStencil(0);
        glEnable(GL_DEPTH_TEST);
        glEnable(GL_STENCIL_TEST);
        glStencilFunc(GL_EQUAL, 3, 255);
        glStencilOp(GL_KEEP, GL_KEEP, GL_KEEP);
        glColor3f(1, 0, 0);
        quad(0, 0, 64, 64);
        expect(10, 10, 0);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, 0);
        quad(0, 0, 32, 64);
        expect(10, 10, 0xff0000);
        expect(50, 10, 0);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_STENCIL_ATTACHMENT, GL_RENDERBUFFER, 0);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, both);
        glStencilFunc(GL_NEVER, 0, 255);
        glDepthFunc(GL_ALWAYS);
        glColor3f(0, 1, 0);
        quad(32, 0, 64, 64);
        expect(50, 10, 0x00ff00);
        expect(10, 10, 0xff0000);
        glStencilFunc(GL_ALWAYS, 0, 255);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glDeleteFramebuffers(f);
        glDeleteRenderbuffers(both);
        glDeleteTextures(color);
    }

    static void cull() {
        glEnable(GL_CULL_FACE);
        glCullFace(GL_BACK);
        glColor3f(1, 1, 1);
        quad(0, 0, 32, 64);
        glBegin(GL_QUADS);
        glVertex2f(32, 0);
        glVertex2f(64, 0);
        glVertex2f(64, 64);
        glVertex2f(32, 64);
        glEnd();
        expect(10, 10, 0xffffff);
        expect(50, 10, 0);
    }

    static void lines() { glLineWidth(2); glColor3f(1, 1, 1); glBegin(GL_LINES); glVertex2f(0, 32); glVertex2f(64, 32); glEnd(); glBegin(GL_LINE_LOOP); glVertex2f(4, 4.5f); glVertex2f(20, 4.5f); glVertex2f(20, 20.5f); glVertex2f(4, 20.5f); glEnd(); expect(30, 32, 0xffffff); expect(12, 4, 0xffffff); expect(12, 12, 0); glLineWidth(1); }

    static void pushAttrib() {
        glPushAttrib(GL_ALL_ATTRIB_BITS);
        glColor3f(1, 0, 0);
        glEnable(GL_SCISSOR_TEST);
        glScissor(0, 0, 1, 1);
        glPopAttrib();
        checks++;
        if (glIsEnabled(GL_SCISSOR_TEST)) { failures++; System.out.println("pushAttrib kept scissor"); }
        quad(0, 0, 64, 64);
        expect(50, 50, 0xffffff);
        FloatBuffer m = BufferUtils.createFloatBuffer(16);
        glGetFloatv(GL_MODELVIEW_MATRIX, m);
        checks++;
        if (m.get(14) != -2000) { failures++; System.out.println("matrix get " + m.get(14)); }
    }

    static void reupload() {
        int v = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, v);
        glEnableClientState(GL_VERTEX_ARRAY);
        glEnableClientState(GL_COLOR_ARRAY);
        glBufferData(GL_ARRAY_BUFFER, 96, GL_DYNAMIC_DRAW);
        for (int i = 0; i < 16; i++) { glBufferSubData(GL_ARRAY_BUFFER, 0, vertices(i * 4, 0, i * 4 + 4, 64, 0xff000000 | i * 16)); glVertexPointer(3, GL_FLOAT, 24, 0L); glColorPointer(4, GL_UNSIGNED_BYTE, 24, 20L); glDrawArrays(GL_QUADS, 0, 4); }
        glDisableClientState(GL_VERTEX_ARRAY);
        glDisableClientState(GL_COLOR_ARRAY);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        for (int i = 0; i < 16; i += 5) expect(i * 4 + 2, 30, i * 16 << 16);
        glDeleteBuffers(v);
    }

    static int program(String vertex, String fragment) {
        int p = glCreateProgram(), v = glCreateShader(GL_VERTEX_SHADER), f = glCreateShader(GL_FRAGMENT_SHADER);
        glShaderSource(v, "#version 120\n" + vertex);
        glShaderSource(f, "#version 120\n" + fragment);
        glCompileShader(v);
        glCompileShader(f);
        glAttachShader(p, v);
        glAttachShader(p, f);
        glLinkProgram(p);
        glDeleteShader(v);
        glDeleteShader(f);
        checks++;
        if (glGetProgrami(p, GL_LINK_STATUS) == 0) { failures++; System.out.println(current + ": " + glGetProgramInfoLog(p)); }
        return p;
    }

    static void wideLines() {
        glLineWidth(8);
        glColor3f(1, 0, 0);
        glEnable(GL_CULL_FACE);
        glBegin(GL_LINES);
        glVertex2f(0, 16);
        glVertex2f(64, 16);
        glVertex2f(32, 60);
        glVertex2f(32, 30);
        glEnd();
        expect(10, 13, 0xff0000);
        expect(10, 18, 0xff0000);
        expect(10, 10, 0);
        expect(10, 22, 0);
        expect(29, 45, 0xff0000);
        expect(34, 45, 0xff0000);
        expect(26, 45, 0);
        expect(38, 45, 0);
        glColor3f(0, 1, 0);
        glBegin(GL_LINE_STRIP);
        glVertex2f(4, 28);
        glVertex2f(4, 60);
        glVertex2f(20, 60);
        glEnd();
        expect(2, 40, 0x00ff00);
        expect(6, 40, 0x00ff00);
        expect(14, 58, 0x00ff00);
        expect(14, 50, 0);
        glLineWidth(1);
    }

    /** Shader packs draw the block outline with a program bound. */
    static void wideProgramLines() {
        int p = program("uniform vec4 tint; attribute vec4 extra; varying vec4 color; void main(){ color = gl_Color * tint + extra; gl_Position = ftransform(); }",
                "varying vec4 color; void main(){ gl_FragColor = color; }");
        glUseProgram(p);
        glVertexAttrib4f(glGetAttribLocation(p, "extra"), 0, 0, 1, 0);
        glUniform4f(glGetUniformLocation(p, "tint"), 1, 0, 0, 1);
        glLineWidth(8);
        glEnable(GL_CULL_FACE);
        glBegin(GL_LINES);
        glColor3f(1, 1, 1);
        glVertex2f(0, 16);
        glVertex2f(64, 16);
        glEnd();
        glUniform4f(glGetUniformLocation(p, "tint"), 0, 1, 0, 1);
        glBegin(GL_LINE_STRIP);
        glColor3f(1, 0, 1);
        glVertex2f(8, 30);
        glColor3f(1, 1, 1);
        glVertex2f(8, 62);
        glEnd();
        glLineWidth(1);
        glBegin(GL_LINES);
        glVertex2f(40.5f, 30);
        glVertex2f(40.5f, 62);
        glEnd();
        glUseProgram(0);
        glDeleteProgram(p);
        expect(10, 13, 0xff00ff);
        expect(10, 18, 0xff00ff);
        expect(10, 10, 0);
        expect(10, 22, 0);
        expect(5, 46, 0x0084ff);
        expect(10, 46, 0x0084ff);
        expect(2, 46, 0);
        expect(14, 46, 0);
        expect(40, 46, 0x00ffff);
        expect(43, 46, 0);
    }

    static void wideLinesFromCopiedBuffer() {
        int p = program("void main(){ gl_Position = ftransform(); }", "void main(){ gl_FragColor = vec4(0.0, 1.0, 0.0, 1.0); }");
        glLineWidth(8);
        glEnableClientState(GL_VERTEX_ARRAY);
        for (int y = 16; y <= 48; y += 32) {
            int source = glGenBuffers(), copy = glGenBuffers();
            glBindBuffer(GL_ARRAY_BUFFER, source);
            glBufferData(GL_ARRAY_BUFFER, new float[]{0, y, 64, y}, GL_STATIC_DRAW);
            glBindBuffer(GL_COPY_WRITE_BUFFER, copy);
            glBufferData(GL_COPY_WRITE_BUFFER, 16, GL_STATIC_DRAW);
            glCopyBufferSubData(GL_ARRAY_BUFFER, GL_COPY_WRITE_BUFFER, 0, 0, 16);
            glBindBuffer(GL_ARRAY_BUFFER, 0);
            glUseProgram(y == 16 ? 0 : p);
            glVertexPointer(2, GL_FLOAT, 0, BufferUtils.createFloatBuffer(4).put(new float[]{0, 32, 64, 32}).flip());
            glDrawArrays(GL_LINES, 0, 2);
            glBindBuffer(GL_ARRAY_BUFFER, copy);
            glVertexPointer(2, GL_FLOAT, 0, 0L);
            glDrawArrays(GL_LINES, 0, 2);
            glBindBuffer(GL_COPY_WRITE_BUFFER, 0);
            glBindBuffer(GL_ARRAY_BUFFER, 0);
            glDeleteBuffers(source);
            glDeleteBuffers(copy);
        }
        glDisableClientState(GL_VERTEX_ARRAY);
        glUseProgram(0);
        glDeleteProgram(p);
        glLineWidth(1);
        expect(10, 18, 0xffffff);
        expect(10, 22, 0);
        expect(10, 50, 0x00ff00);
        expect(10, 54, 0);
    }

    static void wideLineGlobals() {
        int p = program("""
                varying vec4 color;
                vec4 tint = gl_Color, unused;
                float runs = 0.0, parts[2] = float[2](0.25, 0.5);
                float unsized[] = float[](0.0, 0.0);
                const float ZERO = 0.0, ONE = 1.0;
                void main() {
                    runs += ONE;
                    parts[0] += 0.25;
                    unsized[1] += 0.2;
                    color = vec4(runs * unsized[1], parts[0], tint.b, 1.0);
                    gl_Position = ftransform();
                }
                """, "varying vec4 color; void main(){ gl_FragColor = color; }");
        glUseProgram(p);
        glLineWidth(8);
        glColor3f(0, 0, 1);
        glBegin(GL_LINES);
        glVertex2f(0, 16);
        glVertex2f(64, 16);
        glEnd();
        glLineWidth(1);
        glUseProgram(0);
        glDeleteProgram(p);
        expect(10, 13, 0x3380ff);
        expect(10, 18, 0x3380ff);
        expect(10, 22, 0);
    }

    static void instancedLines() {
        int p = program("attribute vec2 offset; void main(){ gl_Position = gl_ModelViewProjectionMatrix * vec4(gl_Vertex.xy + offset, 0.0, 1.0); }",
                "void main(){ gl_FragColor = vec4(1.0); }");
        int offset = glGetAttribLocation(p, "offset");
        int lines = glGenBuffers(), offsets = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, lines);
        glBufferData(GL_ARRAY_BUFFER, new float[]{8.5f, 0, 8.5f, 64}, GL_STATIC_DRAW);
        glEnableClientState(GL_VERTEX_ARRAY);
        glVertexPointer(2, GL_FLOAT, 0, 0L);
        glBindBuffer(GL_ARRAY_BUFFER, offsets);
        glBufferData(GL_ARRAY_BUFFER, new float[]{0, 0, 32, 0}, GL_STATIC_DRAW);
        glEnableVertexAttribArray(offset);
        glVertexAttribPointer(offset, 2, GL_FLOAT, false, 0, 0L);
        glVertexAttribDivisor(offset, 1);
        glUseProgram(p);
        glLineWidth(8);
        glDrawArraysInstanced(GL_LINES, 0, 2, 2);
        glLineWidth(1);
        glUseProgram(0);
        glVertexAttribDivisor(offset, 0);
        glDisableVertexAttribArray(offset);
        glDisableClientState(GL_VERTEX_ARRAY);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glDeleteBuffers(lines);
        glDeleteBuffers(offsets);
        glDeleteProgram(p);
        expect(8, 32, 0xffffff);
        expect(40, 32, 0xffffff);
        expect(24, 32, 0);
    }

    static void points() {
        glPointSize(10);
        glColor3f(1, 1, 0);
        glBegin(GL_POINTS);
        glVertex2f(16, 16);
        glEnd();
        expect(12, 12, 0xffff00);
        expect(19, 19, 0xffff00);
        expect(23, 16, 0);
        expect(8, 16, 0);
        int p = program("void main(){ gl_Position = ftransform(); }", "void main(){ gl_FragColor = vec4(0.0, 1.0, 1.0, 1.0); }");
        glUseProgram(p);
        glBegin(GL_POINTS);
        glVertex2f(48, 48);
        glEnd();
        glUseProgram(0);
        glDeleteProgram(p);
        expect(44, 44, 0x00ffff);
        expect(51, 51, 0x00ffff);
        expect(55, 48, 0);
        glPointSize(1);
    }

    static void corner(int rgb, float x, float y) { glColor3ub((byte) (rgb >> 16), (byte) (rgb >> 8), (byte) rgb); glVertex2f(x, y); }

    /** GL takes the colour of the last vertex of every primitive. */
    static void flat() {
        glShadeModel(GL_FLAT);
        glBegin(GL_QUADS);
        corner(0xff0000, 0, 0);
        corner(0xff0000, 0, 16);
        corner(0xff0000, 16, 16);
        corner(0x00ff00, 16, 0);
        glEnd();
        expect(3, 12, 0x00ff00);
        expect(12, 3, 0x00ff00);
        glBegin(GL_TRIANGLES);
        corner(0xff0000, 20, 0);
        corner(0xff0000, 20, 16);
        corner(0x0000ff, 36, 0);
        glEnd();
        expect(23, 3, 0x0000ff);
        glBegin(GL_TRIANGLE_STRIP);
        corner(0xff0000, 0, 20);
        corner(0xff0000, 0, 36);
        corner(0x00ff00, 16, 20);
        corner(0x0000ff, 16, 36);
        glEnd();
        expect(3, 24, 0x00ff00);
        expect(13, 32, 0x0000ff);
        glBegin(GL_TRIANGLE_FAN);
        corner(0xff0000, 20, 20);
        corner(0xff0000, 20, 36);
        corner(0x00ff00, 36, 36);
        corner(0x0000ff, 36, 20);
        glEnd();
        expect(23, 32, 0x00ff00);
        expect(32, 23, 0x0000ff);
        glShadeModel(GL_SMOOTH);
    }

    static void secondaryColor() {
        int p = program("varying vec4 c; void main(){ gl_Position = ftransform(); c = gl_SecondaryColor; }", "varying vec4 c; void main(){ gl_FragColor = vec4(c.rgb, 1.0); }");
        glUseProgram(p);
        glSecondaryColor3f(0, 0.4f, 1);
        quad(0, 0, 64, 64);
        glUseProgram(0);
        glDeleteProgram(p);
        expect(20, 20, 0x0066ff);
        glSecondaryColor3f(0, 0, 0);
    }

    /** PolyBlur's phosphor blur: the previous frame is blended over the main target with a constant alpha, then the result is copied back. */
    static void phosphor() {
        int main = tex(W, H, new int[W * H]), previous = tex(W, H, new int[W * H]), f = glGenFramebuffers();
        glBindFramebuffer(GL_FRAMEBUFFER, f);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, main, 0);
        int[] modes = {GL_TEXTURE, GL_PROJECTION, GL_MODELVIEW};
        for (int frame = 0; frame < 3; frame++) {
            glClearColor(frame == 1 ? 0 : 1, 0, 0, 1);
            glClear(GL_COLOR_BUFFER_BIT);
            glActiveTexture(GL_TEXTURE1);
            glDisable(GL_TEXTURE_2D);
            glActiveTexture(GL_TEXTURE0);
            glEnable(GL_TEXTURE_2D);
            glBindTexture(GL_TEXTURE_2D, previous);
            glDisable(GL_DEPTH_TEST);
            glDepthMask(false);
            glDisable(GL_CULL_FACE);
            glEnable(GL_BLEND);
            glTexEnvi(8960, 8704, 34160);
            glTexEnvi(8960, 34161, 8448);
            glTexEnvi(8960, 34176, 5890);
            glTexEnvi(8960, 34177, 34167);
            glTexEnvi(8960, 34192, 768);
            glTexEnvi(8960, 34193, 768);
            glTexEnvi(8960, 34162, 7681);
            glTexEnvi(8960, 34184, 34167);
            glTexEnvi(8960, 34200, 770);
            glBlendEquation(GL_FUNC_ADD);
            glColor4f(1, 1, 1, 1);
            glBlendColor(0, 0, 0, frame == 0 ? 0 : 0.5f);
            glBlendFuncSeparate(GL_CONSTANT_ALPHA, GL_ONE_MINUS_CONSTANT_ALPHA, GL_ONE, GL_ZERO);
            for (int mode : modes) { glMatrixMode(mode); glPushMatrix(); glLoadIdentity(); }
            glBegin(GL_QUADS);
            glTexCoord2f(0, 0);
            glVertex2f(-1, -1);
            glTexCoord2f(1, 0);
            glVertex2f(1, -1);
            glTexCoord2f(1, 1);
            glVertex2f(1, 1);
            glTexCoord2f(0, 1);
            glVertex2f(-1, 1);
            glEnd();
            for (int i = 2; i >= 0; i--) { glMatrixMode(modes[i]); glPopMatrix(); }
            glMatrixMode(GL_MODELVIEW);
            glTexEnvi(8960, 34162, 8448);
            glTexEnvi(8960, 34184, 5890);
            glTexEnvi(8960, 8704, 8448);
            glBindTexture(GL_TEXTURE_2D, previous);
            glCopyTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, 0, 0, W, H);
            expect(20, 20, new int[]{0xff0000, 0x800000, 0xc00000}[frame]);
        }
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glDeleteFramebuffers(f);
        glDeleteTextures(main);
        glDeleteTextures(previous);
    }

    /** Vanilla's post shaders read "attribute vec4 Position" from the array set with glVertexPointer. */
    static void genericZero() {
        int p = program("attribute vec4 Position; void main(){ gl_Position = vec4(Position.xy / 32.0 - 1.0, 0.0, 1.0); }", "void main(){ gl_FragColor = vec4(0.0, 1.0, 0.0, 1.0); }");
        checks++;
        if (glGetAttribLocation(p, "Position") != 0) { failures++; System.out.println("Position is at " + glGetAttribLocation(p, "Position")); }
        ByteBuffer b = vertices(0, 0, 32, 64, -1);
        glUseProgram(p);
        glVertexPointer(3, GL_FLOAT, 24, b);
        glEnableClientState(GL_VERTEX_ARRAY);
        glDrawArrays(GL_QUADS, 0, 4);
        glDisableClientState(GL_VERTEX_ARRAY);
        expect(10, 10, 0x00ff00);
        expect(50, 10, 0);
        glBegin(GL_QUADS);
        glVertex2f(32, 0);
        glVertex2f(64, 0);
        glVertex2f(64, 64);
        glVertex2f(32, 64);
        glEnd();
        expect(50, 10, 0x00ff00);
        glUseProgram(0);
        glDeleteProgram(p);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 24, vertices(0, 0, 64, 32, -1));
        glColor3f(1, 0, 0);
        glDrawArrays(GL_QUADS, 0, 4);
        glDisableVertexAttribArray(0);
        expect(10, 10, 0xff0000);
        expect(10, 50, 0x00ff00);
    }

    static void timer() {
        long fence = glFenceSync(37143, 0);
        while (glClientWaitSync(fence, 1, 0) == 37147) Thread.onSpinWait();
        int[] q = new int[32];
        for (int i = 0; i < q.length; i++) { q[i] = glGenQueries(); glBeginQuery(35007, q[i]); quad(0, 0, 64, 64); glEndQuery(35007); if (i % 4 == 3) glFlush(); }
        for (int i = 0; i < q.length; i++) {
            while (i % 2 == 0 && glGetQueryObjecti(q[i], GL_QUERY_RESULT_AVAILABLE) == 0) Thread.onSpinWait();
            long ns = glGetQueryObjecti64(q[i], GL_QUERY_RESULT);
            checks++;
            if (ns < 0 || ns > 1_000_000_000L) { failures++; System.out.println("timer " + i + " returned " + ns); }
            glDeleteQueries(q[i]);
        }
    }

    static void manyQueries() {
        int[] occlusion = new int[1000], time = new int[1000];
        glColor3f(1, 0, 0);
        for (int i = 0; i < occlusion.length; i++) {
            occlusion[i] = glGenQueries();
            time[i] = glGenQueries();
            glBeginQuery(GL_ANY_SAMPLES_PASSED, occlusion[i]);
            quad(0, 0, 64, 64);
            glEndQuery(GL_ANY_SAMPLES_PASSED);
            glQueryCounter(time[i], GL_TIMESTAMP);
        }
        int hidden = 0, untimed = 0;
        for (int i = 0; i < occlusion.length; i++) {
            if (glGetQueryObjecti(occlusion[i], GL_QUERY_RESULT) == 0) hidden++;
            if (glGetQueryObjecti64(time[i], GL_QUERY_RESULT) == 0) untimed++;
        }
        checks += 2;
        if (hidden != 0) { failures++; System.out.println("manyQueries: " + hidden + " of " + occlusion.length + " visible quads counted as hidden"); }
        if (untimed != 0) { failures++; System.out.println("manyQueries: " + untimed + " of " + time.length + " timestamps are 0"); }
        glDeleteQueries(occlusion);
        glDeleteQueries(time);
    }

    static void evaluator() {
        FloatBuffer b = BufferUtils.createFloatBuffer(12);
        b.put(new float[]{0, 0, 0, 0, 64, 0, 64, 64, 0, 64, 0, 0}).flip();
        glMap1f(GL_MAP1_VERTEX_3, 0, 1, 3, 4, b);
        glEnable(GL_MAP1_VERTEX_3);
        glColor3f(1, 1, 0);
        glLineWidth(4);
        glBegin(GL_LINE_STRIP);
        for (int i = 0; i <= 32; i++) glEvalCoord1f(i / 32f);
        glEnd();
        expect(32, 47, 0xffff00);
        expect(32, 20, 0);
        expect(2, 20, 0xffff00);
        glColor3f(0, 1, 0);
        glMapGrid1f(16, 0, 1);
        glEvalMesh1(GL_LINE, 0, 16);
        expect(32, 47, 0x00ff00);
        glDisable(GL_MAP1_VERTEX_3);
        glLineWidth(1);
    }

    static void restart() {
        FloatBuffer v = BufferUtils.createFloatBuffer(16);
        v.put(new float[]{0, 0, 0, 64, 16, 0, 16, 64, 40, 0, 40, 64, 64, 0, 64, 64}).flip();
        glVertexPointer(2, GL_FLOAT, 0, v);
        glEnableClientState(GL_VERTEX_ARRAY);
        glDisable(GL_CULL_FACE);
        for (int fixed = 0; fixed < 2; fixed++) {
            short stop = (short) (fixed == 1 ? 0xFFFF : 9);
            int cap = fixed == 1 ? 0x8D69 : 0x8F9D;
            ShortBuffer i = BufferUtils.createShortBuffer(9);
            i.put(new short[]{0, 1, 2, 3, stop, 4, 5, 6, 7}).flip();
            glPrimitiveRestartIndex(9);
            glEnable(cap);
            glColor3f(1, fixed, 0);
            glDrawElements(GL_TRIANGLE_STRIP, i);
            glDisable(cap);
            int rgb = fixed == 1 ? 0xffff00 : 0xff0000;
            expect(8, 32, rgb);
            expect(28, 32, 0);
            expect(52, 32, rgb);
        }
        glDisableClientState(GL_VERTEX_ARRAY);
    }
}
