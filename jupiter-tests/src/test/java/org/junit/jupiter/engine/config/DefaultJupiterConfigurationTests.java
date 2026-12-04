/*
 * Copyright 2015-2026 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * https://www.eclipse.org/legal/epl-v20.html
 */

package org.junit.jupiter.engine.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Constants.DEFAULT_CLASS_TEMPLATE_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME;
import static org.junit.jupiter.api.Constants.DEFAULT_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME;
import static org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS;
import static org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS_INVOCATION;
import static org.junit.jupiter.api.TestInstance.Lifecycle.PER_METHOD;
import static org.junit.jupiter.api.io.CleanupMode.ALWAYS;
import static org.junit.platform.commons.test.PreconditionAssertions.assertPreconditionViolationNotNullFor;
import static org.junit.platform.launcher.core.OutputDirectoryCreators.dummyOutputDirectoryCreator;
import static org.mockito.Mockito.mock;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Constants;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance.Lifecycle;
import org.junit.jupiter.api.extension.AnnotatedElementContext;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDirDeletionStrategy;
import org.junit.jupiter.api.io.TempDirFactory;
import org.junit.jupiter.engine.descriptor.CustomDisplayNameGenerator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.platform.engine.ConfigurationParameters;
import org.junit.platform.engine.DiscoveryIssue;
import org.junit.platform.engine.support.discovery.DiscoveryIssueReporter;
import org.junit.platform.engine.support.hierarchical.ParallelHierarchicalTestExecutorServiceFactory.ParallelExecutorServiceType;
import org.junit.platform.engine.support.store.Namespace;
import org.junit.platform.engine.support.store.NamespacedHierarchicalStore;
import org.junit.platform.launcher.core.ConfigurationParametersFactoryForTests;

class DefaultJupiterConfigurationTests {

	private static final String KEY = DEFAULT_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME;

	final NamespacedHierarchicalStore<Namespace> sessionScopedStore = new NamespacedHierarchicalStore<>(null);

	@SuppressWarnings("DataFlowIssue")
	@Test
	void getDefaultTestInstanceLifecyclePreconditions() {
		assertPreconditionViolationNotNullFor("configurationParameters",
			() -> new DefaultJupiterConfiguration(null, dummyOutputDirectoryCreator(), mock(), sessionScopedStore));
	}

	@Test
	void getDefaultTestInstanceLifecycleWithNoConfigParamSet() {
		JupiterConfiguration configuration = new DefaultJupiterConfiguration(configurationParameters(Map.of()),
			dummyOutputDirectoryCreator(), mock(), sessionScopedStore);
		Lifecycle lifecycle = configuration.getDefaultTestInstanceLifecycle();
		assertThat(lifecycle).isEqualTo(PER_METHOD);
	}

	@Test
	void getDefaultTempDirCleanupModeWithNoConfigParamSet() {
		JupiterConfiguration configuration = new DefaultJupiterConfiguration(configurationParameters(Map.of()),
			dummyOutputDirectoryCreator(), mock(), sessionScopedStore);
		CleanupMode cleanupMode = configuration.getDefaultTempDirCleanupMode();
		assertThat(cleanupMode).isEqualTo(ALWAYS);
	}

	@Test
	void getDefaultTestInstanceLifecycleWithConfigParamSet() {
		assertAll(//
			() -> assertDefaultConfigParam(null, PER_METHOD), //
			() -> assertThatThrownBy(() -> getDefaultTestInstanceLifecycleConfigParam("")) //
					.hasMessage("Invalid test instance lifecycle mode '' set via the '%s' configuration parameter.",
						DEFAULT_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME), //
			() -> assertThatThrownBy(() -> getDefaultTestInstanceLifecycleConfigParam("bogus")) //
					.hasMessage(
						"Invalid test instance lifecycle mode 'BOGUS' set via the '%s' configuration parameter.",
						DEFAULT_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME), //
			() -> assertDefaultConfigParam(PER_METHOD.name(), PER_METHOD), //
			() -> assertDefaultConfigParam(PER_METHOD.name().toLowerCase(), PER_METHOD), //
			() -> assertDefaultConfigParam("  " + PER_METHOD.name() + "  ", PER_METHOD), //
			() -> assertDefaultConfigParam(PER_CLASS.name(), PER_CLASS), //
			() -> assertDefaultConfigParam(PER_CLASS.name().toLowerCase(), PER_CLASS), //
			() -> assertDefaultConfigParam("  " + PER_CLASS.name() + "  ", Lifecycle.PER_CLASS), //
			() -> assertThatThrownBy(() -> getDefaultTestInstanceLifecycleConfigParam(PER_CLASS_INVOCATION.name())) //
					.hasMessage(
						"Invalid test instance lifecycle mode 'PER_CLASS_INVOCATION' set via the '%s' configuration parameter.",
						DEFAULT_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME), //
			() -> assertThatThrownBy(
				() -> getDefaultTestInstanceLifecycleConfigParam(PER_CLASS_INVOCATION.name().toLowerCase())) //
						.hasMessage(
							"Invalid test instance lifecycle mode 'PER_CLASS_INVOCATION' set via the '%s' configuration parameter.",
							DEFAULT_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME), //
			() -> assertThatThrownBy(
				() -> getDefaultTestInstanceLifecycleConfigParam("  " + PER_CLASS_INVOCATION.name() + "  ")) //
						.hasMessage(
							"Invalid test instance lifecycle mode 'PER_CLASS_INVOCATION' set via the '%s' configuration parameter.",
							DEFAULT_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME) //
		);
	}

	@Test
	void getDefaultClassTemplateTestInstanceLifecycleWithNoConfigParamSet() {
		JupiterConfiguration configuration = new DefaultJupiterConfiguration(configurationParameters(Map.of()),
			dummyOutputDirectoryCreator(), mock(), sessionScopedStore);
		Lifecycle lifecycle = configuration.getDefaultClassTemplateTestInstanceLifecycle();
		assertThat(lifecycle).isEqualTo(PER_METHOD);
	}

	@Test
	void getDefaultClassTemplateTestInstanceLifecycleFallsBackToDefaultTestInstanceLifecycle() {
		var parameters = configurationParameters(Map.of(KEY, PER_CLASS.name()));
		JupiterConfiguration configuration = new DefaultJupiterConfiguration(parameters, dummyOutputDirectoryCreator(),
			mock(), sessionScopedStore);
		Lifecycle lifecycle = configuration.getDefaultClassTemplateTestInstanceLifecycle();
		assertThat(lifecycle).isEqualTo(PER_CLASS);
	}

	@Test
	void getDefaultClassTemplateTestInstanceLifecycleTakesPrecedenceOverDefaultTestInstanceLifecycle() {
		assertAll(//
			() -> assertThatThrownBy(() -> getDefaultClassTemplateTestInstanceLifecycleConfigParam(
				Map.of(DEFAULT_CLASS_TEMPLATE_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME, ""))) //
						.hasMessage("Invalid test instance lifecycle mode '' set via the '%s' configuration parameter.",
							DEFAULT_CLASS_TEMPLATE_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME), //
			() -> assertThatThrownBy(() -> getDefaultClassTemplateTestInstanceLifecycleConfigParam(
				Map.of(DEFAULT_CLASS_TEMPLATE_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME, "bogus"))) //
						.hasMessage(
							"Invalid test instance lifecycle mode 'BOGUS' set via the '%s' configuration parameter.",
							DEFAULT_CLASS_TEMPLATE_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME), //
			() -> assertThat(getDefaultClassTemplateTestInstanceLifecycleConfigParam(Map.of( //
				KEY, PER_CLASS.name(), //
				DEFAULT_CLASS_TEMPLATE_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME, PER_CLASS_INVOCATION.name()))) //
						.isEqualTo(PER_CLASS_INVOCATION), //
			() -> assertThat(getDefaultClassTemplateTestInstanceLifecycleConfigParam(Map.of( //
				KEY, PER_CLASS.name(), //
				DEFAULT_CLASS_TEMPLATE_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME,
				"  " + PER_CLASS_INVOCATION.name().toLowerCase() + "  "))) //
						.isEqualTo(PER_CLASS_INVOCATION), //
			() -> assertThat(getDefaultClassTemplateTestInstanceLifecycleConfigParam(Map.of( //
				KEY, PER_CLASS.name(), //
				DEFAULT_CLASS_TEMPLATE_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME, PER_METHOD.name()))) //
						.isEqualTo(PER_METHOD), //
			() -> assertThat(getDefaultClassTemplateTestInstanceLifecycleConfigParam(Map.of( //
				KEY, PER_METHOD.name(), //
				DEFAULT_CLASS_TEMPLATE_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME, PER_CLASS.name()))) //
						.isEqualTo(PER_CLASS), //
			() -> assertThatThrownBy(() -> getDefaultClassTemplateTestInstanceLifecycleConfigParam(Map.of( //
				KEY, PER_CLASS_INVOCATION.name(), //
				DEFAULT_CLASS_TEMPLATE_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME, PER_METHOD.name()))) //
						.hasMessage(
							"Invalid test instance lifecycle mode 'PER_CLASS_INVOCATION' set via the '%s' configuration parameter.",
							DEFAULT_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME) //
		);
	}

	@Test
	void shouldGetDefaultDisplayNameGeneratorWithConfigParamSet() {
		var parameters = configurationParameters(
			Map.of(Constants.DEFAULT_DISPLAY_NAME_GENERATOR_PROPERTY_NAME, CustomDisplayNameGenerator.class.getName()));

		JupiterConfiguration configuration = new DefaultJupiterConfiguration(parameters, dummyOutputDirectoryCreator(),
			mock(), sessionScopedStore);

		DisplayNameGenerator defaultDisplayNameGenerator = configuration.getDefaultDisplayNameGenerator();

		assertThat(defaultDisplayNameGenerator).isInstanceOf(CustomDisplayNameGenerator.class);
	}

	@Test
	void shouldGetStandardAsDefaultDisplayNameGeneratorWithoutConfigParamSet() {
		JupiterConfiguration configuration = new DefaultJupiterConfiguration(configurationParameters(Map.of()),
			dummyOutputDirectoryCreator(), mock(), sessionScopedStore);

		DisplayNameGenerator defaultDisplayNameGenerator = configuration.getDefaultDisplayNameGenerator();

		assertThat(defaultDisplayNameGenerator).isInstanceOf(DisplayNameGenerator.Standard.class);
	}

	@Test
	void shouldGetNothingAsDefaultTestMethodOrderWithoutConfigParamSet() {
		JupiterConfiguration configuration = new DefaultJupiterConfiguration(configurationParameters(Map.of()),
			dummyOutputDirectoryCreator(), mock(), sessionScopedStore);

		final Optional<MethodOrderer> defaultTestMethodOrder = configuration.getDefaultTestMethodOrderer();

		assertThat(defaultTestMethodOrder).isEmpty();
	}

	@Test
	void shouldGetDefaultTempDirFactorySupplierWithConfigParamSet() {
		var parameters = configurationParameters(
			Map.of(Constants.DEFAULT_TEMP_DIR_FACTORY_PROPERTY_NAME, CustomFactory.class.getName()));
		JupiterConfiguration configuration = new DefaultJupiterConfiguration(parameters, dummyOutputDirectoryCreator(),
			mock(), sessionScopedStore);

		Supplier<TempDirFactory> supplier = configuration.getDefaultTempDirFactorySupplier();

		assertThat(supplier.get()).isInstanceOf(CustomFactory.class);
	}

	@Test
	void shouldGetStandardAsDefaultTempDirFactorySupplierWithoutConfigParamSet() {
		JupiterConfiguration configuration = new DefaultJupiterConfiguration(configurationParameters(Map.of()),
			dummyOutputDirectoryCreator(), mock(), sessionScopedStore);

		Supplier<TempDirFactory> supplier = configuration.getDefaultTempDirFactorySupplier();

		assertThat(supplier.get()).isSameAs(TempDirFactory.Standard.INSTANCE);
	}

	@Test
	void shouldGetStandardAsDefaultTempDirDeletionStrategyWithoutConfigParamSet() {
		var configuration = new DefaultJupiterConfiguration(configurationParameters(Map.of()),
			dummyOutputDirectoryCreator(), mock(), sessionScopedStore);

		var defaultTempDirDeletionStrategySupplier = configuration.getDefaultTempDirDeletionStrategySupplier();

		assertThat(defaultTempDirDeletionStrategySupplier.get()).isInstanceOf(TempDirDeletionStrategy.Standard.class);
	}

	@Test
	void doesNotReportAnyIssuesIfConfigurationParametersAreEmpty() {
		List<DiscoveryIssue> issues = new ArrayList<>();

		new DefaultJupiterConfiguration(configurationParameters(Map.of()), dummyOutputDirectoryCreator(),
			DiscoveryIssueReporter.collecting(issues), sessionScopedStore).getDefaultTestInstanceLifecycle();

		assertThat(issues).isEmpty();
	}

	@ParameterizedTest
	@EnumSource(ParallelExecutorServiceType.class)
	void doesNotReportAnyIssuesIfParallelExecutionIsEnabledAndConfigurationParameterIsSet(
			ParallelExecutorServiceType executorServiceType) {
		var parameters = Map.of(Constants.PARALLEL_EXECUTION_ENABLED_PROPERTY_NAME, true, //
			Constants.PARALLEL_CONFIG_EXECUTOR_SERVICE_PROPERTY_NAME, executorServiceType);
		List<DiscoveryIssue> issues = new ArrayList<>();

		new DefaultJupiterConfiguration(ConfigurationParametersFactoryForTests.create(parameters),
			dummyOutputDirectoryCreator(), DiscoveryIssueReporter.collecting(issues),
			sessionScopedStore).getDefaultTestInstanceLifecycle();

		assertThat(issues).isEmpty();
	}

	private void assertDefaultConfigParam(@Nullable String configValue, Lifecycle expected) {
		var lifecycle = getDefaultTestInstanceLifecycleConfigParam(configValue);
		assertThat(lifecycle).isEqualTo(expected);
	}

	private Lifecycle getDefaultTestInstanceLifecycleConfigParam(@Nullable String configValue) {
		var configParams = configurationParameters(configValue == null ? Map.of() : Map.of(KEY, configValue));
		return new DefaultJupiterConfiguration(configParams, dummyOutputDirectoryCreator(), mock(),
			sessionScopedStore).getDefaultTestInstanceLifecycle();
	}

	private Lifecycle getDefaultClassTemplateTestInstanceLifecycleConfigParam(Map<@NonNull String, String> params) {
		var configParams = configurationParameters(params);
		return new DefaultJupiterConfiguration(configParams, dummyOutputDirectoryCreator(), mock(),
			sessionScopedStore).getDefaultClassTemplateTestInstanceLifecycle();
	}

	private static ConfigurationParameters configurationParameters(Map<@NonNull String, ?> parameters) {
		return ConfigurationParametersFactoryForTests.create(parameters);
	}

	@NullMarked
	private static class CustomFactory implements TempDirFactory {

		@Override
		public Path createTempDirectory(AnnotatedElementContext elementContext, ExtensionContext extensionContext) {
			throw new UnsupportedOperationException();
		}
	}

}
