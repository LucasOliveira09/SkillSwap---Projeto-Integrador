package com.skillswap.api.domain.patrocinio;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PatrocinioRepository extends JpaRepository<Patrocinio, Long> {
    @EntityGraph(attributePaths = {"anuncio", "usuario"})
    Page<Patrocinio> findByUsuarioIdOrderByCriadoEmDescIdDesc(Long usuarioId, Pageable pageable);

    @EntityGraph(attributePaths = {"anuncio", "usuario"})
    Page<Patrocinio> findByStatusOrderByCriadoEmAscIdAsc(StatusPatrocinio status, Pageable pageable);

    boolean existsByAnuncioIdAndStatus(Long anuncioId, StatusPatrocinio status);
}
