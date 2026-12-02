package com.skillswap.api.domain.usuario;

import com.skillswap.api.domain.anuncio.AnuncioRepository;
import com.skillswap.api.domain.anuncio.CategoriaAnuncio;
import com.skillswap.api.domain.anuncio.ModalidadeAnuncio;
import com.skillswap.api.domain.anuncio.StatusAnuncio;
import com.skillswap.api.domain.anuncio.dto.ResumoOfertaProfissionalDTO;
import com.skillswap.api.domain.avaliacao.AvaliacaoRepository;
import com.skillswap.api.domain.avaliacao.dto.ResumoAvaliacaoProfissionalDTO;
import com.skillswap.api.domain.usuario.dto.PerfilDTO;
import com.skillswap.api.domain.usuario.dto.ProfissionalBuscaDTO;
import com.skillswap.api.domain.usuario.dto.RegisterDTO;
import com.skillswap.api.domain.usuario.dto.UpdatePerfilDTO;
import com.skillswap.api.infra.exception.ConflitoException;
import com.skillswap.api.infra.exception.NaoEncontradoException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class UsuarioService {
    private static final int AMOSTRA_MINIMA_PARA_FILTRO_NOTA = 3;

    private final UsuarioRepository usuarioRepository;
    private final AvaliacaoRepository avaliacaoRepository;
    private final AnuncioRepository anuncioRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Usuario register(RegisterDTO dto) {
        if (dto.senha().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("Senha deve ter no máximo 72 bytes.");
        if (usuarioRepository.existsByEmail(dto.email())) {
            throw new ConflitoException("Já existe uma conta com este e-mail.");
        }
        var usuario = Usuario.builder()
                .nome(dto.nome())
                .email(dto.email())
                .senha(passwordEncoder.encode(dto.senha()))
                .nomeUsuario(gerarNomeUsuarioUnico(dto.nome(), dto.email()))
                .build();
        return usuarioRepository.save(usuario);
    }

    public Usuario findById(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado"));
    }

    @Transactional(readOnly = true)
    public Usuario buscarPerfilPublico(Long id) {
        return usuarioRepository.findByIdAndPerfilPublicoTrue(id)
                .orElseThrow(() -> new NaoEncontradoException("Perfil não encontrado"));
    }

    /**
     * Perfil público pelo identificador da URL: nome de usuário ("paula" ou "@paula") ou UUID.
     * Números sequenciais não são aceitos, para não permitir percorrer os perfis por id.
     */
    @Transactional(readOnly = true)
    public Usuario resolverPerfilPublico(String identificador) {
        var valor = NomesUsuario.normalizar(identificador);
        var usuario = NomesUsuario.ehUuid(valor)
                ? usuarioRepository.findByUuidAndPerfilPublicoTrue(valor)
                : NomesUsuario.problema(valor) == null || valor.matches("[a-z0-9._]{3,30}")
                    ? usuarioRepository.findByNomeUsuarioAndPerfilPublicoTrue(valor)
                    : java.util.Optional.<Usuario>empty();
        return usuario.orElseThrow(() -> new NaoEncontradoException("Perfil não encontrado"));
    }

    /** Id interno a partir do UUID público, para as rotas administrativas (inclui perfis não públicos). */
    @Transactional(readOnly = true)
    public Long idPorUuid(String uuid) {
        if (!NomesUsuario.ehUuid(uuid)) throw new NaoEncontradoException("Usuário não encontrado");
        return usuarioRepository.findByUuid(uuid.toLowerCase(java.util.Locale.ROOT)).map(Usuario::getId)
                .orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado"));
    }

    /** Nome de usuário livre a partir do nome (sufixo numérico em caso de colisão). */
    public String gerarNomeUsuarioUnico(String nome, String email) {
        return NomesUsuario.gerarUnico(usuarioRepository, nome, email);
    }

    /** Disponibilidade para a tela de edição (o próprio nome atual conta como disponível). */
    @Transactional(readOnly = true)
    public java.util.Map<String, Object> disponibilidadeNomeUsuario(String desejado, String emailAutenticado) {
        var nome = NomesUsuario.normalizar(desejado);
        var problema = NomesUsuario.problema(nome);
        if (problema != null) return java.util.Map.of("nomeUsuario", nome, "disponivel", false, "motivo", problema);
        var atual = findByEmail(emailAutenticado);
        boolean ocupado = usuarioRepository.existsByNomeUsuarioAndIdNot(nome, atual.getId());
        return ocupado
                ? java.util.Map.of("nomeUsuario", nome, "disponivel", false, "motivo", "Este nome de usuário já está em uso")
                : java.util.Map.of("nomeUsuario", nome, "disponivel", true);
    }

    public Usuario findByEmail(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado"));
    }

    @Transactional(readOnly = true)
    public PerfilDTO perfilAtual(String emailAutenticado) {
        return toPerfilDTO(findByEmail(emailAutenticado));
    }

    @Transactional(readOnly = true)
    public Page<ProfissionalBuscaDTO> buscarProfissionais(String busca, String cidade, Double notaMinima,
            String categoria, String modalidade, BigDecimal precoMinimo, BigDecimal precoMaximo, Pageable pageable) {
        String termoSeguro = normalizarFiltro(busca, 100);
        String cidadeSegura = normalizarFiltro(cidade, 80);
        CategoriaAnuncio categoriaFiltro = null;
        if (categoria != null && !categoria.isBlank()) {
            try {
                categoriaFiltro = CategoriaAnuncio.valueOf(categoria.toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                return Page.empty(pageable);
            }
        }
        ModalidadeAnuncio modalidadeFiltro = null;
        if (modalidade != null && !modalidade.isBlank()) {
            try {
                modalidadeFiltro = ModalidadeAnuncio.valueOf(modalidade.toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Modalidade inválida.");
            }
        }
        if (precoMinimo != null && precoMaximo != null && precoMinimo.compareTo(precoMaximo) > 0) {
            throw new IllegalArgumentException("O preço mínimo não pode ser maior que o preço máximo.");
        }
        Page<Usuario> profissionais = usuarioRepository.buscarProfissionais(
                termoSeguro, cidadeSegura, notaMinima, AMOSTRA_MINIMA_PARA_FILTRO_NOTA,
                categoriaFiltro, modalidadeFiltro, precoMinimo, precoMaximo, pageable);
        List<Long> ids = profissionais.getContent().stream().map(Usuario::getId).toList();
        Map<Long, ResumoAvaliacaoProfissionalDTO> resumos = ids.isEmpty() ? Map.of()
                : avaliacaoRepository.resumirProfissionais(ids).stream()
                        .collect(Collectors.toMap(ResumoAvaliacaoProfissionalDTO::profissionalId, Function.identity()));
        Map<Long, List<ResumoOfertaProfissionalDTO>> ofertas = ids.isEmpty() ? Map.of()
                : anuncioRepository.resumirOfertasDeProfissionais(ids, StatusAnuncio.ATIVO, categoriaFiltro,
                        modalidadeFiltro, precoMinimo, precoMaximo).stream()
                        .collect(Collectors.groupingBy(ResumoOfertaProfissionalDTO::profissionalId));
        Map<Long, UsuarioRepository.ResumoSocial> social = ids.isEmpty() ? Map.of()
                : usuarioRepository.resumirSocial(ids).stream()
                        .collect(Collectors.toMap(UsuarioRepository.ResumoSocial::getUsuarioId, Function.identity()));
        return profissionais.map(profissional -> ProfissionalBuscaDTO.de(
                toPerfilDTO(profissional, resumos.get(profissional.getId()), social.get(profissional.getId())),
                ofertas.getOrDefault(profissional.getId(), List.of())));
    }

    @Transactional
    public PerfilDTO atualizarPerfilAtual(UpdatePerfilDTO dto, String emailAutenticado) {
        Usuario usuario = findByEmail(emailAutenticado);
        aplicarAtualizacao(usuario, dto);
        return toPerfilDTO(usuarioRepository.save(usuario));
    }

    @Transactional
    public PerfilDTO atualizarFotoAtual(String fotoUrl, String emailAutenticado) {
        Usuario usuario = findByEmail(emailAutenticado);
        usuario.setFotoUrl(fotoUrl);
        return toPerfilDTO(usuarioRepository.save(usuario));
    }

    @Transactional
    public PerfilDTO atualizarCapaAtual(String capaUrl, String emailAutenticado) {
        Usuario usuario = findByEmail(emailAutenticado);
        usuario.setCapaUrl(capaUrl);
        return toPerfilDTO(usuarioRepository.save(usuario));
    }

    @Transactional
    public void removerFotoAtual(String emailAutenticado) {
        Usuario usuario = findByEmail(emailAutenticado);
        usuario.setFotoUrl(null);
        usuarioRepository.save(usuario);
    }

    @Transactional
    public void removerCapaAtual(String emailAutenticado) {
        Usuario usuario = findByEmail(emailAutenticado);
        usuario.setCapaUrl(null);
        usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario updateProfile(Long id, UpdatePerfilDTO dto, String emailAutenticado) {
        var usuario = findById(id);
        if (!usuario.getEmail().equals(emailAutenticado)) {
            throw new com.skillswap.api.infra.exception.NaoAutorizadoException("Não autorizado a editar este perfil");
        }
        aplicarAtualizacao(usuario, dto);
        return usuarioRepository.save(usuario);
    }

    /** Listagem administrativa (perfil ADMIN), com filtro opcional por nome ou e-mail. */
    @Transactional(readOnly = true)
    public Page<PerfilDTO> listar(String busca, Pageable pageable) {
        String termo = normalizarFiltro(busca, 100);
        return usuarioRepository.findByNomeContainingIgnoreCaseOrEmailContainingIgnoreCase(termo, termo, pageable)
                .map(this::toPerfilDTO);
    }

    /**
     * Regra de negócio: uma conta só pode ser excluída se não tiver histórico de negócio.
     * Com anúncios, negociações, avaliações ou conteúdo publicado, a exclusão apagaria registros
     * de outras pessoas; nesse caso responde 409 e orienta pausar o perfil.
     */
    @Transactional
    public void excluir(Long id, String emailAdministrador) {
        Usuario usuario = findById(id);
        if (usuario.getEmail().equalsIgnoreCase(emailAdministrador))
            throw new ConflitoException("Não é possível excluir a própria conta de administrador.");
        long vinculos = usuarioRepository.contarVinculosDeNegocio(id);
        if (vinculos > 0)
            throw new ConflitoException("A conta possui " + vinculos
                    + " registro(s) de negócio vinculados (anúncios, negociações, avaliações ou conteúdo). "
                    + "Pause o perfil em vez de excluir.");
        usuarioRepository.removerSessoes(id);
        usuarioRepository.removerNotificacoes(id);
        usuarioRepository.removerSeguidores(id);
        usuarioRepository.removerExperiencias(id);
        usuarioRepository.removerCertificacoes(id);
        usuarioRepository.delete(usuario);
    }

    private void aplicarAtualizacao(Usuario usuario, UpdatePerfilDTO dto) {
        if (dto.nomeUsuario() != null) {
            var nome = NomesUsuario.normalizar(dto.nomeUsuario());
            var problema = NomesUsuario.problema(nome);
            if (problema != null) throw new IllegalArgumentException(problema);
            if (usuario.getId() != null && usuarioRepository.existsByNomeUsuarioAndIdNot(nome, usuario.getId()))
                throw new com.skillswap.api.infra.exception.ConflitoException("Este nome de usuário já está em uso");
            usuario.setNomeUsuario(nome);
        }
        if (dto.nome() != null) usuario.setNome(dto.nome().strip());
        if (dto.tituloProfissional() != null) usuario.setTituloProfissional(dto.tituloProfissional().strip());
        if (dto.bio() != null) usuario.setBio(dto.bio().strip());
        if (dto.cidade() != null) usuario.setCidade(dto.cidade().strip());
        if (dto.especialidades() != null) usuario.setEspecialidades(dto.especialidades().strip());
        if (dto.linkedinUrl() != null) usuario.setLinkedinUrl(dto.linkedinUrl().strip());
        if (dto.instagramUrl() != null) usuario.setInstagramUrl(dto.instagramUrl().strip());
        if (dto.siteUrl() != null) usuario.setSiteUrl(dto.siteUrl().strip());
        if (dto.perfilPublico() != null) usuario.setPerfilPublico(dto.perfilPublico());
        if (dto.disponivelTrabalhos() != null) usuario.setDisponivelTrabalhos(dto.disponivelTrabalhos());
    }

    private String normalizarFiltro(String valor, int limite) {
        if (valor == null || valor.isBlank()) return "";
        String filtro = valor.strip().replaceAll("[%_\\\\]", "").replaceAll("\\s+", " ").strip();
        if (filtro.length() > limite) {
            throw new IllegalArgumentException("O filtro excede o limite permitido");
        }
        return filtro;
    }

    public PerfilDTO toPerfilDTO(Usuario u) {
        var resumo = avaliacaoRepository.resumirProfissionais(List.of(u.getId())).stream()
                .findFirst().orElse(null);
        var social = usuarioRepository.resumirSocial(List.of(u.getId())).stream().findFirst().orElse(null);
        return toPerfilDTO(u, resumo, social);
    }

    private PerfilDTO toPerfilDTO(Usuario u, ResumoAvaliacaoProfissionalDTO resumo,
            UsuarioRepository.ResumoSocial social) {
        return new PerfilDTO(
                u.getUuid(), u.getNome(), u.getTituloProfissional(),
                u.getBio(), u.getCidade(), u.getFotoUrl(),
                u.getCapaUrl(), u.getLinkedinUrl(), u.getInstagramUrl(), u.getSiteUrl(), u.isPerfilPublico(),
                u.getEspecialidades(), u.getCriadoEm(),
                resumo == null ? null : resumo.media(), resumo == null ? 0 : resumo.quantidade(),
                u.isDisponivelTrabalhos(), social == null ? 0 : social.getTotalSeguidores(),
                social == null ? 0 : social.getTrabalhosConcluidos(),
                u.getUuid(), u.getNomeUsuario()
        );
    }
}
