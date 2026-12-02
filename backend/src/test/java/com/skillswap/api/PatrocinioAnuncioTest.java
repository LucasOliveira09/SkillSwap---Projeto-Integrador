package com.skillswap.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Destaque pago: pedido do dono, confirmação do pagamento pelo ADMIN e prioridade na busca. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:skillswap-demo;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "skillswap.seed.enabled=false",
        "skillswap.demo.enabled=true",
        "skillswap.demo.admin-password=Admin@Teste2026",
        "skillswap.demo.user-password=Usuario@Teste2026"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PatrocinioAnuncioTest {
    private static final RequestPostProcessor PROFISSIONAL = httpBasic("profissional@skillswap.dev", "Usuario@Teste2026");
    private static final RequestPostProcessor CLIENTE = httpBasic("cliente@skillswap.dev", "Usuario@Teste2026");
    private static final RequestPostProcessor ADMIN = httpBasic("admin@skillswap.dev", "Admin@Teste2026");
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired MockMvc mvc;

    @Test
    void anuncioPatrocinadoApareceAntesNaBuscaDepoisDaConfirmacao() throws Exception {
        long antigo = anuncio("Conserto de bicicletas zumbifoco");
        long novo = anuncio("Pintura de bicicletas zumbifoco");

        mvc.perform(get("/api/anuncios").param("busca", "zumbifoco"))
                .andExpect(jsonPath("$.itens[0].id").value(novo))
                .andExpect(jsonPath("$.itens[0].patrocinado").value(false));

        mvc.perform(get("/api/patrocinios/planos").with(PROFISSIONAL))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].plano").value("SEMANA"));
        mvc.perform(json(post("/api/anuncios/{id}/patrocinios", antigo).with(CLIENTE), "{\"plano\":\"SEMANA\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(json(post("/api/anuncios/{id}/patrocinios", antigo).with(PROFISSIONAL), "{}"))
                .andExpect(status().isBadRequest());
        long pedido = criar(post("/api/anuncios/{id}/patrocinios", antigo).with(PROFISSIONAL), "{\"plano\":\"SEMANA\"}")
                .get("id").asLong();
        mvc.perform(json(post("/api/anuncios/{id}/patrocinios", antigo).with(PROFISSIONAL), "{\"plano\":\"MES\"}"))
                .andExpect(status().isConflict());

        // Aguardando pagamento ainda não muda a ordem.
        mvc.perform(get("/api/anuncios").param("busca", "zumbifoco")).andExpect(jsonPath("$.itens[0].id").value(novo));

        mvc.perform(get("/api/moderacao/patrocinios").with(PROFISSIONAL)).andExpect(status().isForbidden());
        mvc.perform(get("/api/moderacao/patrocinios").with(ADMIN))
                .andExpect(status().isOk()).andExpect(jsonPath("$.itens[0].id").value(pedido));
        mvc.perform(json(patch("/api/moderacao/patrocinios/{id}", pedido).with(ADMIN), "{\"acao\":\"CONFIRMAR_PAGAMENTO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.vigente").value(true));
        mvc.perform(json(patch("/api/moderacao/patrocinios/{id}", pedido).with(ADMIN), "{\"acao\":\"RECUSAR\"}"))
                .andExpect(status().isConflict());

        mvc.perform(get("/api/anuncios").param("busca", "zumbifoco"))
                .andExpect(jsonPath("$.totalItens").value(2))
                .andExpect(jsonPath("$.itens[0].id").value(antigo))
                .andExpect(jsonPath("$.itens[0].patrocinado").value(true))
                .andExpect(jsonPath("$.itens[1].patrocinado").value(false));

        mvc.perform(get("/api/patrocinios").with(PROFISSIONAL))
                .andExpect(jsonPath("$.itens[0].anuncioId").value(antigo))
                .andExpect(jsonPath("$.itens[0].vigente").value(true));
        mvc.perform(delete("/api/patrocinios/{id}", pedido).with(PROFISSIONAL)).andExpect(status().isConflict());
        // Destaque pago faz parte do histórico: o anúncio não pode ser excluído, só pausado.
        mvc.perform(delete("/api/anuncios/{id}", antigo).with(PROFISSIONAL)).andExpect(status().isConflict());
    }

    @Test
    void pedidoAguardandoPagamentoPodeSerCanceladoSoPeloDono() throws Exception {
        long id = anuncio("Aulas de xadrez");
        long pedido = criar(post("/api/anuncios/{id}/patrocinios", id).with(PROFISSIONAL), "{\"plano\":\"QUINZENA\"}")
                .get("id").asLong();
        mvc.perform(delete("/api/patrocinios/{id}", pedido).with(CLIENTE)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/patrocinios/{id}", pedido).with(PROFISSIONAL)).andExpect(status().isNoContent());
        mvc.perform(json(patch("/api/moderacao/patrocinios/{id}", pedido).with(ADMIN), "{\"acao\":\"CONFIRMAR_PAGAMENTO\"}"))
                .andExpect(status().isConflict());
        // Sem pagamento, o anúncio continua podendo ser excluído.
        mvc.perform(delete("/api/anuncios/{id}", id).with(PROFISSIONAL)).andExpect(status().isNoContent());
    }

    private long anuncio(String titulo) throws Exception {
        return criar(post("/api/anuncios").with(PROFISSIONAL), """
                {"titulo":"%s","descricao":"Serviço de demonstração para o teste de destaque pago.",
                 "categoria":"MANUTENCAO","cidade":"Florianópolis","modalidade":"VENDA","preco":50.00}
                """.formatted(titulo)).get("id").asLong();
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder req, String corpo) {
        return req.contentType(MediaType.APPLICATION_JSON).content(corpo);
    }

    private JsonNode criar(MockHttpServletRequestBuilder req, String corpo) throws Exception {
        var resposta = mvc.perform(json(req, corpo)).andExpect(status().isCreated()).andReturn();
        return JSON.readTree(resposta.getResponse().getContentAsString());
    }
}
