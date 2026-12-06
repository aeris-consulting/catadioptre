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
 */
internal data class ProxyFunction(
    val name: String,
    val declaringType: TypeName,
    val typeVariables: List<TypeVariableName>,
    val parameters: List<ParameterSpec>,
    val returnType: TypeName,
    val suspend: Boolean,
    val visibility: KModifier
)

/**
 * Description of the proxy functions to generate for an invisible property, independently of the processor
 * (KAPT or KSP) that read it.
 *
 * @property name name of the invisible property
 * @property declaringType type declaring the invisible property, parameterized with its type variables, receiver of the proxies
 * @property typeVariables type variables of the declaring type
 * @property type type of the property
 * @property visibility visibility of the proxies, constrained by the visibility of the involved types
 * @property getter true to generate the proxy to read the property
 * @property setter true to generate the proxy to write the property
 * @property clearer true to generate the proxy to set the property to null, only applied when [type] is nullable
 */
internal data class ProxyProperty(
    val name: String,
    val declaringType: TypeName,
    val typeVariables: List<TypeVariableName>,
    val type: TypeName,
    val visibility: KModifier,
    val getter: Boolean,
    val setter: Boolean,
    val clearer: Boolean
)

/**
 * Generator of the Kotlin file containing the extension functions, that route the calls to the invisible members
 * of a class using the Catadioptre reflection utils.
 *
 * The generated API is the same, whatever the processor reading the source code is.
 *
 * @author Eric Jessé
 */
internal class ProxyGenerator(
    private val declaringClass: ClassName
) {

    private val file = FileSpec.builder(
        "${declaringClass.packageName}.catadioptre",
        "Testable" + declaringClass.simpleName
    )

    private var empty = true

    /**
     * Adds the proxy to call an invisible function.
     */
    fun add(function: ProxyFunction) {
        val invocationPrefix = if (function.suspend) "coInvoke" else "invoke"
        val builder = FunSpec.builder(function.name)
            .addModifiers(function.visibility)
            .apply { if (function.suspend) addModifiers(KModifier.SUSPEND) }
            .receiver(function.declaringType)
            .addTypeVariables(function.typeVariables)
            .addParameters(function.parameters)
            .returns(function.returnType)

        if (function.parameters.isEmpty()) {
            builder.addStatement("return this.%M(%S)", utility("${invocationPrefix}NoArgs"), function.name)
        } else {
            val named = utility("named", false)
            val arguments = function.parameters.joinToString(", ") { "%M(%S, %N)" }
            val values = function.parameters.flatMap { listOf(named, it.name, it) }
            builder.addStatement(
                "return this.%M(%S, $arguments)",
                utility("${invocationPrefix}Invisible"),
                function.name,
                *values.toTypedArray()
            )
        }
        file.addFunction(builder.build())
        empty = false
    }

    /**
     * Adds the proxies to read, write and clear an invisible property.
     */
    fun add(property: ProxyProperty) {
        val clearable = property.clearer && property.type.isNullable
        if (property.getter) {
            file.addFunction(
                propertyFunction(property, property.name)
                    .returns(property.type)
                    .addStatement("return this.%M(%S)", utility("getProperty"), property.name)
                    .build()
            )
        }
        if (property.setter) {
            file.addFunction(
                propertyFunction(property, property.name)
                    .addParameter("value", property.type)
                    .addStatement("this.%M(%S, value)", utility("setProperty"), property.name)
                    .returnsDeclaringType(property)
                    .build()
            )
        }
        if (clearable) {
            val clearerName = "clear" + property.name.replaceFirstChar { it.titlecase(Locale.getDefault()) }
            file.addFunction(
                propertyFunction(property, clearerName)
                    .addStatement("this.%M(%S)", utility("clearProperty"), property.name)
                    .returnsDeclaringType(property)
                    .build()
            )
        }
        if (property.getter || property.setter || clearable) {
            empty = false
        }
    }

    /**
     * Writes the generated file into [directory], when at least one proxy was added.
     */
    fun writeTo(directory: File) {
        if (!empty) {
            file.build().writeTo(directory)
        }
    }

    private fun propertyFunction(property: ProxyProperty, name: String) = FunSpec.builder(name)
        .addModifiers(property.visibility)
        .receiver(property.declaringType)
        .addTypeVariables(property.typeVariables)

    private fun FunSpec.Builder.returnsDeclaringType(property: ProxyProperty) =
        returns(property.declaringType).addStatement("return this")

    private fun utility(name: String, isExtension: Boolean = true) =
        MemberName(CATADIOPTRE_UTILS_PACKAGE_NAME, name, isExtension)

    private companion object {

        const val CATADIOPTRE_UTILS_PACKAGE_NAME = "io.aerisconsulting.catadioptre"

    }
}
