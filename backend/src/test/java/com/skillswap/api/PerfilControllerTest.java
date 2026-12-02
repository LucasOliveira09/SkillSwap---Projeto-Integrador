package com.skillswap.api;

import com.skillswap.api.domain.usuario.UsuarioService;
import com.skillswap.api.domain.usuario.Usuario;
import com.skillswap.api.domain.anuncio.Anuncio;
import com.skillswap.api.domain.anuncio.AnuncioRepository;
import com.skillswap.api.domain.anuncio.CategoriaAnuncio;
import com.skillswap.api.domain.anuncio.ModalidadeAnuncio;
import com.skillswap.api.domain.anuncio.StatusAnuncio;
import com.skillswap.api.domain.usuario.dto.RegisterDTO;
import com.skillswap.api.infra.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "skillswap.seed.enabled=false",
        "spring.jpa.properties.hibernate.generate_statistics=true"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PerfilControllerTest {
    @Autowired MockMvc mvc;
    @Autowired UsuarioService usuarios;
    @Autowired AnuncioRepository anuncios;
    @Autowired JwtService jwt;
    @Autowired EntityManagerFactory entityManagerFactory;

    private Long usuarioId;
    private String token;

    @BeforeEach
    void criarUsuarioAutenticado() {
        var usuario = usuarios.register(new RegisterDTO("Ana Profissional", "perfil@skillswap.invalid", "senha-teste-123"));
        usuarioId = usuario.getId();
        token = jwt.generateToken(usuario.getEmail());
    }

    @Test
    void encontraAnunciantePublicoPeloTituloDoServicoSemPerfilProfissionalPreenchido() throws Exception {
        var criado = mvc.perform(post("/api/anuncios").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"Conserto de bicicletas","descricao":"Ajustes e manutenção",
                                 "categoria":"MANUTENCAO","cidade":"Florianópolis","modalidade":"VENDA","preco":80}
                                """))
                .andExpect(status().isCreated()).andReturn();
        long anuncioId = tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(criado.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(post("/api/anuncios").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"Aulas de música","descricao":"Aulas individuais",
                                 "categoria":"AULAS","cidade":"Florianópolis","modalidade":"VENDA","preco":200}
                                """))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/profissionais").param("busca", "bicicletas"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItens").value(1))
                .andExpect(jsonPath("$.itens[0].id").value(perfil(usuarioId)));
        mvc.perform(get("/api/profissionais").param("busca", "bicicletas").param("categoria", "AULAS"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItens").value(0));
        mvc.perform(get("/api/profissionais").param("busca", "bicicletas").param("precoMinimo", "100"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItens").value(0));
        var anuncio = anuncios.findById(anuncioId).orElseThrow();
        anuncio.setExemplo(true);
        anuncios.saveAndFlush(anuncio);
        mvc.perform(get("/api/profissionais").param("busca", "bicicletas"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItens").value(0));
        anuncio.setExemplo(false);
        anuncios.saveAndFlush(anuncio);
        mvc.perform(patch("/api/perfil").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"perfilPublico\":false}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/profissionais").param("busca", "bicicletas"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItens").value(0));
        mvc.perform(patch("/api/perfil").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"perfilPublico\":true}"))
                .andExpect(status().isOk());
        mvc.perform(patch("/api/anuncios/{id}", anuncioId).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"INATIVO\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/profissionais").param("busca", "bicicletas"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItens").value(0));
    }

    @Test
    void perfilPublicoNaoExpoeEmailNemCredenciais() throws Exception {
        mvc.perform(get("/api/perfis/{id}", perfil(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(perfil(usuarioId)))
                .andExpect(jsonPath("$.nome").value("Ana Profissional"))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.quantidadeAvaliacoes").value(0));
    }

    @Test
    void experienciaProfissionalTemCrudDoProprietarioELeituraPublica() throws Exception {
        var corpo = """
                {"cargo":"Designer","organizacao":"Estúdio Azul","cidade":"Florianópolis",
                 "dataInicio":"2022-03-01","dataFim":"2024-01-31","descricao":"Projetos digitais"}
                """;
        var criado = mvc.perform(post("/api/experiencias").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cargo").value("Designer"))
                .andExpect(jsonPath("$.organizacao").value("Estúdio Azul"))
                .andReturn();
        long id = tools.jackson.databind.json.JsonMapper.builder().build().readTree(criado.getResponse().getContentAsString())
                .get("id").asLong();

        mvc.perform(get("/api/perfis/{id}/experiencias", perfil(usuarioId)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].descricao").value("Projetos digitais"));
        mvc.perform(get("/api/experiencias").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get("/api/experiencias")).andExpect(status().isUnauthorized());

        var outro = usuarios.register(new RegisterDTO("Outro", "outro-experiencia@skillswap.invalid", "senha-teste-123"));
        var tokenOutro = jwt.generateToken(outro.getEmail());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/experiencias/{id}", id)
                        .header("Authorization", "Bearer " + tokenOutro).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isNotFound());
        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"perfilPublico\":false}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/perfis/{id}/experiencias", perfil(usuarioId))).andExpect(status().isNotFound());
        mvc.perform(get("/api/experiencias").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/experiencias/{id}", id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    @Test
    void certificacaoProfissionalValidaPeriodoUrlEAutorizacao() throws Exception {
        var corpo = """
                {"nome":"Angular avançado","emissor":"Escola Skill","dataEmissao":"2023-04-12",
                 "dataValidade":"2025-04-12","urlCredencial":"https://certificados.example/abc"}
                """;
        var criado = mvc.perform(post("/api/certificacoes").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.urlCredencial").value("https://certificados.example/abc"))
                .andReturn();
        long id = tools.jackson.databind.json.JsonMapper.builder().build().readTree(criado.getResponse().getContentAsString())
                .get("id").asLong();
        mvc.perform(get("/api/perfis/{id}/certificacoes", perfil(usuarioId)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].nome").value("Angular avançado"))
                .andExpect(jsonPath("$[0].email").doesNotExist()).andExpect(jsonPath("$[0].verificada").doesNotExist());
        mvc.perform(post("/api/certificacoes").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Inválida\",\"emissor\":\"Instituição\",\"dataEmissao\":\"2023-04-12\",\"urlCredencial\":\"http://example.com\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/certificacoes/{id}", id)
                        .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Inválida\",\"emissor\":\"Instituição\",\"dataEmissao\":\"2023-04-12\",\"dataValidade\":\"2022-01-01\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/certificacoes/{id}", id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    @Test
    void perfilPublicoExpoeDisponibilidadeEMetricasReais() throws Exception {
        mvc.perform(get("/api/perfis/{id}", perfil(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disponivelTrabalhos").value(false))
                .andExpect(jsonPath("$.totalSeguidores").value(0))
                .andExpect(jsonPath("$.trabalhosConcluidos").value(0));

        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"disponivelTrabalhos\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disponivelTrabalhos").value(true));

        mvc.perform(get("/api/perfis/{id}", perfil(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disponivelTrabalhos").value(true));
    }

    @Test
    void seguirDeixarDeSeguirEConsultarEstadoSaoPersistidosEAutorizados() throws Exception {
        var seguidor = usuarios.register(new RegisterDTO("Cliente", "cliente-seguidor@skillswap.invalid", "senha-teste-123"));
        String tokenSeguidor = jwt.generateToken(seguidor.getEmail());
        var url = "/api/perfis/" + perfil(usuarioId) + "/seguidores/me";

        mvc.perform(get(url).header("Authorization", "Bearer " + tokenSeguidor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seguindo").value(false))
                .andExpect(jsonPath("$.proprioPerfil").value(false));

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(url)
                        .header("Authorization", "Bearer " + tokenSeguidor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seguindo").value(true))
                .andExpect(jsonPath("$.totalSeguidores").value(1));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(url)
                        .header("Authorization", "Bearer " + tokenSeguidor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSeguidores").value(1));

        mvc.perform(get("/api/perfis/{id}", perfil(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSeguidores").value(1));
        mvc.perform(get(url).header("Authorization", "Bearer " + tokenSeguidor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seguindo").value(true));

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(url)
                        .header("Authorization", "Bearer " + tokenSeguidor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seguindo").value(false))
                .andExpect(jsonPath("$.totalSeguidores").value(0));
        mvc.perform(get("/api/perfis/{id}", perfil(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSeguidores").value(0));

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
                        "/api/perfis/" + perfil(seguidor.getId()) + "/seguidores/me")
                        .header("Authorization", "Bearer " + tokenSeguidor))
                .andExpect(status().isBadRequest());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(url))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void curtidasDePublicacaoSaoPrivadasPorUsuarioEIdempotentes() throws Exception {
        var cliente = usuarios.register(new RegisterDTO("Cliente", "cliente-curtida@skillswap.invalid", "senha-teste-123"));
        String tokenCliente = jwt.generateToken(cliente.getEmail());
        var foto = new org.springframework.mock.web.MockMultipartFile("file", "foto.png", "image/png",
                java.util.Base64.getDecoder().decode(
                        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aQU0AAAAASUVORK5CYII="));
        var upload = mvc.perform(multipart("/api/uploads").file(foto).header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated()).andReturn();
        String fotoUrl = tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(upload.getResponse().getContentAsString()).get("url").asText();
        var criada = mvc.perform(post("/api/publicacoes").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(("{\"legenda\":\"Portfólio\",\"fotos\":[\"%s\"]}").formatted(fotoUrl)))
                .andExpect(status().isCreated()).andReturn();
        Long publicacaoId = tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(criada.getResponse().getContentAsString()).get("id").asLong();
        String url = "/api/publicacoes/" + publicacaoId + "/curtida";

        mvc.perform(get("/api/perfis/{id}/publicacoes", perfil(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].totalCurtidas").value(0))
                .andExpect(jsonPath("$.itens[0].curtidaPeloUsuario").value(false));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(url))
                .andExpect(status().isUnauthorized());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(url)
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCurtidas").value(1))
                .andExpect(jsonPath("$.curtidaPeloUsuario").value(true));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(url)
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalCurtidas").value(1));
        mvc.perform(get("/api/perfis/{id}/publicacoes", perfil(usuarioId)).header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk()).andExpect(jsonPath("$.itens[0].curtidaPeloUsuario").value(true));
        mvc.perform(get("/api/perfis/{id}/publicacoes", perfil(usuarioId)).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.itens[0].curtidaPeloUsuario").value(false));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(url)
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalCurtidas").value(0));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(url)
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalCurtidas").value(0));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                        "/api/publicacoes/{id}", publicacaoId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/publicacoes/{id}", publicacaoId)).andExpect(status().isNotFound());
    }

    @Test
    void comentariosDaPublicacaoSaoPublicosPaginadosEComRespostasAutorizadas() throws Exception {
        var cliente = usuarios.register(new RegisterDTO("Cliente", "cliente-comentario@skillswap.invalid", "senha-teste-123"));
        var terceiro = usuarios.register(new RegisterDTO("Terceiro", "terceiro-comentario@skillswap.invalid", "senha-teste-123"));
        String tokenCliente = jwt.generateToken(cliente.getEmail());
        String tokenTerceiro = jwt.generateToken(terceiro.getEmail());
        var foto = new org.springframework.mock.web.MockMultipartFile("file", "foto.png", "image/png",
                java.util.Base64.getDecoder().decode(
                        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aQU0AAAAASUVORK5CYII="));
        var upload = mvc.perform(multipart("/api/uploads").file(foto).header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated()).andReturn();
        String fotoUrl = tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(upload.getResponse().getContentAsString()).get("url").asText();
        var criada = mvc.perform(post("/api/publicacoes").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(("{\"legenda\":\"Portfólio\",\"fotos\":[\"%s\"]}").formatted(fotoUrl)))
                .andExpect(status().isCreated()).andReturn();
        Long publicacaoId = tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(criada.getResponse().getContentAsString()).get("id").asLong();
        String url = "/api/publicacoes/" + publicacaoId + "/comentarios";

        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$.totalItens").value(0));
        mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content("{\"conteudo\":\"Olá\"}"))
                .andExpect(status().isUnauthorized());
        var comentario = mvc.perform(post(url).header("Authorization", "Bearer " + tokenCliente)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"conteudo\":\"  Trabalho muito bom  \"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.conteudo").value("Trabalho muito bom"))
                .andExpect(jsonPath("$.autorNome").value("Cliente")).andReturn();
        Long comentarioId = tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(comentario.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post(url).header("Authorization", "Bearer " + tokenTerceiro)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(("{\"conteudo\":\"Resposta indevida\",\"respostaAId\":%d}").formatted(comentarioId)))
                .andExpect(status().isForbidden());
        var resposta = mvc.perform(post(url).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(("{\"conteudo\":\"Obrigado!\",\"respostaAId\":%d}").formatted(comentarioId)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.respostaAId").value(comentarioId)).andReturn();
        Long respostaId = tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(resposta.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(post(url).header("Authorization", "Bearer " + tokenCliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(("{\"conteudo\":\"Nível extra\",\"respostaAId\":%d}").formatted(respostaId)))
                .andExpect(status().isBadRequest());
        mvc.perform(get(url).param("pagina", "0").param("tamanho", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItens").value(1))
                .andExpect(jsonPath("$.itens[0].respostas[0].conteudo").value("Obrigado!"))
                .andExpect(jsonPath("$.itens[0].autorEmail").doesNotExist());

        mvc.perform(patch("/api/perfil").header("Authorization", "Bearer " + tokenCliente)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"perfilPublico\":false}"))
                .andExpect(status().isOk());
        mvc.perform(get(url))
                .andExpect(status().isOk()).andExpect(jsonPath("$.itens[0].autorNome").value("Usuário SkillSwap"));

        mvc.perform(patch("/api/perfil").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"perfilPublico\":false}"))
                .andExpect(status().isOk());
        mvc.perform(get(url)).andExpect(status().isNotFound());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                        "/api/publicacoes/{id}", publicacaoId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    @Test
    void rotasDeAnunciosPropriosExigemAutenticacao() throws Exception {
        mvc.perform(get("/api/anuncios/meus"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/anuncios/meus/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void buscaProfissionaisCarregaAReputacaoDaPaginaEmUmaAgregacao() throws Exception {
        var outraProfissional = usuarios.register(new RegisterDTO(
                "Bia Profissional", "bia-perfil@skillswap.invalid", "senha-teste-123"));
        String outroToken = jwt.generateToken(outraProfissional.getEmail());
        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"especialidades\":\"Aulas de violão\"}"))
                .andExpect(status().isOk());
        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + outroToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"especialidades\":\"Aulas de piano\"}"))
                .andExpect(status().isOk());

        var estatisticas = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        estatisticas.clear();

        mvc.perform(get("/api/profissionais").param("tamanho", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(2))
                .andExpect(jsonPath("$.itens[0].mediaNotas").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.itens[0].quantidadeAvaliacoes").value(0))
                .andExpect(jsonPath("$.itens[1].mediaNotas").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.itens[1].quantidadeAvaliacoes").value(0))
                .andExpect(jsonPath("$.itens[0].disponivelTrabalhos").value(false))
                .andExpect(jsonPath("$.itens[1].totalSeguidores").value(0));

        org.junit.jupiter.api.Assertions.assertEquals(5, estatisticas.getPrepareStatementCount(),
                "a página carrega profissionais, reputação e ofertas com consultas em lote");
    }

    @Test
    void usuarioConsultaEAtualizaSeuPerfilPeloToken() throws Exception {
        mvc.perform(get("/api/perfil").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(perfil(usuarioId)));

        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Ana Lima","bio":"Aulas e serviços locais","cidade":"Florianópolis",
                                 "especialidades":"Aulas de violão, iniciação musical",
                                 "tituloProfissional":"Instrutora de violão"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Ana Lima"))
                .andExpect(jsonPath("$.bio").value("Aulas e serviços locais"))
                .andExpect(jsonPath("$.cidade").value("Florianópolis"))
                .andExpect(jsonPath("$.especialidades").value("Aulas de violão, iniciação musical"))
                .andExpect(jsonPath("$.tituloProfissional").value("Instrutora de violão"))
                .andExpect(jsonPath("$.email").doesNotExist());

        mvc.perform(get("/api/perfis/{id}", perfil(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tituloProfissional").value("Instrutora de violão"))
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    void editarPerfilExigeAutenticacao() throws Exception {
        mvc.perform(patch("/api/perfil")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bio\":\"Texto\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void pausarPerfilRetiraOfertasEPerfilDaVitrineSemApagarDadosDoDono() throws Exception {
        var oferta = mvc.perform(post("/api/anuncios")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"Aulas de violão","descricao":"Para iniciantes","categoria":"AULAS",
                                 "cidade":"Florianópolis","modalidade":"VENDA","preco":80,"habilidadeDesejada":""}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Long anuncioId = tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(oferta.getResponse().getContentAsString()).get("id").asLong();
        var capa = new org.springframework.mock.web.MockMultipartFile(
                "file", "capa.png", "image/png",
                java.util.Base64.getDecoder().decode(
                        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aQU0AAAAASUVORK5CYII="));
        var perfilComCapa = mvc.perform(multipart("/api/perfil/capa").file(capa).with(request -> {
                    request.setMethod("PUT");
                    return request;
                }).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();
        String capaUrl = tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(perfilComCapa.getResponse().getContentAsString()).get("capaUrl").asText();
        var publicacao = mvc.perform(post("/api/publicacoes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"legenda":"Trabalho concluído","fotos":["%s"]}
                                """.formatted(capaUrl)))
                .andExpect(status().isCreated()).andReturn();
        Long publicacaoId = tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(publicacao.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"perfilPublico\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfilPublico").value(false));

        mvc.perform(get("/api/perfil").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.perfilPublico").value(false));
        mvc.perform(get("/api/perfis/{id}", perfil(usuarioId))).andExpect(status().isNotFound());
        mvc.perform(get("/api/usuarios/{id}", usuarioId)).andExpect(status().isNotFound());
        mvc.perform(get("/api/perfis/{id}/anuncios", perfil(usuarioId))).andExpect(status().isNotFound());
        mvc.perform(get("/api/perfis/{id}/publicacoes", perfil(usuarioId))).andExpect(status().isNotFound());
        mvc.perform(get("/api/usuarios/{id}/avaliacoes", usuarioId)).andExpect(status().isNotFound());
        mvc.perform(get("/api/publicacoes/{id}", publicacaoId)).andExpect(status().isNotFound());
        mvc.perform(get("/api/anuncios/{id}", anuncioId)).andExpect(status().isNotFound());
        mvc.perform(get("/api/anuncios").param("busca", "Aulas"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItens").value(0));
        mvc.perform(get(capaUrl)).andExpect(status().isNotFound());
        mvc.perform(get(capaUrl).header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mvc.perform(get("/api/publicacoes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/publicacoes").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItens").value(1));
        mvc.perform(get("/api/anuncios/meus").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItens").value(1));

        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"perfilPublico\":true}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/perfis/{id}", perfil(usuarioId))).andExpect(status().isOk());
        mvc.perform(get("/api/publicacoes/{id}", publicacaoId)).andExpect(status().isOk());
        mvc.perform(get(capaUrl)).andExpect(status().isOk());
    }

    @Test
    void perfilPublicaLinksHttpsDoProfissionalERejeitaEsquemaInseguro() throws Exception {
        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"linkedinUrl":"https://www.linkedin.com/in/ana-lima",
                                 "instagramUrl":"https://www.instagram.com/ana.profissional/",
                                 "siteUrl":"https://ana-profissional.com.br"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.linkedinUrl").value("https://www.linkedin.com/in/ana-lima"))
                .andExpect(jsonPath("$.instagramUrl").value("https://www.instagram.com/ana.profissional/"))
                .andExpect(jsonPath("$.siteUrl").value("https://ana-profissional.com.br"));

        mvc.perform(get("/api/perfis/{id}", perfil(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.linkedinUrl").value("https://www.linkedin.com/in/ana-lima"))
                .andExpect(jsonPath("$.instagramUrl").value("https://www.instagram.com/ana.profissional/"))
                .andExpect(jsonPath("$.siteUrl").value("https://ana-profissional.com.br"));

        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"linkedinUrl\":\"javascript:alert(1)\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void consultaUsoDaContaEExigeAutenticacao() throws Exception {
        mvc.perform(get("/api/uploads/uso"))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/uploads/uso").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usoBytes").value(0))
                .andExpect(jsonPath("$.limiteBytes").value(104857600))
                .andExpect(jsonPath("$.limitePorArquivoBytes").value(5242880));
    }

    @Test
    void uploadContaNaQuotaUmaUnicaVezParaConteudoReenviado() throws Exception {
        var foto = new org.springframework.mock.web.MockMultipartFile(
                "file", "portfolio.png", "image/png",
                java.util.Base64.getDecoder().decode(
                        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aQU0AAAAASUVORK5CYII="));

        for (int tentativa = 0; tentativa < 2; tentativa++) {
            mvc.perform(multipart("/api/uploads").file(foto).header("Authorization", "Bearer " + token))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.tamanhoBytes").value(foto.getSize()))
                    .andExpect(jsonPath("$.usoBytes").value(foto.getSize()));
        }

        mvc.perform(get("/api/uploads/uso").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usoBytes").value(foto.getSize()));
    }

    @Test
    void perfilPublicoListaSomenteOfertasAtivasDoProfissional() throws Exception {
        mvc.perform(post("/api/anuncios")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"Aulas de violão","descricao":"Para iniciantes", "categoria":"AULAS",
                                 "cidade":"Florianópolis","modalidade":"VENDA","preco":80,"habilidadeDesejada":""}
                                """))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/perfis/{id}/anuncios", perfil(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(1))
                .andExpect(jsonPath("$.itens[0].titulo").value("Aulas de violão"))
                .andExpect(jsonPath("$.itens[0].usuarioId").value(perfil(usuarioId)))
                .andExpect(jsonPath("$.itens[0].exemplo").value(false));
    }

    @Test
    void buscaProfissionaisPorEspecialidadeECidadeSemIncluirPerfisVazios() throws Exception {
        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bio":"Atendo residências","cidade":"Florianópolis - SC",
                                 "especialidades":"Eletricista, instalações"}
                                """))
                .andExpect(status().isOk());

        usuarios.register(new RegisterDTO("Conta sem perfil", "semperfil@skillswap.invalid", "senha-teste-123"));
        mvc.perform(get("/api/profissionais").param("busca", "Eletricista").param("cidade", "Floria"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(1))
                .andExpect(jsonPath("$.itens[0].id").value(perfil(usuarioId)))
                .andExpect(jsonPath("$.itens[0].especialidades").value("Eletricista, instalações"))
                .andExpect(jsonPath("$.itens[0].email").doesNotExist())
                .andExpect(jsonPath("$.itens[1]").doesNotExist());

        mvc.perform(get("/api/profissionais").param("busca", "Eletricista").param("cidade", "Palhoça"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItens").value(0));
    }

    @Test
    void buscaProfissionaisOrdenaPorCorrespondenciaSemUsarAvaliacaoComoRanking() throws Exception {
        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tituloProfissional":"Eletricista residencial", "cidade":"Florianópolis - SC",
                                 "especialidades":"Instalações"}
                                """))
                .andExpect(status().isOk());

        var especialista = usuarios.register(new RegisterDTO(
                "Profissional Correspondente", "especialista@skillswap.invalid", "senha-teste-123"));
        var especialistaToken = jwt.generateToken(especialista.getEmail());
        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + especialistaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cidade":"Florianópolis", "especialidades":"Eletricista"}
                                """))
                .andExpect(status().isOk());

        var nomeCorrespondente = usuarios.register(new RegisterDTO(
                "Eletricista Costa", "nome@skillswap.invalid", "senha-teste-123"));
        var nomeToken = jwt.generateToken(nomeCorrespondente.getEmail());
        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + nomeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cidade":"Florianópolis", "tituloProfissional":"Encanador",
                                 "especialidades":"Desentupimento"}
                                """))
                .andExpect(status().isOk());

        mvc.perform(get("/api/profissionais")
                        .param("busca", "Eletricista")
                        .param("cidade", "Florianópolis")
                        .param("pagina", "0")
                        .param("tamanho", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(3))
                .andExpect(jsonPath("$.itens[0].id").value(perfil(especialista.getId())))
                .andExpect(jsonPath("$.itens[1].id").value(perfil(usuarioId)))
                .andExpect(jsonPath("$.itens[2].id").value(perfil(nomeCorrespondente.getId())));
    }

    @Test
    void buscaProfissionaisFiltraOfertasAtivasPorCategoriaModalidadeEPreco() throws Exception {
        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"especialidades\":\"Manutenção residencial\"}"))
                .andExpect(status().isOk());
        Usuario ana = usuarios.findById(usuarioId);
        salvarOferta(ana, CategoriaAnuncio.MANUTENCAO, ModalidadeAnuncio.VENDA, "150.00", StatusAnuncio.ATIVO);
        salvarOferta(ana, CategoriaAnuncio.MANUTENCAO, ModalidadeAnuncio.VENDA, "190.00", StatusAnuncio.ATIVO);
        salvarOferta(ana, CategoriaAnuncio.AULAS, ModalidadeAnuncio.VENDA, "160.00", StatusAnuncio.ATIVO);

        Usuario bia = criarProfissional("Bia Profissional", "bia-filtro@skillswap.invalid", "Manutenção");
        salvarOferta(bia, CategoriaAnuncio.MANUTENCAO, ModalidadeAnuncio.VENDA, "250.00", StatusAnuncio.ATIVO);
        Usuario caio = criarProfissional("Caio Profissional", "caio-filtro@skillswap.invalid", "Manutenção");
        salvarOferta(caio, CategoriaAnuncio.MANUTENCAO, ModalidadeAnuncio.TROCA, null, StatusAnuncio.ATIVO);
        Usuario dora = criarProfissional("Dora Profissional", "dora-filtro@skillswap.invalid", "Aulas");
        salvarOferta(dora, CategoriaAnuncio.AULAS, ModalidadeAnuncio.VENDA, "160.00", StatusAnuncio.ATIVO);
        Usuario eva = criarProfissional("Eva Profissional", "eva-filtro@skillswap.invalid", "Manutenção");
        salvarOferta(eva, CategoriaAnuncio.MANUTENCAO, ModalidadeAnuncio.VENDA, "170.00", StatusAnuncio.INATIVO);

        mvc.perform(get("/api/profissionais")
                        .param("categoria", "MANUTENCAO")
                        .param("modalidade", "VENDA")
                        .param("precoMinimo", "100")
                        .param("precoMaximo", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(1))
                .andExpect(jsonPath("$.itens[0].id").value(perfil(usuarioId)))
                .andExpect(jsonPath("$.itens[0].resumoOfertas.length()").value(1))
                .andExpect(jsonPath("$.itens[0].resumoOfertas[0].categoria").value("MANUTENCAO"))
                .andExpect(jsonPath("$.itens[0].resumoOfertas[0].modalidade").value("VENDA"))
                .andExpect(jsonPath("$.itens[0].resumoOfertas[0].quantidade").value(2))
                .andExpect(jsonPath("$.itens[0].resumoOfertas[0].precoMinimo").value(150.0))
                .andExpect(jsonPath("$.itens[0].resumoOfertas[0].precoMaximo").value(190.0));
    }

    @Test
    void buscaProfissionaisRejeitaFaixaDePrecoInvalida() throws Exception {
        mvc.perform(get("/api/profissionais").param("precoMinimo", "200").param("precoMaximo", "100"))
                .andExpect(status().isBadRequest());
    }

    private Usuario criarProfissional(String nome, String email, String especialidades) throws Exception {
        Usuario usuario = usuarios.register(new RegisterDTO(nome, email, "senha-teste-123"));
        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + jwt.generateToken(usuario.getEmail()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"especialidades\":\"" + especialidades + "\"}"))
                .andExpect(status().isOk());
        return usuario;
    }

    private void salvarOferta(Usuario proprietario, CategoriaAnuncio categoria,
                              ModalidadeAnuncio modalidade, String preco, StatusAnuncio status) {
        anuncios.save(Anuncio.builder()
                .titulo("Oferta " + categoria + " " + modalidade)
                .descricao("Oferta de demonstração para teste de busca")
                .categoria(categoria)
                .cidade("Florianópolis")
                .modalidade(modalidade)
                .preco(preco == null ? null : new java.math.BigDecimal(preco))
                .habilidadeDesejada(modalidade == ModalidadeAnuncio.TROCA ? "Aulas de inglês" : "")
                .status(status)
                .usuario(proprietario)
                .build());
    }

    @Test
    void profissionalSemEspecialidadePodeSerEncontradoPeloTituloProfissional() throws Exception {
        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tituloProfissional\":\"Instrutora de violão\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/profissionais").param("busca", "Instrutora de violão"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(1))
                .andExpect(jsonPath("$.itens[0].tituloProfissional").value("Instrutora de violão"));
    }

    @Test
    void tituloProfissionalEOpcionalTemLimiteERejeitaSomenteEspacos() throws Exception {
        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tituloProfissional\":\"%s\"}".formatted("x".repeat(121))))
                .andExpect(status().isBadRequest());

        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tituloProfissional\":\"   \"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tituloProfissional\":\"\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tituloProfissional").value(""));
    }

    @Test
    void filtroDeNotaMinimaIgnoraPerfisSemAmostraSuficienteEValidaLimites() throws Exception {
        mvc.perform(patch("/api/perfil")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"especialidades\":\"Eletricista\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/profissionais").param("notaMinima", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(0));
        mvc.perform(get("/api/profissionais").param("notaMinima", "5.5"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void criaEListaPublicacaoDePortfolioComFotosPersistidasEProtecaoDoAutor() throws Exception {
        var foto = new org.springframework.mock.web.MockMultipartFile(
                "file", "portfolio.png", "image/png",
                java.util.Base64.getDecoder().decode(
                        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aQU0AAAAASUVORK5CYII="));
        var upload = mvc.perform(multipart("/api/uploads").file(foto)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tamanhoBytes").isNumber())
                .andExpect(jsonPath("$.usoBytes").isNumber())
                .andExpect(jsonPath("$.limiteBytes").value(104857600))
                .andReturn();
        String fotoUrl = tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(upload.getResponse().getContentAsString()).get("url").asText();

        mvc.perform(get(fotoUrl)).andExpect(status().isNotFound());
        mvc.perform(get(fotoUrl).header("Authorization", "Bearer " + token)).andExpect(status().isOk());

        var publicacao = mvc.perform(post("/api/publicacoes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"legenda":"Instalação concluída", "fotos":["%s"]}
                                """.formatted(fotoUrl)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.legenda").value("Instalação concluída"))
                .andExpect(jsonPath("$.fotos[0]").value(fotoUrl))
                .andExpect(jsonPath("$.profissionalId").value(perfil(usuarioId)))
                .andReturn();
        long publicacaoId = tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(publicacao.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(get("/api/perfis/{id}/publicacoes", perfil(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(1))
                .andExpect(jsonPath("$.itens[0].fotos[0]").value(fotoUrl))
                .andReturn();
        mvc.perform(get("/api/publicacoes/{id}", publicacaoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(publicacaoId))
                .andExpect(jsonPath("$.profissionalNome").value("Ana Profissional"))
                .andExpect(jsonPath("$.fotos[0]").value(fotoUrl))
                .andExpect(jsonPath("$.email").doesNotExist());

        mvc.perform(patch("/api/publicacoes/{id}", publicacaoId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"legenda\":\"Instalação revisada\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.legenda").value("Instalação revisada"))
                .andExpect(jsonPath("$.fotos[0]").value(fotoUrl));

        var outraConta = usuarios.register(new RegisterDTO("Outro usuário", "outro@skillswap.invalid", "senha-teste-123"));
        String tokenOutro = jwt.generateToken(outraConta.getEmail());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/publicacoes/{id}", publicacaoId)
                        .header("Authorization", "Bearer " + tokenOutro))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/publicacoes/{id}", publicacaoId)
                        .header("Authorization", "Bearer " + tokenOutro)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"legenda\":\"Alteração indevida\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get(fotoUrl)).andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Cache-Control", "no-store"));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                        "/api/publicacoes/{id}", publicacaoId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(get(fotoUrl)).andExpect(status().isNotFound());
    }

    @Test
    void publicacaoRejeitaFotoExternaOuNaoEnviada() throws Exception {
        mvc.perform(post("/api/publicacoes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"legenda\":\"teste\",\"fotos\":[\"https://exemplo.invalid/foto.png\"]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void atualizaFotoDoPerfilSomentePorUploadAutenticado() throws Exception {
        var foto = new org.springframework.mock.web.MockMultipartFile(
                "file", "perfil.png", "image/png",
                java.util.Base64.getDecoder().decode(
                        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aQU0AAAAASUVORK5CYII="));

        var resultado = mvc.perform(multipart("/api/perfil/foto").file(foto).with(request -> {
                    request.setMethod("PUT");
                    return request;
                }).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fotoUrl").isNotEmpty())
                .andReturn();
        String fotoUrl = tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(resultado.getResponse().getContentAsString()).get("fotoUrl").asText();

        mvc.perform(get(fotoUrl)).andExpect(status().isOk());
        mvc.perform(get("/api/perfil").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fotoUrl").value(fotoUrl));
        mvc.perform(multipart("/api/perfil/foto").file(foto).with(request -> {
                    request.setMethod("PUT");
                    return request;
                }).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fotoUrl").value(fotoUrl));
        mvc.perform(get("/api/uploads/uso").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.usoBytes").isNumber());
        mvc.perform(multipart("/api/perfil/foto").file(foto).with(request -> {
                    request.setMethod("PUT");
                    return request;
                }))
                .andExpect(status().isUnauthorized());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/perfil/foto")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/perfil").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fotoUrl").isEmpty());
        mvc.perform(get(fotoUrl)).andExpect(status().isNotFound());
        mvc.perform(get(fotoUrl).header("Authorization", "Bearer " + token)).andExpect(status().isOk());
    }

    @Test
    void atualizaERemoveCapaDoPerfilComAcessoPublicoControlado() throws Exception {
        var capa = new org.springframework.mock.web.MockMultipartFile(
                "file", "capa.png", "image/png",
                java.util.Base64.getDecoder().decode(
                        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aQU0AAAAASUVORK5CYII="));

        var resultado = mvc.perform(multipart("/api/perfil/capa").file(capa).with(request -> {
                    request.setMethod("PUT");
                    return request;
                }).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capaUrl").isNotEmpty())
                .andReturn();
        String capaUrl = tools.jackson.databind.json.JsonMapper.builder().build()
                .readTree(resultado.getResponse().getContentAsString()).get("capaUrl").asText();

        mvc.perform(get(capaUrl)).andExpect(status().isOk());
        mvc.perform(get("/api/perfil").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.capaUrl").value(capaUrl));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/perfil/capa")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(get(capaUrl)).andExpect(status().isNotFound());
        mvc.perform(get(capaUrl).header("Authorization", "Bearer " + token)).andExpect(status().isOk());
    }

    @org.springframework.beans.factory.annotation.Autowired
    private com.skillswap.api.domain.usuario.UsuarioRepository repositorioUsuariosPerfil;

    /** UUID público do perfil (as rotas /api/perfis não aceitam mais o id sequencial). */
    private String perfil(Long id) {
        return repositorioUsuariosPerfil.findById(id).orElseThrow().getUuid();
    }

}
