package org.polyfrost.polydium

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.tree.ClassNode
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin

class ItemYawCapTest {
    /**
     * Has the field that O-ItemPhysicLite adds to the item renderer, and one that has to stay as it is.
     */
    class Renderer {
        @JvmField
        val other: MutableMap<Any, Any> = HashMap()

        @Suppress("VariableNaming") // O-ItemPhysicLite's own name
        @JvmField
        val `oitemphysic$groundYaws`: MutableMap<Any, Any> = HashMap()
    }

    @Test
    fun `only the item angles are capped`() {
        val name = Renderer::class.java.name
        val renderer = ClassNode()
        val bytes = checkNotNull(Renderer::class.java.getResourceAsStream("ItemYawCapTest\$Renderer.class")) { "no class file" }
        bytes.use { ClassReader(it).accept(renderer, 0) }

        PolydiumMixinPlugin().postApply(name, renderer, "org.polyfrost.polydium.mixin.itemphysic.ItemEntityRendererMixin", null)

        val patched = define(name, ClassWriter(0).also(renderer::accept).toByteArray())
        val instance = patched.getConstructor().newInstance()
        assertEquals(5000, sizeAfterFilling(patched.getField("other")[instance]))
        assertEquals(4096, sizeAfterFilling(patched.getField("oitemphysic\$groundYaws")[instance]))
    }

    private fun sizeAfterFilling(map: Any): Int {
        @Suppress("UNCHECKED_CAST") // both fields are declared as this type
        map as MutableMap<Any, Any>
        repeat(5000) { map[it] = 0F }
        return map.size
    }

    private fun define(name: String, bytes: ByteArray): Class<*> = object : ClassLoader(javaClass.classLoader) {
        fun define(): Class<*> = defineClass(name, bytes, 0, bytes.size)
    }.define()
}
