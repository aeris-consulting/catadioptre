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
package io.aerisconsulting.catadioptre;

import static java.lang.annotation.RetentionPolicy.SOURCE;

import java.lang.annotation.Retention;

/**
 * Marks a private or protected member, in Java or Kotlin, to generate the proxies accessing it in the tests.
 *
 * <p>The proxies match the language of the annotated member: static methods for the Java fields and methods,
 * extension functions for the Kotlin properties and functions. Other annotated elements are ignored with a warning.</p>
 *
 * <p>The annotation declares no target on purpose: Kotlin then applies it to the property itself rather than to its
 * backing field, which the properties without backing field do not have.</p>
 *
 * @author Eric Jessé
 */
@Retention(SOURCE)
public @interface Testable {

	/**
	 * When the annotated element is a field or a property, generates the getter when set to true.
	 */
	boolean getter() default true;

	/**
	 * When the annotated element is a field or a property, generates the setter when set to true.
	 */
	boolean setter() default true;

	/**
	 * When the annotated element is a field or a property, generates the clear function when set to true and the type is
	 * nullable.
	 */
	boolean clearer() default true;

}
