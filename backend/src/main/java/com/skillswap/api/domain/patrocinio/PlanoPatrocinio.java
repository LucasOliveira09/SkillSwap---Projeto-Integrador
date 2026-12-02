package com.skillswap.api.domain.patrocinio;

import java.math.BigDecimal;

/** Pacotes de destaque pago na busca. Valores de referência enquanto não há gateway de pagamento. */
public enum PlanoPatrocinio {
    SEMANA("7 dias", 7, new BigDecimal("19.90")),
    QUINZENA("15 dias", 15, new BigDecimal("34.90")),
    MES("30 dias", 30, new BigDecimal("59.90"));

    private final String rotulo;
    private final int dias;
    private final BigDecimal valor;

    PlanoPatrocinio(String rotulo, int dias, BigDecimal valor) {
        this.rotulo = rotulo;
        this.dias = dias;
        this.valor = valor;
    }

    public String rotulo() { return rotulo; }
    public int dias() { return dias; }
    public BigDecimal valor() { return valor; }
}
