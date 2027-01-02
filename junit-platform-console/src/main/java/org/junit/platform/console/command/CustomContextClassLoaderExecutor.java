/*
 * Copyright 2015-2026 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * https://www.eclipse.org/legal/epl-v20.html
 */

package org.junit.platform.console.command;

import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

/**
 * @since 1.0
 */
class CustomContextClassLoaderExecutor {

	private final @Nullable CustomClassLoader customClassLoader;
	private final CustomClassLoaderCloseStrategy closeStrategy;

	CustomContextClassLoaderExecutor(@Nullable CustomClassLoader customClassLoader) {
		this(customClassLoader, CustomClassLoaderCloseStrategy.CLOSE_AFTER_CALLING_LAUNCHER);
	}

	CustomContextClassLoaderExecutor(@Nullable CustomClassLoader customClassLoader,
			CustomClassLoaderCloseStrategy closeStrategy) {
		this.customClassLoader = customClassLoader;
		this.closeStrategy = closeStrategy;
	}

	<T extends @Nullable Object> T invoke(Supplier<T> supplier) {
		if (customClassLoader != null) {
			// Only get/set context class loader when necessary to prevent problems with
			// security managers
			return replaceThreadContextClassLoaderAndInvoke(customClassLoader, supplier);
		}
		return supplier.get();
	}

	private <T extends @Nullable Object> T replaceThreadContextClassLoaderAndInvoke(CustomClassLoader customClassLoader,
			Supplier<T> supplier) {
		ClassLoader originalClassLoader = Thread.currentThread().getContextClassLoader();
		try {
			Thread.currentThread().setContextClassLoader(customClassLoader);
			return supplier.get();
		}
		finally {
			Thread.currentThread().setContextClassLoader(originalClassLoader);
			closeStrategy.handle(customClassLoader);
		}
	}

}
