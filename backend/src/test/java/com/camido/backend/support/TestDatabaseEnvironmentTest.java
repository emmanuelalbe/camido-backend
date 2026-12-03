package com.camido.backend.support;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

class TestDatabaseEnvironmentTest {

	@Test
	void mismaBaseQueDesarrolloEstaBloqueada() {
		assertTrue(
				TestDatabaseEnvironment.sameDevTarget("h", "db", "h", "db"),
				"mismo host y nombre deben considerarse entorno compartido");
	}

	@Test
	void sinVariablesDbTestFallaAlExigirConfiguracion() {
		IllegalStateException error = assertThrows(
				IllegalStateException.class,
				() -> TestDatabaseEnvironment.requireConfigured(Map.of()));
		assertTrue(error.getMessage().contains("DB_TEST_"), error.getMessage());
	}

	@Test
	void dbTestIgualADevQuedaBloqueada() {
		Map<String, String> entorno = Map.of(
				"DB_TEST_HOST", "pooler.example.com",
				"DB_TEST_PORT", "5432",
				"DB_TEST_NAME", "postgres",
				"DB_TEST_USER", "tester",
				"DB_TEST_PASSWORD", "secret",
				"DB_HOST", "pooler.example.com",
				"DB_NAME", "postgres");
		IllegalStateException error = assertThrows(
				IllegalStateException.class,
				() -> TestDatabaseEnvironment.requireConfigured(entorno));
		assertTrue(error.getMessage().contains("mismo host"), error.getMessage());
	}
}