/*
 * Copyright 2015-2026 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * https://www.eclipse.org/legal/epl-v20.html
 */

package org.junit.platform.commons.util;

import static kotlin.jvm.JvmClassMappingKt.getJavaClass;
import static kotlin.jvm.JvmClassMappingKt.getKotlinClass;
import static kotlin.reflect.full.KCallables.callSuspendBy;
import static kotlin.reflect.jvm.KCallablesJvm.isAccessible;
import static kotlin.reflect.jvm.KCallablesJvm.setAccessible;
import static kotlin.reflect.jvm.KTypesJvm.getJvmErasure;
import static kotlin.reflect.jvm.ReflectJvmMapping.getJavaType;
import static kotlinx.coroutines.BuildersKt.runBlocking;
import static org.junit.platform.commons.util.CollectionUtils.getOnlyElement;
import static org.junit.platform.commons.util.ExceptionUtils.throwAsUncheckedException;
import static org.junit.platform.commons.util.ReflectionUtils.EMPTY_CLASS_ARRAY;
import static org.junit.platform.commons.util.ReflectionUtils.getUnderlyingCause;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.junit.platform.commons.JUnitException;

import kotlin.Unit;
import kotlin.coroutines.EmptyCoroutineContext;
import kotlin.reflect.KCallable;
import kotlin.reflect.KFunction;
import kotlin.reflect.KParameter;
import kotlin.reflect.KProperty;
import kotlin.reflect.jvm.ReflectJvmMapping;

/**
 * Internal Kotlin-specific reflection utilities that depend on kotlin-reflect.
 *
 * @since 6.0.0
 * @see KotlinReflectionUtils
 */
class KotlinReflectJvmUtils {

	@SuppressWarnings("NullAway") // From enabling JSpecifyExperimental
	static Class<?> getReturnType(Method method) {
		var returnType = getJavaClass(getJvmErasure(getKotlinFunction(method).getReturnType()));
		if (Unit.class.equals(returnType)) {
			return void.class;
		}
		return returnType;
	}

	static Type getGenericReturnType(Method method) {
		return getJavaType(getKotlinFunction(method).getReturnType());
	}

	@SuppressWarnings("NullAway") // From enabling JSpecifyExperimental
	static Parameter[] getParameters(Method method) {
		var parameterCount = method.getParameterCount();
		if (parameterCount == 1) {
			return new Parameter[0];
		}
		return Arrays.copyOf(method.getParameters(), parameterCount - 1);
	}

	static Class<?>[] getParameterTypes(Method method) {
		var parameterCount = method.getParameterCount();
		if (parameterCount == 1) {
			return EMPTY_CLASS_ARRAY;
		}
		return Arrays.stream(method.getParameterTypes()).limit(parameterCount - 1).toArray(Class<?>[]::new);
	}

	static @Nullable Object invokeKotlinFunction(Method method, @Nullable Object target, @Nullable Object[] args) {
		try {
			return invokeKotlinFunction(getKotlinFunction(method), target, args);
		}
		catch (InterruptedException e) {
			throw throwAsUncheckedException(e);
		}
	}

	static <T> T invokeKotlinConstructor(Constructor<T> constructor, @Nullable Object[] args) {
		try {
			return invokeKotlinFunction(getKotlinFunction(constructor), null, args);
		}
		catch (InterruptedException e) {
			throw throwAsUncheckedException(e);
		}
	}

	private static <T extends @Nullable Object> T invokeKotlinFunction(KFunction<T> function, @Nullable Object target,
			@Nullable Object[] args) throws InterruptedException {
		if (!isAccessible(function)) {
			setAccessible(function, true);
		}
		return function.callBy(toArgumentMap(target, args, function));
	}

	static @Nullable Object invokeKotlinSuspendingFunction(Method method, @Nullable Object target,
			@Nullable Object[] args) {
		try {
			return invokeKotlinSuspendingFunction(getKotlinFunction(method), target, args);
		}
		catch (InterruptedException e) {
			throw throwAsUncheckedException(e);
		}
	}

	private static <T extends @Nullable Object> T invokeKotlinSuspendingFunction(KFunction<T> function,
			@Nullable Object target, @Nullable Object[] args) throws InterruptedException {
		if (!isAccessible(function)) {
			setAccessible(function, true);
		}
		return runBlocking(EmptyCoroutineContext.INSTANCE, (__, continuation) -> {
			try {
				return callSuspendBy(function, toArgumentMap(target, args, function), continuation);
			}
			catch (Exception e) {
				throw throwAsUncheckedException(getUnderlyingCause(e));
			}
		});
	}

	private static Map<KParameter, @Nullable Object> toArgumentMap(@Nullable Object target, @Nullable Object[] args,
			KFunction<?> function) {
		Map<KParameter, @Nullable Object> arguments = new HashMap<>(args.length + 1);
		int index = 0;
		for (KParameter parameter : function.getParameters()) {
			switch (parameter.getKind()) {
				case INSTANCE -> arguments.put(parameter, target);
				case VALUE, EXTENSION_RECEIVER -> {
					arguments.put(parameter, args[index]);
					index++;
				}
				default -> throw new JUnitException("Unsupported parameter kind: " + parameter.getKind());
			}
		}
		return arguments;
	}

	private static KFunction<?> getKotlinFunction(Method method) {
		return Preconditions.notNull(ReflectJvmMapping.getKotlinFunction(method),
			() -> "Failed to get Kotlin function for method: " + method);
	}

	private static <T> KFunction<T> getKotlinFunction(Constructor<T> constructor) {
		return Preconditions.notNull(ReflectJvmMapping.getKotlinFunction(constructor),
			() -> "Failed to get Kotlin function for constructor: " + constructor);
	}

	static <T> KFunction<T> getKotlinConstructor(Class<T> clazz) {
		var constructors = getKotlinClass(clazz).getConstructors();
		Preconditions.condition(constructors.size() == 1,
			() -> "Class [%s] must declare a single constructor".formatted(clazz.getName()));
		return getOnlyElement(constructors);
	}

	static Optional<Type> getInlineValueType(Object value) {
		var kotlinClass = getKotlinClass(value.getClass());
		Preconditions.condition(kotlinClass.isValue(), "value must be a value class");
		return kotlinClass.getMembers().stream() //
				.filter(KProperty.class::isInstance) //
				// By definition value classes only have one property
				.findFirst() //
				.map(KCallable::getReturnType) //
				.map(ReflectJvmMapping::getJavaType);
	}

	private KotlinReflectJvmUtils() {
	}
}
