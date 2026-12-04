/*
 * Copyright 2026 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * https://www.eclipse.org/legal/epl-v20.html
 */

package org.junit.jupiter.engine.descriptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import java.nio.file.Path;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;
import java.util.logging.LogRecord;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.fixtures.TrackLogRecords;
import org.junit.platform.commons.logging.LogRecordListener;
import org.junit.platform.engine.EngineExecutionListener;
import org.junit.platform.engine.TestDescriptor;
import org.junit.platform.engine.reporting.FileEntry;
import org.junit.platform.engine.reporting.ReportEntry;

@NullMarked
class EntryReporterTests {

	private final EngineExecutionListener listener = mock();
	private final TestDescriptor testDescriptor = mock();
	private final EntryReporter reporter = new EntryReporter(listener, testDescriptor);

	private final ReportEntry reportEntry = ReportEntry.from("key", "value");
	private final FileEntry fileEntry = FileEntry.from(Path.of("file.txt"), null);
	private final ReportEntry lateEntry = ReportEntry.from("late", "entry");

	@Test
	void defersEntriesUntilTestIsStarted() {
		reporter.publish(reportEntry);
		reporter.publish(fileEntry);

		verifyNoInteractions(listener);

		reporter.reportDeferredEntries();
		reporter.publish(lateEntry);

		var inOrder = inOrder(listener);
		inOrder.verify(listener).reportingEntryPublished(testDescriptor, reportEntry);
		inOrder.verify(listener).fileEntryPublished(testDescriptor, fileEntry);
		inOrder.verify(listener).reportingEntryPublished(testDescriptor, lateEntry);
		verifyNoMoreInteractions(listener);
	}

	@Test
	void discardsDeferredAndSubsequentEntriesForSkippedTest(@TrackLogRecords LogRecordListener logRecords) {
		reporter.publish(reportEntry);
		reporter.discardDeferredEntriesForSkippedDescriptor();
		reporter.publish(lateEntry);

		verifyNoInteractions(listener);
		assertThat(logRecords.stream(EntryReporter.class, Level.WARNING)).map(LogRecord::getMessage) //
				.satisfiesExactly( //
					it -> assertThat(it) //
							.startsWith("Discarding report entries for skipped test") //
							.contains("key = 'value'"), //
					it -> assertThat(it) //
							.startsWith("Discarding report entry published after test") //
							.contains("was skipped", "late = 'entry'") //
							.doesNotContain("key = 'value'"));
	}

	@Test
	void discardsEntriesPublishedAfterTestFinished(@TrackLogRecords LogRecordListener logRecords) {
		reporter.reportDeferredEntries();
		reporter.publish(reportEntry);
		reporter.discardSubsequentEntriesForFinishedDescriptor();
		reporter.publish(lateEntry);

		verify(listener).reportingEntryPublished(testDescriptor, reportEntry);
		verifyNoMoreInteractions(listener);
		assertThat(logRecords.stream(EntryReporter.class, Level.WARNING)).map(LogRecord::getMessage) //
				.singleElement().asString() //
				.startsWith("Discarding report entry published after test") //
				.contains("has finished", "late = 'entry'");
	}

	@Test
	void reportsEntriesAfterTestWasStarted(@TrackLogRecords LogRecordListener logRecords) {
		reporter.reportDeferredEntries();
		reporter.publish(reportEntry);

		reporter.discardDeferredEntriesForSkippedDescriptor();

		inOrder(listener).verify(listener).reportingEntryPublished(testDescriptor, reportEntry);
		assertThat(logRecords.stream(EntryReporter.class, Level.WARNING)).isEmpty();
	}

	@Test
	@Timeout(10)
	void reportsEntriesPublishedConcurrentlyAfterDeferredEntries() throws Exception {
		var entries = new CopyOnWriteArrayList<>();
		var concurrentReporter = new AtomicReference<EntryReporter>();
		var publisher = new Thread(() -> concurrentReporter.get().publish(lateEntry));
		concurrentReporter.set(new EntryReporter(new EngineExecutionListener() {
			@Override
			public void reportingEntryPublished(TestDescriptor testDescriptor, ReportEntry entry) {
				entries.add(entry);
				if (entry == reportEntry) {
					// Let the other thread publish while deferred entries are still being reported
					publisher.start();
					while (publisher.getState() != Thread.State.BLOCKED && publisher.isAlive()) {
						Thread.onSpinWait();
					}
				}
			}

			@Override
			public void fileEntryPublished(TestDescriptor testDescriptor, FileEntry entry) {
				entries.add(entry);
			}
		}, testDescriptor));
		concurrentReporter.get().publish(reportEntry);
		concurrentReporter.get().publish(fileEntry);

		concurrentReporter.get().reportDeferredEntries();
		publisher.join();

		assertThat(entries).containsExactly(reportEntry, fileEntry, lateEntry);
	}

}
