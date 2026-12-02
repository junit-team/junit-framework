/*
 * Copyright 2026 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * https://www.eclipse.org/legal/epl-v20.html
 */

package org.junit.jupiter.engine.execution;

import static org.apiguardian.api.API.Status.INTERNAL;

import java.util.ArrayList;
import java.util.List;

import org.apiguardian.api.API;
import org.junit.platform.commons.logging.Logger;
import org.junit.platform.commons.logging.LoggerFactory;
import org.junit.platform.commons.util.Preconditions;
import org.junit.platform.engine.EngineExecutionListener;
import org.junit.platform.engine.TestDescriptor;
import org.junit.platform.engine.reporting.FileEntry;
import org.junit.platform.engine.reporting.ReportEntry;

/**
 * @since 6.2
 */
@API(status = INTERNAL, since = "6.2")
public class EntryReporter {

	private static final Logger LOGGER = LoggerFactory.getLogger(EntryReporter.class);

	private final EngineExecutionListener listener;
	private final TestDescriptor testDescriptor;
	private final List<Object> deferredEntries = new ArrayList<>();
	private State state = State.DEFERRING;

	public EntryReporter(EngineExecutionListener listener, TestDescriptor testDescriptor) {
		this.listener = listener;
		this.testDescriptor = testDescriptor;
	}

	public void publish(TestDescriptor testDescriptor, ReportEntry entry) {
		checkEvent(testDescriptor);
		if (!deferOrDiscard(entry)) {
			listener.reportingEntryPublished(testDescriptor, entry);
		}
	}

	public void publish(TestDescriptor testDescriptor, FileEntry entry) {
		checkEvent(testDescriptor);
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
			case DISCARDING -> {
				LOGGER.warn(
					() -> "Discarding report entry published after test with unique ID %s was skipped: %s".formatted(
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
	public synchronized void reportDeferredEntries() {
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
	public synchronized void discardDeferredEntriesForSkippedDescriptor() {
		if (state == State.DEFERRING) {
			state = State.DISCARDING;
			if (!deferredEntries.isEmpty()) {
				LOGGER.warn(() -> "Discarding report entries for skipped test with unique ID %s: %s".formatted(
					testDescriptor.getUniqueId(), deferredEntries));
				deferredEntries.clear();
			}
		}
	}

	private void checkEvent(TestDescriptor testDescriptor) {
		Preconditions.condition(this.testDescriptor.equals(testDescriptor),
			() -> "Received event for wrong TestDescriptor: " + testDescriptor);
	}

	private enum State {
		DEFERRING, REPORTING, DISCARDING
	}

}
