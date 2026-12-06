package pt.isel.sbd.nexum.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import pt.isel.sbd.nexum.Db;
import pt.isel.sbd.nexum.Html;
import pt.isel.sbd.nexum.Idade;

/**
 * Acesso aos dados pessoais dos utentes (requisitos 1.1, 2.1 e apoio a 2.2 / 3.1).
 * Os dados clínicos (atos, prescrições, ...) ficam no FichaDao.
 *
 * Exemplos:
 *   UtenteDao dao = new UtenteDao();
 *   UtenteDao.Utente u = dao.obter(100000001);
 *   List<UtenteDao.Resumo> lista = dao.listar("silva");
 *   List<UtenteDao.Resumo> sugestoes = dao.procurarPorNome("jo", 10);   // autocomplete
 *
 *   // gravar a partir de um formulário (os nomes dos campos são os das colunas)
 *   UtenteDao.Utente novo = UtenteDao.Utente.deParametros(request::getParameter);
 *   dao.inserir(novo);   // ou dao.atualizar(novo)
 */
public class UtenteDao {

    // ------------------------------------------------------------ records

    /** Dados pessoais completos de um utente (sem os ficheiros, que se leem à parte). */
    public record Utente(
            int numSns, String nome, LocalDate dataNascimento, String genero,
            String grupoSanguineo, String fatorRh, int nif,
            String telefone, String email,
            String rua, String codigoPostal, String distrito, String concelho, String freguesia,
            String contactoNome, String contactoGrau, String contactoTelefone,
            LocalDate dataFalecimento,
            boolean temFotografia, boolean temPerfilGenetico, String perfilGeneticoNome) {

        public Idade idade()        { return Idade.de(dataNascimento, dataFalecimento); }
        public boolean falecido()   { return dataFalecimento != null; }
        /** "A+", "O-", ... ou "" se não for conhecido. */
        public String sangue() {
            return (grupoSanguineo == null ? "" : grupoSanguineo) + (fatorRh == null ? "" : fatorRh);
        }

        /**
         * Constrói um Utente a partir dos parâmetros de um formulário cujos campos têm os
         * nomes das colunas (num_sns, nome, data_nascimento, ...). Uso: deParametros(request::getParameter).
         * @throws IllegalArgumentException com uma mensagem para o utilizador, se algum valor for inválido.
         */
        public static Utente deParametros(Function<String, String> p) {
            Integer sns = Html.lerInt(p.apply("num_sns"));
            if (sns == null || sns < 100000000 || sns > 999999999)
                throw new IllegalArgumentException("O número SNS tem de ter 9 dígitos.");
            String nome = Html.vazioNull(p.apply("nome"));
            if (nome == null) throw new IllegalArgumentException("O nome é obrigatório.");
            if (nome.length() > 120) throw new IllegalArgumentException("O nome não pode ter mais de 120 caracteres.");
            LocalDate nasc = Html.lerData(p.apply("data_nascimento"));
            if (nasc == null) throw new IllegalArgumentException("A data de nascimento é obrigatória.");
            if (nasc.isAfter(LocalDate.now())) throw new IllegalArgumentException("A data de nascimento não pode ser futura.");
            String genero = Html.vazioNull(p.apply("genero"));
            if (genero == null || !GENEROS.contains(genero))
                throw new IllegalArgumentException("Escolha o género.");
            String grupo = Html.vazioNull(p.apply("grupo_sanguineo"));
            if (grupo != null && !GRUPOS.contains(grupo)) throw new IllegalArgumentException("Grupo sanguíneo inválido.");
            String rh = Html.vazioNull(p.apply("fator_rh"));
            if (rh != null && !rh.equals("+") && !rh.equals("-")) throw new IllegalArgumentException("Fator Rh inválido.");
            Integer nif = Html.lerInt(p.apply("nif"));
            if (nif == null || nif < 100000000 || nif > 999999999)
                throw new IllegalArgumentException("O NIF tem de ter 9 dígitos.");
            String distrito  = Html.vazioNull(p.apply("distrito"));
            String concelho  = Html.vazioNull(p.apply("concelho"));
            String freguesia = Html.vazioNull(p.apply("freguesia"));
            int preenchidos = (distrito != null ? 1 : 0) + (concelho != null ? 1 : 0) + (freguesia != null ? 1 : 0);
            if (preenchidos != 0 && preenchidos != 3)
                throw new IllegalArgumentException("Distrito, concelho e freguesia preenchem-se os três (moradas em Portugal) ou nenhum.");
            String grau = Html.vazioNull(p.apply("contacto_grau"));
            if (grau != null && !GRAUS.contains(grau)) throw new IllegalArgumentException("Grau de parentesco inválido.");
            LocalDate falec = Html.lerData(p.apply("data_falecimento"));
            if (falec != null && falec.isBefore(nasc))
                throw new IllegalArgumentException("A data de falecimento não pode ser anterior ao nascimento.");
            if (falec != null && falec.isAfter(LocalDate.now()))
                throw new IllegalArgumentException("A data de falecimento não pode ser futura.");
            return new Utente(sns, nome, nasc, genero, grupo, rh, nif,
                    Html.vazioNull(p.apply("telefone")), Html.vazioNull(p.apply("email")),
                    Html.vazioNull(p.apply("rua")), Html.vazioNull(p.apply("codigo_postal")),
                    distrito, concelho, freguesia,
                    Html.vazioNull(p.apply("contacto_nome")), grau, Html.vazioNull(p.apply("contacto_telefone")),
                    falec, false, false, null);
        }
    }

    /** Linha curta para listas e para o autocomplete. */
    public record Resumo(int numSns, String nome, LocalDate dataNascimento,
                         LocalDate dataFalecimento, boolean temFotografia) {

        public Idade idade() { return Idade.de(dataNascimento, dataFalecimento); }

        /** Objeto JSON no formato combinado para o autocomplete (2.1). */
        public String json() {
            return "{\"num_sns\":" + numSns
                 + ",\"nome\":\"" + Html.json(nome) + "\""
                 + ",\"data_nascimento\":\"" + dataNascimento + "\"}";
        }
    }

    /** Valores permitidos (iguais aos CHECK do criar.sql), úteis para construir os <select>. */
    public static final List<String> GENEROS = List.of("masculino", "feminino", "outro");
    public static final List<String> GRUPOS  = List.of("A", "B", "AB", "O");
    public static final List<String> GRAUS   = List.of("pai", "mãe", "cônjuge", "filho(a)", "irmão(ã)", "outro");

    // ------------------------------------------------------------ leitura

    private static final String COLUNAS = """
        num_sns, nome, data_nascimento, genero, grupo_sanguineo, fator_rh, nif, telefone, email,
        rua, codigo_postal, distrito, concelho, freguesia, contacto_nome, contacto_grau, contacto_telefone,
        data_falecimento, fotografia IS NOT NULL AS tem_foto, perfil_genetico IS NOT NULL AS tem_perfil,
        perfil_genetico_nome
        """;

    /** Utente com este número SNS, ou null se não existir. */
    public Utente obter(int numSns) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLUNAS + " FROM Utente WHERE num_sns = ?")) {
            ps.setInt(1, numSns);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? utente(rs) : null;
            }
        }
    }

    public boolean existe(int numSns) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM Utente WHERE num_sns = ?")) {
            ps.setInt(1, numSns);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Lista de utentes ordenada por nome (no máximo 200).
     * O filtro procura no nome (contém), ou é comparado com o número SNS / NIF se for numérico.
     * Filtro vazio ou null devolve todos.
     */
    public List<Resumo> listar(String filtro) throws SQLException {
        filtro = Html.vazioNull(filtro);
        StringBuilder sql = new StringBuilder(
            "SELECT num_sns, nome, data_nascimento, data_falecimento, fotografia IS NOT NULL FROM Utente");
        Integer numero = filtro == null ? null : Html.lerInt(filtro);
        if (numero != null) {
            sql.append(" WHERE num_sns = ? OR nif = ?");
        } else if (filtro != null) {
            sql.append(" WHERE nome LIKE ? ESCAPE '\\\\'");
        }
        sql.append(" ORDER BY nome LIMIT 200");
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            if (numero != null) {
                ps.setInt(1, numero);
                ps.setInt(2, numero);
            } else if (filtro != null) {
                ps.setString(1, "%" + escaparLike(filtro) + "%");
            }
            return resumos(ps);
        }
    }

    /**
     * Autocomplete por nome (2.1): utentes cujo nome, ou uma das palavras do nome,
     * começa pelo texto escrito. Precisa de pelo menos 2 caracteres.
     */
    public List<Resumo> procurarPorNome(String texto, int limite) throws SQLException {
        texto = Html.vazioNull(texto);
        if (texto == null || texto.length() < 2) return List.of();
        String sql = """
            SELECT num_sns, nome, data_nascimento, data_falecimento, fotografia IS NOT NULL
              FROM Utente
             WHERE nome LIKE ? ESCAPE '\\\\' OR nome LIKE ? ESCAPE '\\\\'
             ORDER BY nome
             LIMIT ?
            """;
        String t = escaparLike(texto);
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, t + "%");          // início do nome (usa o índice ix_utente_nome)
            ps.setString(2, "% " + t + "%");   // início de outra palavra do nome
            ps.setInt(3, Math.max(1, Math.min(limite, 50)));
            return resumos(ps);
        }
    }

    // ------------------------------------------------------------ escrita (1.1)

    /** Cria um utente novo (sem ficheiros; usar guardarFotografia / guardarPerfilGenetico a seguir). */
    public void inserir(Utente u) throws SQLException {
        try (Connection c = Db.ligar()) {
            inserir(c, u);
        }
    }

    /**
     * Atualiza os dados pessoais (os ficheiros não são alterados).
     * Se for registada a data de falecimento, a BD cancela os agendamentos futuros (trg_utente_falecimento).
     */
    public void atualizar(Utente u) throws SQLException {
        try (Connection c = Db.ligar()) {
            if (!atualizar(c, u)) throw new SQLException("O utente " + u.numSns() + " não existe.");
        }
    }

    // Versões que usam uma ligação já aberta (para a importação da ficha, que corre numa só transação).

    static void inserir(Connection c, Utente u) throws SQLException {
        String sql = """
            INSERT INTO Utente (num_sns, nome, data_nascimento, genero, grupo_sanguineo, fator_rh, nif,
                                telefone, email, rua, codigo_postal, distrito, concelho, freguesia,
                                contacto_nome, contacto_grau, contacto_telefone, data_falecimento)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, u.numSns());
            preencher(ps, u, 2);
            ps.executeUpdate();
        }
    }

    /** @return false se o utente não existir. */
    static boolean atualizar(Connection c, Utente u) throws SQLException {
        String sql = """
            UPDATE Utente SET nome = ?, data_nascimento = ?, genero = ?, grupo_sanguineo = ?, fator_rh = ?,
                              nif = ?, telefone = ?, email = ?, rua = ?, codigo_postal = ?, distrito = ?,
                              concelho = ?, freguesia = ?, contacto_nome = ?, contacto_grau = ?,
                              contacto_telefone = ?, data_falecimento = ?
             WHERE num_sns = ?
            """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            preencher(ps, u, 1);
            ps.setInt(18, u.numSns());
            return ps.executeUpdate() > 0;
        }
    }

    /** Preenche os 17 parâmetros a seguir ao num_sns, a começar na posição i. */
    private static void preencher(PreparedStatement ps, Utente u, int i) throws SQLException {
        ps.setString(i++, u.nome());
        ps.setObject(i++, u.dataNascimento());
        ps.setString(i++, u.genero());
        texto(ps, i++, u.grupoSanguineo());
        texto(ps, i++, u.fatorRh());
        ps.setInt(i++, u.nif());
        texto(ps, i++, u.telefone());
        texto(ps, i++, u.email());
        texto(ps, i++, u.rua());
        texto(ps, i++, u.codigoPostal());
        texto(ps, i++, u.distrito());
        texto(ps, i++, u.concelho());
        texto(ps, i++, u.freguesia());
        texto(ps, i++, u.contactoNome());
        texto(ps, i++, u.contactoGrau());
        texto(ps, i++, u.contactoTelefone());
        if (u.dataFalecimento() == null) ps.setNull(i, Types.DATE);
        else ps.setObject(i, u.dataFalecimento());
    }

    // ------------------------------------------------------------ preferências culturais (multivalor)

    public List<String> preferencias(int numSns) throws SQLException {
        List<String> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT preferencia FROM Utente_PreferenciaCultural WHERE num_sns = ? ORDER BY preferencia")) {
            ps.setInt(1, numSns);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(rs.getString(1));
            }
        }
        return l;
    }

    /** Substitui todas as preferências do utente (numa transação: ou muda tudo ou nada). */
    public void definirPreferencias(int numSns, List<String> prefs) throws SQLException {
        try (Connection c = Db.ligar()) {
            c.setAutoCommit(false);
            try {
                definirPreferencias(c, numSns, prefs);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** Igual, mas numa ligação/transação já aberta. */
    static void definirPreferencias(Connection c, int numSns, List<String> prefs) throws SQLException {
        try (PreparedStatement del = c.prepareStatement(
                 "DELETE FROM Utente_PreferenciaCultural WHERE num_sns = ?");
             PreparedStatement ins = c.prepareStatement(
                 "INSERT INTO Utente_PreferenciaCultural (num_sns, preferencia) VALUES (?, ?)")) {
            del.setInt(1, numSns);
            del.executeUpdate();
            for (String p : Set.copyOf(prefs.stream().map(Html::vazioNull).filter(s -> s != null).toList())) {
                ins.setInt(1, numSns);
                ins.setString(2, p);
                ins.addBatch();
            }
            ins.executeBatch();
        }
    }

    // ------------------------------------------------------------ ficheiros (1.1)

    /** Grava a fotografia (valida tipo e tamanho; lança IllegalArgumentException se inválida). */
    public void guardarFotografia(int numSns, Ficheiro f) throws SQLException {
        f.validarImagem();
        atualizarFicheiro("UPDATE Utente SET fotografia = ?, fotografia_tipo = ? WHERE num_sns = ?",
                          numSns, f.dados(), f.tipo());
    }

    public void removerFotografia(int numSns) throws SQLException {
        atualizarFicheiro("UPDATE Utente SET fotografia = ?, fotografia_tipo = ? WHERE num_sns = ?",
                          numSns, null, null);
    }

    /** Fotografia do utente, ou null se não tiver. */
    public Ficheiro fotografia(int numSns) throws SQLException {
        return lerFicheiro("SELECT fotografia, fotografia_tipo, NULL FROM Utente WHERE num_sns = ?", numSns);
    }

    /** Grava o relatório do perfil genético (valida tipo e tamanho). */
    public void guardarPerfilGenetico(int numSns, Ficheiro f) throws SQLException {
        f.validarDocumento();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE Utente SET perfil_genetico = ?, perfil_genetico_tipo = ?, perfil_genetico_nome = ? WHERE num_sns = ?")) {
            ps.setBytes(1, f.dados());
            ps.setString(2, f.tipo());
            texto(ps, 3, f.nome());
            ps.setInt(4, numSns);
            if (ps.executeUpdate() == 0) throw new SQLException("O utente " + numSns + " não existe.");
        }
    }

    public void removerPerfilGenetico(int numSns) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE Utente SET perfil_genetico = NULL, perfil_genetico_tipo = NULL, perfil_genetico_nome = NULL WHERE num_sns = ?")) {
            ps.setInt(1, numSns);
            ps.executeUpdate();
        }
    }

    /** Relatório do perfil genético, ou null se não tiver. */
    public Ficheiro perfilGenetico(int numSns) throws SQLException {
        return lerFicheiro(
            "SELECT perfil_genetico, perfil_genetico_tipo, perfil_genetico_nome FROM Utente WHERE num_sns = ?", numSns);
    }

    private void atualizarFicheiro(String sql, int numSns, byte[] dados, String tipo) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (dados == null) ps.setNull(1, Types.BLOB); else ps.setBytes(1, dados);
            texto(ps, 2, tipo);
            ps.setInt(3, numSns);
            if (ps.executeUpdate() == 0) throw new SQLException("O utente " + numSns + " não existe.");
        }
    }

    private Ficheiro lerFicheiro(String sql, int numSns) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, numSns);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                byte[] dados = rs.getBytes(1);
                return dados == null ? null : new Ficheiro(dados, rs.getString(2), rs.getString(3));
            }
        }
    }

    // ------------------------------------------------------------ auxiliares

    private static Utente utente(ResultSet rs) throws SQLException {
        return new Utente(
            rs.getInt("num_sns"), rs.getString("nome"),
            rs.getObject("data_nascimento", LocalDate.class), rs.getString("genero"),
            rs.getString("grupo_sanguineo"), rs.getString("fator_rh"), rs.getInt("nif"),
            rs.getString("telefone"), rs.getString("email"),
            rs.getString("rua"), rs.getString("codigo_postal"),
            rs.getString("distrito"), rs.getString("concelho"), rs.getString("freguesia"),
            rs.getString("contacto_nome"), rs.getString("contacto_grau"), rs.getString("contacto_telefone"),
            rs.getObject("data_falecimento", LocalDate.class),
            rs.getBoolean("tem_foto"), rs.getBoolean("tem_perfil"), rs.getString("perfil_genetico_nome"));
    }

    private static List<Resumo> resumos(PreparedStatement ps) throws SQLException {
        List<Resumo> l = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                l.add(new Resumo(rs.getInt(1), rs.getString(2),
                                 rs.getObject(3, LocalDate.class), rs.getObject(4, LocalDate.class),
                                 rs.getBoolean(5)));
            }
        }
        return l;
    }

    private static void texto(PreparedStatement ps, int i, String v) throws SQLException {
        if (v == null) ps.setNull(i, Types.VARCHAR); else ps.setString(i, v);
    }

    /** Escapa % e _ para o texto do utilizador ser procurado literalmente num LIKE. */
    private static String escaparLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
