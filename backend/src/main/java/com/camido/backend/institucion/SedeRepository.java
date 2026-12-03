package com.camido.backend.institucion;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface SedeRepository extends JpaRepository<Sede, UUID> {

	Optional<Sede> findByInstitucion_IdAndEsPrincipalTrue(UUID institucionId);

	Optional<Sede> findByIdAndInstitucion_Id(UUID id, UUID institucionId);

	long countByInstitucion_IdAndEstado(UUID institucionId, SedeEstado estado);

	List<Sede> findByInstitucion_IdOrderByEsPrincipalDescNombreAsc(UUID institucionId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			SELECT s FROM Sede s
			WHERE s.id = :id AND s.institucion.id = :institucionId
			""")
	Optional<Sede> findByIdAndInstitucionForUpdate(
			@Param("id") UUID id,
			@Param("institucionId") UUID institucionId);

	List<Sede> findByInstitucion_IdAndProfesorResponsable_IdOrderByEsPrincipalDescNombreAsc(
			UUID institucionId,
			UUID profesorResponsableId);
}
