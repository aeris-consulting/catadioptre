/*
 * Copyright 2026 AERIS-Consulting e.U.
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
package io.aerisconsulting.catadioptre.kotlin

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeVariableName
import io.aerisconsulting.catadioptre.graalvm.ReflectionMetadata
import java.io.File
import java.util.Locale

/**
 * Description of a proxy function to generate for an invisible function, independently of the processor
 * (KAPT or KSP) that read it.
 *
 * @property name name of the invisible function
 * @property declaringType type declaring the invisible function, parameterized with its type variables, receiver of the proxy
 * @property typeVariables type variables of the invisible function followed by the ones of the declaring type
 * @property parameters parameters of the invisible function, without their default values
 * @property returnType type returned by the invisible function
 * @property suspend true when the invisible function is a suspend function
 * @property visibility visibility of the proxy, constrained by the visibility of the involved types
 * @property extensionReceiver type of the receiver when the invisible function is an extension declared as member,
 * the proxy then takes the receiver as first parameter
 */
internal data class ProxyFunction(
    val name: String,
    val declaringType: TypeName,
    val typeVariables: List<TypeVariableName>,
    val parameters: List<ParameterSpec>,
    val returnType: TypeName,
    val suspend: Boolean,
    val visibility: KModifier,
    val extensionReceiver: TypeName? = null
)

/**
 * Description of the proxy functions to generate for an invisible property, independently of the processor
 * (KAPT or KSP) that read it.
 *
 * @property name name of the invisible property
 * @property declaringType type declaring the invisible property, parameterized with its type variables, receiver of the proxies
 * @property typeVariables type variables of the property, followed by the ones of the declaring type
 * @property type type of the property
 * @property visibility visibility of the proxies, constrained by the visibility of the involved types
 * @property getter true to generate the proxy to read the property
 * @property setter true to generate the proxy to write the property
 * @property clearer true to generate the proxy to set the property to null, only applied when [type] is nullable
 * @property extensionReceiver type of the receiver when the invisible property is an extension declared as member,
 * the proxies then take the receiver as first parameter
 */
internal data class ProxyProperty(
    val name: String,
    val declaringType: TypeName,
    val typeVariables: List<TypeVariableName>,
    val type: TypeName,
    val visibility: KModifier,
    val getter: Boolean,
    val setter: Boolean,
    val clearer: Boolean,
    val extensionReceiver: TypeName? = null
)

/**
 * Generator of the Kotlin file containing the extension functions, that route the calls to the invisible members
 * of a class using the Catadioptre reflection utils.
 *
 * The generated API is the same, whatever the processor reading the source code is.
 *
 * The GraalVM reachability metadata is written together with the proxies, to run the tests in a native image.
 * The Kotlin reflection reads all the members of the declaring class and of the [relatedTypes], which are then all
 * declared.
 *
 * @property declaringClass class declaring the invisible members
 * @property relatedTypes binary names of the superclasses of [declaringClass], excluding [Any], and of the class
 * enclosing [declaringClass] when it is a companion object, since it holds the backing fields of its properties
 *
 * @author Eric Jessé
 */
internal class ProxyGenerator(
    private val declaringClass: ClassName,
    private val relatedTypes: List<String>
) {

    private val file = FileSpec.builder(
        "${declaringClass.packageName}.catadioptre",
        // The names of the enclosing classes avoid conflicts between nested classes, like the companion objects.
        "Testable" + declaringClass.simpleNames.joinToString("")
    )

    private var empty = true

    /**
     * Adds the proxy to call an invisible function.
     */
    fun add(function: ProxyFunction) {
        val extension = function.extensionReceiver != null
        val invocation = (if (function.suspend) "coInvoke" else "invoke") +
                when {
                    extension -> "InvisibleExtension"
                    function.parameters.isEmpty() -> "NoArgs"
                    else -> "Invisible"
                }
        val receiver = function.extensionReceiver?.let {
            ParameterSpec.builder(receiverParameterName(function.parameters.map { it.name }), it).build()
        }
        val builder = FunSpec.builder(function.name)
            .addModifiers(function.visibility)
            .apply { if (function.suspend) addModifiers(KModifier.SUSPEND) }
            .receiver(function.declaringType)
            .addTypeVariables(function.typeVariables)
            .apply { receiver?.let(::addParameter) }
            .addParameters(function.parameters)
            .returns(function.returnType)

        val named = utility("named", false)
        val format = StringBuilder("return this.%M(%S")
        val values = mutableListOf<Any>(utility(invocation), function.name)
        receiver?.let {
            format.append(", %N")
            values += it
        }
        function.parameters.forEach {
            format.append(", %M(%S, %N)")
            values.addAll(listOf(named, it.name, it))
        }
        builder.addStatement("$format)", *values.toTypedArray())
        file.addFunction(builder.build())
        empty = false
    }

    /**
     * Adds the proxies to read, write and clear an invisible property.
     */
    fun add(property: ProxyProperty) {
        val clearable = property.clearer && property.type.isNullable
        val receiver = property.extensionReceiver?.let {
            ParameterSpec.builder(receiverParameterName(listOf("value")), it).build()
        }
        // Arguments identifying the property in the calls to the reflection utils.
        val (accessFormat, accessValues) = if (receiver != null) {
            "%S, %N" to listOf(property.name, receiver)
        } else {
            "%S" to listOf(property.name)
        }
        val extensionSuffix = if (receiver != null) "Extension" else ""

        if (property.getter) {
            file.addFunction(
                propertyFunction(property, property.name, receiver)
                    .returns(property.type)
                    .addStatement(
                        "return this.%M($accessFormat)",
                        utility("get${extensionSuffix}Property"), *accessValues.toTypedArray()
                    )
                    .build()
            )
        }
        if (property.setter) {
            file.addFunction(
                propertyFunction(property, property.name, receiver)
                    .addParameter("value", property.type)
                    .addStatement(
                        "this.%M($accessFormat, value)",
                        utility("set${extensionSuffix}Property"), *accessValues.toTypedArray()
                    )
                    .returnsDeclaringType(property)
                    .build()
            )
        }
        if (clearable) {
            val clearerName = "clear" + property.name.replaceFirstChar { it.titlecase(Locale.getDefault()) }
            file.addFunction(
                propertyFunction(property, clearerName, receiver)
                    .addStatement(
                        "this.%M($accessFormat)",
                        utility("clear${extensionSuffix}Property"), *accessValues.toTypedArray()
                    )
                    .returnsDeclaringType(property)
                    .build()
            )
        }
        if (property.getter || property.setter || clearable) {
            empty = false
        }
    }

    /**
     * Writes the generated file into [directory], when at least one proxy was added, as well as the GraalVM
     * reachability metadata into the directory of the generated resources.
     */
    fun writeTo(directory: File) {
        if (!empty) {
            file.build().writeTo(directory)
            val metadata = ReflectionMetadata()
            (listOf(declaringClass.reflectionName()) + relatedTypes).forEach { metadata.type(it).allDeclaredMembers() }
            metadata.writeTo(ReflectionMetadata.resourcesDirectoryOf(directory), declaringClass.reflectionName())
        }
    }

    private fun propertyFunction(property: ProxyProperty, name: String, receiver: ParameterSpec?) =
        FunSpec.builder(name)
            .addModifiers(property.visibility)
            .receiver(property.declaringType)
            .addTypeVariables(property.typeVariables)
            .apply { receiver?.let(::addParameter) }

    /**
     * Names the parameter of the proxy receiving the extension receiver, without conflict with the [otherParameters].
     */
    private fun receiverParameterName(otherParameters: Collection<String>) =
        generateSequence("receiver") { "_$it" }.first { it !in otherParameters }

    private fun FunSpec.Builder.returnsDeclaringType(property: ProxyProperty) =
        returns(property.declaringType).addStatement("return this")

    private fun utility(name: String, isExtension: Boolean = true) =
        MemberName(CATADIOPTRE_UTILS_PACKAGE_NAME, name, isExtension)

    private companion object {

        const val CATADIOPTRE_UTILS_PACKAGE_NAME = "io.aerisconsulting.catadioptre"

    }
}
