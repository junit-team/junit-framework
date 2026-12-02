/*
 * Copyright 2015-2026 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * https://www.eclipse.org/legal/epl-v20.html
 */

package org.junit.jupiter.engine;

import static java.util.Objects.requireNonNull;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Constants.DEFAULT_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;
import static org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS;
import static org.junit.platform.commons.test.PreconditionAssertions.assertPreconditionViolationFor;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder.request;
import static org.junit.platform.launcher.core.OutputDirectoryCreators.hierarchicalOutputDirectoryCreator;
import static org.junit.platform.testkit.engine.EventConditions.container;
import static org.junit.platform.testkit.engine.EventConditions.engine;
import static org.junit.platform.testkit.engine.EventConditions.event;
import static org.junit.platform.testkit.engine.EventConditions.fileEntry;
import static org.junit.platform.testkit.engine.EventConditions.finishedSuccessfully;
import static org.junit.platform.testkit.engine.EventConditions.finishedWithFailure;
import static org.junit.platform.testkit.engine.EventConditions.reportEntry;
import static org.junit.platform.testkit.engine.EventConditions.skippedWithReason;
import static org.junit.platform.testkit.engine.EventConditions.started;
import static org.junit.platform.testkit.engine.EventConditions.test;
import static org.junit.platform.testkit.engine.TestExecutionResultConditions.message;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.ClassTemplate;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.MediaType;
import org.junit.jupiter.api.MethodOrderer.OrderAnnotation;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestInstance.Lifecycle;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.TestReporter;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ClassTemplateInvocationContext;
import org.junit.jupiter.api.extension.ClassTemplateInvocationContextProvider;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestTemplateInvocationContext;
import org.junit.jupiter.api.extension.TestTemplateInvocationContextProvider;
import org.junit.jupiter.api.extension.TestWatcher;
import org.junit.jupiter.api.fixtures.TrackLogRecords;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.platform.commons.logging.LogRecordListener;
import org.junit.platform.engine.UniqueId;
import org.junit.platform.engine.reporting.FileEntry;

/**
 * @since 5.0
 */
class ReportingTests extends AbstractJupiterTestEngineTests {

	@ParameterizedTest
	@CsvSource("""
			PER_CLASS,  1, 7, 5
			PER_METHOD, 0, 9, 7
			""")
	void reportAndFileEntriesArePublished(Lifecycle lifecycle, int containerEntries, int testReportEntries,
			int testFileEntries, @TempDir Path tempDir) {
		var request = request() //
				.selectors(selectClass(MyReportingTestCase.class)) //
				.configurationParameter(DEFAULT_TEST_INSTANCE_LIFECYCLE_PROPERTY_NAME, lifecycle.name()) //
				.outputDirectoryCreator(hierarchicalOutputDirectoryCreator(tempDir));

		var results = executeTests(request);

		results //
				.containerEvents() //
				.assertStatistics(stats -> stats //
						.started(2) //
						.succeeded(2) //
						.reportingEntryPublished(containerEntries) //
						.fileEntryPublished(containerEntries));

		results //
				.testEvents() //
				.assertStatistics(stats -> stats //
						.started(2) //
						.succeeded(2) //
						.reportingEntryPublished(testReportEntries) //
						.fileEntryPublished(testFileEntries)) //
				.assertThatEvents() //
				.haveExactly(2, reportEntry(Map.of("value", "@BeforeEach"))) //
				.haveExactly(2, fileEntry(nameAndContent("beforeEach", MediaType.TEXT_PLAIN_UTF_8))) //
				.haveExactly(1, reportEntry(Map.of())) //
				.haveExactly(1, reportEntry(Map.of("user name", "dk38"))) //
				.haveExactly(1, reportEntry(Map.of("value", "message"))) //
				.haveExactly(1, fileEntry(nameAndContent("succeedingTest", MediaType.APPLICATION_OCTET_STREAM))) //
				.haveExactly(2, reportEntry(Map.of("value", "@AfterEach"))) //
				.haveExactly(2, fileEntry(nameAndContent("afterEach", MediaType.TEXT_PLAIN_UTF_8)));
	}

	@Test
	void entriesPublishedInConstructorAreReportedAfterTestStarted(@TempDir Path tempDir) {
		var request = request() //
				.selectors(selectClass(ConstructorReportingTestCase.class)) //
				.outputDirectoryCreator(hierarchicalOutputDirectoryCreator(tempDir));

		executeTests(request).testEvents().assertEventsMatchExactly( //
			event(test("test"), started()), //
			event(test("test"), reportEntry(Map.of("from", "constructor"))), //
			event(test("test"), fileEntry(entry -> entry.getPath().endsWith("ctor.txt"))), //
			event(test("test"), finishedSuccessfully()));
	}

	static class ConstructorReportingTestCase {

		ConstructorReportingTestCase(TestReporter reporter) {
			reporter.publishEntry("from", "constructor");
			reporter.publishFile("ctor.txt", MediaType.TEXT_PLAIN, path -> Files.writeString(path, "x"));
		}

		@Test
		void test() {
		}

	}

	@Test
	void entriesPublishedInConstructorAreDiscardedForDisabledTest(@TempDir Path tempDir,
			@TrackLogRecords LogRecordListener listener) {
		var request = request() //
				.selectors(selectClass(DisabledConstructorReportingTestCase.class)) //
				.outputDirectoryCreator(hierarchicalOutputDirectoryCreator(tempDir));

		executeTests(request).testEvents().assertEventsMatchExactly( //
			event(test("test"), skippedWithReason("for testing")));

		assertThat(listener.stream(Level.WARNING)).map(LogRecord::getMessage) //
				.singleElement().asString() //
				.startsWith("Discarding report entries for skipped test") //
				.contains("from = 'constructor'", "ctor.txt");
	}

	static class DisabledConstructorReportingTestCase {

		DisabledConstructorReportingTestCase(TestReporter reporter) {
			reporter.publishEntry("from", "constructor");
			reporter.publishFile("ctor.txt", MediaType.TEXT_PLAIN, path -> Files.writeString(path, "x"));
		}

		@Disabled("for testing")
		@Test
		void test() {
		}

	}

	@Test
	void entriesPublishedByExecutionConditionAreReportedAfterContainerOrTestStarted(@TempDir Path tempDir) {
		var request = request() //
				.selectors(selectClass(ConditionReportingTestCase.class)) //
				.outputDirectoryCreator(hierarchicalOutputDirectoryCreator(tempDir));

		executeTests(request).allEvents().assertEventsMatchExactly( //
			event(engine(), started()), //
			event(container("ConditionReportingTestCase"), started()), //
			event(container("ConditionReportingTestCase"), reportEntry(Map.of("from", "condition"))), //
			event(container("ConditionReportingTestCase"),
				fileEntry(entry -> entry.getPath().endsWith("condition.txt"))), //
			event(test("test"), started()), //
			event(test("test"), reportEntry(Map.of("from", "condition"))), //
			event(test("test"), fileEntry(entry -> entry.getPath().endsWith("condition.txt"))), //
			event(test("test"), finishedSuccessfully()), //
			event(container("ConditionReportingTestCase"), finishedSuccessfully()), //
			event(engine(), finishedSuccessfully()));
	}

	@ExtendWith(ReportingCondition.class)
	static class ConditionReportingTestCase {

		@Test
		void test() {
		}

	}

	static class ReportingCondition implements ExecutionCondition {

		@Override
		public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
			context.publishReportEntry("from", "condition");
			context.publishFile("condition.txt", MediaType.TEXT_PLAIN, path -> Files.writeString(path, "x"));
			return ConditionEvaluationResult.enabled("for testing");
		}

	}

	@Test
	void entriesPublishedInFailingConstructorAreReportedAfterTestStarted() {
		executeTestsForClass(FailingConstructorReportingTestCase.class).testEvents().assertEventsMatchExactly( //
			event(test("test"), started()), //
			event(test("test"), reportEntry(Map.of("from", "constructor"))), //
			event(test("test"), finishedWithFailure(message("boom"))));
	}

	static class FailingConstructorReportingTestCase {

		FailingConstructorReportingTestCase(TestReporter reporter) {
			reporter.publishEntry("from", "constructor");
			throw new RuntimeException("boom");
		}

		@Test
		void test() {
		}

	}

	@Test
	void entriesPublishedByFailingExecutionConditionAreReportedAfterContainerStarted() {
		executeTestsForClass(FailingConditionReportingTestCase.class).containerEvents().assertEventsMatchExactly( //
			event(engine(), started()), //
			event(container("FailingConditionReportingTestCase"), started()), //
			event(container("FailingConditionReportingTestCase"), reportEntry(Map.of("from", "condition"))), //
			event(container("FailingConditionReportingTestCase"),
				finishedWithFailure(message(it -> it.endsWith("boom")))), //
			event(engine(), finishedSuccessfully()));
	}

	@ExtendWith(FailingReportingCondition.class)
	static class FailingConditionReportingTestCase {

		@Test
		void test() {
		}

	}

	static class FailingReportingCondition implements ExecutionCondition {

		@Override
		public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
			context.publishReportEntry("from", "condition");
			throw new RuntimeException("boom");
		}

	}

	@Test
	void entriesPublishedByTestWatcherAreDiscardedForDisabledTest(@TrackLogRecords LogRecordListener listener) {
		executeTestsForClass(TestWatcherReportingTestCase.class).testEvents().assertEventsMatchExactly( //
			event(test("test"), skippedWithReason("for testing")));

		assertThat(listener.stream(Level.WARNING)).map(LogRecord::getMessage) //
				.singleElement().asString() //
				.startsWith("Discarding report entries for skipped test") //
				.contains("from = 'testDisabled'");
	}

	@ExtendWith(ReportingTestWatcher.class)
	static class TestWatcherReportingTestCase {

		@Disabled("for testing")
		@Test
		void test() {
		}

	}

	@Test
	void entriesPublishedByTestWatcherAreReportedBeforeTestFinished() {
		executeTestsForClass(SuccessfulTestWatcherReportingTestCase.class).testEvents().assertEventsMatchExactly( //
			event(test("test"), started()), //
			event(test("test"), reportEntry(Map.of("from", "testSuccessful"))), //
			event(test("test"), finishedSuccessfully()));
	}

	@ExtendWith(ReportingTestWatcher.class)
	static class SuccessfulTestWatcherReportingTestCase {

		@Test
		void test() {
		}

	}

	@Test
	void entriesPublishedAfterTestFinishedAreDiscarded(@TrackLogRecords LogRecordListener listener) {
		executeTestsForClass(LateReportingTestCase.class).testEvents() //
				.assertStatistics(stats -> stats.succeeded(2).reportingEntryPublished(0));

		assertThat(listener.stream(Level.WARNING)).map(LogRecord::getMessage) //
				.singleElement().asString() //
				.startsWith("Discarding report entry published after test") //
				.contains("method:first", "has finished", "from = 'second'");
	}

	@TestMethodOrder(OrderAnnotation.class)
	@TestInstance(PER_CLASS)
	static class LateReportingTestCase {

		@Nullable
		TestReporter reporterOfFirstTest;

		@Test
		@Order(1)
		void first(TestReporter reporter) {
			reporterOfFirstTest = reporter;
		}

		@Test
		@Order(2)
		void second() {
			requireNonNull(reporterOfFirstTest).publishEntry("from", "second");
		}

	}

	static class ReportingTestWatcher implements TestWatcher {

		@Override
		public void testSuccessful(ExtensionContext context) {
			context.publishReportEntry("from", "testSuccessful");
		}

		@Override
		public void testDisabled(ExtensionContext context, Optional<String> reason) {
			context.publishReportEntry("from", "testDisabled");
		}

	}

	@ParameterizedTest
	@ValueSource(classes = { DisablingClassConditionReportingTestCase.class,
			DisablingMethodConditionReportingTestCase.class })
	void entriesPublishedByDisablingExecutionConditionAreDiscarded(Class<?> testClass,
			@TrackLogRecords LogRecordListener listener) {
		executeTestsForClass(testClass).allEvents() //
				.assertStatistics(stats -> stats.skipped(1).reportingEntryPublished(0));

		assertThat(listener.stream(Level.WARNING)).map(LogRecord::getMessage) //
				.singleElement().asString() //
				.startsWith("Discarding report entries for skipped test") //
				.contains("from = 'condition'");
	}

	@ExtendWith(DisablingReportingCondition.class)
	static class DisablingClassConditionReportingTestCase {

		@Test
		void test() {
		}

	}

	static class DisablingMethodConditionReportingTestCase {

		@ExtendWith(DisablingReportingCondition.class)
		@Test
		void test() {
		}

	}

	static class DisablingReportingCondition implements ExecutionCondition {

		@Override
		public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
			context.publishReportEntry("from", "condition");
			return ConditionEvaluationResult.disabled("for testing");
		}

	}

	@ParameterizedTest
	@ValueSource(classes = { NestedConstructorReportingTestCase.class, TestFactoryConstructorReportingTestCase.class,
			RepeatedTestConstructorReportingTestCase.class, ParameterizedTestConstructorReportingTestCase.class,
			ParameterizedClassConstructorReportingTestCase.class, TestTemplateInvocationReportingTestCase.class,
			ClassTemplateInvocationReportingTestCase.class })
	void entriesPublishedBeforeContainerOrTestStartedAreReportedAfterwards(Class<?> testClass) {
		var results = executeTestsForClass(testClass);

		results.allEvents().assertStatistics(stats -> stats.failed(0));
		assertThat(results.allEvents().reportingEntryPublished().count()).isPositive();

		var started = new HashSet<UniqueId>();
		results.allEvents().stream().forEach(event -> {
			var uniqueId = event.getTestDescriptor().getUniqueId();
			switch (event.getType()) {
				case STARTED -> started.add(uniqueId);
				case REPORTING_ENTRY_PUBLISHED -> assertThat(started).contains(uniqueId);
				default -> {
				}
			}
		});
	}

	static class NestedConstructorReportingTestCase {

		@Nested
		class Inner {

			Inner(TestReporter reporter) {
				reporter.publishEntry("from", "constructor");
			}

			@Test
			void test() {
			}

		}

	}

	static class TestFactoryConstructorReportingTestCase {

		TestFactoryConstructorReportingTestCase(TestReporter reporter) {
			reporter.publishEntry("from", "constructor");
		}

		@TestFactory
		DynamicTest test() {
			return dynamicTest("dynamic", () -> {
			});
		}

	}

	static class RepeatedTestConstructorReportingTestCase {

		RepeatedTestConstructorReportingTestCase(TestReporter reporter) {
			reporter.publishEntry("from", "constructor");
		}

		@RepeatedTest(1)
		void test() {
		}

	}

	static class ParameterizedTestConstructorReportingTestCase {

		ParameterizedTestConstructorReportingTestCase(TestReporter reporter) {
			reporter.publishEntry("from", "constructor");
		}

		@ParameterizedTest
		@ValueSource(ints = 1)
		void test(int value) {
		}

	}

	@ParameterizedClass
	@ValueSource(ints = 1)
	static class ParameterizedClassConstructorReportingTestCase {

		@Parameter
		int value;

		ParameterizedClassConstructorReportingTestCase(TestReporter reporter) {
			reporter.publishEntry("from", "constructor");
		}

		@Test
		void test() {
		}

	}

	static class TestTemplateInvocationReportingTestCase {

		@TestTemplate
		@ExtendWith(ReportingInvocationContextProvider.class)
		void test() {
		}

	}

	@ClassTemplate
	@ExtendWith(ReportingInvocationContextProvider.class)
	static class ClassTemplateInvocationReportingTestCase {

		@Test
		void test() {
		}

	}

	static class ReportingInvocationContextProvider
			implements TestTemplateInvocationContextProvider, ClassTemplateInvocationContextProvider {

		@Override
		public boolean supportsTestTemplate(ExtensionContext context) {
			return true;
		}

		@Override
		public Stream<TestTemplateInvocationContext> provideTestTemplateInvocationContexts(ExtensionContext context) {
			return Stream.of(new TestTemplateInvocationContext() {
				@Override
				public void prepareInvocation(ExtensionContext context) {
					context.publishReportEntry("from", "prepareInvocation");
				}
			});
		}

		@Override
		public boolean supportsClassTemplate(ExtensionContext context) {
			return true;
		}

		@Override
		public Stream<ClassTemplateInvocationContext> provideClassTemplateInvocationContexts(ExtensionContext context) {
			return Stream.of(new ClassTemplateInvocationContext() {
				@Override
				public void prepareInvocation(ExtensionContext context) {
					context.publishReportEntry("from", "prepareInvocation");
				}
			});
		}

	}

	static class MyReportingTestCase {

		MyReportingTestCase(TestReporter reporter) {
			// Reported on class-level for PER_CLASS lifecycle and on method-level for PER_METHOD lifecycle
			reporter.publishEntry("Constructor");
			reporter.publishFile("constructor", MediaType.TEXT_PLAIN_UTF_8,
				file -> Files.writeString(file, "constructor"));
		}

		@BeforeEach
		void beforeEach(TestReporter reporter) {
			reporter.publishEntry("@BeforeEach");
			reporter.publishFile("beforeEach", MediaType.TEXT_PLAIN_UTF_8,
				file -> Files.writeString(file, "beforeEach"));
		}

		@AfterEach
		void afterEach(TestReporter reporter) {
			reporter.publishEntry("@AfterEach");
			reporter.publishFile("afterEach", MediaType.TEXT_PLAIN_UTF_8, file -> Files.writeString(file, "afterEach"));
		}

		@Test
		void succeedingTest(TestReporter reporter) {
			reporter.publishEntry(Map.of());
			reporter.publishEntry("user name", "dk38");
			reporter.publishEntry("message");
			reporter.publishFile("succeedingTest", MediaType.APPLICATION_OCTET_STREAM,
				file -> Files.writeString(file, "succeedingTest"));
		}

		@SuppressWarnings("DataFlowIssue")
		@Test
		void invalidReportData(TestReporter reporter) {

			// Maps
			Map<String, String> map = new HashMap<>();

			map.put("key", null);
			assertPreconditionViolationFor(() -> reporter.publishEntry(map));

			map.clear();
			map.put(null, "value");
			assertPreconditionViolationFor(() -> reporter.publishEntry(map));

			assertPreconditionViolationFor(() -> reporter.publishEntry((Map<String, String>) null));

			// Key-Value pair
			assertPreconditionViolationFor(() -> reporter.publishEntry(null, "bar"));
			assertPreconditionViolationFor(() -> reporter.publishEntry("foo", null));

			// Value
			assertPreconditionViolationFor(() -> reporter.publishEntry((String) null));
		}

	}

	private static Predicate<FileEntry> nameAndContent(String expectedName, MediaType mediaType) {
		Predicate<Path> filePredicate = file -> {
			try {
				return Path.of(expectedName).equals(file.getFileName()) && expectedName.equals(Files.readString(file));
			}
			catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		};
		return fileEntry -> filePredicate.test(fileEntry.getPath()) //
				&& mediaType.toString().equals(fileEntry.getMediaType().orElse(null));
	}

}
