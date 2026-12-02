package db.migration;

import java.sql.Connection;
import java.sql.Statement;
import java.text.Normalizer;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/**
 * Identificador público dos perfis: UUID e nome de usuário único (URL /@nome), no lugar do id sequencial.
 * Preenche as contas existentes a partir do nome (ex.: "Paula Profissional" → "paula.profissional").
 * Autocontida (não usa classes da aplicação) para continuar reproduzível em versões futuras.
 */
public class V28__identificador_publico_usuario extends BaseJavaMigration {
    private static final Set<String> RESERVADOS = Set.of(
            "admin", "administrador", "skillswap", "api", "suporte", "moderacao", "moderador", "anuncios",
            "anuncio", "conta", "perfil", "profissionais", "mensagens", "painel", "acordos", "login", "cadastro",
            "sair", "root", "sistema", "ajuda", "faq", "termos", "privacidade");

    @Override
    public void migrate(Context context) throws Exception {
        Connection conexao = context.getConnection();
        try (Statement sql = conexao.createStatement()) {
            sql.execute("ALTER TABLE usuarios ADD COLUMN uuid_publico VARCHAR(36) NULL");
            sql.execute("ALTER TABLE usuarios ADD COLUMN nome_usuario VARCHAR(30) NULL");
        }
        Map<Long, String[]> contas = new LinkedHashMap<>();
        try (Statement sql = conexao.createStatement();
             var linhas = sql.executeQuery("SELECT id, nome, email FROM usuarios ORDER BY id")) {
            while (linhas.next()) contas.put(linhas.getLong(1), new String[] {linhas.getString(2), linhas.getString(3)});
        }
        Set<String> usados = new HashSet<>();
        try (var atualizar = conexao.prepareStatement("UPDATE usuarios SET uuid_publico = ?, nome_usuario = ? WHERE id = ?")) {
            for (var conta : contas.entrySet()) {
                var base = base(conta.getValue()[0], conta.getValue()[1]);
                var nome = base;
                for (int i = 2; !usados.add(nome); i++) nome = base + i;
                atualizar.setString(1, UUID.randomUUID().toString());
                atualizar.setString(2, nome);
                atualizar.setLong(3, conta.getKey());
                atualizar.addBatch();
            }
            atualizar.executeBatch();
        }
        try (Statement sql = conexao.createStatement()) {
            sql.execute("ALTER TABLE usuarios MODIFY COLUMN uuid_publico VARCHAR(36) NOT NULL");
            sql.execute("ALTER TABLE usuarios MODIFY COLUMN nome_usuario VARCHAR(30) NOT NULL");
            sql.execute("CREATE UNIQUE INDEX uk_usuarios_uuid ON usuarios (uuid_publico)");
            sql.execute("CREATE UNIQUE INDEX uk_usuarios_nome_usuario ON usuarios (nome_usuario)");
        }
    }

    static String base(String nome, String email) {
        var base = simplificar(nome);
        if (base.length() < 3 && email != null) base = simplificar(email.split("@")[0]);
        if (base.length() < 3) base = "usuario";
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
