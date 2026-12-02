package com.skillswap.api.domain.portfolio.dto;

import jakarta.validation.constraints.Size;

import java.util.List;

public record CriarPublicacaoPortfolioDTO(
        @Size(max = 3000, message = "O texto pode ter até 3000 caracteres") String legenda,
        @Size(max = 6, message = "Use até 6 fotos por publicação") List<@Size(max = 120) String> fotos,
        Long anuncioId
) {}
