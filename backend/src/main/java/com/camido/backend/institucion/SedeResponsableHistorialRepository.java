package com.camido.backend.institucion;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SedeResponsableHistorialRepository extends JpaRepository<SedeResponsableHistorial, UUID> {

	List<SedeResponsableHistorial> findBySede_IdOrderByCambiadoEnDesc(UUID sedeId);
}