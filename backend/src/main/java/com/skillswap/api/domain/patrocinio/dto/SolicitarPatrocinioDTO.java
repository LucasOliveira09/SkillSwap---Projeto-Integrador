package com.skillswap.api.domain.patrocinio.dto;

import com.skillswap.api.domain.patrocinio.PlanoPatrocinio;
import jakarta.validation.constraints.NotNull;

public record SolicitarPatrocinioDTO(@NotNull(message = "Escolha um plano de destaque") PlanoPatrocinio plano) {}
