package com.skillswap.api.domain.usuario;

import com.skillswap.api.domain.anuncio.dto.PaginaDTO;
import com.skillswap.api.domain.usuario.dto.PerfilDTO;
import com.skillswap.api.domain.usuario.dto.UpdatePerfilDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * Usuários. O cadastro (POST /api/usuarios) fica em AuthController porque também inicia a sessão.
 * Listagem e exclusão são restritas ao perfil ADMIN (ver SecurityConfig).
 */
@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
@Validated
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping
    public ResponseEntity<PaginaDTO<PerfilDTO>> listar(
            @RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamanho) {
        var pageable = PageRequest.of(pagina, tamanho, Sort.by("id"));
        return ResponseEntity.ok(PaginaDTO.de(usuarioService.listar(busca, pageable)));
    }

    /** {@code identificador}: UUID público ou nome de usuário. */
    @GetMapping("/{identificador}")
    public ResponseEntity<PerfilDTO> getPerfil(@PathVariable String identificador) {
        var usuario = usuarioService.resolverPerfilPublico(identificador);
        return ResponseEntity.ok(usuarioService.toPerfilDTO(usuario));
    }

    @PutMapping("/{uuid}")
    public ResponseEntity<PerfilDTO> updatePerfil(
            @PathVariable String uuid,
            @RequestBody @Valid UpdatePerfilDTO dto,
            Authentication authentication) {
        String email = (String) authentication.getPrincipal();
        var usuario = usuarioService.updateProfile(usuarioService.idPorUuid(uuid), dto, email);
        return ResponseEntity.ok(usuarioService.toPerfilDTO(usuario));
    }

    @DeleteMapping("/{uuid}")
    public ResponseEntity<Void> excluir(@PathVariable String uuid, Authentication authentication) {
        usuarioService.excluir(usuarioService.idPorUuid(uuid), (String) authentication.getPrincipal());
        return ResponseEntity.noContent().build();
    }
}
