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
package io.aerisconsulting.catadioptre.java;

import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.TypeElement;

/**
 * Identifies the language of the annotated elements, so that each one is processed by the processor of its language
 * only: KAPT presents the Java sources and the Java stubs of the Kotlin sources to all the annotation processors.
 *
 * @author Eric Jessé
 */
public final class SourceLanguage {

    private static final String KOTLIN_METADATA = "kotlin.Metadata";

    private SourceLanguage() {
    }

    /**
     * Specifies whether {@code element} is declared in Kotlin, the Kotlin compiler marking each class with
     * {@code kotlin.Metadata}.
     *
     * @param element the element to verify
     * @return {@code true} when the element belongs to a Kotlin class
     */
    public static boolean isKotlin(final Element element) {
        for (Element current = element; current != null && current.getKind() != ElementKind.PACKAGE;
             current = current.getEnclosingElement()) {
            if (current instanceof TypeElement && current.getAnnotationMirrors().stream()
                    .anyMatch(mirror -> ((TypeElement) mirror.getAnnotationType().asElement()).getQualifiedName()
                            .contentEquals(KOTLIN_METADATA))) {
                return true;
            }
        }
        return false;
    }
}
