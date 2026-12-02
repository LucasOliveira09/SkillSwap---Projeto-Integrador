package com.skillswap.api.domain.acordo.dto;

import com.skillswap.api.domain.acordo.TipoEventoAcordo;
import java.time.LocalDateTime;

public record EventoAcordoDTO(Long id, TipoEventoAcordo tipo, String atorId, String atorNome, LocalDateTime criadoEm) {}
