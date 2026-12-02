package com.skillswap.api.domain.avaliacao;

import com.skillswap.api.domain.avaliacao.dto.AvaliacaoRequestDTO;
import com.skillswap.api.domain.avaliacao.dto.AvaliacaoResponseDTO;
import com.skillswap.api.domain.avaliacao.dto.RespostaAvaliacaoDTO;
import com.skillswap.api.domain.avaliacao.dto.EditarAvaliacaoDTO;
import com.skillswap.api.domain.avaliacao.dto.AvaliacaoAnuncioDTO;
import com.skillswap.api.domain.usuario.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class AvaliacaoController {

    private final AvaliacaoService avaliacaoService;
    private final UsuarioService usuarioService;

    @PostMapping("/api/acordos/{acordoId}/avaliacoes")
    public ResponseEntity<AvaliacaoResponseDTO> criar(
            @PathVariable Long acordoId,
            @RequestBody @Valid AvaliacaoRequestDTO dto,
            Authentication authentication) {
        String email = (String) authentication.getPrincipal();
        var avaliacao = avaliacaoService.criar(acordoId, dto, email);
        return ResponseEntity.created(java.net.URI.create("/api/acordos/" + acordoId + "/avaliacoes/" + avaliacao.getId()))
                .body(avaliacaoService.toResponseDTO(avaliacao));
    }

    @GetMapping("/api/acordos/{acordoId}/avaliacoes")
    public ResponseEntity<List<AvaliacaoResponseDTO>> listarPorAcordo(
            @PathVariable Long acordoId, Authentication authentication) {
        return ResponseEntity.ok(avaliacaoService.listarPorAcordo(acordoId, (String) authentication.getPrincipal()));
    }

    @GetMapping("/api/acordos/{acordoId}/avaliacoes/{avaliacaoId}")
    public ResponseEntity<AvaliacaoResponseDTO> buscarPorAcordo(@PathVariable Long acordoId,
            @PathVariable Long avaliacaoId, Authentication authentication) {
        return ResponseEntity.ok(avaliacaoService.buscarPorAcordo(
                acordoId, avaliacaoId, (String) authentication.getPrincipal()));
    }

    @PutMapping("/api/acordos/{acordoId}/avaliacoes/{avaliacaoId}")
    public ResponseEntity<AvaliacaoResponseDTO> editar(
            @PathVariable Long acordoId, @PathVariable Long avaliacaoId,
            @RequestBody @Valid EditarAvaliacaoDTO dto, Authentication authentication) {
        return ResponseEntity.ok(avaliacaoService.editar(
                acordoId, avaliacaoId, dto, (String) authentication.getPrincipal()));
    }

    @DeleteMapping("/api/acordos/{acordoId}/avaliacoes/{avaliacaoId}")
    public ResponseEntity<Void> excluir(@PathVariable Long acordoId, @PathVariable Long avaliacaoId,
            Authentication authentication) {
        avaliacaoService.excluir(acordoId, avaliacaoId, (String) authentication.getPrincipal());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/api/acordos/{acordoId}/avaliacoes/{avaliacaoId}/resposta")
    public ResponseEntity<AvaliacaoResponseDTO> responder(
            @PathVariable Long acordoId, @PathVariable Long avaliacaoId,
            @RequestBody @Valid RespostaAvaliacaoDTO dto, Authentication authentication) {
        return ResponseEntity.ok(avaliacaoService.responder(
                acordoId, avaliacaoId, dto, (String) authentication.getPrincipal()));
    }

    @GetMapping("/api/perfis/{identificador}/avaliacoes")
    public ResponseEntity<List<AvaliacaoResponseDTO>> listarPorPerfil(@PathVariable String identificador) {
        var id = usuarioService.resolverPerfilPublico(identificador).getId();
        return ResponseEntity.ok(avaliacaoService.listarPorUsuario(id));
    }

    /** Compatibilidade: o mesmo que /api/perfis/{identificador}/avaliacoes (UUID ou nome de usuário). */
    @GetMapping("/api/usuarios/{identificador}/avaliacoes")
    public ResponseEntity<List<AvaliacaoResponseDTO>> listarPorUsuario(@PathVariable String identificador) {
        return listarPorPerfil(identificador);
    }

    @GetMapping("/api/anuncios/{anuncioId}/avaliacoes")
    public ResponseEntity<List<AvaliacaoAnuncioDTO>> listarPorAnuncio(@PathVariable Long anuncioId) {
        return ResponseEntity.ok(avaliacaoService.listarPorAnuncio(anuncioId));
    }
}
