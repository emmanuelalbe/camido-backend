package com.camido.backend.institucion;

import java.util.List;
import java.util.UUID;

public record InstitucionDetalleResponse(
		UUID id,
		String nombre,
		String codigo,
		InstitucionEstado estado,
		List<RolInstitucional> roles,
		SedePrincipalResponse sedePrincipal) {

	public record SedePrincipalResponse(
			UUID id,
			String nombre,
			boolean esPrincipal,
			UUID profesorResponsableUsuarioId,
			UUID profesorResponsableMembresiaId) {
	}
}
