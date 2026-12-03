package com.camido.backend.institucion;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface MembresiaRolSolicitudRepository extends JpaRepository<MembresiaRolSolicitud, UUID> {

	boolean existsByMembresia_IdAndRolAndEstado(
			UUID membresiaId,
			RolInstitucional rol,
			SolicitudRolEstado estado);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			SELECT s
			FROM MembresiaRolSolicitud s
			JOIN s.membresia m
			WHERE s.id = :id
			  AND m.institucion.id = :institucionId
			""")
	Optional<MembresiaRolSolicitud> findByIdAndInstitucionForUpdate(
			@Param("id") UUID id,
			@Param("institucionId") UUID institucionId);

	@Query("""
			SELECT s
			FROM MembresiaRolSolicitud s
			JOIN FETCH s.membresia m
			JOIN FETCH m.usuario
			WHERE m.institucion.id = :institucionId
			  AND s.rol = :rol
			  AND s.estado = :estado
			ORDER BY s.fechaSolicitud ASC
			""")
	List<MembresiaRolSolicitud> findPendientes(
			@Param("institucionId") UUID institucionId,
			@Param("rol") RolInstitucional rol,
			@Param("estado") SolicitudRolEstado estado);

	@Query("""
			SELECT s
			FROM MembresiaRolSolicitud s
			JOIN s.membresia m
			WHERE m.usuario.id = :usuarioId
			  AND m.institucion.id = :institucionId
			  AND s.rol = :rol
			ORDER BY s.fechaSolicitud DESC
			""")
	List<MembresiaRolSolicitud> findDeUsuario(
			@Param("usuarioId") UUID usuarioId,
			@Param("institucionId") UUID institucionId,
			@Param("rol") RolInstitucional rol);
}
