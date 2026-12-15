/*
 * Copyright 2015-2026 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * https://www.eclipse.org/legal/epl-v20.html
 */

package org.junit.api.tools;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toList;

import java.io.PrintWriter;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.jspecify.annotations.NonNull;

/**
 * @since 1.0
 */
abstract class AbstractApiReportWriter implements ApiReportWriter {

	protected static final int NAME_COLUMN_WIDTH = 128;

	private final ApiReport apiReport;

	AbstractApiReportWriter(ApiReport apiReport) {
		this.apiReport = apiReport;
	}

	@Override
	public void printDeclarationInfo(PrintWriter out, QualifiedStatus status) {
		var declarationsByModule = declarationsMatching(status) //
				.sorted() //
				.collect(groupingBy(Declaration::moduleName, TreeMap::new, toList()));

		if (declarationsByModule.isEmpty()) {
			var deprecatedStatusText = switch (status.deprecatedStatus()) {
				case ANY, NOT_DEPRECATED -> "";
				case DEPRECATED -> "deprecated ";
			};
			out.println(paragraph("NOTE: There are currently no %sAPIs annotated with %s." //
					.formatted(deprecatedStatusText, code("@API(status = %s)".formatted(status.apiStatus().name())))));
			return;
		}

		declarationsByModule.forEach((moduleName, moduleDeclarations) -> {
			out.println(h3("Module " + moduleName));
			out.println();
			moduleDeclarations.stream() //
					.collect(groupingBy(Declaration::packageName, TreeMap::new, toList())) //
					.forEach((packageName, packageDeclarations) -> {
						out.println(h4("Package " + packageName));
						out.println();
						printDeclarationTableHeader(out);
						packageDeclarations.forEach(it -> printDeclarationTableRow(it, out));
						printDeclarationTableFooter(out);
						out.println();
					});
		});
	}

	private Stream<Declaration> declarationsMatching(QualifiedStatus status) {
		return switch (status.deprecatedStatus()) {
			case ANY -> apiReport.declarations().entrySet().stream() //
					.filter(entry -> entry.getKey().apiStatus() == status.apiStatus()) //
					.map(Map.Entry::getValue) //
					.flatMap(Collection::stream);
			case DEPRECATED, NOT_DEPRECATED -> apiReport.declarations().get(status).stream();
		};
	}

	protected abstract String h1(String header);

	protected abstract String h2(String header);

	protected abstract String h3(String header);

	protected abstract String h4(String header);

	protected abstract String code(String element);

	protected abstract String italic(String element);

	protected String paragraph(String element) {
		return element;
	}

	protected abstract void printDeclarationTableHeader(PrintWriter out);

	protected abstract void printDeclarationTableRow(Declaration declaration, PrintWriter out);

	protected abstract void printDeclarationTableFooter(PrintWriter out);

}
