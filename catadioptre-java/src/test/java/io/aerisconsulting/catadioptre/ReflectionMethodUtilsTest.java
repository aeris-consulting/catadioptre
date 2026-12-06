package io.aerisconsulting.catadioptre;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class ReflectionMethodUtilsTest {

	@Test
	void shouldExecuteAPrivateMethodWithoutArgument()
			throws InvocationTargetException, NoSuchMethodException, IllegalAccessException {
		// given
		final ReflectionUtilsObject object = new ReflectionUtilsObject();

		// when
		int result = ReflectionMethodUtils.executeInvisible(object, "returnValue");

		// then
		Assertions.assertEquals(123, result);
	}

	@Test
	void shouldExecuteAPrivateMethodWithArguments()
			throws InvocationTargetException, NoSuchMethodException, IllegalAccessException {
		// given
		final ReflectionUtilsObject object = new ReflectionUtilsObject();

		// when
		double result = ReflectionMethodUtils.executeInvisible(object, "divide", 10, 2);

		// then
		Assertions.assertEquals(5.0, result);
	}

	@Test
	void shouldExecuteAPrivateMethodWithVariableArguments()
			throws InvocationTargetException, NoSuchMethodException, IllegalAccessException {
		// given
		final ReflectionUtilsObject object = new ReflectionUtilsObject();

		// when
		double result = ReflectionMethodUtils.executeInvisible(object, "divideSum", 2,
				Argument.ofVarargs(Integer.class, 1, 3, 6));

		// then
		Assertions.assertEquals(5.0, result);
	}

	@Test
	void shouldExecuteAPrivateMethodWithCloseSignature()
			throws InvocationTargetException, NoSuchMethodException, IllegalAccessException {
		// given
		final ReflectionUtilsObject object = new ReflectionUtilsObject();
		final List<Integer> values = new ArrayList<>();
		values.add(1);
		values.add(3);
		values.add(6);

		// when
		double result = ReflectionMethodUtils.executeInvisible(object, "divideSum", 2, values);

		// then
		Assertions.assertEquals(5.0, result);
	}

	@Test
	void shouldExecuteAPrivateMethodWithCloseSignatureFromParentWithVariableArguments()
			throws InvocationTargetException, NoSuchMethodException, IllegalAccessException {
		// given
		final ReflectionUtilsObject object = new ReflectionUtilsObject();

		// when
		double result = ReflectionMethodUtils.executeInvisible(object, "divideSum", 2.5,
				Argument.ofVarargs(Number.class, 1, 3, 6));

		// then
		Assertions.assertEquals(4.0, result);
	}

	@Test
	void shouldExecuteAnInheritedMethodWithoutArgument()
			throws InvocationTargetException, NoSuchMethodException, IllegalAccessException {
		// given
		final ReflectionUtilsObject object = new ReflectionUtilsObject();

		// when
		int result = ReflectionMethodUtils.executeInvisible(object, "returnInheritedValue");

		// then
		Assertions.assertEquals(789, result);
	}

	@Test
	void shouldExecuteAInheritedMethodWithArguments()
			throws InvocationTargetException, NoSuchMethodException, IllegalAccessException {
		// given
		final ReflectionUtilsObject object = new ReflectionUtilsObject();

		// when
		double result = ReflectionMethodUtils.executeInvisible(object, "inheritedDivide", 10, 2);

		// then
		Assertions.assertEquals(5.0, result);
	}

	@Test
	void shouldExecuteAInheritedMethodWithVariableArguments()
			throws InvocationTargetException, NoSuchMethodException, IllegalAccessException {
		// given
		final ReflectionUtilsObject object = new ReflectionUtilsObject();

		// when
		double result = ReflectionMethodUtils.executeInvisible(object, "inheritedDivideSum", 2,
				Argument.ofVarargs(Integer.class, 1, 3, 6));

		// then
		Assertions.assertEquals(5.0, result);
	}

	@Test
	void shouldThrowOriginalCauseOfException()
			throws InvocationTargetException, NoSuchMethodException, IllegalAccessException {
		// given
		final ReflectionUtilsObject object = new ReflectionUtilsObject();

		// when
		Throwable cause = Assertions.assertThrows(CatadioptreOriginalCauseException.class, () ->
				ReflectionMethodUtils.executeInvisible(object, "throwException")
		);

		Assertions.assertEquals(IllegalArgumentException.class, cause.getCause().getClass());
		Assertions.assertEquals("This is the exception", cause.getCause().getMessage());
	}

	@Test
	void shouldExecuteMethodWhenTheArgumentIsAMockOfAnAbstractClassAndTwoCandidateMethods() {
		// given
		final ReflectionUtilsObject object = new ReflectionUtilsObject();
		final AbstractWrapper mock = Mockito.mock(AbstractWrapper.class);
		Mockito.when(mock.getValue()).thenReturn("the value");

		// when
		String result = ReflectionMethodUtils.executeInvisible(object, "extractValue", mock);

		// then
		Assertions.assertEquals("the value", result);
	}

	@Test
	void shouldExecuteAnInheritedPrivateStaticMethod() {
		// when
		int result = ReflectionMethodUtils.executeInvisibleStatic(ReflectionUtilsObject.class, "staticMultiply", 6, 7);

		// then
		Assertions.assertEquals(42, result);
	}

	@Test
	void shouldExecuteAMethodWithANullArgumentOfAKnownType() {
		final ReflectionUtilsObject object = new ReflectionUtilsObject();

		final String result = ReflectionMethodUtils.executeInvisible(object, "describe", Argument.ofNull(Object.class));

		Assertions.assertEquals("null", result);
	}

	@Test
	void shouldRefuseANullArgumentWithoutType() {
		final ReflectionUtilsObject object = new ReflectionUtilsObject();

		final IllegalArgumentException exception = Assertions.assertThrows(IllegalArgumentException.class,
				() -> ReflectionMethodUtils.executeInvisible(object, "describe", (Object) null));

		Assertions.assertTrue(exception.getMessage().contains("Argument.ofNull"), exception.getMessage());
	}

	@Test
	void shouldFailWhenNoMethodMatchesTheNameAndArguments() {
		final ReflectionUtilsObject object = new ReflectionUtilsObject();

		final CatadioptreException unknownName = Assertions.assertThrows(CatadioptreException.class,
				() -> ReflectionMethodUtils.executeInvisible(object, "unknown"));
		final CatadioptreException wrongArguments = Assertions.assertThrows(CatadioptreException.class,
				() -> ReflectionMethodUtils.executeInvisible(object, "describe", 1, 2));

		Assertions.assertInstanceOf(NoSuchMethodException.class, unknownName.getCause());
		Assertions.assertTrue(unknownName.getCause().getMessage().startsWith("Method unknown "));
		Assertions.assertInstanceOf(NoSuchMethodException.class, wrongArguments.getCause());
	}

	@Test
	void shouldSelectTheOverloadMatchingTheArgumentTypes() {
		final ReflectionUtilsObject object = new ReflectionUtilsObject();

		final double result = ReflectionMethodUtils.executeInvisible(object, "divideSum", 2, List.of(2, 4, 6));

		Assertions.assertEquals(6.0, result);
	}
}
