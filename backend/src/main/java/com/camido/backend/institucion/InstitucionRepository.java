package com.camido.backend.institucion;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InstitucionRepository extends JpaRepository<Institucion, UUID> {

	@Query("""
			SELECT CASE WHEN COUNT(i) > 0 THEN TRUE ELSE FALSE END
			FROM Institucion i
			WHERE LOWER(i.codigo) = LOWER(:codigo)
			""")
	boolean existsByCodigoIgnoreCase(@Param("codigo") String codigo);

	@Query("""
			SELECT i
			FROM Institucion i
			WHERE i.estado = :estado
			  AND (
			    LOWER(i.nombre) LIKE LOWER(CONCAT('%', :texto, '%')) ESCAPE '\\'
			    OR LOWER(i.codigo) LIKE LOWER(CONCAT('%', :texto, '%')) ESCAPE '\\'
			  )
			ORDER BY i.nombre ASC
			""")
	List<Institucion> buscarActivas(
			@Param("texto") String texto,
			@Param("estado") InstitucionEstado estado,
			Pageable pageable);
}
