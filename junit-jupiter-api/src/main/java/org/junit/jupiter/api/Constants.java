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
import static org.apiguardian.api.API.Status.INTERNAL;
import static org.apiguardian.api.API.Status.MAINTAINED;
import static org.apiguardian.api.API.Status.STABLE;
import static org.junit.platform.configuration.api.ConfigurationParameter.Value;

import java.math.BigDecimal;

import org.apiguardian.api.API;
import org.junit.jupiter.api.TestInstance.Lifecycle;
import org.junit.jupiter.api.extension.PreInterruptCallback;
import org.junit.jupiter.api.extension.TestInstantiationAwareExtension.ExtensionContextScope;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.io.TempDirDeletionStrategy;
import org.junit.jupiter.api.io.TempDirFactory;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.platform.configuration.api.ConfigurationParameter;
import org.junit.platform.configuration.api.ConfigurationParameter.Hint;
import org.junit.platform.configuration.api.ConfigurationParameter.Hints;
import org.junit.platform.configuration.api.ConfigurationParameterGroup;
import org.junit.platform.engine.support.hierarchical.DefaultParallelExecutionConfigurationStrategy;
import org.junit.platform.engine.support.hierarchical.ParallelExecutionConfigurationStrategy;
import org.junit.platform.engine.support.hierarchical.ParallelHierarchicalTestExecutorServiceFactory;
import org.junit.platform.engine.support.hierarchical.ParallelHierarchicalTestExecutorServiceFactory.ParallelExecutorServiceType;

/**
 * Collection of configuration constants for the Jupiter test engine.
 *
 * @since 6.1
 * @see <a href="https://docs.junit.org/current/running-tests/configuration-parameters.html">User Guide</a>
 * section about configuration parameters
 */
@API(status = STABLE, since = "6.1")
@ConfigurationParameterGroup("junit.jupiter")
public final class Constants {

	/**
	 * Default value for {@value #EXTENSIONS_AUTODETECTION_INCLUDE_PROPERTY_NAME} is {@value}.
	 *
	 * @since 6.2
	 */
	@API(status = MAINTAINED, since = "6.2")
	public static final String INCLUDE_ALL_EXTENSIONS_PATTERN = "*";

	/**
	 * Property name used to include patterns for auto-detecting extensions: {@value}
	 *
	 * <h4>Pattern Matching Syntax</h4>
	 *
	 * <p>If the property value consists solely of an asterisk ({@code *}), all
	 * extensions will be included. Otherwise, the property value will be treated
	 * as a comma-separated list of patterns where each individual pattern will be
	 * matched against the fully qualified class name (<em>FQCN</em>) of each extension.
	 * Any dot ({@code .}) in a pattern will match against a dot ({@code .})
	 * or a dollar sign ({@code $}) in a FQCN. Any asterisk ({@code *}) will match
	 * against one or more characters in a FQCN. All other characters in a pattern
	 * will be matched one-to-one against a FQCN.
	 *
	 * <h4>Examples</h4>
	 *
	 * <ul>
	 * <li>{@code *}: includes all extensions.
	 * <li>{@code org.junit.*}: includes every extension under the {@code org.junit}
	 * base package and any of its subpackages.
	 * <li>{@code *.MyExtension}: includes every extension whose simple class name is
	 * exactly {@code MyExtension}.
	 * <li>{@code *System*}: includes every extension whose FQCN contains
	 * {@code System}.
	 * <li>{@code *System*, *Dev*}: includes every extension whose FQCN contains
	 * {@code System} or {@code Dev}.
	 * <li>{@code org.example.MyExtension, org.example.TheirExtension}: includes
	 * extensions whose FQCN is exactly {@code org.example.MyExtension} or
	 * {@code org.example.TheirExtension}.
	 * </ul>
	 *
	 * <p>Note: A class that matches both an inclusion and exclusion pattern will be excluded.
	 */
	@ConfigurationParameter(defaultValue = @Value(stringValue = INCLUDE_ALL_EXTENSIONS_PATTERN))
	public static final String EXTENSIONS_AUTODETECTION_INCLUDE_PROPERTY_NAME = "junit.jupiter.extensions.autodetection.include";

	/**
	 * Property name used to exclude patterns for auto-detecting extensions: {@value}
	 *
	 * <h4>Pattern Matching Syntax</h4>
	 *
	 * <p>If the property value consists solely of an asterisk ({@code *}), all
	 * extensions will be excluded. Otherwise, the property value will be treated
	 * as a comma-separated list of patterns where each individual pattern will be
	 * matched against the fully qualified class name (<em>FQCN</em>) of each extension.
	 * Any dot ({@code .}) in a pattern will match against a dot ({@code .})
	 * or a dollar sign ({@code $}) in a FQCN. Any asterisk ({@code *}) will match
	 * against one or more characters in a FQCN. All other characters in a pattern
	 * will be matched one-to-one against a FQCN.
	 *
	 * <h4>Examples</h4>
	 *
	 * <ul>
	 * <li>{@code *}: excludes all extensions.
	 * <li>{@code org.junit.*}: excludes every extension under the {@code org.junit}
	 * base package and any of its subpackages.
	 * <li>{@code *.MyExtension}: excludes every extension whose simple class name is
	 * exactly {@code MyExtension}.
	 * <li>{@code *System*}: excludes every extension whose FQCN contains
	 * {@code System}.
	 * <li>{@code *System*, *Dev*}: excludes every extension whose FQCN contains
	 * {@code System} or {@code Dev}.
	 * <li>{@code org.example.MyExtension, org.example.TheirExtension}: excludes
	 * extensions whose FQCN is exactly {@code org.example.MyExtension} or
	 * {@code org.example.TheirExtension}.
	 * </ul>
	 *
	 * <p>Note: A class that matches both an inclusion and exclusion pattern will be excluded.
	 */
	@ConfigurationParameter(type = String.class)
	public static final String EXTENSIONS_AUTODETECTION_EXCLUDE_PROPERTY_NAME = "junit.jupiter.extensions.autodetection.exclude";

	/**
	 * Property name used to enable auto-detection and registration of extensions via
	 * Java's {@link java.util.ServiceLoader} mechanism: {@value}
	 *
	 * <p>The default behavior is not to perform auto-detection.
	 */
	@ConfigurationParameter(defaultValue = @Value(booleanValue = Defaults.EXTENSIONS_AUTODETECTION_ENABLED_DEFAULT))
	public static final String EXTENSIONS_AUTODETECTION_ENABLED_PROPERTY_NAME = "junit.jupiter.extensions.autodetection.enabled";

	/**
	 * Property name used to enable auto-closing of {@link AutoCloseable} instances: {@value}
	 *
	 * <p>By default, auto-closing is enabled.
	 *
	 */
	@ConfigurationParameter(defaultValue = @Value(booleanValue = Defaults.CLOSING_STORED_AUTO_CLOSEABLE_ENABLED_DEFAULT))
	public static final String CLOSING_STORED_AUTO_CLOSEABLE_ENABLED_PROPERTY_NAME = "junit.jupiter.extensions.store.close.autocloseable.enabled";

	/**
	 * Property name used to provide patterns for deactivating conditions: {@value}
	 *
	 * <h4>Pattern Matching Syntax</h4>
	 *
	 * <p>If the property value consists solely of an asterisk ({@code *}), all
	 * conditions will be deactivated. Otherwise, the property value will be treated
	 * as a comma-separated list of patterns where each individual pattern will be
	 * matched against the fully qualified class name (<em>FQCN</em>) of each registered
	 * condition. Any dot ({@code .}) in a pattern will match against a dot ({@code .})
	 * or a dollar sign ({@code $}) in a FQCN. Any asterisk ({@code *}) will match
	 * against one or more characters in a FQCN. All other characters in a pattern
	 * will be matched one-to-one against a FQCN.
	 *
	 * <h4>Examples</h4>
	 *
	 * <ul>
	 * <li>{@code *}: deactivates all conditions.
	 * <li>{@code org.junit.*}: deactivates every condition under the {@code org.junit}
	 * base package and any of its subpackages.
	 * <li>{@code *.MyCondition}: deactivates every condition whose simple class name is
	 * exactly {@code MyCondition}.
	 * <li>{@code *System*}: deactivates every condition whose FQCN contains
	 * {@code System}.
	 * <li>{@code *System*, *Dev*}: deactivates every condition whose FQCN contains
	 * {@code System} or {@code Dev}.
	 * <li>{@code org.example.MyCondition, org.example.TheirCondition}: deactivates
	 * conditions whose FQCN is exactly {@code org.example.MyCondition} or
	 * {@code org.example.TheirCondition}.
	 * </ul>
	 *
	 * @see #DEACTIVATE_ALL_CONDITIONS_PATTERN
	 * @see org.junit.jupiter.api.extension.ExecutionCondition
	 */
	@ConfigurationParameter(type = String.class)
	public static final String DEACTIVATE_CONDITIONS_PATTERN_PROPERTY_NAME = "junit.jupiter.conditions.deactivate";

	/**
	 * Wildcard pattern which signals that all conditions should be deactivated: {@value}
	 *
	 * @see #DEACTIVATE_CONDITIONS_PATTERN_PROPERTY_NAME
	 * @see org.junit.jupiter.api.extension.ExecutionCondition
	 */
	public static final String DEACTIVATE_ALL_CONDITIONS_PATTERN = "*";

	/**
	 * Property name used to set the default display name generator class name: {@value}
	 *
	 * @see DisplayNameGenerator#DEFAULT_GENERATOR_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = DisplayNameGenerator.class, defaultValue = @Value(classValue = DisplayNameGenerator.Standard.class))
	public static final String DEFAULT_DISPLAY_NAME_GENERATOR_PROPERTY_NAME = DisplayNameGenerator.DEFAULT_GENERATOR_PROPERTY_NAME;

	/**
	 * Property name used to enable dumping the stack of all
	 * {@linkplain Thread threads} to {@code System.out} when a timeout has occurred: {@value}
	 *
	 * <p>This behavior is disabled by default.
	 */
	@ConfigurationParameter(defaultValue = @Value(booleanValue = PreInterruptCallback.THREAD_DUMP_ENABLED_DEFAULT))
	public static final String EXTENSIONS_TIMEOUT_THREAD_DUMP_ENABLED_PROPERTY_NAME = PreInterruptCallback.THREAD_DUMP_ENABLED_PROPERTY_NAME;

	/**
	 * Property name used to set the default test instance lifecycle mode: {@value}
	 *
	 * <p>Supported values include {@link Lifecycle#PER_CLASS PER_CLASS} and
	 * {@link Lifecycle#PER_METHOD PER_METHOD}, ignoring case.
	 * {@link Lifecycle#PER_CLASS_INVOCATION PER_CLASS_INVOCATION} is not supported
	 * for this property; use
	 * {@link #DEFAULT_CLASS_TEMPLATE_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME}
	 * instead. If not specified, the default is
	 * {@value Lifecycle#DEFAULT_LIFECYCLE_PATTERN_DEFAULT} which corresponds
	 * to {@link Lifecycle#PER_METHOD}.
	 *
	 * @see Lifecycle#DEFAULT_LIFECYCLE_PROPERTY_NAME
	 * @see #DEFAULT_CLASS_TEMPLATE_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = Lifecycle.class, hints = @Hints({
			// Use explicit hints. Not all values of the enum should be
			// configured through this property.
			@Hint(value = "per_class", description = "When using this mode, a new test instance will be created once per test class or class template."),
			@Hint(value = "per_method", description = "When using this mode, a new test instance will be created for each test method, test factory method, or test template method.") }), defaultValue = @Value(stringValue = Lifecycle.DEFAULT_LIFECYCLE_PATTERN_DEFAULT))
	public static final String DEFAULT_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME = Lifecycle.DEFAULT_LIFECYCLE_PROPERTY_NAME;

	/**
	 * Property name used to set the default test instance lifecycle mode for
	 * {@link ClassTemplate @ClassTemplate} classes: {@value}
	 *
	 * <p>Supported values include names of enum constants defined in
	 * {@link Lifecycle}, ignoring case. If not specified, it will be resolved
	 * into the same value as
	 * {@link #DEFAULT_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME}.
	 *
	 * @since 6.2
	 * @see Lifecycle#DEFAULT_CLASS_TEMPLATE_LIFECYCLE_PROPERTY_NAME
	 */
	@API(status = EXPERIMENTAL, since = "6.2")
	@ConfigurationParameter(type = Lifecycle.class)
	public static final String DEFAULT_CLASS_TEMPLATE_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME = Lifecycle.DEFAULT_CLASS_TEMPLATE_LIFECYCLE_PROPERTY_NAME;

	/**
	 * Property name used to enable parallel test execution: {@value}
	 *
	 * <p>By default, tests are executed sequentially in a single thread.
	 *
	 */
	@ConfigurationParameter(defaultValue = @Value(booleanValue = Defaults.PARALLEL_EXECUTION_ENABLED_DEFAULT))
	public static final String PARALLEL_EXECUTION_ENABLED_PROPERTY_NAME = "junit.jupiter.execution.parallel.enabled";

	/**
	 * Property name used to enable the reactive (cooperative) execution lane:
	 * {@value}
	 *
	 * <p>When enabled alongside {@link #PARALLEL_EXECUTION_ENABLED_PROPERTY_NAME},
	 * the engine schedules nodes cooperatively via completion stages instead of
	 * one thread per in-flight node. By default this is disabled.
	 *
	 * @since 6.2
	 */
	@API(status = EXPERIMENTAL, since = "6.2")
	public static final String PARALLEL_EXECUTION_REACTIVE_PROPERTY_NAME = "junit.jupiter.execution.parallel.reactive.enabled";

	/**
	 * Property name used to enable the standalone cooperative execution lane:
	 * {@value}
	 *
	 * <p>Unlike {@link #PARALLEL_EXECUTION_REACTIVE_PROPERTY_NAME}, this does not
	 * require {@link #PARALLEL_EXECUTION_ENABLED_PROPERTY_NAME} to be enabled: it
	 * activates the cooperative (reactive) lane so that test methods returning an
	 * asynchronous completion signal overlap without a dedicated thread, while
	 * synchronous test methods keep running sequentially in discovery order. By
	 * default this is disabled.
	 *
	 * @since 6.2
	 */
	@API(status = EXPERIMENTAL, since = "6.2")
	public static final String JUPITER_EXECUTION_REACTIVE_PROPERTY_NAME = "junit.jupiter.execution.reactive.enabled";

	/**
	 * Property name used to set the default test execution mode: {@value}
	 *
	 * <p>Supported values include names of enum constants defined in
	 * {@link ExecutionMode}, ignoring case. If not specified, the default is
	 * {@value Execution#DEFAULT_EXECUTION_MODE_DEFAULT} which corresponds
	 * to {@link ExecutionMode#SAME_THREAD}.
	 *
	 * @see Execution#DEFAULT_EXECUTION_MODE_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = ExecutionMode.class, defaultValue = @Value(stringValue = Execution.DEFAULT_EXECUTION_MODE_DEFAULT))
	public static final String DEFAULT_EXECUTION_MODE_PROPERTY_NAME = Execution.DEFAULT_EXECUTION_MODE_PROPERTY_NAME;

	/**
	 * Property name used to set the default test execution mode for top-level
	 * classes: {@value}
	 *
	 * @see Execution#DEFAULT_CLASSES_EXECUTION_MODE_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = ExecutionMode.class)
	public static final String DEFAULT_CLASSES_EXECUTION_MODE_PROPERTY_NAME = Execution.DEFAULT_CLASSES_EXECUTION_MODE_PROPERTY_NAME;

	/**
	 * Internal prefix for all configuration parameters concerning parallel test
	 * execution.
	 */
	@API(status = INTERNAL, since = "6.1")
	public static final String PARALLEL_CONFIG_PREFIX = "junit.jupiter.execution.parallel.config.";

	/**
	 * Property name used to determine the desired parallel executor service
	 * type: {@value}
	 *
	 * <p>Supported values include names of enum constants defined in
	 * {@link ParallelExecutorServiceType}, ignoring case. If not specified, the
	 * default is
	 * {@value ParallelHierarchicalTestExecutorServiceFactory#EXECUTOR_SERVICE_DEFAULT}
	 * which corresponds to {@link ParallelExecutorServiceType#WORKER_THREAD_POOL}.
	 */
	@ConfigurationParameter(type = ParallelExecutorServiceType.class,
			// ParallelExecutorServiceType is located in a different module so
			// its values must be documented explicitly
			hints = @Hints({ //
					@Hint(value = "fork_join_pool", description = "Indicates that ForkJoinPoolHierarchicalTestExecutorService should be used."), //
					@Hint(value = "worker_thread_pool", description = "Indicates that WorkerThreadPoolHierarchicalTestExecutorService should be used.") //
			}), //
			defaultValue = @Value(stringValue = ParallelHierarchicalTestExecutorServiceFactory.EXECUTOR_SERVICE_DEFAULT))
	public static final String PARALLEL_CONFIG_EXECUTOR_SERVICE_PROPERTY_NAME = PARALLEL_CONFIG_PREFIX
			+ "executor-service";

	/**
	 * Property name used to select the parallel execution configuration
	 * strategy: {@value}
	 *
	 * <p>Supported values include names of enum constants defined in
	 * {@link DefaultParallelExecutionConfigurationStrategy}, ignoring case. If
	 * not specified, the default is {@value DefaultParallelExecutionConfigurationStrategy#CONFIG_STRATEGY_DEFAULT}
	 * which corresponds to {@link DefaultParallelExecutionConfigurationStrategy#DYNAMIC}.
	 */
	@ConfigurationParameter(type = DefaultParallelExecutionConfigurationStrategy.class, defaultValue = @Value(stringValue = DefaultParallelExecutionConfigurationStrategy.CONFIG_STRATEGY_DEFAULT))
	public static final String PARALLEL_CONFIG_STRATEGY_PROPERTY_NAME = PARALLEL_CONFIG_PREFIX + "strategy";

	/**
	 * Property name used to set the desired parallelism for the {@code fixed}
	 * configuration strategy: {@value}
	 *
	 * <p>No default value; must be a positive integer.
	 *
	 */
	@ConfigurationParameter(type = Integer.class)
	public static final String PARALLEL_CONFIG_FIXED_PARALLELISM_PROPERTY_NAME = PARALLEL_CONFIG_PREFIX
			+ "fixed.parallelism";

	/**
	 * Property name used to configure the maximum pool size of the underlying
	 * fork-join pool for the {@code fixed} configuration strategy: {@value}
	 *
	 * <p>Value must be an integer and greater than or equal to
	 * {@value #PARALLEL_CONFIG_FIXED_PARALLELISM_PROPERTY_NAME}; defaults to
	 * {@code 256 + fixed.parallelism}.
	 *
	 */
	@ConfigurationParameter(type = Integer.class)
	public static final String PARALLEL_CONFIG_FIXED_MAX_POOL_SIZE_PROPERTY_NAME = PARALLEL_CONFIG_PREFIX
			+ "fixed.max-pool-size";

	/**
	 * Property name used to disable saturation of the underlying fork-join pool
	 * for the {@code fixed} configuration strategy: {@value}
	 *
	 * <p>When set to {@code false} the underlying fork-join pool will reject
	 * additional tasks if all available workers are busy and the maximum
	 * pool-size would be exceeded.
	 *
	 * <p>Value must either {@code true} or {@code false}; defaults to {@code true}.
	 *
	 */
	@ConfigurationParameter(defaultValue = @Value(booleanValue = DefaultParallelExecutionConfigurationStrategy.CONFIG_FIXED_SATURATE_DEFAULT))
	public static final String PARALLEL_CONFIG_FIXED_SATURATE_PROPERTY_NAME = PARALLEL_CONFIG_PREFIX + "fixed.saturate";

	/**
	 * Property name used to set the factor to be multiplied with the number of
	 * available processors/cores to determine the desired parallelism for the
	 * {@code dynamic} configuration strategy: {@value}
	 *
	 * <p>Value must be a positive decimal number; defaults to {@code 1}.
	 *
	 */
	@ConfigurationParameter(type = BigDecimal.class, defaultValue = @Value(doubleValue = DefaultParallelExecutionConfigurationStrategy.CONFIG_DYNAMIC_FACTOR_DEFAULT))
	public static final String PARALLEL_CONFIG_DYNAMIC_FACTOR_PROPERTY_NAME = PARALLEL_CONFIG_PREFIX + "dynamic.factor";

	/**
	 * Property name used to specify the fully qualified class name of the
	 * {@code custom} parallel execution configuration strategy to be used:
	 * {@value}
	 *
	 */
	@ConfigurationParameter(type = ParallelExecutionConfigurationStrategy.class)
	public static final String PARALLEL_CONFIG_CUSTOM_CLASS_PROPERTY_NAME = PARALLEL_CONFIG_PREFIX + "custom.class";

	/**
	 * Property name used to set the default timeout for all testable and
	 * lifecycle methods: {@value}
	 *
	 * @see Timeout#DEFAULT_TIMEOUT_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = String.class, hints = @Hints(permitsAdditionalValues = true, value = { //
			@Hint(value = "42", description = "A duration in seconds"), //
			@Hint(value = "42 ns", description = "A duration in nanoseconds"), //
			@Hint(value = "42 μs", description = "A duration in microseconds"), //
			@Hint(value = "42 ms", description = "A duration in milliseconds"), //
			@Hint(value = "42 s", description = "A duration in seconds"), //
			@Hint(value = "42 m", description = "A duration in minutes"), //
			@Hint(value = "42 h", description = "A duration in hours"), //
			@Hint(value = "42 d", description = "A duration in days") //
	}))
	public static final String DEFAULT_TIMEOUT_PROPERTY_NAME = Timeout.DEFAULT_TIMEOUT_PROPERTY_NAME;

	/**
	 * Property name used to set the default timeout for all testable methods: {@value}
	 *
	 * @see Timeout#DEFAULT_TESTABLE_METHOD_TIMEOUT_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = String.class, hints = @Hints(permitsAdditionalValues = true, value = { //
			@Hint(value = "42", description = "A duration in seconds"), //
			@Hint(value = "42 ns", description = "A duration in nanoseconds"), //
			@Hint(value = "42 μs", description = "A duration in microseconds"), //
			@Hint(value = "42 ms", description = "A duration in milliseconds"), //
			@Hint(value = "42 s", description = "A duration in seconds"), //
			@Hint(value = "42 m", description = "A duration in minutes"), //
			@Hint(value = "42 h", description = "A duration in hours"), //
			@Hint(value = "42 d", description = "A duration in days") //
	}))
	public static final String DEFAULT_TESTABLE_METHOD_TIMEOUT_PROPERTY_NAME = Timeout.DEFAULT_TESTABLE_METHOD_TIMEOUT_PROPERTY_NAME;

	/**
	 * Property name used to set the default timeout for all
	 * {@link Test @Test} methods: {@value}
	 *
	 * @see Timeout#DEFAULT_TEST_METHOD_TIMEOUT_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = String.class, hints = @Hints(permitsAdditionalValues = true, value = { //
			@Hint(value = "42", description = "A duration in seconds"), //
			@Hint(value = "42 ns", description = "A duration in nanoseconds"), //
			@Hint(value = "42 μs", description = "A duration in microseconds"), //
			@Hint(value = "42 ms", description = "A duration in milliseconds"), //
			@Hint(value = "42 s", description = "A duration in seconds"), //
			@Hint(value = "42 m", description = "A duration in minutes"), //
			@Hint(value = "42 h", description = "A duration in hours"), //
			@Hint(value = "42 d", description = "A duration in days") //
	}))
	public static final String DEFAULT_TEST_METHOD_TIMEOUT_PROPERTY_NAME = Timeout.DEFAULT_TEST_METHOD_TIMEOUT_PROPERTY_NAME;

	/**
	 * Property name used to set the default timeout for all
	 * {@link TestTemplate @TestTemplate} methods: {@value}
	 *
	 * @see Timeout#DEFAULT_TEST_TEMPLATE_METHOD_TIMEOUT_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = String.class, hints = @Hints(permitsAdditionalValues = true, value = { //
			@Hint(value = "42", description = "A duration in seconds"), //
			@Hint(value = "42 ns", description = "A duration in nanoseconds"), //
			@Hint(value = "42 μs", description = "A duration in microseconds"), //
			@Hint(value = "42 ms", description = "A duration in milliseconds"), //
			@Hint(value = "42 s", description = "A duration in seconds"), //
			@Hint(value = "42 m", description = "A duration in minutes"), //
			@Hint(value = "42 h", description = "A duration in hours"), //
			@Hint(value = "42 d", description = "A duration in days") //
	}))
	public static final String DEFAULT_TEST_TEMPLATE_METHOD_TIMEOUT_PROPERTY_NAME = Timeout.DEFAULT_TEST_TEMPLATE_METHOD_TIMEOUT_PROPERTY_NAME;

	/**
	 * Property name used to set the default timeout for all
	 * {@link TestFactory @TestFactory} methods: {@value}
	 *
	 * @see Timeout#DEFAULT_TEST_FACTORY_METHOD_TIMEOUT_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = String.class, hints = @Hints(permitsAdditionalValues = true, value = { //
			@Hint(value = "42", description = "A duration in seconds"), //
			@Hint(value = "42 ns", description = "A duration in nanoseconds"), //
			@Hint(value = "42 μs", description = "A duration in microseconds"), //
			@Hint(value = "42 ms", description = "A duration in milliseconds"), //
			@Hint(value = "42 s", description = "A duration in seconds"), //
			@Hint(value = "42 m", description = "A duration in minutes"), //
			@Hint(value = "42 h", description = "A duration in hours"), //
			@Hint(value = "42 d", description = "A duration in days") //
	}))
	public static final String DEFAULT_TEST_FACTORY_METHOD_TIMEOUT_PROPERTY_NAME = Timeout.DEFAULT_TEST_FACTORY_METHOD_TIMEOUT_PROPERTY_NAME;

	/**
	 * Property name used to set the default timeout for all lifecycle methods: {@value}
	 *
	 * @see Timeout#DEFAULT_LIFECYCLE_METHOD_TIMEOUT_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = String.class, hints = @Hints(permitsAdditionalValues = true, value = { //
			@Hint(value = "42", description = "A duration in seconds"), //
			@Hint(value = "42 ns", description = "A duration in nanoseconds"), //
			@Hint(value = "42 μs", description = "A duration in microseconds"), //
			@Hint(value = "42 ms", description = "A duration in milliseconds"), //
			@Hint(value = "42 s", description = "A duration in seconds"), //
			@Hint(value = "42 m", description = "A duration in minutes"), //
			@Hint(value = "42 h", description = "A duration in hours"), //
			@Hint(value = "42 d", description = "A duration in days") //
	}))
	public static final String DEFAULT_LIFECYCLE_METHOD_TIMEOUT_PROPERTY_NAME = Timeout.DEFAULT_LIFECYCLE_METHOD_TIMEOUT_PROPERTY_NAME;

	/**
	 * Property name used to set the default timeout for all
	 * {@link BeforeAll @BeforeAll} methods: {@value}
	 *
	 * @see Timeout#DEFAULT_BEFORE_ALL_METHOD_TIMEOUT_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = String.class, hints = @Hints(permitsAdditionalValues = true, value = { //
			@Hint(value = "42", description = "A duration in seconds"), //
			@Hint(value = "42 ns", description = "A duration in nanoseconds"), //
			@Hint(value = "42 μs", description = "A duration in microseconds"), //
			@Hint(value = "42 ms", description = "A duration in milliseconds"), //
			@Hint(value = "42 s", description = "A duration in seconds"), //
			@Hint(value = "42 m", description = "A duration in minutes"), //
			@Hint(value = "42 h", description = "A duration in hours"), //
			@Hint(value = "42 d", description = "A duration in days") //
	}))
	public static final String DEFAULT_BEFORE_ALL_METHOD_TIMEOUT_PROPERTY_NAME = Timeout.DEFAULT_BEFORE_ALL_METHOD_TIMEOUT_PROPERTY_NAME;

	/**
	 * Property name used to set the default timeout for all
	 * {@link BeforeEach @BeforeEach} methods: {@value}
	 *
	 * @see Timeout#DEFAULT_BEFORE_EACH_METHOD_TIMEOUT_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = String.class, hints = @Hints(permitsAdditionalValues = true, value = { //
			@Hint(value = "42", description = "A duration in seconds"), //
			@Hint(value = "42 ns", description = "A duration in nanoseconds"), //
			@Hint(value = "42 μs", description = "A duration in microseconds"), //
			@Hint(value = "42 ms", description = "A duration in milliseconds"), //
			@Hint(value = "42 s", description = "A duration in seconds"), //
			@Hint(value = "42 m", description = "A duration in minutes"), //
			@Hint(value = "42 h", description = "A duration in hours"), //
			@Hint(value = "42 d", description = "A duration in days") //
	}))
	public static final String DEFAULT_BEFORE_EACH_METHOD_TIMEOUT_PROPERTY_NAME = Timeout.DEFAULT_BEFORE_EACH_METHOD_TIMEOUT_PROPERTY_NAME;

	/**
	 * Property name used to set the default timeout for all
	 * {@link AfterEach @AfterEach} methods: {@value}
	 *
	 * @see Timeout#DEFAULT_AFTER_EACH_METHOD_TIMEOUT_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = String.class, hints = @Hints(permitsAdditionalValues = true, value = { //
			@Hint(value = "42", description = "A duration in seconds"), //
			@Hint(value = "42 ns", description = "A duration in nanoseconds"), //
			@Hint(value = "42 μs", description = "A duration in microseconds"), //
			@Hint(value = "42 ms", description = "A duration in milliseconds"), //
			@Hint(value = "42 s", description = "A duration in seconds"), //
			@Hint(value = "42 m", description = "A duration in minutes"), //
			@Hint(value = "42 h", description = "A duration in hours"), //
			@Hint(value = "42 d", description = "A duration in days") //
	}))
	public static final String DEFAULT_AFTER_EACH_METHOD_TIMEOUT_PROPERTY_NAME = Timeout.DEFAULT_AFTER_EACH_METHOD_TIMEOUT_PROPERTY_NAME;

	/**
	 * Property name used to set the default timeout for all
	 * {@link AfterAll @AfterAll} methods: {@value}
	 *
	 * @see Timeout#DEFAULT_AFTER_ALL_METHOD_TIMEOUT_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = String.class, hints = @Hints(permitsAdditionalValues = true, value = { //
			@Hint(value = "42", description = "A duration in seconds"), //
			@Hint(value = "42 ns", description = "A duration in nanoseconds"), //
			@Hint(value = "42 μs", description = "A duration in microseconds"), //
			@Hint(value = "42 ms", description = "A duration in milliseconds"), //
			@Hint(value = "42 s", description = "A duration in seconds"), //
			@Hint(value = "42 m", description = "A duration in minutes"), //
			@Hint(value = "42 h", description = "A duration in hours"), //
			@Hint(value = "42 d", description = "A duration in days") //
	}))
	public static final String DEFAULT_AFTER_ALL_METHOD_TIMEOUT_PROPERTY_NAME = Timeout.DEFAULT_AFTER_ALL_METHOD_TIMEOUT_PROPERTY_NAME;

	/**
	 * Property name used to configure whether timeouts are applied to tests: {@value}
	 *
	 * <p>Supported values include names of enum constants defined in
	 * {@link org.junit.jupiter.api.Timeout.TimeoutMode}, ignoring case. If
	 * not specified, the default is {@value Timeout#TIMEOUT_MODE_DEFAULT}
	 * which corresponds to {@link Timeout.TimeoutMode#ENABLED}.
	 *
	 * @see Timeout#TIMEOUT_MODE_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = Timeout.TimeoutMode.class, defaultValue = @Value(stringValue = Timeout.TIMEOUT_MODE_DEFAULT))
	public static final String TIMEOUT_MODE_PROPERTY_NAME = Timeout.TIMEOUT_MODE_PROPERTY_NAME;

	/**
	 * Property name used to set the default method orderer class name: {@value}
	 *
	 * @see MethodOrderer#DEFAULT_ORDER_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = MethodOrderer.class)
	public static final String DEFAULT_TEST_METHOD_ORDER_PROPERTY_NAME = MethodOrderer.DEFAULT_ORDER_PROPERTY_NAME;

	/**
	 * Property name used to set the default class orderer class name: {@value}
	 *
	 * @see ClassOrderer#DEFAULT_ORDER_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = ClassOrderer.class)
	public static final String DEFAULT_TEST_CLASS_ORDER_PROPERTY_NAME = ClassOrderer.DEFAULT_ORDER_PROPERTY_NAME;

	/**
	 * Property name used to set the default timeout thread mode: {@value}
	 *
	 * <p>Supported values include names of enum constants defined in
	 * {@link org.junit.jupiter.api.Timeout.ThreadMode}, ignoring case. If not
	 * specified, the default is {@value Timeout#DEFAULT_TIMEOUT_THREAD_MODE_DEFAULT}
	 * which corresponds to {@link Timeout.ThreadMode#SAME_THREAD}.
	 *
	 * @see Timeout
	 */
	@ConfigurationParameter(type = Timeout.ThreadMode.class, hints = @Hints({
			// Use explicit hints. Not all values of the enum should be
			// configured through a property.
			@Hint(value = "same_thread", description = "The test code is executed in the thread of the calling code."),
			@Hint(value = "separate_thread", description = "The test code is executed in a different thread than that of the calling code. Furthermore, execution of the test code will be preemptively aborted if the timeout is exceeded.") }), defaultValue = @Value(stringValue = Timeout.DEFAULT_TIMEOUT_THREAD_MODE_DEFAULT))
	public static final String DEFAULT_TIMEOUT_THREAD_MODE_PROPERTY_NAME = Timeout.DEFAULT_TIMEOUT_THREAD_MODE_PROPERTY_NAME;

	/**
	 * Property name used to set the default factory for temporary directories
	 * created via the {@link TempDir @TempDir} annotation: {@value}
	 *
	 * @see TempDir#DEFAULT_FACTORY_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = TempDirFactory.class, defaultValue = @Value(classValue = TempDirFactory.Standard.class))
	public static final String DEFAULT_TEMP_DIR_FACTORY_PROPERTY_NAME = TempDir.DEFAULT_FACTORY_PROPERTY_NAME;

	/**
	 * Property name used to configure the default {@link CleanupMode} for
	 * temporary directories created via the {@link TempDir @TempDir}
	 * annotation: {@value}
	 *
	 * <p>Supported values include names of enum constants defined in
	 * {@link CleanupMode}, ignoring case. If not specified, the default is
	 * {@value TempDir#DEFAULT_TEMP_DIR_CLEANUP_MODE_DEFAULT} which corresponds
	 * to {@link CleanupMode#ALWAYS}.
	 *
	 * @see TempDir#DEFAULT_CLEANUP_MODE_PROPERTY_NAME
	 */
	@ConfigurationParameter(type = CleanupMode.class, defaultValue = @Value(stringValue = TempDir.DEFAULT_TEMP_DIR_CLEANUP_MODE_DEFAULT))
	public static final String DEFAULT_TEMP_DIR_CLEANUP_MODE_PROPERTY_NAME = TempDir.DEFAULT_CLEANUP_MODE_PROPERTY_NAME;

	/**
	 * Property name used to set the default deletion strategy class name for
	 * temporary directories created via the {@link TempDir @TempDir}
	 * annotation: {@value}
	 *
	 * @see TempDir#DEFAULT_DELETION_STRATEGY_PROPERTY_NAME
	 */
	@API(status = EXPERIMENTAL, since = "6.1")
	@ConfigurationParameter(type = TempDirDeletionStrategy.class, defaultValue = @Value(classValue = TempDirDeletionStrategy.Standard.class))
	public static final String DEFAULT_TEMP_DIR_DELETION_STRATEGY_PROPERTY_NAME = TempDir.DEFAULT_DELETION_STRATEGY_PROPERTY_NAME;

	/**
	 * Property name used to set the default extension context scope for
	 * extensions that participate in test instantiation: {@value}
	 *
	 * <p>Supported values include names of enum constants defined in
	 * {@link ExtensionContextScope}, ignoring case. If not specified, the
	 * default is {@value ExtensionContextScope#DEFAULT_SCOPE_DEFAULT} which
	 * corresponds to {@link ExtensionContextScope#DEFAULT}.
	 *
	 * @see org.junit.jupiter.api.extension.TestInstantiationAwareExtension
	 */
	@ConfigurationParameter(type = ExtensionContextScope.class, defaultValue = @Value(stringValue = ExtensionContextScope.DEFAULT_SCOPE_DEFAULT))
	public static final String DEFAULT_TEST_CLASS_INSTANCE_CONSTRUCTION_EXTENSION_CONTEXT_SCOPE_PROPERTY_NAME = ExtensionContextScope.DEFAULT_SCOPE_PROPERTY_NAME;

	private Constants() {
		/* no-op */
	}

}
