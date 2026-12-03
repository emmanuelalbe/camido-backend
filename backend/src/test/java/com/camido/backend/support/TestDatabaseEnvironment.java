package com.camido.backend.support;

import java.util.Objects;

/**
 * Comprueba que las pruebas de integración usen solo {@code DB_TEST_*}, separadas del entorno {@code DB_*}.
 */
public final class TestDatabaseEnvironment {

	private TestDatabaseEnvironment() {
	}

	public static void requireConfigured() {
		requireConfigured(System.getenv());
	}

	static void requireConfigured(java.util.Map<String, String> entorno) {
		String host = leer(entorno, "DB_TEST_HOST");
		String port = leer(entorno, "DB_TEST_PORT");
		String name = leer(entorno, "DB_TEST_NAME");
		String user = leer(entorno, "DB_TEST_USER");
		String password = leer(entorno, "DB_TEST_PASSWORD");

		if (host == null || port == null || name == null || user == null || password == null) {
			throw new IllegalStateException("""
					Pruebas de integración bloqueadas: faltan variables DB_TEST_HOST, DB_TEST_PORT, \
					DB_TEST_NAME, DB_TEST_USER y DB_TEST_PASSWORD.
					Configurá una base PostgreSQL aislada y ejecutá: ./mvnw test -Pintegration
					""");
		}

		String devHost = leer(entorno, "DB_HOST");
		String devName = leer(entorno, "DB_NAME");
		if (devHost != null && devName != null
				&& host.equalsIgnoreCase(devHost)
				&& name.equalsIgnoreCase(devName)) {
			throw new IllegalStateException("""
					Pruebas de integración bloqueadas: DB_TEST_* apunta al mismo host y base que DB_* \
					(entorno de desarrollo). Usá una base distinta (p. ej. otro DB_NAME en Supabase o PostgreSQL local).
					""");
		}
	}

	public static String sanitizedConnectionSummary() {
		requireConfigured();
		return "jdbc:postgresql://" + leer(System.getenv(), "DB_TEST_HOST")
				+ ":" + leer(System.getenv(), "DB_TEST_PORT")
				+ "/" + leer(System.getenv(), "DB_TEST_NAME")
				+ " (user=" + leer(System.getenv(), "DB_TEST_USER") + ")";
	}

	private static String leer(java.util.Map<String, String> entorno, String key) {
		String value = entorno.get(key);
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}

	static boolean sameDevTarget(String testHost, String testName, String devHost, String devName) {
		return Objects.equals(testHost, devHost) && Objects.equals(testName, devName);
	}
}