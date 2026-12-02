package com.skillswap.api.domain.portfolio.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AtualizarLegendaPublicacaoDTO(@NotNull @Size(max = 3000, message = "O texto pode ter até 3000 caracteres") String legenda) {}
