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

/** Publicações no estilo de rede profissional: só texto é permitido, vazia não. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:skillswap-demo;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "skillswap.seed.enabled=false",
        "skillswap.demo.enabled=true",
        "skillswap.demo.admin-password=Admin@Teste2026",
        "skillswap.demo.user-password=Usuario@Teste2026"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PublicacaoTextoTest {
    private static final RequestPostProcessor PROFISSIONAL = httpBasic("profissional@skillswap.dev", "Usuario@Teste2026");
    private static final RequestPostProcessor CLIENTE = httpBasic("cliente@skillswap.dev", "Usuario@Teste2026");
    private static final RequestPostProcessor ADMIN = httpBasic("admin@skillswap.dev", "Admin@Teste2026");
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired MockMvc mvc;

    @Test
    void publicacaoSoDeTextoEPermitidaMasVaziaNao() throws Exception {
        long id = criar(post("/api/publicacoes").with(PROFISSIONAL),
                "{\"legenda\":\"Hoje terminei a reforma elétrica de uma cozinha. #Eletrica\"}").get("id").asLong();
        mvc.perform(get("/api/publicacoes/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.fotos.length()").value(0));
        mvc.perform(json(post("/api/publicacoes").with(PROFISSIONAL), "{\"legenda\":\"   \",\"fotos\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Escreva um texto ou adicione pelo menos uma foto"));
        mvc.perform(json(patch("/api/publicacoes/{id}", id).with(PROFISSIONAL), "{\"legenda\":\"\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/publicacoes").with(PROFISSIONAL), "{\"legenda\":\"" + "a".repeat(3001) + "\"}"))
                .andExpect(status().isBadRequest());
        criar(post("/api/publicacoes").with(PROFISSIONAL), "{\"legenda\":\"" + "a".repeat(3000) + "\"}");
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
