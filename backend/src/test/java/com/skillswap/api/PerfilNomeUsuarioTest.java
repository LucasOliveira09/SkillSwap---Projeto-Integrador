package com.skillswap.api;

import com.skillswap.api.domain.usuario.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Perfil público por nome de usuário único ou UUID, nunca pelo id sequencial. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:skillswap-demo;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "skillswap.seed.enabled=false",
        "skillswap.demo.enabled=true",
        "skillswap.demo.admin-password=Admin@Teste2026",
        "skillswap.demo.user-password=Usuario@Teste2026"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PerfilNomeUsuarioTest {
    private static final RequestPostProcessor PROFISSIONAL = httpBasic("profissional@skillswap.dev", "Usuario@Teste2026");

    @Autowired MockMvc mvc;
    @Autowired UsuarioRepository usuarios;

    @Test
    void perfilPublicoAbrePorNomeDeUsuarioOuUuidMasNaoPeloIdSequencial() throws Exception {
        var paula = usuarios.findByEmail("profissional@skillswap.dev").orElseThrow();
        assertThat(paula.getNomeUsuario()).isEqualTo("paula.profissional");
        assertThat(paula.getUuid()).matches("[0-9a-f-]{36}");

        mvc.perform(get("/api/perfil").with(PROFISSIONAL))
                .andExpect(jsonPath("$.nomeUsuario").value("paula.profissional"))
                .andExpect(jsonPath("$.uuid").value(paula.getUuid()));
        mvc.perform(get("/api/perfis/{nome}", "paula.profissional")).andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Paula Profissional"));
        mvc.perform(get("/api/perfis/{nome}", "@Paula.Profissional")).andExpect(status().isOk());
        mvc.perform(get("/api/perfis/{uuid}", paula.getUuid())).andExpect(status().isOk());
        mvc.perform(get("/api/perfis/{id}", paula.getId())).andExpect(status().isNotFound());
        mvc.perform(get("/api/perfis/{nome}/anuncios", "paula.profissional")).andExpect(status().isOk());
        mvc.perform(get("/api/perfis/{nome}/avaliacoes", "paula.profissional")).andExpect(status().isOk());
        mvc.perform(get("/api/perfis/{nome}", "nao.existe")).andExpect(status().isNotFound());
    }

    @Test
    void profissionalTrocaONomeDeUsuarioComValidacaoEUnicidade() throws Exception {
        mvc.perform(get("/api/perfil/nome-usuario/disponibilidade").param("nome", "carlos.cliente").with(PROFISSIONAL))
                .andExpect(jsonPath("$.disponivel").value(false))
                .andExpect(jsonPath("$.motivo").value("Este nome de usuário já está em uso"));
        mvc.perform(get("/api/perfil/nome-usuario/disponibilidade").param("nome", "ab").with(PROFISSIONAL))
                .andExpect(jsonPath("$.disponivel").value(false));
        mvc.perform(get("/api/perfil/nome-usuario/disponibilidade").param("nome", "@paula.violao").with(PROFISSIONAL))
                .andExpect(jsonPath("$.disponivel").value(true))
                .andExpect(jsonPath("$.nomeUsuario").value("paula.violao"));

        mvc.perform(patch("/api/perfil").with(PROFISSIONAL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeUsuario\":\"Paula.Violao\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeUsuario").value("paula.violao"));
        mvc.perform(get("/api/perfis/{nome}", "paula.violao")).andExpect(status().isOk());
        mvc.perform(get("/api/perfis/{nome}", "paula.profissional")).andExpect(status().isNotFound());

        for (var invalido : new String[] {"admin", "..paula", "paula.", "12345", "pa", "paula violão"}) {
            mvc.perform(patch("/api/perfil").with(PROFISSIONAL).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nomeUsuario\":\"" + invalido + "\"}"))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(patch("/api/perfil").with(PROFISSIONAL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeUsuario\":\"carlos.cliente\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void apiNaoExpoeNemAceitaOIdNumericoDoUsuario() throws Exception {
        var paula = usuarios.findByEmail("profissional@skillswap.dev").orElseThrow();
        var carlos = usuarios.findByEmail("cliente@skillswap.dev").orElseThrow();
        var cliente = httpBasic("cliente@skillswap.dev", "Usuario@Teste2026");
        var admin = httpBasic("admin@skillswap.dev", "Admin@Teste2026");

        mvc.perform(get("/api/perfil").with(PROFISSIONAL)).andExpect(jsonPath("$.id").value(paula.getUuid()));
        mvc.perform(post("/api/anuncios").with(PROFISSIONAL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Aulas de ukulele\",\"descricao\":\"Aulas para iniciantes.\","
                                + "\"categoria\":\"AULAS\",\"cidade\":\"Florianópolis\",\"modalidade\":\"VENDA\",\"preco\":60}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuarioId").value(paula.getUuid()))
                .andExpect(jsonPath("$.usuarioNomeUsuario").value("paula.profissional"));

        // Conversa: destinatário pelo UUID ou nome de usuário; número não identifica ninguém.
        mvc.perform(post("/api/conversas").with(cliente).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"destinatarioId\":\"" + paula.getId() + "\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/conversas").with(cliente).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"destinatarioId\":\"paula.profissional\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.outroParticipanteId").value(paula.getUuid()));

        // Rotas administrativas por UUID.
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/usuarios/{id}", carlos.getId()).with(admin))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/usuarios/{uuid}", carlos.getUuid())).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(carlos.getUuid()));
    }

    @Test
    void cadastroGeraNomeDeUsuarioUnicoAPartirDoNome() throws Exception {
        for (var email : new String[] {"ana1@teste.invalid", "ana2@teste.invalid"}) {
            mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nome\":\"Ána Lima\",\"email\":\"" + email + "\",\"senha\":\"Senha@123\"}"))
                    .andExpect(status().isCreated());
        }
        assertThat(usuarios.findByEmail("ana1@teste.invalid").orElseThrow().getNomeUsuario()).isEqualTo("ana.lima");
        assertThat(usuarios.findByEmail("ana2@teste.invalid").orElseThrow().getNomeUsuario()).isEqualTo("ana.lima2");
    }
}
