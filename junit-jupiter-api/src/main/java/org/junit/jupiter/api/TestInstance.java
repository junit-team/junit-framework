/*
 * Copyright 2015-2026 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * https://www.eclipse.org/legal/epl-v20.html
 */

package org.junit.jupiter.api;

import static org.apiguardian.api.API.Status.EXPERIMENTAL;
import static org.apiguardian.api.API.Status.MAINTAINED;
import static org.apiguardian.api.API.Status.STABLE;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.apiguardian.api.API;
import org.junit.jupiter.api.parallel.Execution;

/**
 * {@code @TestInstance} is a type-level annotation that is used to configure
 * the {@linkplain Lifecycle lifecycle} of test instances for the annotated
 * test class or test interface.
 *
 * <p>If {@code @TestInstance} is not explicitly declared on a test class or
 * on a test interface implemented by a test class, the lifecycle mode will
 * implicitly default to {@link Lifecycle#PER_METHOD PER_METHOD}. Note, however,
 * that an explicit lifecycle mode is <em>inherited</em> within a test class
 * hierarchy. In addition, the <em>default</em> lifecycle mode may be overridden
 * via the {@value Lifecycle#DEFAULT_LIFECYCLE_PROPERTY_NAME} <em>configuration
 * parameter</em> (or via
 * {@value Lifecycle#DEFAULT_CLASS_TEMPLATE_LIFECYCLE_PROPERTY_NAME} for
 * {@link ClassTemplate @ClassTemplate} classes) which can be supplied via the
 * {@code Launcher} API, build tools (e.g., Gradle and Maven), a JVM system
 * property, or the JUnit Platform configuration file (i.e., a file named
 * {@code junit-platform.properties} in the root of the class path). Consult the
 * User Guide for further information.
 *
 * <h2>Use Cases</h2>
 * <p>Setting the test instance lifecycle mode to {@link Lifecycle#PER_CLASS
 * PER_CLASS} enables the following features.
 * <ul>
 * <li>Shared test instance state between test methods in a given test class
 * as well as between non-static {@link BeforeAll @BeforeAll} and
 * {@link AfterAll @AfterAll} methods in the test class.</li>
 * <li>Declaration of non-static {@code @BeforeAll} and {@code @AfterAll} methods
 * in top-level or {@link Nested @Nested} test classes.</li>
 * <li>Declaration of {@code @BeforeAll} and {@code @AfterAll} on interface
 * {@code default} methods.</li>
 * <li>Simplified declaration of non-static {@code @BeforeAll} and {@code @AfterAll}
 * lifecycle methods as well as {@code @MethodSource} factory methods in test classes
 * implemented with the Kotlin programming language.</li>
 * </ul>
 *
 * <p>{@code @TestInstance} may also be used as a meta-annotation in order to
 * create a custom <em>composed annotation</em> that inherits the semantics
 * of {@code @TestInstance}.
 *
 * <h2>Parallel Execution</h2>
 * <p>Using the {@link Lifecycle#PER_CLASS PER_CLASS} lifecycle mode disables
 * parallel execution unless the test class or test method is annotated with
 * {@link Execution @Execution(CONCURRENT)}.
 *
 * <p>Using the {@link Lifecycle#PER_CLASS_INVOCATION PER_CLASS_INVOCATION}
 * lifecycle mode on a {@link ClassTemplate @ClassTemplate} allows different
 * invocations of the class template to run concurrently while disabling
 * parallel execution within each invocation unless the test class or test
 * method is annotated with {@link Execution @Execution(CONCURRENT)}.
 * Note that a {@link MethodOrderer} whose
 * {@linkplain MethodOrderer#getDefaultExecutionMode() default execution mode}
 * is {@code SAME_THREAD} also causes the invocations to run sequentially.
 *
 * @since 5.0
 * @see Nested @Nested
 * @see Execution @Execution
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@Documented
@API(status = STABLE, since = "5.0")
public @interface TestInstance {

	/**
	 * Enumeration of test instance lifecycle <em>modes</em>.
	 *
	 * @see #PER_METHOD
	 * @see #PER_CLASS
	 * @see #PER_CLASS_INVOCATION
	 */
	enum Lifecycle {

		/**
		 * When using this mode, a new test instance will be created once per
		 * test class or class template.
		 *
		 * <p>For {@link Nested @Nested}</p> test classes declared inside an
		 * enclosing {@link ClassTemplate @ClassTemplate}, an instance of the
		 * {@code @Nested} class will be created for each invocation of the
		 * {@code @ClassTemplate}.
		 *
		 * @see #PER_METHOD
		 * @see #PER_CLASS_INVOCATION
		 */
		PER_CLASS,

		/**
		 * When using this mode, a new test instance will be created for each
		 * test method, test factory method, or test template method.
		 *
		 * <p>This mode is analogous to the behavior found in JUnit versions 1
		 * through 4.
		 *
		 * @see #PER_CLASS
		 * @see #PER_CLASS_INVOCATION
		 */
		PER_METHOD,

		/**
		 * When using this mode, a new test instance will be created once per
		 * invocation of a {@link ClassTemplate @ClassTemplate}.
		 *
		 * <p>This mode is only allowed on {@link ClassTemplate @ClassTemplate}
		 * classes. Using it on a test class that is not annotated with
		 * {@code @ClassTemplate} results in a discovery error.
		 *
		 * @since 6.2
		 * @see #PER_CLASS
		 * @see #PER_METHOD
		 * @see ClassTemplate
		 */
		@API(status = EXPERIMENTAL, since = "6.2")
		PER_CLASS_INVOCATION;

		/**
		 * Default value for {@value #DEFAULT_LIFECYCLE_PROPERTY_NAME} is {@value}.
		 *
		 * @since 6.2
		 */
		@API(status = MAINTAINED, since = "6.2")
		public static final String DEFAULT_LIFECYCLE_PATTERN_DEFAULT = "per_method";

		/**
		 * Property name used to set the default test instance lifecycle mode:
		 * {@value}
		 *
		 * <h4>Supported Values</h4>
		 *
		 * <p>Supported values include {@link #PER_CLASS PER_CLASS} and
		 * {@link #PER_METHOD PER_METHOD}, ignoring case.
		 * {@link #PER_CLASS_INVOCATION PER_CLASS_INVOCATION} is not supported
		 * for this property; use
		 * {@link #DEFAULT_CLASS_TEMPLATE_LIFECYCLE_PROPERTY_NAME} instead.
		 *
		 * <p>If not specified, the default is {@value #DEFAULT_LIFECYCLE_PATTERN_DEFAULT} which corresponds to
		 * {@code @TestInstance(Lifecycle.PER_METHOD)}.
		 *
		 * @since 5.0
		 * @see org.junit.jupiter.api.TestInstance
		 * @see #DEFAULT_CLASS_TEMPLATE_LIFECYCLE_PROPERTY_NAME
		 */
		@API(status = STABLE, since = "5.9")
		public static final String DEFAULT_LIFECYCLE_PROPERTY_NAME = "junit.jupiter.testinstance.lifecycle.default";

		/**
		 * Property name used to set the default test instance lifecycle mode for
		 * {@link ClassTemplate @ClassTemplate} classes: {@value}
		 *
		 * <h4>Supported Values</h4>
		 *
		 * <p>Supported values include names of enum constants defined in
		 * {@link org.junit.jupiter.api.TestInstance.Lifecycle}, ignoring case.
		 *
		 * <p>If not specified, it will be resolved into the same value as
		 * {@link #DEFAULT_LIFECYCLE_PROPERTY_NAME}.
		 *
		 * @since 6.2
		 * @see org.junit.jupiter.api.TestInstance
		 * @see #DEFAULT_LIFECYCLE_PROPERTY_NAME
		 */
		@API(status = EXPERIMENTAL, since = "6.2")
		public static final String DEFAULT_CLASS_TEMPLATE_LIFECYCLE_PROPERTY_NAME = "junit.jupiter.testinstance.lifecycle.classtemplate.default";

	}

	/**
	 * The test instance lifecycle <em>mode</em> to use.
	 */
	Lifecycle value();

}
