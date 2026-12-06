/*
 * Copyright 2021 AERIS-Consulting e.U.
 *
 * AERIS-Consulting e.U. licenses this file to you under the Apache License, version 2.0 (the
 * "License"); you may not use this file except in compliance with the License. You may obtain a
 * copy of the License at:
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */
package io.aerisconsulting.catadioptre

import java.lang.reflect.Modifier
import kotlin.reflect.KMutableProperty2
import kotlin.reflect.KProperty
import kotlin.reflect.KProperty2
import kotlin.reflect.jvm.isAccessible
import kotlin.reflect.jvm.javaField

/**
 * Sets [value] in the property or field called [propertyName] of the instance.
 *
 * Usage:
 * ```
 * instance.setProperty("value", 456)
 * ```
 */
fun <T : Any> T.setProperty(propertyName: String, value: Any?): T {
    this.withProperty(propertyName).being(value)
    return this
}

/**
 * Infix form of [withProperty].
 *
 * Usage:
 * ```
 * instance withProperty "value" being 456
 * ```
 */
infix fun Any.withProperty(propertyName: String): DynamicSetter<Any> {
    val property = findProperty<Any>(this::class, propertyName)
        ?: throw IllegalArgumentException("The property $propertyName could not be found")
    return DynamicSetter(this, property)
}

/**
 * Sets the property or field called [propertyName] to null.
 *
 * Usage:
 * ```
 * instance clearProperty "value"
 * ```
 */
infix fun <T : Any> T.clearProperty(propertyName: String): T {
    this.withProperty(propertyName).being(null)
    return this
}


/**
 * Returns the value of the property or field called [propertyName] of the instance.
 *
 * Usage:
 * ```
 * val value: Int = instance getProperty "value"
 * ```
 */
@Suppress("UNCHECKED_CAST")
infix fun <T> Any.getProperty(propertyName: String): T {
    val property = findProperty<T>(this::class, propertyName)
    return if (property is KProperty<*>) {
        property.isAccessible = true
        val field = property.javaField
        if (field != null && Modifier.isStatic(field.modifiers)) {
            // The private properties of the objects without accessors are static fields, that the Kotlin reflection
            // expects to be read without the instance of the object.
            field.get(null) as T
        } else {
            property.getter.call(this) as T
        }
    } else {
        throw IllegalArgumentException("The property $propertyName could not be found")
    }
}

/**
 * Returns the value of the extension property called [propertyName], declared as member of the class
 * of the instance, for [receiver].
 *
 * Usage:
 * ```
 * // Reads the property "val String.size: Int" declared in the class of instance.
 * val value: Int = instance.getExtensionProperty("size", "text")
 * ```
 */
@Suppress("UNCHECKED_CAST")
fun <T> Any.getExtensionProperty(propertyName: String, receiver: Any?): T {
    val property = extensionProperty(propertyName, receiver)
    return property.getter.call(this, receiver) as T
}

/**
 * Sets [value] in the mutable extension property called [propertyName], declared as member of the class
 * of the instance, for [receiver].
 *
 * Usage:
 * ```
 * // Writes the property "var String.size: Int" declared in the class of instance.
 * instance.setExtensionProperty("size", "text", 456)
 * ```
 */
fun <T : Any> T.setExtensionProperty(propertyName: String, receiver: Any?, value: Any?): T {
    val property = extensionProperty(propertyName, receiver) as? KMutableProperty2<*, *, *>
        ?: throw IllegalArgumentException("The extension property $propertyName is not mutable")
    property.setter.call(this, receiver, value)
    return this
}

/**
 * Sets the mutable extension property called [propertyName], declared as member of the class of the instance,
 * to null for [receiver].
 *
 * Usage:
 * ```
 * instance.clearExtensionProperty("size", "text")
 * ```
 */
fun <T : Any> T.clearExtensionProperty(propertyName: String, receiver: Any?): T {
    return setExtensionProperty(propertyName, receiver, null)
}

private fun Any.extensionProperty(propertyName: String, receiver: Any?): KProperty2<Any, Any?, *> {
    return (findExtensionProperty(this::class, propertyName, receiver)
        ?: throw IllegalArgumentException("The extension property $propertyName could not be found"))
        .also { it.isAccessible = true }
}
