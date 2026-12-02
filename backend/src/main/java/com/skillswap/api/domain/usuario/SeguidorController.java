package com.skillswap.api.domain.usuario;

import com.skillswap.api.domain.usuario.dto.EstadoSeguindoDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/perfis/{identificador}/seguidores/me")
@RequiredArgsConstructor
public class SeguidorController {
    private final SeguidorService service;
    private final UsuarioService usuarios;

    @GetMapping
    public EstadoSeguindoDTO estado(@PathVariable String identificador, Authentication auth) {
        return service.estado(usuarios.resolverPerfilPublico(identificador).getId(), (String) auth.getPrincipal());
    }

    @PutMapping
    public ResponseEntity<EstadoSeguindoDTO> seguir(@PathVariable String identificador, Authentication auth) {
        return ResponseEntity.ok(service.seguir(usuarios.resolverPerfilPublico(identificador).getId(), (String) auth.getPrincipal()));
    }

    @DeleteMapping
    public ResponseEntity<EstadoSeguindoDTO> deixarDeSeguir(@PathVariable String identificador, Authentication auth) {
        return ResponseEntity.ok(service.deixarDeSeguir(usuarios.resolverPerfilPublico(identificador).getId(), (String) auth.getPrincipal()));
    }
}
