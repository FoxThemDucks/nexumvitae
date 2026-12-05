package pt.isel.sbd.nexum.dao;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.HexFormat;

import pt.isel.sbd.nexum.Db;
import pt.isel.sbd.nexum.Sessao;

/**
 * Acesso à tabela Utilizador: autenticação e gestão de contas.
 *
 * As passwords nunca são guardadas em claro: guarda-se hash = SHA-256(salt || password),
 * em hexadecimal, com um salt aleatório de 16 bytes por utilizador.
 * É o mesmo cálculo que o carregar.sql faz com SHA2(CONCAT(salt, '1234'), 256).
 *
 * Exemplo (index.jsp):
 *   Sessao.Utilizador u = new UtilizadorDao().autenticar(username, password);
 *   if (u == null) { ... "Utilizador ou password errados" ... }
 *   else { Sessao.entrar(request, u); response.sendRedirect(... Sessao.paginaInicial(u)); }
 */
public class UtilizadorDao {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();   // minúsculas, como o SHA2() do MySQL

    // ------------------------------------------------------------ autenticação

    /**
     * Valida as credenciais de um utilizador ativo.
     * O nome mostrado é o do utente ou o nome clínico do profissional; nos outros perfis é o username.
     * @return o utilizador autenticado, ou null se o username não existir, estiver inativo ou a password estiver errada.
     */
    public Sessao.Utilizador autenticar(String username, String password) throws SQLException {
        if (username == null || password == null || username.isBlank()) return null;
        String sql = """
            SELECT u.username, u.password_hash, u.salt, u.perfil, u.num_sns, u.id_profissional,
                   COALESCE(ut.nome, p.nome_clinico, u.username) AS nome
              FROM Utilizador u
              LEFT JOIN Utente       ut ON ut.num_sns        = u.num_sns
              LEFT JOIN Profissional p  ON p.id_profissional = u.id_profissional
             WHERE u.username = ? AND u.ativo = 1
            """;
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    hash("0".repeat(32), password);   // mesmo tempo de resposta quando o username não existe
                    return null;
                }
                String esperado = rs.getString("password_hash");
                String calculado = hash(rs.getString("salt"), password);
                if (!MessageDigest.isEqual(esperado.getBytes(StandardCharsets.US_ASCII),
                                           calculado.getBytes(StandardCharsets.US_ASCII))) {
                    return null;
                }
                return new Sessao.Utilizador(
                    rs.getString("username"),
                    rs.getString("perfil"),
                    rs.getString("nome"),
                    (Integer) rs.getObject("num_sns", Integer.class),
                    (Integer) rs.getObject("id_profissional", Integer.class));
            }
        }
    }

    // ------------------------------------------------------------ gestão de contas

    /** true se já existir um utilizador com este username. */
    public boolean existe(String username) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM Utilizador WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Username da conta associada a um utente, ou null se o utente não tiver conta. */
    public String usernameDoUtente(int numSns) throws SQLException {
        return usernamePor("num_sns", numSns);
    }

    /** Username da conta associada a um profissional, ou null se não tiver conta. */
    public String usernameDoProfissional(int idProfissional) throws SQLException {
        return usernamePor("id_profissional", idProfissional);
    }

    private String usernamePor(String coluna, int id) throws SQLException {
        // a coluna é uma constante interna (nunca vem do utilizador)
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT username FROM Utilizador WHERE " + coluna + " = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    /**
     * Cria uma conta. Para o perfil "utente" indica-se numSns; para "profissional", idProfissional;
     * para "rececionista" e "gerente", nenhum dos dois (a BD valida isto com ck_utilizador_ligacao).
     */
    public void criar(String username, String password, String perfil,
                      Integer numSns, Integer idProfissional) throws SQLException {
        validarPassword(password);
        String salt = novoSalt();
        String sql = """
            INSERT INTO Utilizador (username, password_hash, salt, perfil, num_sns, id_profissional)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, hash(salt, password));
            ps.setString(3, salt);
            ps.setString(4, perfil);
            if (numSns == null) ps.setNull(5, Types.INTEGER); else ps.setInt(5, numSns);
            if (idProfissional == null) ps.setNull(6, Types.INTEGER); else ps.setInt(6, idProfissional);
            ps.executeUpdate();
        }
    }

    /** Muda a password (gera também um salt novo). */
    public void alterarPassword(String username, String novaPassword) throws SQLException {
        validarPassword(novaPassword);
        String salt = novoSalt();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE Utilizador SET password_hash = ?, salt = ? WHERE username = ?")) {
            ps.setString(1, hash(salt, novaPassword));
            ps.setString(2, salt);
            ps.setString(3, username);
            if (ps.executeUpdate() == 0) throw new SQLException("O utilizador " + username + " não existe.");
        }
    }

    /** Ativa ou desativa uma conta (uma conta inativa não consegue entrar). */
    public void definirAtivo(String username, boolean ativo) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement("UPDATE Utilizador SET ativo = ? WHERE username = ?")) {
            ps.setInt(1, ativo ? 1 : 0);
            ps.setString(2, username);
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------ hash

    /** SHA-256(salt || password) em hexadecimal minúsculo (64 caracteres). */
    public static String hash(String salt, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest((salt + password).getBytes(StandardCharsets.UTF_8));
            return HEX.formatHex(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 não disponível na JVM", e);   // nunca acontece: é obrigatório no Java
        }
    }

    /** Salt aleatório: 16 bytes em hexadecimal (32 caracteres). */
    public static String novoSalt() {
        byte[] b = new byte[16];
        RANDOM.nextBytes(b);
        return HEX.formatHex(b);
    }

    private static void validarPassword(String p) throws SQLException {
        if (p == null || p.length() < 4) {
            throw new SQLException("A password tem de ter pelo menos 4 caracteres.");
        }
    }
}
