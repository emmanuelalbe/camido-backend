package com.camido.backend.institucion;

import java.time.LocalTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "sede_horarios")
public class SedeHorario {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "sede_id", nullable = false, updatable = false)
	private Sede sede;

	@Column(name = "dia_semana", nullable = false)
	private int diaSemana;

	@Column(name = "hora_inicio", nullable = false)
	private LocalTime horaInicio;

	@Column(name = "hora_fin", nullable = false)
	private LocalTime horaFin;

	@Column(name = "descripcion", length = 200)
	private String descripcion;

	protected SedeHorario() {
	}

	public SedeHorario(Sede sede, int diaSemana, LocalTime horaInicio, LocalTime horaFin, String descripcion) {
		this.sede = sede;
		this.diaSemana = diaSemana;
		this.horaInicio = horaInicio;
		this.horaFin = horaFin;
		this.descripcion = descripcion != null ? descripcion.trim() : null;
		if (descripcion != null && this.descripcion != null && this.descripcion.isEmpty()) {
			this.descripcion = null;
		}
	}

	public UUID getId() {
		return id;
	}

	public Sede getSede() {
		return sede;
	}

	public int getDiaSemana() {
		return diaSemana;
	}

	public LocalTime getHoraInicio() {
		return horaInicio;
	}

	public LocalTime getHoraFin() {
		return horaFin;
	}

	public String getDescripcion() {
		return descripcion;
	}
}