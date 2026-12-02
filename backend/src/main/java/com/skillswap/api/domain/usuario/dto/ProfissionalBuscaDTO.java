package com.skillswap.api.domain.usuario.dto;

import com.skillswap.api.domain.anuncio.dto.ResumoOfertaProfissionalDTO;
import java.time.LocalDateTime;
import java.util.List;

public record ProfissionalBuscaDTO(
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
        List<ResumoOfertaProfissionalDTO> resumoOfertas,
        String uuid,
        String nomeUsuario
) {
    public static ProfissionalBuscaDTO de(PerfilDTO perfil, List<ResumoOfertaProfissionalDTO> ofertas) {
        return new ProfissionalBuscaDTO(
                perfil.id(), perfil.nome(), perfil.tituloProfissional(), perfil.bio(), perfil.cidade(),
                perfil.fotoUrl(), perfil.capaUrl(), perfil.linkedinUrl(), perfil.instagramUrl(), perfil.siteUrl(),
                perfil.perfilPublico(), perfil.especialidades(), perfil.criadoEm(), perfil.mediaNotas(),
                perfil.quantidadeAvaliacoes(), perfil.disponivelTrabalhos(), perfil.totalSeguidores(),
                perfil.trabalhosConcluidos(), List.copyOf(ofertas), perfil.uuid(), perfil.nomeUsuario());
    }
}
