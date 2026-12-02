package com.skillswap.api.domain.moderacao;

import com.skillswap.api.domain.anuncio.dto.PaginaDTO;
import com.skillswap.api.domain.avaliacao.AvaliacaoRepository;
import com.skillswap.api.domain.comentario.ComentarioAnuncioRepository;
import com.skillswap.api.domain.comentario.ComentarioPublicacaoRepository;
import com.skillswap.api.domain.moderacao.dto.CriarDenunciaDTO;
import com.skillswap.api.domain.moderacao.dto.DecisaoModeracaoDTO;
import com.skillswap.api.domain.moderacao.dto.DenunciaDTO;
import com.skillswap.api.domain.portfolio.PublicacaoPortfolioRepository;
import com.skillswap.api.domain.usuario.UsuarioService;
import com.skillswap.api.infra.exception.ConflitoException;
import com.skillswap.api.infra.exception.NaoAutorizadoException;
import com.skillswap.api.infra.exception.NaoEncontradoException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;

@Service
@RequiredArgsConstructor
public class ModeracaoService {
    private final DenunciaRepository denunciaRepository;
    private final PublicacaoPortfolioRepository publicacaoRepository;
    private final AvaliacaoRepository avaliacaoRepository;
    private final ComentarioAnuncioRepository comentarioRepository;
    private final ComentarioPublicacaoRepository comentarioPublicacaoRepository;
    private final UsuarioService usuarioService;

    private final com.skillswap.api.infra.security.PerfisAcesso perfisAcesso;

    public boolean podeModerar(String email) {
        return perfisAcesso.administrador(email);
    }

    @Transactional
    public DenunciaDTO denunciar(CriarDenunciaDTO dto, String email) {
        var autor = usuarioService.findByEmail(email);
        String trecho = validarEObterTrecho(dto.tipoConteudo(), dto.recursoId(), autor.getId());
        if (denunciaRepository.existsByAutorIdAndTipoConteudoAndRecursoId(
                autor.getId(), dto.tipoConteudo(), dto.recursoId())) {
            throw new ConflitoException("Você já denunciou este conteúdo.");
        }
        var denuncia = Denuncia.builder()
                .autor(autor)
                .tipoConteudo(dto.tipoConteudo())
                .recursoId(dto.recursoId())
                .motivo(dto.motivo())
                .descricao(dto.descricao() == null ? null : dto.descricao().strip())
                .trechoConteudo(trecho)
                .build();
        try {
            return paraDTO(denunciaRepository.saveAndFlush(denuncia));
        } catch (DataIntegrityViolationException duplicada) {
            if (denunciaRepository.existsByAutorIdAndTipoConteudoAndRecursoId(
                    autor.getId(), dto.tipoConteudo(), dto.recursoId())) {
                throw new ConflitoException("Você já denunciou este conteúdo.");
            }
            throw duplicada;
        }
    }

    @Transactional(readOnly = true)
    public DenunciaDTO buscar(Long id, String email) {
        var denuncia = denunciaRepository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Denúncia não encontrada"));
        if (!podeModerar(email) && !denuncia.getAutor().getEmail().equalsIgnoreCase(email)) {
            throw new NaoAutorizadoException("Você não pode consultar esta denúncia.");
        }
        return paraDTO(denuncia);
    }

    @Transactional(readOnly = true)
    public PaginaDTO<DenunciaDTO> listar(StatusDenuncia status, int pagina, int tamanho, String email) {
        exigirModerador(email);
        var pageable = PageRequest.of(pagina, tamanho, Sort.by(Sort.Direction.ASC, "criadaEm", "id"));
        return PaginaDTO.de(denunciaRepository.findByStatusOrderByCriadaEmAscIdAsc(status, pageable)
                .map(this::paraDTO));
    }

    @Transactional(readOnly = true)
    public PaginaDTO<DenunciaDTO> listarMinhas(int pagina, int tamanho, String email) {
        var autor = usuarioService.findByEmail(email);
        return PaginaDTO.de(denunciaRepository.findByAutorIdOrderByCriadaEmDescIdDesc(autor.getId(),
                PageRequest.of(pagina, tamanho)).map(this::paraDTO));
    }

    /** Regra: o autor só altera ou retira a denúncia enquanto ela está aberta (antes da análise). */
    @Transactional
    public DenunciaDTO editar(Long id, com.skillswap.api.domain.moderacao.dto.EditarDenunciaDTO dto, String email) {
        var denuncia = denunciaAbertaDoAutor(id, email);
        denuncia.setMotivo(dto.motivo());
        denuncia.setDescricao(dto.descricao() == null || dto.descricao().isBlank() ? null : dto.descricao().strip());
        return paraDTO(denunciaRepository.save(denuncia));
    }

    @Transactional
    public void excluir(Long id, String email) {
        denunciaRepository.delete(denunciaAbertaDoAutor(id, email));
    }

    private Denuncia denunciaAbertaDoAutor(Long id, String email) {
        var denuncia = denunciaRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NaoEncontradoException("Denúncia não encontrada"));
        if (!denuncia.getAutor().getEmail().equalsIgnoreCase(email)) {
            throw new NaoAutorizadoException("Somente quem fez a denúncia pode alterá-la.");
        }
        if (denuncia.getStatus() != StatusDenuncia.ABERTA) {
            throw new ConflitoException("A denúncia já foi analisada pela moderação e não pode ser alterada.");
        }
        return denuncia;
    }

    @Transactional
    public DenunciaDTO decidir(Long id, DecisaoModeracaoDTO dto, String email) {
        exigirModerador(email);
        var denuncia = denunciaRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NaoEncontradoException("Denúncia não encontrada"));
        switch (dto.acao()) {
            case OCULTAR -> {
                exigirStatus(denuncia, StatusDenuncia.ABERTA);
                ocultar(denuncia);
                denuncia.setStatus(StatusDenuncia.OCULTADA);
            }
            case DESCARTAR -> {
                exigirStatus(denuncia, StatusDenuncia.ABERTA);
                denuncia.setStatus(StatusDenuncia.DESCARTADA);
            }
            case REEXIBIR -> {
                exigirStatus(denuncia, StatusDenuncia.OCULTADA);
                reexibir(denuncia);
                denuncia.setStatus(StatusDenuncia.REEXIBIDA);
            }
        }
        denuncia.setAnalisadaEm(LocalDateTime.now());
        denuncia.setAnalisadaPor(email);
        return paraDTO(denunciaRepository.save(denuncia));
    }

    private String validarEObterTrecho(TipoConteudoDenunciado tipo, Long recursoId, Long autorId) {
        return switch (tipo) {
            case PUBLICACAO -> publicacaoRepository.findByIdAndModeradaOcultaFalse(recursoId)
                    .filter(publicacao -> publicacao.getUsuario().isPerfilPublico())
                    .map(publicacao -> {
                        if (publicacao.getUsuario().getId().equals(autorId)) {
                            throw new IllegalArgumentException("Não é possível denunciar seu próprio conteúdo.");
                        }
                        return publicacao.getLegenda();
                    }).orElseThrow(() -> new NaoEncontradoException("Publicação não encontrada"));
            case AVALIACAO -> avaliacaoRepository.findByIdForUpdate(recursoId)
                    .filter(avaliacao -> !avaliacao.isModeradaOculta())
                    .filter(avaliacao -> avaliacao.getAvaliado().isPerfilPublico())
                    .map(avaliacao -> {
                        if (avaliacao.getAvaliador().getId().equals(autorId)) {
                            throw new IllegalArgumentException("Não é possível denunciar sua própria avaliação.");
                        }
                        return avaliacao.getDepoimento();
                    }).orElseThrow(() -> new NaoEncontradoException("Avaliação não encontrada"));
            case COMENTARIO_ANUNCIO -> comentarioRepository.findByIdAndModeradaOcultaFalse(recursoId)
                    .filter(comentario -> comentario.getAnuncio().getStatus() == com.skillswap.api.domain.anuncio.StatusAnuncio.ATIVO)
                    .filter(comentario -> comentario.getAnuncio().getUsuario().isPerfilPublico())
                    .map(comentario -> {
                        if (comentario.getAutor().getId().equals(autorId)) {
                            throw new IllegalArgumentException("Não é possível denunciar seu próprio comentário.");
                        }
                        return comentario.getConteudo();
                    }).orElseThrow(() -> new NaoEncontradoException("Comentário não encontrado"));
            case COMENTARIO_PUBLICACAO -> comentarioPublicacaoRepository.findByIdAndModeradaOcultaFalse(recursoId)
                    .filter(comentario -> !comentario.getPublicacao().isModeradaOculta())
                    .filter(comentario -> comentario.getPublicacao().getUsuario().isPerfilPublico())
                    .map(comentario -> {
                        if (comentario.getAutor().getId().equals(autorId)) {
                            throw new IllegalArgumentException("Não é possível denunciar seu próprio comentário.");
                        }
                        return comentario.getConteudo();
                    }).orElseThrow(() -> new NaoEncontradoException("Comentário não encontrado"));
        };
    }

    private void ocultar(Denuncia denuncia) {
        switch (denuncia.getTipoConteudo()) {
            case PUBLICACAO -> publicacaoRepository.findById(denuncia.getRecursoId())
                    .ifPresent(publicacao -> publicacao.setModeradaOculta(true));
            case AVALIACAO -> avaliacaoRepository.findByIdForUpdate(denuncia.getRecursoId())
                    .ifPresent(avaliacao -> avaliacao.setModeradaOculta(true));
            case COMENTARIO_ANUNCIO -> comentarioRepository.findById(denuncia.getRecursoId())
                    .ifPresent(comentario -> comentario.setModeradaOculta(true));
            case COMENTARIO_PUBLICACAO -> comentarioPublicacaoRepository.findById(denuncia.getRecursoId())
                    .ifPresent(comentario -> comentario.setModeradaOculta(true));
        }
    }

    private void reexibir(Denuncia denuncia) {
        switch (denuncia.getTipoConteudo()) {
            case PUBLICACAO -> publicacaoRepository.findById(denuncia.getRecursoId())
                    .ifPresent(publicacao -> publicacao.setModeradaOculta(false));
            case AVALIACAO -> avaliacaoRepository.findByIdForUpdate(denuncia.getRecursoId())
                    .ifPresent(avaliacao -> avaliacao.setModeradaOculta(false));
            case COMENTARIO_ANUNCIO -> comentarioRepository.findById(denuncia.getRecursoId())
                    .ifPresent(comentario -> comentario.setModeradaOculta(false));
            case COMENTARIO_PUBLICACAO -> comentarioPublicacaoRepository.findById(denuncia.getRecursoId())
                    .ifPresent(comentario -> comentario.setModeradaOculta(false));
        }
    }

    private void exigirStatus(Denuncia denuncia, StatusDenuncia esperado) {
        if (denuncia.getStatus() != esperado) throw new ConflitoException("A denúncia não está no status exigido para esta ação.");
    }

    private void exigirModerador(String email) {
        if (!podeModerar(email)) throw new NaoAutorizadoException("Acesso restrito à equipe de moderação.");
    }

    private DenunciaDTO paraDTO(Denuncia denuncia) {
        return new DenunciaDTO(denuncia.getId(), denuncia.getTipoConteudo(), denuncia.getRecursoId(),
                denuncia.getMotivo(), denuncia.getDescricao(), denuncia.getStatus(), denuncia.getCriadaEm(),
                denuncia.getAnalisadaEm(), denuncia.getAnalisadaPor(), denuncia.getAutor().getUuid(),
                denuncia.getAutor().getNome(), denuncia.getTrechoConteudo());
    }
}
