package com.skillswap.api.domain.patrocinio.dto;

import com.skillswap.api.domain.patrocinio.PlanoPatrocinio;
import java.math.BigDecimal;

public record PlanoPatrocinioDTO(PlanoPatrocinio plano, String rotulo, int dias, BigDecimal valor) {
    public static PlanoPatrocinioDTO de(PlanoPatrocinio p) {
        return new PlanoPatrocinioDTO(p, p.rotulo(), p.dias(), p.valor());
    }
}
