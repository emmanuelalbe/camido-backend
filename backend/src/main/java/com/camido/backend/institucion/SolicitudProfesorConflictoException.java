package com.camido.backend.institucion;

public class SolicitudProfesorConflictoException extends RuntimeException {

	private final String codigo;

	public SolicitudProfesorConflictoException(String codigo) {
		this.codigo = codigo;
	}

	public String getCodigo() {
		return codigo;
	}
}
