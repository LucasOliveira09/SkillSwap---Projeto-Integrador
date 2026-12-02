package com.skillswap.api.domain.usuario;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Regras do nome de usuário público (o "@" do perfil, como numa rede social): 3 a 30 caracteres,
 * letras minúsculas, números, ponto e sublinhado, com pelo menos uma letra, sem começar/terminar
 * com ponto nem ter pontos seguidos. Também identifica UUIDs, aceitos como identificador público.
 */
public final class NomesUsuario {
    public static final int MINIMO = 3;
    public static final int MAXIMO = 30;
    private static final Pattern PADRAO = Pattern.compile("^(?!\\.)(?!.*\\.\\.)(?!.*\\.$)(?=.*[a-z])[a-z0-9._]{3,30}$");
    private static final Pattern UUID = Pattern.compile(
            "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");
    /** Nomes que colidem com rotas, marcas ou papéis do sistema. */
    private static final Set<String> RESERVADOS = Set.of(
            "admin", "administrador", "skillswap", "api", "suporte", "moderacao", "moderador", "anuncios",
            "anuncio", "conta", "perfil", "meu-perfil", "profissionais", "mensagens", "painel", "acordos",
            "login", "cadastro", "sair", "root", "sistema", "ajuda", "faq", "termos", "privacidade");

    private NomesUsuario() {}

    public static String normalizar(String entrada) {
        if (entrada == null) return "";
        var valor = entrada.strip().toLowerCase(Locale.ROOT);
        return valor.startsWith("@") ? valor.substring(1) : valor;
    }

    public static boolean ehUuid(String valor) {
        return valor != null && UUID.matcher(valor.toLowerCase(Locale.ROOT)).matches();
    }

    /** Mensagem do problema ou {@code null} se o nome for válido. */
    public static String problema(String nome) {
        if (nome.length() < MINIMO || nome.length() > MAXIMO)
            return "O nome de usuário deve ter de " + MINIMO + " a " + MAXIMO + " caracteres";
        if (!PADRAO.matcher(nome).matches())
            return "Use letras minúsculas, números, ponto ou sublinhado, com pelo menos uma letra e sem ponto no início, no fim ou repetido";
        if (RESERVADOS.contains(nome)) return "Este nome de usuário é reservado";
        return null;
    }

    /** Nome livre a partir do nome da pessoa, com sufixo numérico em caso de colisão. */
    public static String gerarUnico(UsuarioRepository usuarios, String nome, String email) {
        var base = sugerirBase(nome, email);
        var candidato = base;
        for (int i = 2; usuarios.existsByNomeUsuario(candidato); i++) candidato = base + i;
        return candidato;
    }

    /** Base legível a partir do nome (ex.: "Paula Profissional" → "paula.profissional"). */
    public static String sugerirBase(String nome, String email) {
        var base = simplificar(nome);
        if (base.length() < MINIMO && email != null) base = simplificar(email.split("@")[0]);
        if (base.length() < MINIMO) base = "usuario";
        if (!base.matches(".*[a-z].*")) base = "u." + base;
        if (base.length() > 24) base = base.substring(0, 24).replaceAll("\\.+$", "");
        if (RESERVADOS.contains(base)) base = base + ".perfil";
        return base;
    }

    private static String simplificar(String texto) {
        if (texto == null) return "";
        var semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        return semAcento.replaceAll("[^a-z0-9]+", ".").replaceAll("^\\.+|\\.+$", "").replaceAll("\\.{2,}", ".");
    }
}
