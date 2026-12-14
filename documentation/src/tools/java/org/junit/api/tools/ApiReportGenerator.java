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

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Objects.requireNonNull;
import static java.util.stream.Collectors.toCollection;
import static java.util.stream.Collectors.toUnmodifiableSet;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.UncheckedIOException;
import java.lang.module.ModuleFinder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.Stream;

import io.github.classgraph.ClassGraph;
import io.github.classgraph.ClassInfo;
import io.github.classgraph.ClassMemberInfo;
import io.github.classgraph.FieldInfo;
import io.github.classgraph.MethodInfo;
import io.github.classgraph.ScanResult;

import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;
import org.junit.platform.commons.logging.Logger;
import org.junit.platform.commons.logging.LoggerFactory;

/**
 * @since 1.0
 */
class ApiReportGenerator {

	private static final Logger logger = LoggerFactory.getLogger(ApiReportGenerator.class);
	private static final String EOL = System.lineSeparator();

	public static void main(String... args) {

		// CAUTION: The output produced by this method is used to
		//          generate a table in the User Guide.

		try (var scanResult = scanClasspath()) {

			var apiReport = generateReport(scanResult);

			// ApiReportWriter reportWriter = new MarkdownApiReportWriter(apiReport);
			ApiReportWriter reportWriter = new AsciidocApiReportWriter(apiReport);
			// ApiReportWriter reportWriter = new HtmlApiReportWriter(apiReport);

			// reportWriter.printReportHeader(new PrintWriter(System.out, true));

			// Print report for all Usage enum constants
			// reportWriter.printDeclarationInfo(new PrintWriter(System.out, true), EnumSet.allOf(Status.class));

			// Print report only for specific Status constants, defaults to only EXPERIMENTAL
			parseArgs(args).forEach((status, opener) -> {
				try (var stream = opener.openStream()) {
					var writer = new PrintWriter(stream == null ? System.out : stream, true, UTF_8);
					reportWriter.printDeclarationInfo(writer, status);
				}
				catch (IOException e) {
					throw new UncheckedIOException("Failed to write report", e);
				}
			});
		}
	}

	// -------------------------------------------------------------------------

	private static Map<QualifiedStatus, StreamOpener> parseArgs(String[] args) {
		var outputByStatus = new HashMap<QualifiedStatus, StreamOpener>();
		if (args.length == 0) {
			outputByStatus.put(new QualifiedStatus(Status.EXPERIMENTAL, DeprecatedStatus.ANY), () -> null);
		}
		else {
			Arrays.stream(args) //
					.map(arg -> arg.split("=", 2)) //
					.forEach(parts -> {
						var statusParts = parts[0].split("\\+", 2);
						var status = Status.valueOf(statusParts[0]);
						var deprecated = statusParts.length < 2 ? DeprecatedStatus.ANY
								: DeprecatedStatus.valueOf(statusParts[1]);
						var statusDeprecated = new QualifiedStatus(status, deprecated);
						outputByStatus.put(statusDeprecated, //
							() -> parts.length < 2 //
									? null //
									: new BufferedOutputStream(Files.newOutputStream(Path.of(parts[1]))) //
						);
					});
		}
		return outputByStatus;
	}

	private interface StreamOpener {
		OutputStream openStream() throws IOException;
	}

	private static ApiReport generateReport(ScanResult scanResult) {
		var declarations = new Declarations();
		var types = collectTypes(scanResult);
		types.stream() //
				.map(Declaration.Type::new) //
				.forEach(declarations::add);

		collectMethods(scanResult) //
				.map(Declaration.Method::new) //
				.filter(declarations::containsSummarizingTypeDeclaration) //
				.forEach(method -> {
					types.add(method.classInfo());
					declarations.add(method);
				});

		collectFields(scanResult) //
				.map(Declaration.Field::new) //
				.filter(declarations::containsSummarizingTypeDeclaration) //
				.forEach(method -> {
					types.add(method.classInfo());
					declarations.add(method);
				});

		collectEnumValues(scanResult) //
				.map(Declaration.Field::new) //
				.filter(declarations::containsSummarizingTypeDeclaration) //
				.forEach(method -> {
					types.add(method.classInfo());
					declarations.add(method);
				});

		return new ApiReport(types, declarations.byQualifiedStatus);
	}

	private static class Declarations {

		private final Map<QualifiedStatus, List<Declaration>> byQualifiedStatus = new HashMap<>();

		Declarations() {
			for (var apiStatus : Status.values()) {
				for (DeprecatedStatus deprecatedStatus : DeprecatedStatus.values()) {
					byQualifiedStatus.put(new QualifiedStatus(apiStatus, deprecatedStatus), new ArrayList<>());
				}
			}
		}

		boolean containsSummarizingTypeDeclaration(Declaration declaration) {
			return byQualifiedStatus.get(declaration.qualifiedStatus()) //
					.contains(new Declaration.Type(declaration.classInfo()));
		}

		public void add(Declaration declaration) {
			byQualifiedStatus.get(declaration.qualifiedStatus()).add(declaration);
		}
	}

	private static ScanResult scanClasspath() {
		// scan all types below "org.junit" package
		var classGraph = new ClassGraph() //
				.acceptPackages("org.junit") //
				.rejectPackages("**.shadow", "org.opentest4j", "org.junit.platform.commons.logging",
					"org.junit.platform.commons.util") //
				.enableNonSystemModules() //
				.disableNestedJarScanning() //
				.enableClassInfo() //
				.enableMethodInfo() //
				.enableAnnotationInfo() //
				.enableFieldInfo();
		var apiClasspath = System.getProperty("api.modulePath");
		var apiModules = System.getProperty("api.moduleNames");
		if (apiClasspath != null && apiModules != null) {
			var paths = Arrays.stream(apiClasspath.split(File.pathSeparator)).map(Path::of).toArray(Path[]::new);
			var bootLayer = ModuleLayer.boot();
			var roots = Arrays.stream(apiModules.split(",")).collect(toUnmodifiableSet());
			var configuration = bootLayer.configuration().resolveAndBind(ModuleFinder.of(), ModuleFinder.of(paths),
				roots);
			var layer = bootLayer.defineModulesWithOneLoader(configuration, ClassLoader.getPlatformClassLoader());
			classGraph = classGraph.enableModuleLayers(layer);
		}
		else {
			classGraph = classGraph.enableClasspath();
		}
		return classGraph.scan();
	}

	private static SortedSet<ClassInfo> collectTypes(ScanResult scanResult) {
		var types = scanResult.getClassesWithAnnotation(API.class).stream() //
				.filter(it -> !it.getAllAnnotationInfo(API.class).isInherited()) //
				.collect(toCollection(TreeSet::new));

		logger.debug(() -> {
			var builder = new StringBuilder("Listing of all " + types.size() + " annotated types:");
			builder.append(EOL);
			types.forEach(e -> builder.append(e.getName()).append(EOL));
			return builder.toString();
		});

		return types;
	}

	private static Stream<MethodInfo> collectMethods(ScanResult scanResult) {
		return scanResult.getClassesWithMethodAnnotation(API.class).stream() //
				.flatMap(type -> type.getDeclaredMethodAndConstructorInfo().stream()) //
				.filter(m -> hasAPiAnnotation(m) || (classHasApiAnnotation(m) && isDeprecated(m)));
	}

	private static Stream<FieldInfo> collectFields(ScanResult scanResult) {
		return scanResult.getClassesWithFieldAnnotation(API.class).stream() //
				.flatMap(type -> type.getFieldInfo().stream()) //
				.filter(m -> hasAPiAnnotation(m) || (classHasApiAnnotation(m) && isDeprecated(m)));
	}

	private static Stream<FieldInfo> collectEnumValues(ScanResult scanResult) {
		return scanResult.getClassesWithFieldAnnotation(API.class).stream() //
				.filter(ClassInfo::isEnum).flatMap(type -> type.getEnumConstants().stream()) //
				.filter(m -> hasAPiAnnotation(m) || (classHasApiAnnotation(m) && isDeprecated(m)));
	}

	private static boolean classHasApiAnnotation(ClassMemberInfo m) {
		var classInfo = requireNonNull(m.getClassInfo());
		return classInfo.getAllAnnotationInfo(API.class) != null;
	}

	private static boolean isDeprecated(ClassMemberInfo m) {
		return m.getAllAnnotationInfo(Deprecated.class) != null;
	}

	private static boolean hasAPiAnnotation(ClassMemberInfo m) {
		return m.getAllAnnotationInfo(API.class) != null;
	}

	private ApiReportGenerator() {
	}

}
