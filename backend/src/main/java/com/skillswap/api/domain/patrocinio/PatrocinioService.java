package com.skillswap.api.domain.patrocinio;

import com.skillswap.api.domain.anuncio.AnuncioRepository;
import com.skillswap.api.domain.anuncio.StatusAnuncio;
import com.skillswap.api.domain.anuncio.dto.PaginaDTO;
import com.skillswap.api.domain.patrocinio.dto.DecisaoPatrocinioDTO;
import com.skillswap.api.domain.patrocinio.dto.PatrocinioDTO;
import com.skillswap.api.domain.patrocinio.dto.PlanoPatrocinioDTO;
import com.skillswap.api.domain.usuario.Usuario;
import com.skillswap.api.domain.usuario.UsuarioRepository;
import com.skillswap.api.infra.exception.ConflitoException;
import com.skillswap.api.infra.exception.NaoAutorizadoException;
import com.skillswap.api.infra.exception.NaoEncontradoException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Destaque pago de anúncios na busca. O profissional pede um plano; a equipe confirma o pagamento
 * (Pix combinado fora da plataforma enquanto não há gateway) e o anúncio passa a aparecer primeiro,
 * marcado como "Patrocinado", até o fim do período.
 */
@Service
@RequiredArgsConstructor
public class PatrocinioService {
    private final PatrocinioRepository patrocinios;
    private final AnuncioRepository anuncios;
    private final UsuarioRepository usuarios;

    public List<PlanoPatrocinioDTO> planos() {
        return Arrays.stream(PlanoPatrocinio.values()).map(PlanoPatrocinioDTO::de).toList();
    }

    @Transactional
    public PatrocinioDTO solicitar(Long anuncioId, PlanoPatrocinio plano, String email) {
        Usuario usuario = usuario(email);
        var anuncio = anuncios.findByIdForUpdate(anuncioId)
                .orElseThrow(() -> new NaoEncontradoException("Anúncio não encontrado"));
        if (!anuncio.getUsuario().getId().equals(usuario.getId()))
            throw new NaoAutorizadoException("Somente o dono do anúncio pode patrociná-lo");
        if (anuncio.isExemplo() || anuncio.getStatus() != StatusAnuncio.ATIVO)
            throw new ConflitoException("Só anúncios ativos podem ser patrocinados");
        if (patrocinios.existsByAnuncioIdAndStatus(anuncioId, StatusPatrocinio.AGUARDANDO_PAGAMENTO))
            throw new ConflitoException("Este anúncio já tem um pedido de destaque aguardando pagamento");
        var p = patrocinios.save(Patrocinio.builder().anuncio(anuncio).usuario(usuario).plano(plano)
                .dias(plano.dias()).valor(plano.valor()).status(StatusPatrocinio.AGUARDANDO_PAGAMENTO).build());
        return PatrocinioDTO.de(p, LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public PaginaDTO<PatrocinioDTO> listarMeus(String email, int pagina, int tamanho) {
        var agora = LocalDateTime.now();
        return PaginaDTO.de(patrocinios.findByUsuarioIdOrderByCriadoEmDescIdDesc(usuario(email).getId(),
                PageRequest.of(pagina, tamanho)).map(p -> PatrocinioDTO.de(p, agora)));
    }

    @Transactional
    public void cancelar(Long id, String email) {
        var p = patrocinios.findById(id).orElseThrow(() -> new NaoEncontradoException("Pedido de destaque não encontrado"));
        if (!p.getUsuario().getId().equals(usuario(email).getId()))
            throw new NaoEncontradoException("Pedido de destaque não encontrado");
        if (p.getStatus() != StatusPatrocinio.AGUARDANDO_PAGAMENTO)
            throw new ConflitoException("Só pedidos aguardando pagamento podem ser cancelados");
        p.setStatus(StatusPatrocinio.CANCELADO);
        p.setDecididoEm(LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public PaginaDTO<PatrocinioDTO> listarParaModeracao(StatusPatrocinio status, int pagina, int tamanho) {
        var agora = LocalDateTime.now();
        return PaginaDTO.de(patrocinios.findByStatusOrderByCriadoEmAscIdAsc(status, PageRequest.of(pagina, tamanho))
                .map(p -> PatrocinioDTO.de(p, agora)));
    }

    @Transactional
    public PatrocinioDTO decidir(Long id, DecisaoPatrocinioDTO.Acao acao, String emailAdmin) {
        var p = patrocinios.findById(id).orElseThrow(() -> new NaoEncontradoException("Pedido de destaque não encontrado"));
        if (p.getStatus() != StatusPatrocinio.AGUARDANDO_PAGAMENTO)
            throw new ConflitoException("Este pedido já foi decidido");
        var agora = LocalDateTime.now();
        p.setDecididoEm(agora);
        p.setDecididoPor(usuario(emailAdmin));
        if (acao == DecisaoPatrocinioDTO.Acao.RECUSAR) {
            p.setStatus(StatusPatrocinio.RECUSADO);
            return PatrocinioDTO.de(p, agora);
        }
        var anuncio = anuncios.findByIdForUpdate(p.getAnuncio().getId())
                .orElseThrow(() -> new NaoEncontradoException("Anúncio não encontrado"));
        // Um novo período começa quando o destaque atual termina (renovação antecipada não perde dias).
        var inicio = anuncio.getDestaqueAte() != null && anuncio.getDestaqueAte().isAfter(agora) ? anuncio.getDestaqueAte() : agora;
        var fim = inicio.plusDays(p.getDias());
        anuncio.setDestaqueAte(fim);
        p.setInicioEm(inicio);
        p.setFimEm(fim);
        p.setStatus(StatusPatrocinio.ATIVO);
        return PatrocinioDTO.de(p, agora);
    }

    private Usuario usuario(String email) {
        return usuarios.findByEmail(email).orElseThrow(() -> new NaoEncontradoException("Conta não encontrada"));
    }
}
