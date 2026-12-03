package com.camido.backend.institucion;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;

import com.camido.backend.usuario.Usuario;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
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
@Table(name = "membresias")
public class Membresia {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "usuario_id", nullable = false, updatable = false)
	private Usuario usuario;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "institucion_id", nullable = false, updatable = false)
	private Institucion institucion;

	@Enumerated(EnumType.STRING)
	@Column(name = "estado", nullable = false, length = 20)
	private MembresiaEstado estado;

	@CreationTimestamp
	@Column(name = "fecha_solicitud", nullable = false, updatable = false)
	private Instant fechaSolicitud;

	@Column(name = "fecha_aprobacion")
	private Instant fechaAprobacion;

	@ElementCollection(fetch = FetchType.LAZY)
	@CollectionTable(name = "membresia_roles", joinColumns = @JoinColumn(name = "membresia_id"))
	@Column(name = "rol", nullable = false, length = 20)
	@Enumerated(EnumType.STRING)
	private Set<RolInstitucional> roles = new HashSet<>();

	protected Membresia() {
	}

	public Membresia(Usuario usuario, Institucion institucion, Set<RolInstitucional> roles) {
		this.usuario = usuario;
		this.institucion = institucion;
		this.estado = MembresiaEstado.ACTIVA;
		this.fechaAprobacion = Instant.now();
		this.roles = new HashSet<>(roles);
	}

	public static Membresia pendiente(Usuario usuario, Institucion institucion) {
		Membresia membresia = new Membresia();
		membresia.usuario = usuario;
		membresia.institucion = institucion;
		membresia.estado = MembresiaEstado.PENDIENTE;
		membresia.roles = new HashSet<>();
		return membresia;
	}

	public void agregarRol(RolInstitucional rol) {
		roles.add(rol);
	}

	public void activar() {
		estado = MembresiaEstado.ACTIVA;
		if (fechaAprobacion == null) {
			fechaAprobacion = Instant.now();
		}
	}

	public void reabrirSiFueRechazada() {
		if (estado == MembresiaEstado.RECHAZADA) {
			estado = MembresiaEstado.PENDIENTE;
			fechaAprobacion = null;
		}
	}

	public void rechazarSiNoTieneRoles() {
		if (roles.isEmpty()) {
			estado = MembresiaEstado.RECHAZADA;
			fechaAprobacion = null;
		}
	}

	public UUID getId() {
		return id;
	}

	public Usuario getUsuario() {
		return usuario;
	}

	public Institucion getInstitucion() {
		return institucion;
	}

	public MembresiaEstado getEstado() {
		return estado;
	}

	public Instant getFechaSolicitud() {
		return fechaSolicitud;
	}

	public Instant getFechaAprobacion() {
		return fechaAprobacion;
	}

	public Set<RolInstitucional> getRoles() {
		return roles;
	}

	public boolean tieneRol(RolInstitucional rol) {
		return roles.contains(rol);
	}
}
