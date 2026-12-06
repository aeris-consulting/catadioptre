package io.aerisconsulting.catadioptre.test

import io.aerisconsulting.catadioptre.Testable

@Suppress("kotlin:S1144", "kotlin:S1172")
class WithGeneric {

    @Testable
    private fun filterMap(values: Map<String, Converted>): Map<String, Converted> {
        return values
    }

    @Testable
    private fun processGenericStar(spec: Specification<*, Any?, *>): String = "any"

    @Testable
    private fun processGenericReferencingItself(spec: Specification<Any?, Any?, out Specification<Any?, Any?, *>>) =
        Unit
}

interface Converted

interface Specification<INPUT, OUTPUT, SELF : Specification<INPUT, OUTPUT, SELF>>