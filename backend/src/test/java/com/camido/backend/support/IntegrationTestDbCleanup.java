package com.camido.backend.support;

import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Limpieza ordenada respetando FKs de sedes (V5+).
 */
public final class IntegrationTestDbCleanup {

	private IntegrationTestDbCleanup() {
	}

	public static void borrarSedesDeInstitucion(JdbcTemplate jdbc, UUID institucionId) {
		jdbc.update(
				"""
				DELETE FROM sede_responsable_historial
				WHERE sede_id IN (SELECT id FROM sedes WHERE institucion_id = ?)
				""",
				institucionId);
		jdbc.update(
				"""
				DELETE FROM sede_fotografias
				WHERE sede_id IN (SELECT id FROM sedes WHERE institucion_id = ?)
				""",
				institucionId);
		jdbc.update(
				"""
				DELETE FROM sede_horarios
				WHERE sede_id IN (SELECT id FROM sedes WHERE institucion_id = ?)
				""",
				institucionId);
		jdbc.update("DELETE FROM sedes WHERE institucion_id = ?", institucionId);
	}

	public static void borrarSede(JdbcTemplate jdbc, UUID sedeId) {
		jdbc.update("DELETE FROM sede_responsable_historial WHERE sede_id = ?", sedeId);
		jdbc.update("DELETE FROM sede_fotografias WHERE sede_id = ?", sedeId);
		jdbc.update("DELETE FROM sede_horarios WHERE sede_id = ?", sedeId);
		jdbc.update("DELETE FROM sedes WHERE id = ?", sedeId);
	}
}