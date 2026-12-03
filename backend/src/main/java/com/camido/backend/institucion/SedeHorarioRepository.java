package com.camido.backend.institucion;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SedeHorarioRepository extends JpaRepository<SedeHorario, UUID> {

	List<SedeHorario> findBySede_IdOrderByDiaSemanaAscHoraInicioAsc(UUID sedeId);

	void deleteBySede_Id(UUID sedeId);
}