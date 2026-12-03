package com.camido.backend.institucion;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ActualizarSedeRequest {

	@NotBlank
	@Size(max = 150)
	private String nombre;

	@Size(max = 300)
	private String direccion;

	@Size(max = 150)
	private String localidad;

	@Valid
	@NotNull
	private List<SedeHorarioEntrada> horarios = new ArrayList<>();

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public String getDireccion() {
		return direccion;
	}

	public void setDireccion(String direccion) {
		this.direccion = direccion;
	}

	public String getLocalidad() {
		return localidad;
	}

	public void setLocalidad(String localidad) {
		this.localidad = localidad;
	}

	public List<SedeHorarioEntrada> getHorarios() {
		return horarios;
	}

	public void setHorarios(List<SedeHorarioEntrada> horarios) {
		this.horarios = horarios != null ? horarios : new ArrayList<>();
	}

	public static class SedeHorarioEntrada {

		@NotNull
		private Integer diaSemana;

		@NotNull
		private LocalTime horaInicio;

		@NotNull
		private LocalTime horaFin;

		@Size(max = 200)
		private String descripcion;

		public Integer getDiaSemana() {
			return diaSemana;
		}

		public void setDiaSemana(Integer diaSemana) {
			this.diaSemana = diaSemana;
		}

		public LocalTime getHoraInicio() {
			return horaInicio;
		}

		public void setHoraInicio(LocalTime horaInicio) {
			this.horaInicio = horaInicio;
		}

		public LocalTime getHoraFin() {
			return horaFin;
		}

		public void setHoraFin(LocalTime horaFin) {
			this.horaFin = horaFin;
		}

		public String getDescripcion() {
			return descripcion;
		}

		public void setDescripcion(String descripcion) {
			this.descripcion = descripcion;
		}
	}
}