package com.camido.backend.institucion;

import java.util.UUID;

public record InstitucionDashboardResponse(
		UUID id,
		String nombre,
		String codigo,
		long sedesActivas,
		long profesoresActivos,
		long alumnosActivos,
		SedeResumenResponse sedePrincipal) {

	public record SedeResumenResponse(
			UUID id,
			String nombre,
			boolean esPrincipal) {
	}
}
