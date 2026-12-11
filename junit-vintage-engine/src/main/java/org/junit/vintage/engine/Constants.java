/*
 * Copyright 2015-2026 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * https://www.eclipse.org/legal/epl-v20.html
 */

package org.junit.vintage.engine;

import static org.apiguardian.api.API.Status.MAINTAINED;
import static org.apiguardian.api.API.Status.STABLE;

import org.apiguardian.api.API;
import org.junit.platform.configuration.api.ConfigurationParameter;
import org.junit.platform.configuration.api.ConfigurationParameter.Value;
import org.junit.platform.configuration.api.ConfigurationParameterGroup;

/**
 * Collection of constants related to the {@link VintageTestEngine}.
 *
 * @since 5.12
 * @deprecated Should only be used temporarily while migrating tests to JUnit
 * Jupiter or another testing framework with native JUnit Platform support
 */
@Deprecated(since = "6.0")
@API(status = STABLE, since = "5.12")
@ConfigurationParameterGroup("junit.vintage")
public final class Constants {

	/**
	 * Default value for {@value #PARALLEL_EXECUTION_ENABLED} is {@value}.
	 *
	 * @since 6.2
	 */
	@API(status = MAINTAINED, since = "6.2")
	public static final boolean PARALLEL_EXECUTION_ENABLED_DEFAULT = false;

	/**
	 * Property name used to indicate whether parallel execution is enabled for the JUnit Vintage engine: {@value}
	 *
	 * <p>Set this property to {@code true} to enable parallel execution of tests.
	 * Defaults to {@code false}.
	 *
	 * @since 5.12
	 */
	@API(status = MAINTAINED, since = "5.13.3")
	@ConfigurationParameter(defaultValue = @Value(booleanValue = PARALLEL_EXECUTION_ENABLED_DEFAULT))
	public static final String PARALLEL_EXECUTION_ENABLED = "junit.vintage.execution.parallel.enabled";

	/**
	 * Property name used to specify the size of the thread pool to be used for parallel execution: {@value}
	 *
	 * <p>Set this property to an integer value to specify the number of threads
	 * to be used for parallel execution. Defaults to the number of available
	 * processors.
	 *
	 * @since 5.12
	 */
	@API(status = MAINTAINED, since = "5.13.3")
	@ConfigurationParameter(type = Integer.class)
	public static final String PARALLEL_POOL_SIZE = "junit.vintage.execution.parallel.pool-size";

	/**
	 * Default value for {@value #PARALLEL_CLASS_EXECUTION} is {@value}.
	 *
	 * @since 6.2
	 */
	@API(status = MAINTAINED, since = "6.2")
	public static final boolean PARALLEL_CLASS_EXECUTION_DEFAULT = false;

	/**
	 * Property name used to indicate whether parallel execution is enabled for test classes in the
	 * JUnit Vintage engine: {@value}
	 *
	 * <p>Set this property to {@code true} to enable parallel execution of test
	 * classes. Defaults to {@code false}.
	 *
	 * @since 5.12
	 */
	@API(status = MAINTAINED, since = "5.13.3")
	@ConfigurationParameter(defaultValue = @Value(booleanValue = PARALLEL_CLASS_EXECUTION_DEFAULT))
	public static final String PARALLEL_CLASS_EXECUTION = "junit.vintage.execution.parallel.classes";

	/**
	 * Default value for {@value #PARALLEL_METHOD_EXECUTION} is {@value}.
	 *
	 * @since 6.2
	 */
	@API(status = MAINTAINED, since = "6.2")
	public static final boolean PARALLEL_METHOD_EXECUTION_DEFAULT = false;

	/**
	 * Property name used to indicate whether parallel execution is enabled for test methods in the
	 * JUnit Vintage engine: {@value}
	 *
	 * <p>Set this property to {@code true} to enable parallel execution of test
	 * methods. Defaults to {@code false}.
	 *
	 * @since 5.12
	 */
	@API(status = MAINTAINED, since = "5.13.3")
	@ConfigurationParameter(defaultValue = @Value(booleanValue = PARALLEL_METHOD_EXECUTION_DEFAULT))
	public static final String PARALLEL_METHOD_EXECUTION = "junit.vintage.execution.parallel.methods";

	/**
	 * Default value for {@value #DISCOVERY_ISSUE_REPORTING_ENABLED_PROPERTY_NAME} is {@value}.
	 *
	 * @since 6.2
	 */
	@API(status = MAINTAINED, since = "6.2")
	public static final boolean DISCOVERY_ISSUE_REPORTING_ENABLED_DEFAULT = true;

	/**
	 * Property name used to configure whether the JUnit Vintage engine should
	 * report discovery issues such as deprecation notices: {@value}
	 *
	 * <p>Set this property to {@code false} to disable reporting of discovery
	 * issues. Defaults to {@code true}.
	 *
	 * @since 6.0.1
	 */
	@API(status = MAINTAINED, since = "6.0.1")
	@ConfigurationParameter(defaultValue = @Value(booleanValue = DISCOVERY_ISSUE_REPORTING_ENABLED_DEFAULT))
	public static final String DISCOVERY_ISSUE_REPORTING_ENABLED_PROPERTY_NAME = "junit.vintage.discovery.issue.reporting.enabled";

	private Constants() {
		/* no-op */
	}

}
