package com.camido.backend.categoria;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DeclaracionCategoriaRepository extends JpaRepository<DeclaracionCategoria, UUID> {

	boolean existsByUsuario_Id(UUID usuarioId);

	Optional<DeclaracionCategoria> findByUsuario_Id(UUID usuarioId);
}
