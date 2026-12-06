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
package io.aerisconsulting.catadioptre.kotlin

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.DelicateKotlinPoetApi
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.TypeVariableName
import com.squareup.kotlinpoet.WildcardTypeName
import com.squareup.kotlinpoet.asClassName
import com.squareup.kotlinpoet.tag
import com.squareup.kotlinpoet.asTypeName
import com.squareup.kotlinpoet.javapoet.JTypeName
import com.squareup.kotlinpoet.javapoet.KotlinPoetJavaPoetPreview
import com.squareup.kotlinpoet.javapoet.toJTypeName
import com.squareup.kotlinpoet.javapoet.toKTypeName
import com.squareup.kotlinpoet.metadata.classinspectors.ElementsClassInspector
import com.squareup.kotlinpoet.metadata.specs.ClassInspector
import com.squareup.kotlinpoet.metadata.specs.toTypeSpec
import io.aerisconsulting.catadioptre.Testable
import io.aerisconsulting.catadioptre.java.SourceLanguage
import kotlin.metadata.KmProperty
import kotlin.metadata.isNullable
import java.io.File
import javax.annotation.processing.AbstractProcessor
import javax.annotation.processing.ProcessingEnvironment
import javax.annotation.processing.RoundEnvironment
import javax.annotation.processing.SupportedAnnotationTypes
import javax.annotation.processing.SupportedOptions
import javax.lang.model.SourceVersion
import javax.lang.model.element.Element
import javax.lang.model.element.ElementKind
import javax.lang.model.element.ExecutableElement
import javax.lang.model.element.Modifier
import javax.lang.model.element.TypeElement
import javax.lang.model.type.TypeMirror
import javax.lang.model.util.Elements
import javax.lang.model.util.Types
import javax.tools.Diagnostic

/**
 *
 * Processor that generates source code to provide indirect access to private properties and functions.
 *
 * @author Eric Jessé
 */
@DelicateKotlinPoetApi("Awareness of delicate aspect")
@SupportedAnnotationTypes(KotlinTestableProcessor.ANNOTATION_CLASS_NAME)
@SupportedOptions(KotlinTestableProcessor.KAPT_KOTLIN_GENERATED_OPTION_NAME)
internal class KotlinTestableProcessor : AbstractProcessor() {

    private var initialized = false

    private lateinit var typeUtils: Types

    private lateinit var elementUtils: Elements

    private lateinit var generatedDir: File

    private lateinit var specificationUtils: KotlinSpecificationUtils

    private lateinit var kotlinVisibilityUtils: KotlinVisibilityUtils

    private lateinit var classInspector: ClassInspector

    companion object {

        const val ANNOTATION_CLASS_NAME = "io.aerisconsulting.catadioptre.Testable"

        // Property pointing to the folder where Kapt generates sources.
        const val KAPT_KOTLIN_GENERATED_OPTION_NAME = "kapt.kotlin.generated"

        // Suffix of the synthetic methods holding the annotations of the properties.
        private const val ANNOTATIONS_HOLDER_SUFFIX = "\$annotations"

        // Kind of the Kotlin metadata for the classes, as opposed to the facades of the files.
        private const val KOTLIN_CLASS_KIND = 1

        private val KOTLIN_COMPARATOR = ClassName.bestGuess("kotlin.Comparator")

        private val JAVA_COMPARATOR = java.util.Comparator::class.asTypeName()

    }

    override fun getSupportedSourceVersion(): SourceVersion {
        // The processor only relies on the language model, which remains compatible across the Java versions.
        // Supporting the latest version of the running compiler avoids warnings with the most recent JDKs.
        return SourceVersion.latestSupported()
    }

    override fun init(processingEnv: ProcessingEnvironment) {
        super.init(processingEnv)
        elementUtils = processingEnv.elementUtils
        typeUtils = processingEnv.typeUtils
        specificationUtils = KotlinSpecificationUtils(
            typeUtils.erasure(elementUtils.getTypeElement(Void::class.java.name).asType())
        )
        try {
            // When the processing is initialized in a pure Java environment, the processor is created, but the
            // inspector cannot be created. Which does not matter, since there is no
            // Kotlin code to process.
            classInspector = ElementsClassInspector.create(true, elementUtils, typeUtils)
            kotlinVisibilityUtils = KotlinVisibilityUtils(classInspector, elementUtils)

            initialized = true
        } catch (_: Throwable) {
            // Reported when Kotlin elements are annotated, the processor has nothing to do in a pure Java project.
        }
    }

    override fun process(annotations: MutableSet<out TypeElement>, roundEnv: RoundEnvironment): Boolean {
        // The Java elements are processed by the Java processor.
        val annotatedElements = roundEnv.getElementsAnnotatedWith(Testable::class.java).filter(SourceLanguage::isKotlin)
        if (!initialized && annotatedElements.isNotEmpty()) {
            val types =
                annotatedElements.mapNotNull { it.enclosingElement as? TypeElement }.map { "${it.qualifiedName}" }
                    .toSet()
            processingEnv.messager.printMessage(
                Diagnostic.Kind.WARNING,
                "[Catadioptre] Annotated elements in classes ${types.joinToString(", ")} were found but the processing is not possible because the Kotlin tools are not accessible."
            )
        }
        if (!initialized || annotatedElements.isEmpty()) return false

        val kaptKotlinGeneratedDir = processingEnv.options[KAPT_KOTLIN_GENERATED_OPTION_NAME] ?: return false
        generatedDir = File(File(kaptKotlinGeneratedDir).parentFile, "catadioptre")
        // Without use-site target, the annotation of a property declared in the primary constructor applies
        // to the parameter of the constructor.
        val (supportedElements, unsupportedElements) = annotatedElements
            .partition { it.kind == ElementKind.METHOD || isConstructorParameter(it) }
        unsupportedElements.forEach {
            processingEnv.messager.printMessage(
                Diagnostic.Kind.WARNING,
                "[Catadioptre] No proxy could be generated for ${describe(it)}, because only the properties and functions are supported",
                it
            )
        }
        val (classMembers, topLevelMembers) = supportedElements.partition { isClass(declaringTypeOf(it)) }
        topLevelMembers.forEach {
            processingEnv.messager.printMessage(
                Diagnostic.Kind.WARNING,
                "[Catadioptre] No proxy could be generated for ${describe(it)}, because only the members of classes are supported",
                it
            )
        }
        classMembers
            .groupBy(::declaringTypeOf)
            .forEach { (enclosingElement, elements) ->
                val typeSpec = (enclosingElement as TypeElement).toTypeSpec(
                    lenient = true,
                    classInspector = classInspector
                )
                // The static functions of the classes that are not objects are the bridges generated with @JvmStatic
                // for the functions of their companion object, whose proxies are generated from the companion object.
                // The synthetic methods holding the annotations of the properties are static as well, and are kept.
                val proxiedElements = elements.filterNot {
                    typeSpec.kind != TypeSpec.Kind.OBJECT && Modifier.STATIC in it.modifiers
                            && !it.simpleName.endsWith(ANNOTATIONS_HOLDER_SUFFIX)
                }
                // The backing fields of the properties of a companion object are declared in its enclosing class.
                val enclosingClass = (enclosingElement.enclosingElement as? TypeElement)?.takeIf { typeSpec.isCompanion }
                val generator = ProxyGenerator(
                    enclosingElement.asClassName(),
                    superclassesOf(enclosingElement)
                            + listOfNotNull(enclosingClass?.let { elementUtils.getBinaryName(it).toString() })
                )
                generatesProxyMethods(enclosingElement, typeSpec, proxiedElements, generator)
                generator.writeTo(generatedDir)
            }

        // The annotation is not claimed, so that the Java processor also receives it.
        return false
    }

    private fun isConstructorParameter(element: Element): Boolean {
        return element.kind == ElementKind.PARAMETER && element.enclosingElement.kind == ElementKind.CONSTRUCTOR
    }

    private fun declaringTypeOf(element: Element): Element {
        return if (element.kind == ElementKind.METHOD) element.enclosingElement else element.enclosingElement.enclosingElement
    }

    /**
     * Specifies whether [element] is a Kotlin class, and not the facade of the top-level declarations of a file.
     */
    private fun isClass(element: Element): Boolean {
        return element.getAnnotation(Metadata::class.java)?.kind == KOTLIN_CLASS_KIND
    }

    /**
     * Describes the annotated [element] in the messages to the user.
     */
    private fun describe(element: Element): String {
        val owner = (element.enclosingElement as? TypeElement)?.qualifiedName
        return when (element.kind) {
            ElementKind.CONSTRUCTOR -> "the constructor of $owner"
            ElementKind.METHOD -> {
                // The annotations of a property are held by a synthetic method.
                val name = element.simpleName.toString()
                val propertyName = name.removeSuffix(ANNOTATIONS_HOLDER_SUFFIX).takeIf { it != name }
                    ?.let { if (it.startsWith("get") && it.length > 3) it[3].lowercase() + it.substring(4) else it }
                "$owner.${propertyName ?: name}"
            }

            ElementKind.FIELD -> "$owner.${element.simpleName}"
            else -> "${(element as? TypeElement)?.qualifiedName ?: element}"
        }
    }

    /**
     * Lists the binary names of the superclasses of [type], from the closest one, excluding [Object].
     */
    private fun superclassesOf(type: TypeElement): List<String> {
        return generateSequence(type) { (typeUtils.asElement(it.superclass) as? TypeElement) }
            .drop(1)
            .map { elementUtils.getBinaryName(it).toString() }
            .filterNot { it == Object::class.java.name }
            .toList()
    }

    /**
     * Builds the extension functions to access the annotated members in the class.
     *
     * @param enclosingElement class declaring the annotated elements
     * @param typeSpec the KotlinPoet [TypeSpec] corresponding to the [enclosingElement]
     * @param elements annotated elements for which extension functions have to be generated
     * @param generator generator of the file that will contain the extension functions
     */
    private fun generatesProxyMethods(
        enclosingElement: TypeElement,
        typeSpec: TypeSpec,
        elements: List<Element>,
        generator: ProxyGenerator
    ) {
        val remainingElements = elements.toMutableList()
        val declaringType = enclosingElement.asType().asTypeName()
        // Generates the proxies for each function of the type.
        elements.filterIsInstance<ExecutableElement>().mapNotNull { element ->
            val method = specificationUtils.findFunction(typeSpec, element)
            method?.let {
                remainingElements.remove(element)
                element to method
            }
        }.forEach { (element, function) ->
            val methodVisibility = kotlinVisibilityUtils.detectLowestVisibility(typeSpec, element)
            if (methodVisibility != KModifier.PRIVATE) {
                generator.add(toProxyFunction(enclosingElement, typeSpec, declaringType, function, methodVisibility))
            } else {
                processingEnv.messager.printMessage(
                    Diagnostic.Kind.WARNING,
                    "[Catadioptre] No proxy could be generated for the function ${enclosingElement.asClassName()}.${function.element.simpleName}, because its class or one of the types it uses is private",
                    element
                )
            }
        }

        // Generates the proxies for each annotates property of the type.
        elements.mapNotNull { element ->
            val property = if (element is ExecutableElement) {
                specificationUtils.findProperty(typeSpec, element)
            } else {
                typeSpec.propertySpecs.firstOrNull { it.name == element.simpleName.toString() }
            }
            property?.let {
                remainingElements.remove(element)
                element to property
            }
        }.forEach { (element, propSpec) ->
            // KotlinPoet does not keep the receiver of the extension properties: it is resolved from the Java signature
            // of the element holding the annotations, with the nullability of the Kotlin metadata.
            val receiverType = propSpec.tag<KmProperty>()?.receiverParameterType?.let { kmReceiver ->
                (element as ExecutableElement).parameters.firstOrNull()?.asType()?.asTypeName()
                    ?.let { specificationUtils.toKotlinType(it).copy(nullable = kmReceiver.isNullable) }
            }
            val visibility = listOfNotNull(propSpec.type, receiverType)
                .map { kotlinVisibilityUtils.detectLowestVisibility(enclosingElement, it) }
                .minBy { KClassVisibility.getByVisibility(it).ordinal }
            if (visibility != KModifier.PRIVATE) {
                val annotation = element.getAnnotation(Testable::class.java)
                // An extension property has no backing field, it can only be written when mutable.
                // The backing fields of the properties of objects are static and final for the immutable properties.
                val writable = propSpec.mutable || (receiverType == null && typeSpec.kind != TypeSpec.Kind.OBJECT)
                generator.add(
                    ProxyProperty(
                        name = propSpec.name,
                        declaringType = declaringType,
                        typeVariables = propSpec.typeVariables + typeSpec.typeVariables,
                        type = getPropertyType(upgradeType(propSpec.type, enclosingElement.asType())),
                        visibility = visibility,
                        getter = annotation.getter,
                        setter = annotation.setter && writable,
                        clearer = annotation.clearer && writable,
                        extensionReceiver = receiverType
                    )
                )
            } else {
                processingEnv.messager.printMessage(
                    Diagnostic.Kind.WARNING,
                    "[Catadioptre] No proxy could be generated for the property ${enclosingElement.asClassName()}.${propSpec.name}, because its class or its type is private",
                    element
                )
            }
        }

        remainingElements.forEach {
            val message = if (isConstructorParameter(it)) {
                "No proxy could be generated for the parameter ${it.simpleName} of the constructor of ${enclosingElement.qualifiedName}, because only the properties and functions are supported"
            } else {
                "No proxy could be generated for the member ${enclosingElement.qualifiedName}.${it.simpleName}, because its Kotlin declaration was not found"
            }
            processingEnv.messager.printMessage(Diagnostic.Kind.WARNING, "[Catadioptre] $message", it)
        }
    }

    /**
     * Describes the proxy calling the invisible function, keeping the same signature, with the types resolved
     * from the Kotlin metadata and improved from the Java signature when required.
     *
     * @param typeElement the type that encloses the function.
     * @param typeSpec the KotlinPoet [TypeSpec] that represents the [typeElement].
     * @param declaringType the type of [typeElement], receiver of the proxy.
     * @param function the details of the function to be proxied.
     * @param visibility the visibility to apply to the generated function.
     */
    private fun toProxyFunction(
        typeElement: TypeElement,
        typeSpec: TypeSpec,
        declaringType: TypeName,
        function: AnnotatedFunction,
        visibility: KModifier
    ): ProxyFunction {
        val functionTypeVariables = function.spec.typeVariables.mapIndexed { index, typeVariable ->
            upgradeType(typeVariable, function.element.typeParameters[index].asType()) as TypeVariableName
        }
        // When the enclosing class has variable types, they are applied to the proxy function
        // to maintain a consistency.
        val classTypeVariables = typeSpec.typeVariables.mapIndexed { index, typeVariable ->
            upgradeType(typeVariable, typeElement.typeParameters[index].asType()) as TypeVariableName
        }
        val receiverOffset = if (function.spec.receiverType != null) 1 else 0
        return ProxyFunction(
            name = function.spec.name,
            declaringType = declaringType,
            typeVariables = functionTypeVariables + classTypeVariables,
            // The parameters are copied, without the default values.
            // The Java method has the extension receiver as first parameter.
            parameters = function.spec.parameters.mapIndexed { index, parameter ->
                val javaParameter = function.element.parameters[index + receiverOffset]
                ParameterSpec.builder(parameter.name, upgradeType(parameter.type, javaParameter.asType()), parameter.modifiers)
                    .build()
            },
            returnType = upgradeType(function.spec.returnType, function.element.returnType),
            suspend = KModifier.SUSPEND in function.spec.modifiers,
            visibility = visibility,
            extensionReceiver = function.spec.receiverType?.let {
                upgradeType(it, function.element.parameters[0].asType())
            }
        )
    }

    /**
     * Determines the actual type of the property.
     */
    private fun getPropertyType(propertyType: TypeName): TypeName {
        return when (propertyType) {
            is WildcardTypeName -> {
                propertyType.outTypes.first().let { outType ->
                    if (propertyType.isNullable) {
                        outType.copy(nullable = true)
                    } else {
                        outType.copy(nullable = false)
                    }
                }
            }

            else -> propertyType
        }
    }

    /**
     * If the type as provided by the Kotlin metadata does not reflect the java type, it is resolved
     * or improved from the informations received from the Java [TypeMirror].
     *
     * Known cases so far are:
     * - error.NonExistentClass, used when a class cannot be resolved by Kotlin metadata, but it exists in compilation classpath.
     * - kotlin.Comparator for which Kotlin metadata returns a class without type arguments.
     */
    @OptIn(KotlinPoetJavaPoetPreview::class)
    private fun upgradeType(kotlinType: TypeName, javaType: TypeMirror): TypeName {
        return if (kotlinType.toString().contains("error.NonExistentClass")) {
            JTypeName.get(javaType).toKTypeName().copy(nullable = kotlinType.isNullable)
        } else if (usesKotlinComparator(kotlinType)) {
            // kotlin.Comparator is often seen as a type without type arguments, generating compilation failures
            // of the generated code.
            resolveComparator(kotlinType, javaType.asTypeName())
        } else {
            kotlinType
        }
    }

    private fun usesNotExistentClass(typeName: TypeName): Boolean {
        return if (typeName is TypeVariableName) {
            typeName.bounds.any(::usesNotExistentClass)
        } else {
            typeName.toString().contains("error.NonExistentClass")
        }
    }

    private fun usesKotlinComparator(typeName: TypeName): Boolean {
        return if (typeName is TypeVariableName) {
            typeName.bounds.any(::usesKotlinComparator)
        } else {
            typeName.toString().contains("kotlin.Comparator")
        }
    }

    /**
     * Kotlin comparator metadata is seen as a type without type arguments, generating compilation failures.
     */
    @OptIn(KotlinPoetJavaPoetPreview::class)
    private fun resolveComparator(kotlinTypeName: TypeName, javaType: TypeName): TypeName {
        var result = kotlinTypeName
        if (kotlinTypeName is ParameterizedTypeName) {
            // When the Kotlin type is a parameterized type, the raw type and type arguments are fixed.
            javaType as ParameterizedTypeName
            val rawType = if (kotlinTypeName.rawType == JAVA_COMPARATOR) {
                KOTLIN_COMPARATOR
            } else {
                kotlinTypeName.rawType
            }
            result = rawType.parameterizedBy(
                kotlinTypeName.typeArguments.mapIndexed { index, name ->
                    resolveComparator(name, javaType.typeArguments[index].toJTypeName().toKTypeName())
                }
            )
        } else if (kotlinTypeName is TypeVariableName && javaType is TypeVariableName) {
            // When dealing with type variables, the bounds are fixed.
            result = kotlinTypeName.copy(bounds = kotlinTypeName.bounds.mapIndexed { index, name ->
                resolveComparator(name, javaType.bounds[index].toJTypeName().toKTypeName())
            })
        } else if (javaType is ParameterizedTypeName && kotlinTypeName is ClassName) {
            // This is the situation when the Kotlin type is a raw type, and the Java type is a parameterized type.
            // Here, the type arugments have to be added to the Kotlin type.
            result = kotlinTypeName
                .parameterizedBy(
                    javaType.typeArguments.map {
                        resolveComparator(it.toJTypeName().toKTypeName(), it)
                    }
                )
        }
        return result
    }

}
