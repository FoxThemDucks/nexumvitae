package pt.isel.sbd.nexum.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import pt.isel.sbd.nexum.Db;
import pt.isel.sbd.nexum.Html;

/**
 * Profissionais de saúde (requisito 4.1): dados, fotografia, especialidades e afetações às clínicas.
 * Os turnos (4.3) estão no ClinicaDao.
 *
 * Exemplos:
 *   ProfissionalDao dao = new ProfissionalDao();
 *   List<ProfissionalDao.Resumo> lista = dao.listar(null);
 *   ProfissionalDao.Profissional p = ProfissionalDao.Profissional.deParametros(request::getParameter);
 *   int id = dao.inserir(p);          // ou dao.atualizar(p) (o id vem do campo id_profissional)
 *   dao.guardarFotografia(id, new Ficheiro(bytes, part.getContentType(), null));
 */
public class ProfissionalDao {

    // ------------------------------------------------------------ records

    public record Profissional(
            Integer idProfissional, String nomeCompleto, String nomeClinico, int nif, String numDocumento,
            LocalDate dataNascimento, String genero, String email, String telefone, String morada,
            String categoria, String numCarteira, String estado, boolean temFotografia) {

        /**
         * Lê do formulário (campos com os nomes das colunas: id_profissional (vazio ao criar), nome_completo,
         * nome_clinico, nif, num_documento, data_nascimento, genero, email, telefone, morada, categoria,
         * num_carteira, estado).
         * @throws IllegalArgumentException com mensagem para o utilizador se algum valor for inválido.
         */
        public static Profissional deParametros(Function<String, String> p) {
            Integer id = Html.lerInt(p.apply("id_profissional"));
            String nome = obrigatorio(p, "nome_completo", "o nome completo", 120);
            String clinico = obrigatorio(p, "nome_clinico", "o nome clínico", 40);
            Integer nif = Html.lerInt(p.apply("nif"));
            if (nif == null || nif < 100000000 || nif > 999999999)
                throw new IllegalArgumentException("O NIF tem de ter 9 dígitos.");
            String doc = obrigatorio(p, "num_documento", "o número do documento", 20);
            LocalDate nasc = Html.lerData(p.apply("data_nascimento"));
            if (nasc == null) throw new IllegalArgumentException("A data de nascimento é obrigatória.");
            if (nasc.isAfter(LocalDate.now().minusYears(18)))
                throw new IllegalArgumentException("O profissional tem de ter pelo menos 18 anos.");
            String genero = Html.vazioNull(p.apply("genero"));
            if (!UtenteDao.GENEROS.contains(genero)) throw new IllegalArgumentException("Escolha o género.");
            String email = obrigatorio(p, "email", "o email", 100);
            if (!email.contains("@")) throw new IllegalArgumentException("Email inválido.");
            String categoria = Html.vazioNull(p.apply("categoria"));
            if (!CATEGORIAS.contains(categoria)) throw new IllegalArgumentException("Escolha a categoria profissional.");
            String carteira = obrigatorio(p, "num_carteira", "o número da cédula profissional", 20);
            String estado = Html.vazioNull(p.apply("estado"));
            if (estado == null) estado = "Ativo";
            if (!ESTADOS.contains(estado)) throw new IllegalArgumentException("Estado inválido.");
            return new Profissional(id, nome, clinico, nif, doc, nasc, genero, email,
                    Html.vazioNull(p.apply("telefone")), Html.vazioNull(p.apply("morada")),
                    categoria, carteira, estado, false);
        }

        private static String obrigatorio(Function<String, String> p, String campo, String nome, int max) {
            String v = Html.vazioNull(p.apply(campo));
            if (v == null) throw new IllegalArgumentException("Falta " + nome + ".");
            if (v.length() > max) throw new IllegalArgumentException("Campo demasiado comprido: " + nome + ".");
            return v;
        }
    }

    public record Resumo(int idProfissional, String nomeCompleto, String nomeClinico, String categoria,
                         String estado, String especialidadePrincipal, String clinicas, boolean temFotografia) { }

    public record Especialidade(int id, String nome, boolean principal) { }

    public record Afetacao(String localidade, String tipoVinculo) { }

    /** Valores permitidos (iguais aos CHECK do criar.sql). */
    public static final List<String> CATEGORIAS = List.of(
        "Médico", "Enfermeiro", "Técnico Superior de Diagnóstico e Terapêutica",
        "Fisioterapeuta", "Psicólogo", "Auxiliar de Ação Médica");
    public static final List<String> ESTADOS = List.of("Ativo", "Inativo", "Licença");
    public static final List<String> VINCULOS = List.of("contrato de trabalho", "prestação de serviços", "avença");

    // ------------------------------------------------------------ leitura

    /** Profissionais ordenados por nome; o filtro (opcional) procura no nome completo ou clínico. */
    public List<Resumo> listar(String filtro) throws SQLException {
        filtro = Html.vazioNull(filtro);
        String sql = """
            SELECT p.id_profissional, p.nome_completo, p.nome_clinico, p.categoria, p.estado,
                   (SELECT e.nome FROM Profissional_Especialidade pe
                      JOIN Especialidade e ON e.id_especialidade = pe.id_especialidade
                     WHERE pe.id_profissional = p.id_profissional AND pe.principal = 1) AS principal,
                   (SELECT GROUP_CONCAT(a.localidade ORDER BY a.localidade SEPARATOR ', ')
                      FROM Afetacao a WHERE a.id_profissional = p.id_profissional) AS clinicas,
                   p.fotografia IS NOT NULL
              FROM Profissional p
            """ + (filtro == null ? "" : " WHERE p.nome_completo LIKE ? OR p.nome_clinico LIKE ?")
            + " ORDER BY p.nome_completo";
        List<Resumo> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (filtro != null) {
                String f = "%" + filtro.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                ps.setString(1, f);
                ps.setString(2, f);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    l.add(new Resumo(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                                     rs.getString(5), rs.getString(6), rs.getString(7), rs.getBoolean(8)));
                }
            }
        }
        return l;
    }

    /** Profissional com este id, ou null. */
    public Profissional obter(int id) throws SQLException {
        String sql = """
            SELECT id_profissional, nome_completo, nome_clinico, nif, num_documento, data_nascimento, genero,
                   email, telefone, morada, categoria, num_carteira, estado, fotografia IS NOT NULL
              FROM Profissional WHERE id_profissional = ?
            """;
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new Profissional(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getInt(4),
                        rs.getString(5), rs.getObject(6, LocalDate.class), rs.getString(7), rs.getString(8),
                        rs.getString(9), rs.getString(10), rs.getString(11), rs.getString(12),
                        rs.getString(13), rs.getBoolean(14));
            }
        }
    }

    // ------------------------------------------------------------ escrita (4.1)

    /** Cria um profissional e devolve o id gerado. */
    public int inserir(Profissional p) throws SQLException {
        String sql = """
            INSERT INTO Profissional (nome_completo, nome_clinico, nif, num_documento, data_nascimento, genero,
                                      email, telefone, morada, categoria, num_carteira, estado)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, p);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                k.next();
                return k.getInt(1);
            }
        }
    }

    /** Atualiza os dados (não mexe na fotografia). */
    public void atualizar(Profissional p) throws SQLException {
        if (p.idProfissional() == null) throw new SQLException("Falta o id do profissional.");
        String sql = """
            UPDATE Profissional SET nome_completo = ?, nome_clinico = ?, nif = ?, num_documento = ?,
                   data_nascimento = ?, genero = ?, email = ?, telefone = ?, morada = ?, categoria = ?,
                   num_carteira = ?, estado = ?
             WHERE id_profissional = ?
            """;
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql)) {
            preencher(ps, p);
            ps.setInt(13, p.idProfissional());
            if (ps.executeUpdate() == 0) throw new SQLException("O profissional " + p.idProfissional() + " não existe.");
        }
    }

    private static void preencher(PreparedStatement ps, Profissional p) throws SQLException {
        ps.setString(1, p.nomeCompleto());
        ps.setString(2, p.nomeClinico());
        ps.setInt(3, p.nif());
        ps.setString(4, p.numDocumento());
        ps.setObject(5, p.dataNascimento());
        ps.setString(6, p.genero());
        ps.setString(7, p.email());
        texto(ps, 8, p.telefone());
        texto(ps, 9, p.morada());
        ps.setString(10, p.categoria());
        ps.setString(11, p.numCarteira());
        ps.setString(12, p.estado());
    }

    // ------------------------------------------------------------ fotografia

    /** Fotografia do profissional, ou null se não tiver. */
    public Ficheiro fotografia(int idProfissional) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT fotografia, fotografia_tipo FROM Profissional WHERE id_profissional = ?")) {
            ps.setInt(1, idProfissional);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                byte[] dados = rs.getBytes(1);
                return dados == null ? null : new Ficheiro(dados, rs.getString(2), null);
            }
        }
    }

    /** Grava a fotografia (valida tipo e tamanho; lança IllegalArgumentException se inválida). */
    public void guardarFotografia(int idProfissional, Ficheiro f) throws SQLException {
        f.validarImagem();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE Profissional SET fotografia = ?, fotografia_tipo = ? WHERE id_profissional = ?")) {
            ps.setBytes(1, f.dados());
            ps.setString(2, f.tipo());
            ps.setInt(3, idProfissional);
            if (ps.executeUpdate() == 0) throw new SQLException("O profissional " + idProfissional + " não existe.");
        }
    }

    public void removerFotografia(int idProfissional) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE Profissional SET fotografia = NULL, fotografia_tipo = NULL WHERE id_profissional = ?")) {
            ps.setInt(1, idProfissional);
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------ especialidades

    /** Todas as especialidades existentes (para o formulário). */
    public List<Especialidade> catalogoEspecialidades() throws SQLException {
        List<Especialidade> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement("SELECT id_especialidade, nome FROM Especialidade ORDER BY nome");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) l.add(new Especialidade(rs.getInt(1), rs.getString(2), false));
        }
        return l;
    }

    /** Especialidades do profissional, a principal primeiro. */
    public List<Especialidade> especialidades(int idProfissional) throws SQLException {
        List<Especialidade> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement("""
                 SELECT e.id_especialidade, e.nome, pe.principal
                   FROM Profissional_Especialidade pe JOIN Especialidade e ON e.id_especialidade = pe.id_especialidade
                  WHERE pe.id_profissional = ? ORDER BY pe.principal DESC, e.nome
                 """)) {
            ps.setInt(1, idProfissional);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(new Especialidade(rs.getInt(1), rs.getString(2), rs.getBoolean(3)));
            }
        }
        return l;
    }

    /**
     * Substitui as especialidades do profissional (numa transação).
     * principal = null e outras vazias retira todas (ex.: auxiliares). Com outras e sem principal dá erro (RIA 3).
     * Os triggers da RIA 3 não deixam trocar a principal com UPDATE; por isso apaga-se tudo
     * (primeiro as secundárias, depois a principal) e volta-se a inserir, a principal em primeiro lugar.
     */
    public void definirEspecialidades(int idProfissional, Integer principal, List<Integer> outras) throws SQLException {
        Set<Integer> sec = new LinkedHashSet<>(outras == null ? List.of() : outras);
        if (principal != null) sec.remove(principal);
        if (principal == null && !sec.isEmpty())
            throw new SQLException("RIA3: escolha qual é a especialidade principal.");
        try (Connection c = Db.ligar()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM Profissional_Especialidade WHERE id_profissional = ? AND principal = 0")) {
                    ps.setInt(1, idProfissional);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM Profissional_Especialidade WHERE id_profissional = ?")) {
                    ps.setInt(1, idProfissional);
                    ps.executeUpdate();
                }
                if (principal != null) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO Profissional_Especialidade (id_profissional, id_especialidade, principal) VALUES (?, ?, ?)")) {
                        ps.setInt(1, idProfissional);
                        ps.setInt(2, principal);
                        ps.setInt(3, 1);
                        ps.executeUpdate();
                        for (int e : sec) {
                            ps.setInt(2, e);
                            ps.setInt(3, 0);
                            ps.executeUpdate();
                        }
                    }
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    // ------------------------------------------------------------ afetações (clínicas onde trabalha)

    public List<Afetacao> afetacoes(int idProfissional) throws SQLException {
        List<Afetacao> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT localidade, tipo_vinculo FROM Afetacao WHERE id_profissional = ? ORDER BY localidade")) {
            ps.setInt(1, idProfissional);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(new Afetacao(rs.getString(1), rs.getString(2)));
            }
        }
        return l;
    }

    /** Afeta o profissional a uma clínica (ou muda o tipo de vínculo, se já estiver afeto). */
    public void definirAfetacao(int idProfissional, String localidade, String tipoVinculo) throws SQLException {
        if (!VINCULOS.contains(tipoVinculo)) throw new SQLException("Tipo de vínculo inválido.");
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement("""
                 INSERT INTO Afetacao (id_profissional, localidade, tipo_vinculo) VALUES (?, ?, ?)
                 ON DUPLICATE KEY UPDATE tipo_vinculo = VALUES(tipo_vinculo)
                 """)) {
            ps.setInt(1, idProfissional);
            ps.setString(2, localidade);
            ps.setString(3, tipoVinculo);
            ps.executeUpdate();
        }
    }

    /**
     * Retira o profissional de uma clínica (os turnos nessa clínica são apagados em cascata).
     * Recusa se ele tiver agendamentos futuros nessa clínica.
     */
    public void removerAfetacao(int idProfissional, String localidade) throws SQLException {
        try (Connection c = Db.ligar()) {
            try (PreparedStatement ps = c.prepareStatement("""
                    SELECT COUNT(*) FROM AtoMedico
                     WHERE localidade = ? AND estado IN ('agendado','adiado') AND data_hora > NOW()
                       AND (id_responsavel = ? OR id_preferido = ?)
                    """)) {
                ps.setString(1, localidade);
                ps.setInt(2, idProfissional);
                ps.setInt(3, idProfissional);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    int n = rs.getInt(1);
                    if (n > 0) throw new SQLException("O profissional tem " + n
                        + " agendamento(s) futuro(s) nesta clínica. Cancele-os ou reagende-os primeiro.");
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "DELETE FROM Afetacao WHERE id_profissional = ? AND localidade = ?")) {
                ps.setInt(1, idProfissional);
                ps.setString(2, localidade);
                ps.executeUpdate();
            }
        }
    }

    private static void texto(PreparedStatement ps, int i, String v) throws SQLException {
        if (v == null) ps.setNull(i, Types.VARCHAR); else ps.setString(i, v);
    }
}
