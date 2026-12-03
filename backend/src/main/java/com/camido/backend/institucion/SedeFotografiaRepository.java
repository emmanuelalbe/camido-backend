package com.camido.backend.institucion;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SedeFotografiaRepository extends JpaRepository<SedeFotografia, UUID> {

	List<SedeFotografia> findBySede_IdOrderByOrdenAscCreadoEnAsc(UUID sedeId);

	Optional<SedeFotografia> findByIdAndSede_Id(UUID id, UUID sedeId);

	int countBySede_Id(UUID sedeId);
}