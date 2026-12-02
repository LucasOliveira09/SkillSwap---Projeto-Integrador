package com.skillswap.api.domain.patrocinio.dto;

import com.skillswap.api.domain.patrocinio.Patrocinio;
import com.skillswap.api.domain.patrocinio.PlanoPatrocinio;
import com.skillswap.api.domain.patrocinio.StatusPatrocinio;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** {@code vigente} indica destaque ativo agora; um ATIVO com fim no passado já expirou. */
public record PatrocinioDTO(Long id, Long anuncioId, String anuncioTitulo, String usuarioId, String usuarioNome,
        PlanoPatrocinio plano, String planoRotulo, int dias, BigDecimal valor, StatusPatrocinio status,
        boolean vigente, LocalDateTime criadoEm, LocalDateTime decididoEm, LocalDateTime inicioEm, LocalDateTime fimEm) {
    public static PatrocinioDTO de(Patrocinio p, LocalDateTime agora) {
        boolean vigente = p.getStatus() == StatusPatrocinio.ATIVO && p.getInicioEm() != null && p.getFimEm() != null
                && !p.getInicioEm().isAfter(agora) && p.getFimEm().isAfter(agora);
        return new PatrocinioDTO(p.getId(), p.getAnuncio().getId(), p.getAnuncio().getTitulo(),
                p.getUsuario().getUuid(), p.getUsuario().getNome(), p.getPlano(), p.getPlano().rotulo(), p.getDias(),
                p.getValor(), p.getStatus(), vigente, p.getCriadoEm(), p.getDecididoEm(), p.getInicioEm(), p.getFimEm());
    }
}
