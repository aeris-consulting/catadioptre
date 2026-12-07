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
package io.aerisconsulting.catadioptre.java;

import com.squareup.javapoet.*;
import com.squareup.javapoet.TypeSpec.Builder;
import io.aerisconsulting.catadioptre.ReflectionFieldUtils;
import io.aerisconsulting.catadioptre.ReflectionMethodUtils;
import io.aerisconsulting.catadioptre.Testable;
import io.aerisconsulting.catadioptre.graalvm.ReflectionMetadata;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;
import javax.tools.Diagnostic;
import javax.tools.Diagnostic.Kind;
import javax.tools.JavaFileObject;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * Processor that generates source code to provide indirect access to private fields and methods.
 *
 * @author Eric Jessé
 */
@SupportedAnnotationTypes("io.aerisconsulting.catadioptre.Testable")
public class JavaTestableProcessor extends AbstractProcessor {

    private static final String INSTANCE_PARAM_TYPE = "INSTANCE";

    private Elements elementUtils;

    private File generatedDir;

    private JavaSpecificationUtils specificationUtils;

    @Override
    public SourceVersion getSupportedSourceVersion() {
        // The processor only relies on the language model, which remains compatible across the Java versions.
        // Supporting the latest version of the running compiler avoids warnings with the most recent JDKs.
        return SourceVersion.latestSupported();
    }

    @Override
    public synchronized void init(final ProcessingEnvironment processingEnv) {
        super.init(processingEnv);
        elementUtils = processingEnv.getElementUtils();
        specificationUtils = new JavaSpecificationUtils();

        try {
            // Finds out the folder where generated sources are written.
            final JavaFileObject builderFile = processingEnv.getFiler().createSourceFile("CatadioptreLocationTest");
            generatedDir = new File(new File(builderFile.getName()).getParentFile().getParentFile(), "catadioptre");
            builderFile.openWriter().close();
            builderFile.delete();
            generatedDir.mkdirs();
        } catch (IOException e) {
            processingEnv.getMessager()
                    .printMessage(Kind.ERROR, "[Catadioptre] Could not detect the generation folder: " + e.getMessage());
        }
    }

    @Override
    public boolean process(final Set<? extends TypeElement> annotations, final RoundEnvironment roundEnv) {
        // The Kotlin elements, seen as Java stubs with KAPT, are processed by the Kotlin processor.
        final List<Element> annotatedElements = roundEnv.getElementsAnnotatedWith(Testable.class).stream()
                .filter(element -> !SourceLanguage.isKotlin(element))
                .collect(Collectors.toList());
        if (annotatedElements.isEmpty() || generatedDir == null) {
            return false;
        }

        // Groups the annotated elements by declaring class.
        final Map<TypeElement, Set<Element>> annotatedElementsByDeclaringType = new HashMap<>();
        annotatedElements.forEach(element -> {
            if (element.getKind() == ElementKind.METHOD || element.getKind() == ElementKind.FIELD) {
                annotatedElementsByDeclaringType
                        .computeIfAbsent((TypeElement) element.getEnclosingElement(), k -> new HashSet<>())
                        .add(element);
            } else {
                processingEnv.getMessager().printMessage(Kind.WARNING,
                        "[Catadioptre] No proxy could be generated for " + describe(element)
                                + ", because only the fields and methods are supported",
                        element);
            }
        });

        annotatedElementsByDeclaringType.forEach(this::generateProxyMethods);
        // The annotation is not claimed, so that the Kotlin processor also receives it.
        return false;
    }

    /**
     * Concatenates the simple names of {@code type} and its enclosing types, from the outermost one, so that the
     * proxies of nested classes do not conflict with the ones of the classes of the package.
     */
    private static String simpleNames(final TypeElement type) {
        final StringBuilder names = new StringBuilder();
        Element element = type;
        while (element instanceof TypeElement) {
            names.insert(0, element.getSimpleName());
            element = element.getEnclosingElement();
        }
        return names.toString();
    }

    /**
     * Describes the annotated {@code element} in the messages to the user.
     */
    private static String describe(final Element element) {
        if (element.getKind() == ElementKind.CONSTRUCTOR) {
            return "the constructor of " + ((TypeElement) element.getEnclosingElement()).getQualifiedName();
        }
        return element instanceof TypeElement ? ((TypeElement) element).getQualifiedName().toString()
                : element.toString();
    }

    /**
     * Generates all the proxy methods for the annotated members of the class.
     *
     * @param declaringType the class declaring the members to proxy
     * @param elements      the annotated elements
     */
    private void generateProxyMethods(final TypeElement declaringType, final Set<Element> elements) {
        final String packageName = elementUtils.getPackageOf(declaringType).toString();
        final String testableClassName = "Testable" + simpleNames(declaringType);
        final Builder testableTypeSpec = TypeSpec.classBuilder(testableClassName);
        testableTypeSpec.addMethod(MethodSpec.constructorBuilder().addModifiers(Modifier.PRIVATE).build());

        // Declares the members accessed by reflection, to run the tests in a native image.
        final ReflectionMetadata reflectionMetadata = new ReflectionMetadata();
        final String declaringTypeName = elementUtils.getBinaryName(declaringType).toString();

        final AtomicBoolean generateFile = new AtomicBoolean();
        elements.forEach(element -> {
            if (element instanceof ExecutableElement) {
                final ExecutableElement methodElement = (ExecutableElement) element;
                if (JavaVisibilityUtils.canBePublic(methodElement)) {
                    generateFile.set(true);
                    addTestableMethod(testableTypeSpec, declaringType, methodElement, Modifier.PUBLIC);
                    reflectionMetadata.type(declaringTypeName).method(methodElement.getSimpleName().toString(),
                            methodElement.getParameters().stream().map(p -> binaryName(p.asType()))
                                    .collect(Collectors.toList()));
                } else {
                    final String methodSignature = declaringType.getQualifiedName() + "." + methodElement;
                    processingEnv.getMessager().printMessage(
                            Diagnostic.Kind.WARNING,
                            "[Catadioptre] No proxy could be generated for the method " + methodSignature
                                    + ", because its class or one of the types it uses is private",
                            methodElement
                    );
                }
            } else if (element instanceof VariableElement) {
                final VariableElement variableElement = (VariableElement) element;
                if (JavaVisibilityUtils.canBePublic(variableElement)) {
                    generateFile.set(true);
                    addTestableField(testableTypeSpec, declaringType, variableElement, Modifier.PUBLIC);
                    reflectionMetadata.type(declaringTypeName).field(variableElement.getSimpleName().toString());
                } else {
                    final String fieldSignature =
                            declaringType.getQualifiedName() + "." + variableElement.getSimpleName();
                    processingEnv.getMessager().printMessage(
                            Diagnostic.Kind.WARNING,
                            "[Catadioptre] No proxy could be generated for the field " + fieldSignature
                                    + ", because its class or its type is private",
                            variableElement
                    );
                }
            }
        });

        // Then writes the content of the generated class to the file.
        if (generateFile.get()) {
            try {
                final JavaFile testableClassFile = JavaFile.builder(packageName, testableTypeSpec.build()).build();
                testableClassFile.writeTo(generatedDir);
                reflectionMetadata.writeTo(ReflectionMetadata.resourcesDirectoryOf(generatedDir), declaringTypeName);
            } catch (IOException | UncheckedIOException e) {
                processingEnv.getMessager()
                        .printMessage(Kind.ERROR,
                                "[Catadioptre] Could not generate the testable source for class " + packageName + "."
                                        + declaringType.getSimpleName().toString() + ": " + e.getMessage());
            }
        }
    }

    /**
     * Determines the binary name of the erasure of {@code type}, as expected in the GraalVM reachability metadata.
     */
    private String binaryName(final TypeMirror type) {
        final TypeMirror erasure = processingEnv.getTypeUtils().erasure(type);
        if (erasure.getKind() == TypeKind.ARRAY) {
            return binaryName(((ArrayType) erasure).getComponentType()) + "[]";
        } else if (erasure.getKind() == TypeKind.DECLARED) {
            return elementUtils.getBinaryName((TypeElement) ((DeclaredType) erasure).asElement()).toString();
        }
        return erasure.toString();
    }

    /**
     * Builds all the proxy methods to access to a field.
     *
     * @param typeSpecBuilder the builder for the class declaring the proxy method
     * @param declaringType   the class declaring the annotated field
     * @param element         the field to access behind the proxy method
     * @param visibility      the visibility of the proxy method
     */
    private void addTestableField(final TypeSpec.Builder typeSpecBuilder, final TypeElement declaringType,
                                  final VariableElement element, final Modifier visibility) {
        final Testable annotation = element.getAnnotation(Testable.class);
        // A static final field cannot be written by reflection.
        final boolean writable = !isStatic(element) || !element.getModifiers().contains(Modifier.FINAL);

        if (annotation.getter()) {
            buildGetterMethod(typeSpecBuilder, declaringType, element, visibility);
        }
        if (annotation.setter() && writable) {
            buildSetterMethod(typeSpecBuilder, declaringType, element, visibility);
        }
        if (annotation.clearer() && writable) {
            buildClearerMethod(typeSpecBuilder, declaringType, element, visibility);
        }
    }

    /**
     * Builds a proxy method to read the content of a field using reflection.
     *
     * @param typeSpecBuilder the builder for the class declaring the proxy method
     * @param declaringType   the class declaring the annotated field
     * @param element         the field to access behind the proxy method
     * @param visibility      the visibility of the proxy method
     */
    private void buildGetterMethod(final Builder typeSpecBuilder, final TypeElement declaringType,
                                   final VariableElement element, final Modifier visibility) {
        final MethodSpec.Builder methodBuilder = prepareProxyMethod(declaringType,
                MethodSpec.methodBuilder(element.getSimpleName().toString()), visibility, false, isStatic(element))
                .returns(TypeName.get(element.asType()));
        if (isStatic(element)) {
            methodBuilder.addStatement("return $T.getStaticField($T.class, $S)",
                    ClassName.get(ReflectionFieldUtils.class), ClassName.get(declaringType), element.getSimpleName());
        } else {
            methodBuilder.addStatement("return $T.getField(instance, $S)", ClassName.get(ReflectionFieldUtils.class),
                    element.getSimpleName());
        }
        typeSpecBuilder.addMethod(methodBuilder.build());
    }

    /**
     * Builds a proxy method to write the content of a field using reflection.
     *
     * @param typeSpecBuilder the builder for the class declaring the proxy method
     * @param declaringType   the class declaring the annotated field
     * @param element         the field to access behind the proxy method
     * @param visibility      the visibility of the proxy method
     */
    private void buildSetterMethod(final Builder typeSpecBuilder, final TypeElement declaringType,
                                   final VariableElement element, final Modifier visibility) {
        final MethodSpec.Builder methodBuilder = prepareProxyMethod(declaringType,
                MethodSpec.methodBuilder(element.getSimpleName().toString()), visibility, true, isStatic(element))
                .addParameter(TypeName.get(element.asType()), "value");
        if (isStatic(element)) {
            methodBuilder.addStatement("$T.setStaticField($T.class, $S, value)",
                    ClassName.get(ReflectionFieldUtils.class), ClassName.get(declaringType), element.getSimpleName());
        } else {
            methodBuilder.addStatement("$T.setField(instance, $S, value)", ClassName.get(ReflectionFieldUtils.class),
                            element.getSimpleName())
                    .addStatement("return instance");
        }
        typeSpecBuilder.addMethod(methodBuilder.build());
    }

    /**
     * Builds a proxy method to set the content of a field to null using reflection.
     *
     * @param typeSpecBuilder the builder for the class declaring the proxy method
     * @param declaringType   the class declaring the annotated field
     * @param element         the field to access behind the proxy method
     * @param visibility      the visibility of the proxy method
     */
    private void buildClearerMethod(final Builder typeSpecBuilder, final TypeElement declaringType,
                                    final VariableElement element, final Modifier visibility) {
        final String capitalizedName = capitalize(element.getSimpleName().toString());
        final MethodSpec.Builder methodBuilder = prepareProxyMethod(declaringType,
                MethodSpec.methodBuilder("clear" + capitalizedName), visibility, true, isStatic(element));
        if (isStatic(element)) {
            methodBuilder.addStatement("$T.clearStaticField($T.class, $S)",
                    ClassName.get(ReflectionFieldUtils.class), ClassName.get(declaringType), element.getSimpleName());
        } else {
            methodBuilder.addStatement("$T.clearField(instance, $S)", ClassName.get(ReflectionFieldUtils.class),
                            element.getSimpleName())
                    .addStatement("return instance");
        }
        typeSpecBuilder.addMethod(methodBuilder.build());
    }

    private String capitalize(final String value) {
        final char[] chars = value.toCharArray();
        chars[0] = Character.toUpperCase(chars[0]);
        return new String(chars);
    }

    /**
     * Builds a proxy method to execute another method using reflection.
     *
     * @param typeSpecBuilder the builder for the class declaring the proxy method
     * @param declaringType   the class declaring the annotated method
     * @param element         the method to access behind the proxy method
     * @param visibility      the visibility of the proxy method
     */
    private void addTestableMethod(final TypeSpec.Builder typeSpecBuilder, final TypeElement declaringType,
                                   final ExecutableElement element, final Modifier visibility) {
        final MethodSpec.Builder methodBuilder = prepareProxyMethod(declaringType,
                MethodSpec.methodBuilder(element.getSimpleName().toString()), visibility, false, isStatic(element))
                .returns(TypeName.get(element.getReturnType()));
        element.getTypeParameters().forEach(e -> methodBuilder.addTypeVariable(TypeVariableName.get(e)));
        element.getParameters().forEach(p -> methodBuilder.addParameter(
                ParameterSpec.builder(TypeName.get(p.asType()), p.getSimpleName().toString()).build()));
        String params = element.getParameters().stream().map(p -> p.getSimpleName().toString())
                .collect(Collectors.joining(","));
        if (element.getParameters().size() == 1 && element.getParameters().get(0).asType().getKind() == TypeKind.ARRAY) {
            // A single array would be spread as the variable arguments of the reflection utils, instead of being
            // passed as one argument.
            params = "(Object) " + params;
        }
        if (!params.isEmpty()) {
            params = ", " + params;
        }
        final String returnStatement;
        if (element.getReturnType().getKind() == TypeKind.VOID) {
            returnStatement = "";
        } else {
            returnStatement = "return ";
        }
        if (isStatic(element)) {
            methodBuilder.addStatement(returnStatement + "$T.executeInvisibleStatic($T.class, $S" + params + ")",
                    ClassName.get(ReflectionMethodUtils.class), ClassName.get(declaringType),
                    element.getSimpleName().toString());
        } else {
            methodBuilder.addStatement(returnStatement + "$T.executeInvisible(instance, $S" + params + ")",
                    ClassName.get(ReflectionMethodUtils.class),
                    element.getSimpleName().toString());
        }
        typeSpecBuilder.addMethod(methodBuilder.build());
    }

    /**
     * Generally configures the proxy method.
     *
     * @param declaringType       the class declaring the field or method to proxy
     * @param methodBuilder       the builder for the proxy method to complete
     * @param visibility          the visibility of the proxy method
     * @param returnsInstanceType specifies if the returned type is the same as declaringType.
     * @param staticMember        specifies if the proxied member is static, then the proxy has no instance parameter
     *                            and returns nothing instead of the instance.
     */
    private MethodSpec.Builder prepareProxyMethod(final TypeElement declaringType,
                                                  final MethodSpec.Builder methodBuilder, final Modifier visibility,
                                                  final boolean returnsInstanceType, final boolean staticMember) {
        methodBuilder.addModifiers(Modifier.STATIC);
        if (!staticMember) {
            methodBuilder
                    .addTypeVariable(
                            TypeVariableName.get(INSTANCE_PARAM_TYPE, specificationUtils.createTypeName(declaringType)))
                    .addParameter(TypeVariableName.get(INSTANCE_PARAM_TYPE), "instance");
            // The type variables of the class cannot be used by the static members.
            declaringType.getTypeParameters().forEach(e -> methodBuilder.addTypeVariable(TypeVariableName.get(e)));
        }
        if (visibility != null) {
            methodBuilder.addModifiers(visibility);
        }
        if (returnsInstanceType && !staticMember) {
            methodBuilder.returns(TypeVariableName.get(INSTANCE_PARAM_TYPE));
        }
        return methodBuilder;
    }

    private static boolean isStatic(final Element element) {
        return element.getModifiers().contains(Modifier.STATIC);
    }
}
