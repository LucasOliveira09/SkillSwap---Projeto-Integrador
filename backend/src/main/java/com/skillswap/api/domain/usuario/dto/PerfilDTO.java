package com.skillswap.api.domain.usuario.dto;

import java.time.LocalDateTime;

public record PerfilDTO(
        /** UUID público do usuário (o id sequencial não é exposto). */
        String id,
        String nome,
        String tituloProfissional,
        String bio,
        String cidade,
        String fotoUrl,
        String capaUrl,
        String linkedinUrl,
        String instagramUrl,
        String siteUrl,
        boolean perfilPublico,
        String especialidades,
        LocalDateTime criadoEm,
        Double mediaNotas,
        long quantidadeAvaliacoes,
        boolean disponivelTrabalhos,
        long totalSeguidores,
        long trabalhosConcluidos,
        /** Identificador público não sequencial. */
        String uuid,
        /** Nome de usuário do perfil (URL /@nome). */
        String nomeUsuario
) {}
