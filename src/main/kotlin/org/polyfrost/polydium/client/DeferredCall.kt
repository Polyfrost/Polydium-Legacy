package org.polyfrost.polydium.client

import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.util.Collections
import java.util.IdentityHashMap

internal class DeferredCall<T>(val operation: Operation<T>) {
    private val refs = ArrayList<Any>()

    init {
        collect(operation, Collections.newSetFromMap(IdentityHashMap()))
    }

    // Inlined so the caller passes the arguments straight to the operation. Forwarding a vararg would copy the array.
    inline fun <R> replay(call: (Operation<T>) -> R): R {
        val previous = saveStates()
        setStates(null)
        try {
            return call(operation)
        } finally {
            setStates(previous)
        }
    }

    fun saveStates(): ByteArray {
        val states = ByteArray(refs.size)
        try {
            for (i in states.indices) {
                val ref = refs[i]
                states[i] = STATE.get(ref.javaClass).getByte(ref)
            }
        } catch (e: IllegalAccessException) {
            throw IllegalStateException(e)
        }
        return states
    }

    fun setStates(states: ByteArray?) {
        try {
            for (i in 0 until refs.size) {
                val ref = refs[i]
                STATE.get(ref.javaClass).setByte(ref, if (states == null) LIVE else states[i])
            }
        } catch (e: IllegalAccessException) {
            throw IllegalStateException(e)
        }
    }

    private fun collect(value: Any?, seen: MutableSet<Any>) {
        if (value == null || !seen.add(value)) return
        if (value is Array<*>) {
            for (element in value) collect(element, seen)
        } else if (isLocalRef(value.javaClass)) {
            STATE.get(value.javaClass)
            refs.add(value)
        } else if (value is Operation<*>) {
            for (field in REFERENCE_FIELDS.get(value.javaClass)) {
                collect(field.get(value), seen)
            }
        }
    }

    private companion object {
        private const val REF_PACKAGE = "com.llamalad7.mixinextras.sugar.ref."
        private const val LIVE: Byte = 0

        private val STATE = object : ClassValue<Field>() {
            override fun computeValue(type: Class<*>): Field {
                try {
                    return type.getDeclaredField("state").apply { isAccessible = true }
                } catch (e: NoSuchFieldException) {
                    throw IllegalStateException("Unknown LocalRef layout: " + type.name, e)
                }
            }
        }

        private val REFERENCE_FIELDS = object : ClassValue<Array<Field>>() {
            override fun computeValue(type: Class<*>): Array<Field> = type.declaredFields
                .filter { !it.type.isPrimitive && !Modifier.isStatic(it.modifiers) }
                .onEach { it.isAccessible = true }
                .toTypedArray()
        }

        private fun isLocalRef(type: Class<*>): Boolean = type.interfaces.any { it.name.startsWith(REF_PACKAGE) }
    }
}
