package io.aerisconsulting.catadioptre.test

import io.aerisconsulting.catadioptre.Testable

class ComparatorFailures {

    @Testable
    private fun <T : Comparator<*>> checkString(
        argument1: Comparator<String>?,
        argument2: Comparator<Map<Int, List<Comparator<Int>>>>
    ): List<Comparator<String>> {
        TODO()
    }

    @Testable
    private fun <T> checkUndefined(comparable: Comparator<T?>?) = Unit

    @Testable
    private fun returnComparator(): Map<Int, List<Comparator<Int>>> {
        TODO()
    }

}