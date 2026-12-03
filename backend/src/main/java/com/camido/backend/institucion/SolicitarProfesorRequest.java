package com.camido.backend.institucion;

import java.util.UUID;

public class SolicitarProfesorRequest {

	private UUID categoriaId;

	public UUID getCategoriaId() {
		return categoriaId;
	}

	public void setCategoriaId(UUID categoriaId) {
		this.categoriaId = categoriaId;
	}
}
