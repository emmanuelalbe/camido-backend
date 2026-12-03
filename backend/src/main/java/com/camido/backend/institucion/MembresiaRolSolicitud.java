package com.camido.backend.institucion;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;

import com.camido.backend.usuario.Usuario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "membresia_rol_solicitudes")
public class MembresiaRolSolicitud {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "membresia_id", nullable = false, updatable = false)
	private Membresia membresia;

	@Enumerated(EnumType.STRING)
	@Column(name = "rol", nullable = false, length = 20, updatable = false)
	private RolInstitucional rol;

	@Enumerated(EnumType.STRING)
	@Column(name = "estado", nullable = false, length = 20)
	private SolicitudRolEstado estado;

	@CreationTimestamp
	@Column(name = "fecha_solicitud", nullable = false, updatable = false)
	private Instant fechaSolicitud;

	@Column(name = "fecha_resolucion")
	private Instant fechaResolucion;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "resuelto_por_usuario_id")
	private Usuario resueltoPor;

	@Column(name = "motivo_decision", length = 500)
	private String motivoDecision;

	protected MembresiaRolSolicitud() {
	}

	public static MembresiaRolSolicitud pendiente(Membresia membresia, RolInstitucional rol) {
		MembresiaRolSolicitud solicitud = new MembresiaRolSolicitud();
		solicitud.membresia = membresia;
		solicitud.rol = rol;
		solicitud.estado = SolicitudRolEstado.PENDIENTE;
		return solicitud;
	}

	public void aprobar(Usuario organizador, String motivo) {
		resolver(SolicitudRolEstado.APROBADA, organizador, motivo);
	}

	public void rechazar(Usuario organizador, String motivo) {
		resolver(SolicitudRolEstado.RECHAZADA, organizador, motivo);
	}

	private void resolver(SolicitudRolEstado nuevoEstado, Usuario organizador, String motivo) {
		if (estado != SolicitudRolEstado.PENDIENTE) {
			throw new SolicitudProfesorConflictoException("SOLICITUD_YA_RESUELTA");
		}
		estado = nuevoEstado;
		fechaResolucion = Instant.now();
		resueltoPor = organizador;
		motivoDecision = motivo;
	}

	public UUID getId() {
		return id;
	}

	public Membresia getMembresia() {
		return membresia;
	}

	public RolInstitucional getRol() {
		return rol;
	}

	public SolicitudRolEstado getEstado() {
		return estado;
	}

	public Instant getFechaSolicitud() {
		return fechaSolicitud;
	}

	public Usuario getResueltoPor() {
		return resueltoPor;
	}
}
