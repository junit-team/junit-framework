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

import java.util.ArrayList;
import java.util.List;

import org.junit.platform.commons.logging.Logger;
import org.junit.platform.commons.logging.LoggerFactory;
import org.junit.platform.engine.EngineExecutionListener;
import org.junit.platform.engine.TestDescriptor;
import org.junit.platform.engine.reporting.FileEntry;
import org.junit.platform.engine.reporting.ReportEntry;

/**
 * @since 6.2
 */
class EntryReporter {

	private static final Logger logger = LoggerFactory.getLogger(EntryReporter.class);

	private final EngineExecutionListener listener;
	private final TestDescriptor testDescriptor;
	private final List<Object> deferredEntries = new ArrayList<>();
	private State state = State.DEFERRING;

	EntryReporter(EngineExecutionListener listener, TestDescriptor testDescriptor) {
		this.listener = listener;
		this.testDescriptor = testDescriptor;
	}

	void publish(ReportEntry entry) {
		if (!deferOrDiscard(entry)) {
			listener.reportingEntryPublished(testDescriptor, entry);
		}
	}

	void publish(FileEntry entry) {
		if (!deferOrDiscard(entry)) {
			listener.fileEntryPublished(testDescriptor, entry);
		}
	}

	private synchronized boolean deferOrDiscard(Object entry) {
		return switch (state) {
			case DEFERRING -> {
				deferredEntries.add(entry);
				yield true;
			}
			case REPORTING -> false;
			case SKIPPED -> {
				logger.warn(
					() -> "Discarding report entry published after test with unique ID %s was skipped: %s".formatted(
						testDescriptor.getUniqueId(), entry));
				yield true;
			}
			case FINISHED -> {
				logger.warn(
					() -> "Discarding report entry published after test with unique ID %s has finished: %s".formatted(
						testDescriptor.getUniqueId(), entry));
				yield true;
			}
		};
	}

	/**
	 * Report all deferred entries and report subsequent entries immediately.
	 *
	 * <p>Does nothing unless entries are currently being deferred.
	 */
	synchronized void reportDeferredEntries() {
		if (state == State.DEFERRING) {
			state = State.REPORTING;
			for (var entry : deferredEntries) {
				if (entry instanceof ReportEntry reportEntry) {
					listener.reportingEntryPublished(testDescriptor, reportEntry);
				}
				else if (entry instanceof FileEntry fileEntry) {
					listener.fileEntryPublished(testDescriptor, fileEntry);
				}
			}
			deferredEntries.clear();
		}
	}

	/**
	 * Discard all deferred entries and discard subsequent entries immediately.
	 *
	 * <p>Does nothing unless entries are currently being deferred.
	 */
	synchronized void discardDeferredEntriesForSkippedDescriptor() {
		if (state == State.DEFERRING) {
			state = State.SKIPPED;
			if (!deferredEntries.isEmpty()) {
				logger.warn(() -> "Discarding report entries for skipped test with unique ID %s: %s".formatted(
					testDescriptor.getUniqueId(), deferredEntries));
				deferredEntries.clear();
			}
		}
	}

	/**
	 * Discard subsequent entries immediately.
	 *
	 * <p>Does nothing unless entries are currently being reported.
	 */
	synchronized void discardSubsequentEntriesForFinishedDescriptor() {
		if (state == State.REPORTING) {
			state = State.FINISHED;
		}
	}

	private enum State {
		DEFERRING, SKIPPED, REPORTING, FINISHED
	}

}
