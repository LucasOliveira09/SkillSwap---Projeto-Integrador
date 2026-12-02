package com.skillswap.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.ObjectMapper;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

import static org.assertj.core.api.Assertions.assertThat;

/** Captura HTTP real em banco exclusivamente descartável; não simula Save Response manual. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:evidencias-sergio;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "skillswap.demo.enabled=true", "skillswap.demo.admin-password=Admin@Teste2026",
        "skillswap.demo.user-password=Usuario@Teste2026", "skillswap.seed.enabled=false",
        "skillswap.upload.directory=${java.io.tmpdir}/skillswap-sergio-${random.uuid}"
})
@ActiveProfiles("test")
class EvidenciasPostmanSergioTest {
    @LocalServerPort int porta;
    @Autowired ObjectMapper json;
    private final HttpClient cliente = HttpClient.newHttpClient();
    private final List<Map<String, Object>> evidencias = new ArrayList<>();
    private final String basic = "Basic " + Base64.getEncoder().encodeToString(
            "profissional@skillswap.dev:Usuario@Teste2026".getBytes(StandardCharsets.UTF_8));

    @Test
    void capturaNoveRespostasReaisSemAlterarColecao() throws Exception {
        long experiencia = id(enviar("POST", "/api/experiencias",
                "{\"cargo\":\"Professor\",\"organizacao\":\"Escola\",\"dataInicio\":\"2022-01-01\"}", 201));
        capturar("Consultar experiência por ID → 200", "GET", "/api/experiencias/" + experiencia, null, 200);
        long certificacao = id(enviar("POST", "/api/certificacoes",
                "{\"nome\":\"Música\",\"emissor\":\"Escola\",\"dataEmissao\":\"2022-01-01\"}", 201));
        capturar("Consultar certificação por ID → 200", "GET", "/api/certificacoes/" + certificacao, null, 200);
        long anuncio = id(enviar("POST", "/api/anuncios", """
                {"titulo":"Aulas de teste","descricao":"Atendimento de demonstração","categoria":"AULAS",
                 "cidade":"Florianópolis","modalidade":"VENDA","preco":80}
                """, 201));
        long comentario = id(enviar("POST", "/api/anuncios/" + anuncio + "/comentarios", "{\"conteudo\":\"Informação de teste\"}", 201));
        capturar("Consultar comentário por ID → 200", "GET", "/api/anuncios/" + anuncio + "/comentarios/" + comentario, null, 200);

        var png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB), "png", png);
        String boundary = "SkillswapSergioBoundary";
        var corpo = new ByteArrayOutputStream();
        corpo.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"teste.png\"\r\nContent-Type: image/png\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        corpo.write(png.toByteArray());
        corpo.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        var upload = cliente.send(base("/api/uploads").header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(corpo.toByteArray())).build(), HttpResponse.BodyHandlers.ofString());
        assertThat(upload.statusCode()).isEqualTo(201);
        guardar("Enviar imagem de teste → 201", "POST", "/api/uploads", upload);
        String foto = json.readTree(upload.body()).get("url").asText();
        var publicacao = capturar("Criar publicação de teste → 201", "POST", "/api/publicacoes",
                json.writeValueAsString(Map.of("legenda", "Portfólio de demonstração", "fotos", List.of(foto))), 201);
        String rota = "/api/publicacoes/" + id(publicacao);
        long comentarioPub = id(capturar("Criar comentário de publicação → 201", "POST", rota + "/comentarios", "{\"conteudo\":\"Comentário de demonstração\"}", 201));
        capturar("Consultar comentário de publicação por ID → 200", "GET", rota + "/comentarios/" + comentarioPub, null, 200);
        capturar("Excluir comentário de publicação → 204", "DELETE", rota + "/comentarios/" + comentarioPub, null, 204);
        capturar("Excluir publicação de teste → 204", "DELETE", rota, null, 204);
        assertThat(evidencias).hasSize(9);
        Path arquivo = Path.of("target/evidencias-postman-sergio.json");
        Files.createDirectories(arquivo.getParent());
        Files.writeString(arquivo, json.writeValueAsString(Map.of("origem", "HTTP real / H2 descartável / JDK 21",
                "capturadoEm", java.time.Instant.now().toString(), "respostas", evidencias)));
    }

    private HttpRequest.Builder base(String rota) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + porta + rota))
                .timeout(java.time.Duration.ofSeconds(20)).header("Authorization", basic);
    }
    private HttpResponse<String> enviar(String metodo, String rota, String corpo, int status) throws Exception {
        var request = metodo.equals("GET") && rota.contains("/comentarios/")
                ? HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + porta + rota)).timeout(java.time.Duration.ofSeconds(20))
                : base(rota);
        if (corpo != null) request.header("Content-Type", "application/json");
        var response = cliente.send(request.method(metodo, corpo == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(corpo)).build(), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as("%s %s: %s", metodo, rota, response.body()).isEqualTo(status);
        return response;
    }
    private HttpResponse<String> capturar(String nome, String metodo, String rota, String corpo, int status) throws Exception {
        var response = enviar(metodo, rota, corpo, status);
        guardar(nome, metodo, rota, response);
        return response;
    }
    private void guardar(String nome, String metodo, String rota, HttpResponse<String> response) {
        Map<String,Object> headers = new LinkedHashMap<>();
        response.headers().firstValue("content-type").ifPresent(v -> headers.put("Content-Type", v));
        response.headers().firstValue("location").ifPresent(v -> headers.put("Location", v));
        evidencias.add(Map.of("nome", nome, "metodo", metodo, "rota", rota, "status", response.statusCode(),
                "headers", headers, "body", response.body()));
    }
    private long id(HttpResponse<String> response) { return json.readTree(response.body()).get("id").asLong(); }
}
