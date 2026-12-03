package com.camido.backend.institucion;

import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public record SedeDetalleResponse(
		UUID id,
		UUID institucionId,
		String institucionNombre,
		String nombre,
		boolean esPrincipal,
		SedeEstado estado,
		ProfesorResponsableResponse profesorResponsable,
		String direccion,
		String localidad,
		List<SedeHorarioResponse> horarios,
		List<SedeFotografiaResponse> fotografias,
		boolean fotografiasSubidaHabilitada) {

	public record ProfesorResponsableResponse(UUID membresiaId, UUID usuarioId, String nombreCompleto) {
	}

	public record SedeHorarioResponse(
			UUID id,
			DiaSemana diaSemana,
			LocalTime horaInicio,
			LocalTime horaFin,
			String descripcion) {
	}

	public record SedeFotografiaResponse(UUID id, String nombreArchivo, String tipoMime, long tamanoBytes, int orden) {
	}
}