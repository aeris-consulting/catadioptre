package io.aerisconsulting.catadioptre

open class ParentReflectionUtilsObject(
    private val inheritedValue: Int
) {

    protected fun returnInheritedValue() = inheritedValue

    private fun returnInheritedProvidedOrValue(default: Int? = inheritedValue): Int? = default

    private fun inheritedDivide(value: Number = 10, divider: Int) = value.toInt() / divider

    private fun inheritedDivideSum(divider: Int = 1, vararg values: Int) = values.sum() / divider

}

abstract class AbstractWrapper {
    abstract val value: String
}

abstract class AbstractOtherWrapper {
    abstract val value: String
}

class ReflectionUtilsObject(
    private val value: Int? = 123,
    inheritedValue: Int = 789
) : ParentReflectionUtilsObject(inheritedValue) {

    private var counter: Int = 0

    val visibleValue: Int?
        get() = value

    val visibleCounter: Int
        get() = counter

    val visibleInheritedValue: Int
        get() = returnInheritedValue()

    private fun returnValue() = value

    private fun returnProvidedOrValue(default: Int? = value): Int? = default

    private fun divide(value: Number = 10, divider: Int) = value.toInt() / divider

    private fun divideSum(divider: Int = 1, vararg values: Int?): Int {
        return values.filterNotNull().sum() / divider
    }

    private fun extractValue(wrapper: AbstractWrapper): String = wrapper.value

    private fun extractValue(wrapper: AbstractOtherWrapper): String = wrapper.value

    private fun throwException(): Nothing = throw IllegalArgumentException("This is the exception")

}

@Suppress("RedundantSuspendModifier")
open class SuspendedParentReflectionUtilsObject(
    private val inheritedValue: Int
) {

    protected suspend fun returnInheritedValue() = inheritedValue

    private suspend fun returnInheritedProvidedOrValue(default: Int? = inheritedValue): Int? = default

    private suspend fun inheritedDivide(value: Number = 10, divider: Int) = value.toInt() / divider

    private suspend fun inheritedDivideSum(divider: Int = 1, vararg values: Int) = values.sum() / divider

    private suspend fun throwExceptionSuspended(): Nothing = throw IllegalArgumentException("This is the exception")

}

@Suppress("RedundantSuspendModifier")
class SuspendedReflectionUtilsObject(
    private val value: Int? = 123,
    inheritedValue: Int = 789
) : SuspendedParentReflectionUtilsObject(inheritedValue) {

    private suspend fun returnValue() = value

    private suspend fun returnProvidedOrValue(default: Int? = value): Int? = default

    private suspend fun divide(value: Number = 10, divider: Int) = value.toInt() / divider

    private suspend fun divideSum(divider: Int = 1, vararg values: Int?): Int {
        return values.filterNotNull().sum() / divider
    }

}

@Suppress("RedundantSuspendModifier", "unused")
open class ParentMemberExtensionsObject(
    protected val factor: Int = 2
) {

    private fun Int.inheritedTimesFactor(): Int = this * factor

    private val String.inheritedLengthTimesFactor: Int
        get() = length * factor

}

@Suppress("RedundantSuspendModifier", "unused")
class MemberExtensionsObject : ParentMemberExtensionsObject() {

    private val storage = mutableMapOf<String, Int>()

    private fun String.repeatWithFactor(separator: String = "-"): String = List(factor) { this }.joinToString(separator)

    private fun Int.repeatWithFactor(separator: String = "-"): String = List(factor) { "$this" }.joinToString(separator)

    private fun String?.orDefault(): String = this ?: "default"

    private suspend fun Int.plusFactor(): Int = this + factor

    private fun Int.plusAll(vararg values: Int): Int = this + values.sum()

    private suspend fun Int.suspendedPlusAll(vararg values: Long): Long = this + values.sum()

    private fun timesFactor(value: Int): Int = value * factor

    private var String.stored: Int?
        get() = storage[this]
        set(value) {
            if (value == null) storage.remove(this) else storage[this] = value
        }

    private val String.lengthTimesFactor: Int
        get() = length * factor

}

@Suppress("unused", "RedundantSuspendModifier")
object SingletonWithInvisibleMembers {

    private var value: String? = "initial"

    private val constant: Int = 42

    private fun twice(input: Int): Int = input * 2

    private suspend fun suspendedTwice(input: Int): Int = input * 2

}

@Suppress("unused")
class ClassWithInvisibleCompanionMembers {

    companion object {

        private var value: String? = "companion"

        private fun twice(input: Int): Int = input * 2

    }
}
