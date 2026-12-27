package org.polyfrost.polydium.vulkan.shader;

import org.lwjgl.system.MemoryUtil;
import org.polyfrost.polydium.vulkan.gl.GlState;
import org.polyfrost.polydium.vulkan.gl.Matrices;

/** The std140 block at binding 0: fixed-function state that shaders read. GLSL declaration and writer side by side. */
final class FixedBlock {
    private static final int FOG = 0, RASTER = 32, ENV_COLOR = 48, TEXTURE_MATRIX = 112, TEXCOORD = 624, CLIP_PLANE = 720, MATERIAL = 816,
            LIGHT_MODEL = 896, LIGHT = 912, LIGHT_SIZE = 128, TEXGEN = 1936;
    static final int SIZE = 2448;

    static final String[] MEMBERS = {"pd_FogState", "pd_Raster", "pd_EnvColor", "pd_TextureMatrix", "pd_CurrentTexCoord", "pd_ClipPlane", "pd_Material",
            "pd_LightModel", "pd_LightSource", "pd_TexGen"};

    /** pd_Raster is viewport width, viewport height, line width, point size. */
    static final String DECLARATION = """
            struct pd_FogParameters { vec4 color; float density, start, end, scale; };
            struct pd_MaterialParameters { vec4 emission, ambient, diffuse, specular; float shininess; };
            struct pd_LightModelParameters { vec4 ambient; };
            struct pd_LightSourceParameters {
                vec4 ambient, diffuse, specular, position, halfVector;
                vec3 spotDirection;
                float spotExponent, spotCutoff, spotCosCutoff, constantAttenuation, linearAttenuation, quadraticAttenuation;
            };
            layout(std140, set = 0, binding = 0) uniform pd_Fixed {
                pd_FogParameters pd_FogState;
                vec4 pd_Raster;
                vec4 pd_EnvColor[4];
                mat4 pd_TextureMatrix[8];
                vec4 pd_CurrentTexCoord[6];
                vec4 pd_ClipPlane[6];
                pd_MaterialParameters pd_Material;
                pd_LightModelParameters pd_LightModel;
                pd_LightSourceParameters pd_LightSource[8];
                vec4 pd_TexGen[32];
            };
            """;

    private FixedBlock() {
    }

    private static void put(long address, float[] values, int from, int count) {
        for (int i = 0; i < count; i++) MemoryUtil.memPutFloat(address + i * 4L, values[from + i]);
    }

    static void write(long address) {
        put(address + FOG, GlState.fogColor, 0, 4);
        MemoryUtil.memPutFloat(address + FOG + 16, GlState.fogDensity);
        MemoryUtil.memPutFloat(address + FOG + 20, GlState.fogStart);
        MemoryUtil.memPutFloat(address + FOG + 24, GlState.fogEnd);
        float range = GlState.fogEnd - GlState.fogStart;
        // GL leaves an empty range undefined; a huge scale gives the hard edge drivers show, without a NaN.
        MemoryUtil.memPutFloat(address + FOG + 28, range == 0f ? 1e20f : 1f / range);
        MemoryUtil.memPutFloat(address + RASTER, Math.max(1, GlState.viewportWidth));
        MemoryUtil.memPutFloat(address + RASTER + 4, Math.max(1, GlState.viewportHeight));
        MemoryUtil.memPutFloat(address + RASTER + 8, GlState.lineWidth);
        MemoryUtil.memPutFloat(address + RASTER + 12, GlState.pointSize);
        for (int i = 0; i < GlState.FIXED_UNITS; i++) {
            put(address + ENV_COLOR + i * 16L, GlState.texEnvColor[i], 0, 4);
            put(address + TEXGEN + i * 128L, GlState.texGenPlanes[i], 0, 32);
        }
        for (int i = 0; i < 8; i++) put(address + TEXTURE_MATRIX + i * 64L, Matrices.texture[i], 0, 16);
        put(address + TEXCOORD, GlState.texCoord, 8, 24);
        for (int i = 0; i < 6; i++) put(address + CLIP_PLANE + i * 16L, GlState.clipPlanes[i], 0, 4);
        float[] material = GlState.material;
        put(address + MATERIAL, material, 12, 4);
        put(address + MATERIAL + 16, material, 0, 12);
        MemoryUtil.memPutFloat(address + MATERIAL + 64, material[16]);
        put(address + LIGHT_MODEL, GlState.lightModelAmbient, 0, 4);
        for (int i = 0; i < 8; i++) writeLight(address + LIGHT + (long) i * LIGHT_SIZE, GlState.lights[i]);
    }

    private static void writeLight(long address, float[] light) {
        put(address, light, 4, 12);
        put(address + 48, light, 0, 4);
        float x = light[0], y = light[1], z = light[2];
        float length = (float) Math.sqrt(x * x + y * y + z * z);
        if (length > 0f) {
            x /= length;
            y /= length;
            z /= length;
        }
        z += 1f;
        length = (float) Math.sqrt(x * x + y * y + z * z);
        if (length == 0f) length = 1f;
        MemoryUtil.memPutFloat(address + 64, x / length);
        MemoryUtil.memPutFloat(address + 68, y / length);
        MemoryUtil.memPutFloat(address + 72, z / length);
        MemoryUtil.memPutFloat(address + 76, 1f);
        put(address + 80, light, 19, 4);
        MemoryUtil.memPutFloat(address + 96, light[23]);
        MemoryUtil.memPutFloat(address + 100, light[23] == 180f ? -1f : (float) Math.cos(Math.toRadians(light[23])));
        put(address + 104, light, 16, 3);
    }
}
