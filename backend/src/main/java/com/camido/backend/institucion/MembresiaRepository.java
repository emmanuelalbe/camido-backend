package com.camido.backend.institucion;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MembresiaRepository extends JpaRepository<Membresia, UUID> {

	Optional<Membresia> findByUsuario_IdAndInstitucion_Id(UUID usuarioId, UUID institucionId);

	Optional<Membresia> findByUsuario_IdAndInstitucion_IdAndEstado(
			UUID usuarioId,
			UUID institucionId,
			MembresiaEstado estado);

	@Query("""
			SELECT DISTINCT i
			FROM Membresia m
			JOIN m.institucion i
			JOIN m.roles r
			WHERE m.usuario.id = :usuarioId
			  AND m.estado = :membresiaEstado
			  AND r = :rol
			  AND i.estado = :institucionEstado
			ORDER BY i.nombre ASC
			""")
	List<Institucion> findInstitucionesOrganizadas(
			@Param("usuarioId") UUID usuarioId,
			@Param("membresiaEstado") MembresiaEstado membresiaEstado,
			@Param("rol") RolInstitucional rol,
			@Param("institucionEstado") InstitucionEstado institucionEstado);

	@Query("""
			SELECT COUNT(DISTINCT m.usuario.id)
			FROM Membresia m
			JOIN m.roles r
			WHERE m.institucion.id = :institucionId
			  AND m.estado = :estado
			  AND r = :rol
			""")
	long contarUsuariosDistintosConRol(
			@Param("institucionId") UUID institucionId,
			@Param("estado") MembresiaEstado estado,
			@Param("rol") RolInstitucional rol);

	@Query("""
			SELECT m
			FROM Membresia m
			WHERE m.institucion.id = :institucionId
			  AND m.estado = :estado
			  AND :rol MEMBER OF m.roles
			ORDER BY m.usuario.apellido ASC, m.usuario.nombre ASC
			""")
	List<Membresia> findProfesoresActivos(
			@Param("institucionId") UUID institucionId,
			@Param("estado") MembresiaEstado estado,
			@Param("rol") RolInstitucional rol);

	Optional<Membresia> findByIdAndInstitucion_Id(UUID id, UUID institucionId);
}
