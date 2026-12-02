package com.skillswap.api.domain.usuario;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "usuarios")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identificador público estável (não sequencial). */
    @Column(name = "uuid_publico", nullable = false, unique = true, length = 36, updatable = false)
    private String uuid;

    /** Nome de usuário público do perfil (o "@"), único; ver {@link NomesUsuario}. */
    @Column(name = "nome_usuario", nullable = false, unique = true, length = 30)
    private String nomeUsuario;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String senha;

    @Column(length = 500)
    private String bio;

    @Column(name = "titulo_profissional", length = 120)
    private String tituloProfissional;

    @Column(length = 80)
    private String cidade;

    private String fotoUrl;

    @Column(name = "capa_url", length = 120)
    private String capaUrl;

    @Column(name = "linkedin_url", length = 300)
    private String linkedinUrl;

    @Column(name = "instagram_url", length = 300)
    private String instagramUrl;

    @Column(name = "site_url", length = 300)
    private String siteUrl;

    @Builder.Default
    @Column(name = "perfil_publico", nullable = false)
    private boolean perfilPublico = true;

    @Builder.Default
    @Column(name = "disponivel_trabalhos", nullable = false)
    private boolean disponivelTrabalhos = false;

    @Column(length = 500)
    private String especialidades;

    @Column(nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @PrePersist
    protected void onCreate() {
        this.criadoEm = LocalDateTime.now();
        if (this.uuid == null) this.uuid = java.util.UUID.randomUUID().toString();
        // Reserva: os fluxos de criação definem um nome legível; isto só evita registro sem nome.
        if (this.nomeUsuario == null) this.nomeUsuario = "usuario." + this.uuid.substring(0, 8);
    }
}
