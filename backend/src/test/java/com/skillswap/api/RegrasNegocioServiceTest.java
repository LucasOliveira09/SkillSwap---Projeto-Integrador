package com.skillswap.api;

import com.skillswap.api.domain.acordo.*;
import com.skillswap.api.domain.anuncio.*;
import com.skillswap.api.domain.avaliacao.AvaliacaoService;
import com.skillswap.api.domain.avaliacao.dto.AvaliacaoRequestDTO;
import com.skillswap.api.domain.proposta.PropostaService;
import com.skillswap.api.domain.proposta.dto.PropostaRequestDTO;
import com.skillswap.api.domain.usuario.Usuario;
import com.skillswap.api.domain.usuario.UsuarioService;
import com.skillswap.api.domain.usuario.dto.RegisterDTO;
import com.skillswap.api.infra.exception.ConflitoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

/** Exercita as regras diretamente nos services, sem depender da validação HTTP. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RegrasNegocioServiceTest {
    @Autowired UsuarioService usuarios;
    @Autowired AnuncioRepository anuncios;
    @Autowired PropostaService propostas;
    @Autowired AcordoRepository acordos;
    @Autowired AcordoService acordoService;
    @Autowired AvaliacaoService avaliacoes;
    private Usuario profissional;
    private Usuario cliente;
    private Anuncio anuncio;

    @BeforeEach
    void preparar() {
        profissional = usuarios.register(new RegisterDTO("Profissional", "regra-prof@skillswap.invalid", "Senha@Teste2026"));
        cliente = usuarios.register(new RegisterDTO("Cliente", "regra-cliente@skillswap.invalid", "Senha@Teste2026"));
        anuncio = anuncios.saveAndFlush(Anuncio.builder().usuario(profissional).titulo("Aulas")
                .descricao("Aulas individuais").categoria(CategoriaAnuncio.AULAS).cidade("Florianópolis")
                .modalidade(ModalidadeAnuncio.VENDA).preco(new BigDecimal("80.00")).build());
    }

    @Test
    void propostaPropriaERejeitadaMasOutroClientePodePropor() {
        assertThatThrownBy(() -> propostas.criar(anuncio.getId(), new PropostaRequestDTO("Interesse"), profissional.getEmail()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("próprio anúncio");
        var criada = propostas.criar(anuncio.getId(), new PropostaRequestDTO("Interesse"), cliente.getEmail());
        assertThat(criada.getId()).isNotNull();
        assertThat(criada.getProponente().getId()).isEqualTo(cliente.getId());
    }

    @Test
    void avaliacaoSoELiberadaDepoisDasDuasConfirmacoes() {
        var proposta = propostas.criar(anuncio.getId(), new PropostaRequestDTO("Interesse"), cliente.getEmail());
        propostas.aceitar(proposta.getId(), profissional.getEmail());
        var acordo = acordos.findAll().stream().filter(a -> a.getProposta().getId().equals(proposta.getId())).findFirst().orElseThrow();
        var nota = new AvaliacaoRequestDTO(5, 4, "Serviço realizado");
        assertThatThrownBy(() -> avaliacoes.criar(acordo.getId(), nota, cliente.getEmail()))
                .isInstanceOf(ConflitoException.class);
        acordoService.concluir(acordo.getId(), profissional.getEmail());
        assertThat(acordo.getStatus()).isEqualTo(StatusAcordo.EM_ANDAMENTO);
        assertThatThrownBy(() -> avaliacoes.criar(acordo.getId(), nota, cliente.getEmail()))
                .isInstanceOf(ConflitoException.class);
        acordoService.concluir(acordo.getId(), cliente.getEmail());
        assertThat(acordo.getStatus()).isEqualTo(StatusAcordo.CONCLUIDO);
        assertThat(avaliacoes.criar(acordo.getId(), nota, cliente.getEmail()).getId()).isNotNull();
    }
}
