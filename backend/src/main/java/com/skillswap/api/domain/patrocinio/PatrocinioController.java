package com.skillswap.api.domain.patrocinio;

import com.skillswap.api.domain.anuncio.dto.PaginaDTO;
import com.skillswap.api.domain.patrocinio.dto.DecisaoPatrocinioDTO;
import com.skillswap.api.domain.patrocinio.dto.PatrocinioDTO;
import com.skillswap.api.domain.patrocinio.dto.PlanoPatrocinioDTO;
import com.skillswap.api.domain.patrocinio.dto.SolicitarPatrocinioDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequiredArgsConstructor
public class PatrocinioController {
    private final PatrocinioService service;

    @GetMapping("/api/patrocinios/planos")
    public List<PlanoPatrocinioDTO> planos() {
        return service.planos();
    }

    @PostMapping("/api/anuncios/{anuncioId}/patrocinios")
    public ResponseEntity<PatrocinioDTO> solicitar(@PathVariable Long anuncioId,
            @RequestBody @Valid SolicitarPatrocinioDTO dto, Authentication auth) {
        var p = service.solicitar(anuncioId, dto.plano(), (String) auth.getPrincipal());
        return ResponseEntity.created(URI.create("/api/patrocinios/" + p.id())).body(p);
    }

    @GetMapping("/api/patrocinios")
    public PaginaDTO<PatrocinioDTO> meus(@RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int tamanho, Authentication auth) {
        return service.listarMeus((String) auth.getPrincipal(), pagina, tamanho);
    }

    @DeleteMapping("/api/patrocinios/{id}")
    public ResponseEntity<Void> cancelar(@PathVariable Long id, Authentication auth) {
        service.cancelar(id, (String) auth.getPrincipal());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/moderacao/patrocinios")
    public PaginaDTO<PatrocinioDTO> moderacao(@RequestParam(defaultValue = "AGUARDANDO_PAGAMENTO") StatusPatrocinio status,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int tamanho) {
        return service.listarParaModeracao(status, pagina, tamanho);
    }

    @PatchMapping("/api/moderacao/patrocinios/{id}")
    public PatrocinioDTO decidir(@PathVariable Long id, @RequestBody @Valid DecisaoPatrocinioDTO dto, Authentication auth) {
        return service.decidir(id, dto.acao(), (String) auth.getPrincipal());
    }
}
