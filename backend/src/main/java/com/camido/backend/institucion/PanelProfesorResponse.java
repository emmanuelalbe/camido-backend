package com.camido.backend.institucion;

import java.util.List;
import java.util.UUID;

public record PanelProfesorResponse(
		UUID institucionId,
		String institucionNombre,
		String institucionCodigo,
		String nombre,
		String apellido,
		String email,
		CategoriaDeclaradaResponse categoriaDeclarada,
		int sedesACargo,
		List<SedeProfesorResponse> sedes) {

	public record CategoriaDeclaradaResponse(UUID id, String codigo, String nombre) {
	}
}
