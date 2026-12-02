package com.skillswap.api;

import com.skillswap.api.domain.anuncio.*;
import com.skillswap.api.domain.comentario.*;
import com.skillswap.api.domain.portfolio.*;
import com.skillswap.api.domain.usuario.*;
import com.skillswap.api.domain.usuario.dto.RegisterDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ConsultaIndividualCrudTest {
    @Autowired MockMvc mvc;
    @Autowired UsuarioService usuarios;
    @Autowired UsuarioRepository usuarioRepository;
    @Autowired AnuncioRepository anuncios;
    @Autowired PublicacaoPortfolioRepository publicacoes;
    @Autowired ComentarioAnuncioRepository comentariosAnuncio;
    @Autowired ComentarioPublicacaoRepository comentariosPublicacao;

    private Usuario autor;
    private Anuncio anuncio;
    private PublicacaoPortfolio publicacao;
    private static final String SENHA = "Teste@Consulta2026";

    @BeforeEach
    void preparar() {
        autor = usuarios.register(new RegisterDTO("Autora", "autora-consulta@skillswap.invalid", SENHA));
        usuarios.register(new RegisterDTO("Outra conta", "outra-consulta@skillswap.invalid", SENHA));
        anuncio = anuncios.saveAndFlush(Anuncio.builder().usuario(autor).titulo("Aulas")
                .descricao("Aulas de violão").cidade("Florianópolis").categoria(CategoriaAnuncio.AULAS)
                .modalidade(ModalidadeAnuncio.VENDA).preco(new BigDecimal("80.00")).build());
        publicacao = publicacoes.saveAndFlush(PublicacaoPortfolio.builder().usuario(autor)
                .legenda("Portfólio").fotos(List.of("/api/uploads/foto-teste.png")).build());
    }

    @ParameterizedTest
    @ValueSource(strings = {"experiencias", "certificacoes"})
    void locationPodeSerConsultadoPeloDonoMesmoComPerfilPrivado(String recurso) throws Exception {
        String corpo = recurso.equals("experiencias")
                ? "{\"cargo\":\"Professor\",\"organizacao\":\"Escola\",\"dataInicio\":\"2022-01-01\"}"
                : "{\"nome\":\"Curso de música\",\"emissor\":\"Escola\",\"dataEmissao\":\"2022-01-01\"}";
        var criado = mvc.perform(post("/api/" + recurso).with(httpBasic(autor.getEmail(), SENHA))
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated()).andReturn();
        String location = criado.getResponse().getHeader("Location");
        autor.setPerfilPublico(false);
        usuarioRepository.saveAndFlush(autor);
        mvc.perform(get(location).with(httpBasic(autor.getEmail(), SENHA)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").doesNotExist()).andExpect(jsonPath("$.senha").doesNotExist());
        mvc.perform(get(location)).andExpect(status().isUnauthorized());
        mvc.perform(get(location).with(httpBasic("outra-consulta@skillswap.invalid", SENHA)))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.codigo").value("NAO_ENCONTRADO"));
        mvc.perform(delete(location).with(httpBasic(autor.getEmail(), SENHA))).andExpect(status().isNoContent());
        mvc.perform(get(location).with(httpBasic(autor.getEmail(), SENHA))).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"experiencias", "certificacoes"})
    void consultaPropriaValidaIdERecursoAusente(String recurso) throws Exception {
        mvc.perform(get("/api/" + recurso + "/0").with(httpBasic(autor.getEmail(), SENHA)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
        mvc.perform(get("/api/" + recurso + "/999999").with(httpBasic(autor.getEmail(), SENHA)))
                .andExpect(status().isNotFound());
    }

    @Test
    void comentarioDoAnuncioRespeitaContextoModeracaoEPrivacidade() throws Exception {
        var criado = mvc.perform(post("/api/anuncios/{id}/comentarios", anuncio.getId())
                        .with(httpBasic(autor.getEmail(), SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"conteudo\":\"Horários disponíveis\"}"))
                .andExpect(status().isCreated()).andReturn();
        String location = criado.getResponse().getHeader("Location");
        mvc.perform(get(location)).andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo").value("Horários disponíveis"))
                .andExpect(jsonPath("$.email").doesNotExist());
        long id = tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(criado.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(get("/api/anuncios/999999/comentarios/{id}", id)).andExpect(status().isNotFound());
        var comentario = comentariosAnuncio.findById(id).orElseThrow();
        comentario.setModeradaOculta(true);
        comentariosAnuncio.saveAndFlush(comentario);
        mvc.perform(get(location)).andExpect(status().isNotFound());
        comentario.setModeradaOculta(false);
        comentariosAnuncio.saveAndFlush(comentario);
        autor.setPerfilPublico(false);
        usuarioRepository.saveAndFlush(autor);
        mvc.perform(get(location)).andExpect(status().isNotFound());
    }

    @Test
    void comentarioDaPublicacaoIncluiRespostasEProtegeConteudoOculto() throws Exception {
        var criado = mvc.perform(post("/api/publicacoes/{id}/comentarios", publicacao.getId())
                        .with(httpBasic(autor.getEmail(), SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"conteudo\":\"Trabalho realizado\"}"))
                .andExpect(status().isCreated()).andReturn();
        String location = criado.getResponse().getHeader("Location");
        long id = tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(criado.getResponse().getContentAsString()).get("id").asLong();
        var raiz = comentariosPublicacao.findById(id).orElseThrow();
        var respostaPublica = comentariosPublicacao.saveAndFlush(ComentarioPublicacao.builder().autor(autor).publicacao(publicacao)
                .respostaA(raiz).conteudo("Resposta pública").build());
        comentariosPublicacao.saveAndFlush(ComentarioPublicacao.builder().autor(autor).publicacao(publicacao)
                .respostaA(raiz).conteudo("Resposta oculta").moderadaOculta(true).build());
        mvc.perform(get(location)).andExpect(status().isOk())
                .andExpect(jsonPath("$.respostas.length()").value(1))
                .andExpect(jsonPath("$.respostas[0].conteudo").value("Resposta pública"));
        mvc.perform(get("/api/publicacoes/999999/comentarios/{id}", id)).andExpect(status().isNotFound());
        raiz.setModeradaOculta(true);
        comentariosPublicacao.saveAndFlush(raiz);
        mvc.perform(get(location)).andExpect(status().isNotFound());
        mvc.perform(get("/api/publicacoes/{id}/comentarios/{comentarioId}", publicacao.getId(), respostaPublica.getId()))
                .andExpect(status().isNotFound());
        raiz.setModeradaOculta(false);
        comentariosPublicacao.saveAndFlush(raiz);
        autor.setPerfilPublico(false);
        usuarioRepository.saveAndFlush(autor);
        mvc.perform(get(location)).andExpect(status().isNotFound());
    }
}
