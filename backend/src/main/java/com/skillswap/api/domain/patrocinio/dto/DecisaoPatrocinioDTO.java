package com.skillswap.api.domain.patrocinio.dto;

import jakarta.validation.constraints.NotNull;

public record DecisaoPatrocinioDTO(@NotNull(message = "Informe a decisão") Acao acao) {
    public enum Acao { CONFIRMAR_PAGAMENTO, RECUSAR }
}
