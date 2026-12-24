/*
 * Copyright 2015-2026 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * https://www.eclipse.org/legal/epl-v20.html
 */

package org.junit.platform.launcher.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.launcher.LauncherConstants.MEMORY_CLEANUP_ENABLED_PROPERTY_NAME;
import static org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder.request;
import static org.junit.platform.launcher.core.LauncherFactoryForTestingPurposesOnly.createLauncher;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.extension.DisabledOnOpenJ9;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.engine.JupiterTestEngine;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.platform.commons.test.TestClassLoader;
import org.junit.platform.engine.support.descriptor.ClassSource;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.TestPlan;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;

/**
 * Integration tests that verify that classes of finished tests can be unloaded
 * during test execution if memory cleanup is enabled.
 *
 * @since 6.2
 */
@DisabledOnOpenJ9
class MemoryCleanupIntegrationTests {

	private static final List<Class<?>> TEST_CLASSES = List.of(FirstTestCase.class, SecondTestCase.class,
		ThirdTestCase.class);

	@ParameterizedTest
	@EnumSource
	void releasesClassesOfFinishedTestsDuringExecution(Executor executor) {
		assertThat(countReachableClassLoadersWhenStartingEachClass(executor, true)).containsExactly(3, 2, 1);
	}

	@ParameterizedTest
	@EnumSource
	void retainsClassesOfFinishedTestsDuringExecutionByDefault(Executor executor) {
		assertThat(countReachableClassLoadersWhenStartingEachClass(executor, false)).containsExactly(3, 3, 3);
	}

	@ParameterizedTest
	@EnumSource
	void executesConcurrentDynamicTests(Executor executor) {
		var request = request() //
				.enableImplicitConfigurationParameters(false) //
				.configurationParameter(MEMORY_CLEANUP_ENABLED_PROPERTY_NAME, "true") //
				.configurationParameter("junit.jupiter.execution.parallel.mode.default", "concurrent") //
				.configurationParameter("junit.jupiter.execution.parallel.config.strategy", "fixed") //
				.configurationParameter("junit.jupiter.execution.parallel.config.fixed.parallelism", "3") //
				.configurationParameters(executor.configurationParameters) //
				.selectors(selectClass(DynamicTestCase.class)) //
				.build();
		var summaryListener = new SummaryGeneratingListener();

		createLauncher(new JupiterTestEngine()).execute(request, summaryListener);

		var summary = summaryListener.getSummary();
		assertThat(summary.getTotalFailureCount()).isZero();
		assertThat(summary.getTestsSucceededCount()).isEqualTo(100);
	}

	private static List<Integer> countReachableClassLoadersWhenStartingEachClass(Executor executor,
			boolean memoryCleanupEnabled) {

		var classLoaders = new ArrayList<WeakReference<ClassLoader>>();
		var launcher = createLauncher(new JupiterTestEngine());
		var testPlan = discover(launcher, executor, memoryCleanupEnabled, classLoaders);
		var counts = new ArrayList<Integer>();

		launcher.execute(testPlan, new TestExecutionListener() {
			@Override
			public void executionStarted(TestIdentifier testIdentifier) {
				if (testIdentifier.getSource().filter(ClassSource.class::isInstance).isPresent()) {
					counts.add(countReachable(classLoaders, TEST_CLASSES.size() - counts.size()));
				}
			}
		});

		return counts;
	}

	private static TestPlan discover(Launcher launcher, Executor executor, boolean memoryCleanupEnabled,
			List<WeakReference<ClassLoader>> classLoaders) {

		var request = request() //
				.enableImplicitConfigurationParameters(false) //
				.configurationParameter(MEMORY_CLEANUP_ENABLED_PROPERTY_NAME, String.valueOf(memoryCleanupEnabled)) //
				.configurationParameters(executor.configurationParameters);
		for (var testClass : TEST_CLASSES) {
			var classLoader = TestClassLoader.forClasses(testClass);
			classLoaders.add(new WeakReference<>(classLoader));
			try {
				request.selectors(selectClass(classLoader.loadClass(testClass.getName())));
			}
			catch (ClassNotFoundException e) {
				throw new AssertionError(e);
			}
		}
		return launcher.discover(request.build());
	}

	private static int countReachable(List<WeakReference<ClassLoader>> classLoaders, int expected) {
		int count = classLoaders.size();
		for (int i = 0; i < 10 && count > expected; i++) {
			System.gc();
			try {
				Thread.sleep(20);
			}
			catch (InterruptedException e) {
				throw new AssertionError(e);
			}
			count = (int) classLoaders.stream().filter(reference -> reference.get() != null).count();
		}
		return count;
	}

	enum Executor {

		SAME_THREAD(Map.of()), //
		FORK_JOIN_POOL(Map.of("junit.jupiter.execution.parallel.enabled", "true", //
			"junit.jupiter.execution.parallel.config.executor-service", "FORK_JOIN_POOL")), //
		WORKER_THREAD_POOL(Map.of("junit.jupiter.execution.parallel.enabled", "true", //
			"junit.jupiter.execution.parallel.config.executor-service", "WORKER_THREAD_POOL"));

		final Map<String, String> configurationParameters;

		Executor(Map<String, String> configurationParameters) {
			this.configurationParameters = configurationParameters;
		}
	}

	static class FirstTestCase {
		@Test
		void test() {
		}
	}

	@ResourceLock("resource")
	static class SecondTestCase {
		@Test
		void test() {
		}
	}

	static class DynamicTestCase {
		@TestFactory
		Stream<DynamicTest> tests() {
			return IntStream.range(0, 100).mapToObj(i -> dynamicTest("test" + i, () -> Thread.sleep(i % 5)));
		}
	}

	static class ThirdTestCase {
		@Test
		void test() {
		}
	}

}
