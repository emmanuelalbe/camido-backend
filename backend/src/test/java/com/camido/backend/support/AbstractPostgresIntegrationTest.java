package com.camido.backend.support;

import org.junit.jupiter.api.BeforeAll;
import org.springframework.test.context.ActiveProfiles;

/**
 * Base para pruebas que levantan el contexto Spring contra PostgreSQL de pruebas ({@code DB_TEST_*}).
 */
@ActiveProfiles("integration-test")
public abstract class AbstractPostgresIntegrationTest {

	@BeforeAll
	static void exigirBaseDePruebas() {
		TestDatabaseEnvironment.requireConfigured();
	}
}