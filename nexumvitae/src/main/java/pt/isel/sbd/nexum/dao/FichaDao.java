package pt.isel.sbd.nexum.dao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;

import pt.isel.sbd.nexum.Db;
import pt.isel.sbd.nexum.Html;

/**
 * Ficha clínica de um utente (requisitos 2.2, 2.4 e 3.1; base para 4.4 / 4.5).
 *
 * A ficha junta: dados pessoais (UtenteDao), preferências, antecedentes, planos de vacinação
 * e os atos realizados com sinais vitais, diagnósticos, prescrições, exames, vacinas,
 * participantes e avaliação.
 *
 * Exemplos:
 *   FichaDao dao = new FichaDao();
 *   FichaDao.Ficha f = dao.ficha(100000001);            // null se o utente não existir
 *   for (FichaDao.Ato a : f.atos()) { ... a.imc() ... a.prescricoes() ... }
 *
 *   // 2.4: registar o cuidado prestado (o profissional tem de ser responsável ou participante)
 *   FichaDao.DadosClinicos d = FichaDao.DadosClinicos.deParametros(request::getParameter);
 *   dao.registarAto(idAto, u.idProfissional(), d);
 *   dao.adicionarDiagnostico(idAto, "BA80");
 *   dao.adicionarPrescricao(idAto, 4, "1000mg", "1 comprimido de 8/8h", 5);
 */
public class FichaDao {

    // ------------------------------------------------------------ records

    public record Ficha(UtenteDao.Utente utente, List<String> preferencias, List<Antecedente> antecedentes,
                        List<String> planosVacinacao, List<Ato> atos) {

        /** Último ato realizado com peso e altura (para o IMC atual), ou null. */
        public Ato ultimoComBiometria() {
            for (Ato a : atos) if (a.imc() != null) return a;   // atos vêm do mais recente para o mais antigo
            return null;
        }
    }

    public record Antecedente(int numSeq, String tipo, String descricao, LocalDate data) { }

    public record Diagnostico(String codigo, String descricao) { }

    public record Prescricao(int numLinha, int idMedicamento, String medicamento,
                             String dosagem, String posologia, Integer duracao) { }

    public record Exame(int idTipoExame, String nome, String categoria, String resultado,
                        String ficheiroRelatorio, Integer idAtoRealizacao) { }

    public record Vacinacao(int idVacina, String vacina, int dose) { }

    public record Participante(int idProfissional, String nome, String funcao) { }

    public record Avaliacao(LocalDateTime data, String opiniao, String classificacao) { }

    public record Medicamento(int id, String nome) { }

    public record TipoExame(int id, String nome, String categoria) { }

    /** Um ato médico com todos os detalhes clínicos. */
    public record Ato(
            int idAto, LocalDateTime dataHora, String estado, String localidade,
            String codigoCategoria, String nomeCategoria, int idResponsavel, String responsavel,
            int numSns, String motivo, String sintomas, String notasClinicas,
            String pressaoArterial, Integer freqCardiaca, BigDecimal temperatura,
            BigDecimal peso, BigDecimal altura,
            List<Diagnostico> diagnosticos, List<Prescricao> prescricoes, List<Exame> exames,
            List<Vacinacao> vacinas, List<Participante> participantes, Avaliacao avaliacao) {

        /** IMC = peso / altura² (atributo derivado, não guardado), ou null se faltar peso ou altura. */
        public BigDecimal imc() {
            if (peso == null || altura == null || altura.signum() == 0) return null;
            return peso.divide(altura.multiply(altura), 1, RoundingMode.HALF_UP);
        }

        /** Classificação do IMC segundo a OMS, ou "" se não houver IMC. */
        public String classeImc() {
            BigDecimal i = imc();
            if (i == null) return "";
            double v = i.doubleValue();
            if (v < 18.5) return "baixo peso";
            if (v < 25)   return "peso normal";
            if (v < 30)   return "pré-obesidade";
            if (v < 35)   return "obesidade grau I";
            if (v < 40)   return "obesidade grau II";
            return "obesidade grau III";
        }
    }

    /** Dados registados pelo profissional ao prestar o cuidado (2.4). Todos opcionais. */
    public record DadosClinicos(String motivo, String sintomas, String notasClinicas, String pressaoArterial,
                                Integer freqCardiaca, BigDecimal temperatura, BigDecimal peso, BigDecimal altura) {

        private static final Pattern PRESSAO = Pattern.compile("\\d{2,3}/\\d{2,3}");

        /**
         * Lê do formulário (campos com os nomes das colunas: motivo, sintomas, notas_clinicas,
         * pressao_arterial, freq_cardiaca, temperatura, peso, altura). Aceita vírgula ou ponto nos decimais.
         * @throws IllegalArgumentException com mensagem para o utilizador se algum valor for inválido.
         */
        public static DadosClinicos deParametros(Function<String, String> p) {
            String pa = Html.vazioNull(p.apply("pressao_arterial"));
            if (pa != null && !PRESSAO.matcher(pa).matches())
                throw new IllegalArgumentException("A pressão arterial escreve-se como sistólica/diastólica, ex.: 120/80.");
            Integer fc = Html.lerInt(p.apply("freq_cardiaca"));
            if (Html.vazioNull(p.apply("freq_cardiaca")) != null && (fc == null || fc <= 0 || fc > 300))
                throw new IllegalArgumentException("Frequência cardíaca inválida.");
            BigDecimal temp = decimal(p, "temperatura", "Temperatura inválida.", new BigDecimal("25"), new BigDecimal("45"));
            BigDecimal peso = decimal(p, "peso", "Peso inválido (kg).", new BigDecimal("0.3"), new BigDecimal("500"));
            BigDecimal alt  = decimal(p, "altura", "Altura inválida (em metros, ex.: 1,75).", new BigDecimal("0.2"), new BigDecimal("2.5"));
            return new DadosClinicos(
                limitar(p.apply("motivo"), 255), limitar(p.apply("sintomas"), 1000),
                limitar(p.apply("notas_clinicas"), 2000), pa, fc, temp, peso, alt);
        }

        private static BigDecimal decimal(Function<String, String> p, String campo, String erro,
                                          BigDecimal min, BigDecimal max) {
            String s = Html.vazioNull(p.apply(campo));
            if (s == null) return null;
            BigDecimal v = Html.lerDecimal(s);
            if (v == null || v.compareTo(min) < 0 || v.compareTo(max) > 0) throw new IllegalArgumentException(erro);
            return v;
        }

        private static String limitar(String s, int max) {
            s = Html.vazioNull(s);
            if (s != null && s.length() > max)
                throw new IllegalArgumentException("Um dos textos tem mais de " + max + " caracteres.");
            return s;
        }
    }

    public static final List<String> TIPOS_ANTECEDENTE =
        List.of("alergia", "doenca_cronica", "cirurgico", "familiar", "habito");

    // ------------------------------------------------------------ leitura

    /** Ficha clínica completa, ou null se o utente não existir. Os atos realizados vêm do mais recente para o mais antigo. */
    public Ficha ficha(int numSns) throws SQLException {
        UtenteDao udao = new UtenteDao();
        UtenteDao.Utente u = udao.obter(numSns);
        if (u == null) return null;
        try (Connection c = Db.ligar()) {
            List<Integer> ids = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT id_ato FROM AtoMedico WHERE num_sns = ? AND estado = 'realizado' ORDER BY data_hora DESC")) {
                ps.setInt(1, numSns);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) ids.add(rs.getInt(1));
                }
            }
            return new Ficha(u, udao.preferencias(numSns), antecedentes(c, numSns),
                             planos(c, numSns), atos(c, ids));
        }
    }

    /** Um ato com todos os detalhes (qualquer estado), ou null. */
    public Ato ato(int idAto) throws SQLException {
        try (Connection c = Db.ligar()) {
            List<Ato> l = atos(c, List.of(idAto));
            return l.isEmpty() ? null : l.get(0);
        }
    }

    /** true se o profissional é o responsável ou um participante do ato. */
    public boolean participa(int idAto, int idProfissional) throws SQLException {
        try (Connection c = Db.ligar()) {
            return participa(c, idAto, idProfissional);
        }
    }

    // ------------------------------------------------------------ 2.4: registar o cuidado prestado

    /**
     * Regista os dados clínicos de um ato e marca-o como 'realizado'.
     * Também serve para corrigir um ato já realizado.
     * Se idProfissional não for null, só é permitido ao responsável ou a um participante.
     * A BD garante que o ato já ocorreu (RIA 16) e que cancelados não mudam (RIA 15).
     */
    public void registarAto(int idAto, Integer idProfissional, DadosClinicos d) throws SQLException {
        try (Connection c = Db.ligar()) {
            if (idProfissional != null && !participa(c, idAto, idProfissional)) {
                throw new SQLException("Só o responsável ou um participante pode registar este ato.");
            }
            String sql = """
                UPDATE AtoMedico
                   SET estado = 'realizado', motivo = COALESCE(?, motivo), `sintomas` = ?, notas_clinicas = ?,
                       pressao_arterial = ?, freq_cardiaca = ?, temperatura = ?, peso = ?, altura = ?
                 WHERE id_ato = ?
                """;
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                texto(ps, 1, d.motivo());
                texto(ps, 2, d.sintomas());
                texto(ps, 3, d.notasClinicas());
                texto(ps, 4, d.pressaoArterial());
                if (d.freqCardiaca() == null) ps.setNull(5, Types.INTEGER); else ps.setInt(5, d.freqCardiaca());
                ps.setBigDecimal(6, d.temperatura());
                ps.setBigDecimal(7, d.peso());
                ps.setBigDecimal(8, d.altura());
                ps.setInt(9, idAto);
                if (ps.executeUpdate() == 0) throw new SQLException("O ato " + idAto + " não existe.");
            }
        }
    }

    public void adicionarDiagnostico(int idAto, String codigoIcd11) throws SQLException {
        executar("INSERT INTO AtoMedico_Diagnostico (id_ato, codigo_icd11) VALUES (?, ?)", idAto, codigoIcd11);
    }

    public void removerDiagnostico(int idAto, String codigoIcd11) throws SQLException {
        executar("DELETE FROM AtoMedico_Diagnostico WHERE id_ato = ? AND codigo_icd11 = ?", idAto, codigoIcd11);
    }

    /** Acrescenta uma linha de prescrição e devolve o número da linha. */
    public int adicionarPrescricao(int idAto, int idMedicamento, String dosagem, String posologia,
                                   Integer duracaoDias) throws SQLException {
        if (duracaoDias != null && duracaoDias <= 0) throw new SQLException("A duração tem de ser positiva.");
        try (Connection c = Db.ligar()) {
            c.setAutoCommit(false);
            try {
                int linha;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT COALESCE(MAX(num_linha), 0) + 1 FROM Prescricao WHERE id_ato = ? FOR UPDATE")) {
                    ps.setInt(1, idAto);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        linha = rs.getInt(1);
                    }
                }
                try (PreparedStatement ps = c.prepareStatement("""
                        INSERT INTO Prescricao (id_ato, num_linha, dosagem, posologia, duracao, id_medicamento)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """)) {
                    ps.setInt(1, idAto);
                    ps.setInt(2, linha);
                    texto(ps, 3, Html.vazioNull(dosagem));
                    texto(ps, 4, Html.vazioNull(posologia));
                    if (duracaoDias == null) ps.setNull(5, Types.INTEGER); else ps.setInt(5, duracaoDias);
                    ps.setInt(6, idMedicamento);
                    ps.executeUpdate();
                }
                c.commit();
                return linha;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void removerPrescricao(int idAto, int numLinha) throws SQLException {
        executar("DELETE FROM Prescricao WHERE id_ato = ? AND num_linha = ?", idAto, numLinha);
    }

    /** Requisita um exame no ato (fica por realizar). */
    public void requisitarExame(int idAto, int idTipoExame) throws SQLException {
        executar("INSERT INTO RequisicaoExame (id_ato, id_tipo_exame) VALUES (?, ?)", idAto, idTipoExame);
    }

    /** Regista o resultado de um exame requisitado, realizado no ato idAtoRealizacao (RIA 18 na BD). */
    public void registarResultadoExame(int idAtoRequisicao, int idTipoExame, String resultado,
                                       int idAtoRealizacao) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement("""
                 UPDATE RequisicaoExame SET resultado = ?, id_ato_realizacao = ?
                  WHERE id_ato = ? AND id_tipo_exame = ?
                 """)) {
            texto(ps, 1, Html.vazioNull(resultado));
            ps.setInt(2, idAtoRealizacao);
            ps.setInt(3, idAtoRequisicao);
            ps.setInt(4, idTipoExame);
            if (ps.executeUpdate() == 0) throw new SQLException("Essa requisição de exame não existe.");
        }
    }

    public void removerRequisicaoExame(int idAto, int idTipoExame) throws SQLException {
        executar("DELETE FROM RequisicaoExame WHERE id_ato = ? AND id_tipo_exame = ?", idAto, idTipoExame);
    }

    // ------------------------------------------------------------ antecedentes

    /** Acrescenta um antecedente ao utente e devolve o número de sequência. */
    public int adicionarAntecedente(int numSns, String tipo, String descricao, LocalDate data) throws SQLException {
        if (!TIPOS_ANTECEDENTE.contains(tipo)) throw new SQLException("Tipo de antecedente inválido.");
        if (Html.vazioNull(descricao) == null) throw new SQLException("Falta a descrição do antecedente.");
        try (Connection c = Db.ligar()) {
            c.setAutoCommit(false);
            try {
                int seq;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT COALESCE(MAX(num_seq), 0) + 1 FROM Antecedente WHERE num_sns = ? FOR UPDATE")) {
                    ps.setInt(1, numSns);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        seq = rs.getInt(1);
                    }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO Antecedente (num_sns, num_seq, tipo, descricao, data_antecedente) VALUES (?, ?, ?, ?, ?)")) {
                    ps.setInt(1, numSns);
                    ps.setInt(2, seq);
                    ps.setString(3, tipo);
                    ps.setString(4, descricao.trim());
                    if (data == null) ps.setNull(5, Types.DATE); else ps.setObject(5, data);
                    ps.executeUpdate();
                }
                c.commit();
                return seq;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void removerAntecedente(int numSns, int numSeq) throws SQLException {
        executar("DELETE FROM Antecedente WHERE num_sns = ? AND num_seq = ?", numSns, numSeq);
    }

    // ------------------------------------------------------------ 4.5: importar uma ficha (JSON/XML)

    /** Resultado de uma importação, para mostrar ao gerente. */
    public record Importacao(int numSns, boolean utenteNovo, int antecedentesNovos, int planosNovos,
                             int atosNovos, int atosJaExistentes, List<String> avisos) { }

    /**
     * Grava na BD uma ficha lida de um ficheiro (FichaJson.ler / FichaXml.ler), numa só transação:
     * se alguma coisa falhar (ex.: uma regra RIA), nada fica gravado.
     *
     *  - utente: criado se não existir; se existir, os dados pessoais passam a ser os do ficheiro
     *    (a fotografia e o perfil genético não mudam);
     *  - preferências: substituídas pelas do ficheiro;
     *  - antecedentes: acrescentados os que ainda não existem (mesmo tipo, descrição e data);
     *  - planos de vacinação: associados pelo nome (os que não existirem na BD geram um aviso);
     *  - atos realizados: um ato com o mesmo utente, data/hora e categoria já existente é ignorado,
     *    por isso importar o mesmo ficheiro duas vezes não duplica nada. Os novos são inseridos do
     *    mais antigo para o mais recente (as vacinas exigem as doses anteriores primeiro) e passam
     *    pelos triggers (RIA7, 10, 11, 16, 24, ...). Os exames são ligados no fim, porque o ato de
     *    realização pode ser posterior ao da requisição;
     *  - catálogos: medicamentos, vacinas e tipos de exame procuram-se pelo id (se o nome coincidir)
     *    ou pelo nome, e são criados se não existirem; diagnósticos pelo código ICD-11.
     *    Os profissionais (responsável e participantes) têm de existir com o mesmo id.
     */
    public Importacao importar(Ficha f) throws SQLException {
        UtenteDao.Utente u = f.utente();
        int sns = u.numSns();
        List<String> avisos = new ArrayList<>();
        try (Connection c = Db.ligar()) {
            c.setAutoCommit(false);
            try {
                boolean novo = !UtenteDao.atualizar(c, u);
                if (novo) UtenteDao.inserir(c, u);
                UtenteDao.definirPreferencias(c, sns, f.preferencias());

                int antNovos = 0;
                for (Antecedente a : f.antecedentes()) {
                    try (PreparedStatement ps = c.prepareStatement("""
                            SELECT 1 FROM Antecedente WHERE num_sns = ? AND tipo = ? AND descricao = ?
                               AND data_antecedente <=> ?
                            """)) {
                        ps.setInt(1, sns);
                        ps.setString(2, a.tipo());
                        ps.setString(3, a.descricao());
                        ps.setObject(4, a.data());
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) continue;
                        }
                    }
                    try (PreparedStatement ps = c.prepareStatement("""
                            INSERT INTO Antecedente (num_sns, num_seq, tipo, descricao, data_antecedente)
                            SELECT ?, COALESCE(MAX(num_seq), 0) + 1, ?, ?, ? FROM Antecedente WHERE num_sns = ?
                            """)) {
                        ps.setInt(1, sns);
                        ps.setString(2, a.tipo());
                        ps.setString(3, a.descricao());
                        ps.setObject(4, a.data());
                        ps.setInt(5, sns);
                        ps.executeUpdate();
                        antNovos++;
                    }
                }

                int planosNovos = 0;
                for (String nome : f.planosVacinacao()) {
                    Integer id = idPorNome(c, "PlanoVacinacao", "id_plano", nome);
                    if (id == null) { avisos.add("Plano de vacinação desconhecido, não associado: " + nome); continue; }
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT IGNORE INTO Utente_PlanoVacinacao (num_sns, id_plano) VALUES (?, ?)")) {
                        ps.setInt(1, sns);
                        ps.setInt(2, id);
                        planosNovos += ps.executeUpdate();
                    }
                }

                // atos, do mais antigo para o mais recente; idFicheiro -> id na BD
                List<Ato> atos = new ArrayList<>(f.atos());
                atos.sort((a, b) -> a.dataHora().compareTo(b.dataHora()));
                Map<Integer, Integer> ids = new LinkedHashMap<>();
                List<Ato> inseridos = new ArrayList<>();
                int existentes = 0;
                for (Ato a : atos) {
                    String ctx = "Ato de " + Html.dataHora(a.dataHora()) + ": ";
                    try {
                        Integer existente = atoExistente(c, sns, a);
                        if (existente != null) {
                            ids.put(a.idAto(), existente);
                            existentes++;
                            continue;
                        }
                        int id = inserirAto(c, sns, a);
                        ids.put(a.idAto(), id);
                        inseridos.add(a);
                        for (Diagnostico d : a.diagnosticos()) {
                            garantirDiagnostico(c, d);
                            executar(c, "INSERT INTO AtoMedico_Diagnostico (id_ato, codigo_icd11) VALUES (?, ?)", id, d.codigo());
                        }
                        int linha = 0;
                        for (Prescricao p : a.prescricoes()) {
                            int med = catalogo(c, "Medicamento", "id_medicamento", p.idMedicamento(), p.medicamento(), null, avisos);
                            try (PreparedStatement ps = c.prepareStatement("""
                                    INSERT INTO Prescricao (id_ato, num_linha, dosagem, posologia, duracao, id_medicamento)
                                    VALUES (?, ?, ?, ?, ?, ?)
                                    """)) {
                                ps.setInt(1, id);
                                ps.setInt(2, ++linha);
                                texto(ps, 3, p.dosagem());
                                texto(ps, 4, p.posologia());
                                if (p.duracao() == null) ps.setNull(5, Types.INTEGER); else ps.setInt(5, p.duracao());
                                ps.setInt(6, med);
                                ps.executeUpdate();
                            }
                        }
                        for (Vacinacao v : a.vacinas()) {
                            int vac = catalogo(c, "Vacina", "id_vacina", v.idVacina(), v.vacina(), null, avisos);
                            executar(c, "INSERT INTO Administracao (id_ato, id_vacina, dose) VALUES (?, ?, ?)", id, vac, v.dose());
                        }
                        for (Participante p : a.participantes()) {
                            executar(c, "INSERT INTO AtoMedico_Profissional (id_ato, id_profissional, funcao) VALUES (?, ?, ?)",
                                     id, p.idProfissional(), p.funcao());
                        }
                        if (a.avaliacao() != null) {
                            executar(c, "INSERT INTO Avaliacao (id_ato, data_avaliacao, opiniao, classificacao) VALUES (?, ?, ?, ?)",
                                     id, a.avaliacao().data(), a.avaliacao().opiniao(), a.avaliacao().classificacao());
                        }
                    } catch (SQLException e) {
                        throw new SQLException(ctx + Html.mensagem(e), "HY000", 0, e);
                    }
                }
                // exames (requisição + resultado), depois de todos os atos existirem
                for (Ato a : inseridos) {
                    for (Exame e : a.exames()) {
                        try {
                            int tipo = catalogo(c, "TipoExame", "id_tipo_exame", e.idTipoExame(), e.nome(), e.categoria(), avisos);
                            Integer real = e.idAtoRealizacao() == null ? null : ids.get(e.idAtoRealizacao());
                            if (e.idAtoRealizacao() != null && real == null)
                                avisos.add("Exame " + e.nome() + ": o ato de realização não vinha no ficheiro; fica por realizar.");
                            executar(c, """
                                INSERT INTO RequisicaoExame (id_ato, id_tipo_exame, resultado, ficheiro_relatorio, id_ato_realizacao)
                                VALUES (?, ?, ?, ?, ?)
                                """, ids.get(a.idAto()), tipo, e.resultado(), e.ficheiroRelatorio(), real);
                        } catch (SQLException x) {
                            throw new SQLException("Exame do ato de " + Html.dataHora(a.dataHora()) + ": "
                                                   + Html.mensagem(x), "HY000", 0, x);
                        }
                    }
                }
                c.commit();
                return new Importacao(sns, novo, antNovos, planosNovos, inseridos.size(), existentes, avisos);
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    private static Integer atoExistente(Connection c, int sns, Ato a) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id_ato FROM AtoMedico WHERE num_sns = ? AND data_hora = ? AND codigo_categoria = ?")) {
            ps.setInt(1, sns);
            ps.setObject(2, a.dataHora());
            ps.setString(3, a.codigoCategoria());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private static int inserirAto(Connection c, int sns, Ato a) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO AtoMedico (data_hora, estado, motivo, `sintomas`, notas_clinicas, pressao_arterial,
                                       freq_cardiaca, temperatura, peso, altura, num_sns, localidade,
                                       codigo_categoria, id_responsavel)
                VALUES (?, 'realizado', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setObject(1, a.dataHora());
            texto(ps, 2, a.motivo());
            texto(ps, 3, a.sintomas());
            texto(ps, 4, a.notasClinicas());
            texto(ps, 5, a.pressaoArterial());
            if (a.freqCardiaca() == null) ps.setNull(6, Types.INTEGER); else ps.setInt(6, a.freqCardiaca());
            ps.setBigDecimal(7, a.temperatura());
            ps.setBigDecimal(8, a.peso());
            ps.setBigDecimal(9, a.altura());
            ps.setInt(10, sns);
            ps.setString(11, a.localidade());
            ps.setString(12, a.codigoCategoria());
            ps.setInt(13, a.idResponsavel());
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                k.next();
                return k.getInt(1);
            }
        }
    }

    private static void garantirDiagnostico(Connection c, Diagnostico d) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT IGNORE INTO Diagnostico (codigo_icd11, descricao) VALUES (?, ?)")) {
            ps.setString(1, d.codigo());
            ps.setString(2, d.descricao() == null ? d.codigo() : d.descricao());
            ps.executeUpdate();
        }
    }

    /**
     * Id de um registo de catálogo (Medicamento, Vacina, TipoExame): o id do ficheiro se existir com o mesmo
     * nome; senão procura pelo nome; senão cria-o. As tabelas e colunas são constantes internas.
     */
    private static int catalogo(Connection c, String tabela, String colId, int id, String nome, String categoria,
                                List<String> avisos) throws SQLException {
        if (id > 0) {
            try (PreparedStatement ps = c.prepareStatement("SELECT nome FROM " + tabela + " WHERE " + colId + " = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && (nome == null || nome.equalsIgnoreCase(rs.getString(1)))) return id;
                }
            }
        }
        if (nome == null) throw new SQLException(tabela + " com id " + id + " não existe nesta base de dados.");
        Integer porNome = idPorNome(c, tabela, colId, nome);
        if (porNome != null) return porNome;
        boolean temCategoria = tabela.equals("TipoExame");
        if (temCategoria && categoria == null) throw new SQLException("Tipo de exame novo sem categoria: " + nome);
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO " + tabela + " (nome" + (temCategoria ? ", categoria" : "") + ") VALUES (?" + (temCategoria ? ", ?" : "") + ")",
                java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nome);
            if (temCategoria) ps.setString(2, categoria);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                k.next();
                avisos.add("Criado no catálogo (" + tabela + "): " + nome);
                return k.getInt(1);
            }
        }
    }

    private static Integer idPorNome(Connection c, String tabela, String colId, String nome) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT " + colId + " FROM " + tabela + " WHERE nome = ? ORDER BY " + colId + " LIMIT 1")) {
            ps.setString(1, nome);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private static void executar(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------ catálogos (para os <select>)

    public List<Diagnostico> catalogoDiagnosticos() throws SQLException {
        List<Diagnostico> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement("SELECT codigo_icd11, descricao FROM Diagnostico ORDER BY descricao");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) l.add(new Diagnostico(rs.getString(1), rs.getString(2)));
        }
        return l;
    }

    public List<Medicamento> medicamentos() throws SQLException {
        List<Medicamento> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement("SELECT id_medicamento, nome FROM Medicamento ORDER BY nome");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) l.add(new Medicamento(rs.getInt(1), rs.getString(2)));
        }
        return l;
    }

    public List<TipoExame> tiposExame() throws SQLException {
        List<TipoExame> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement("SELECT id_tipo_exame, nome, categoria FROM TipoExame ORDER BY categoria, nome");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) l.add(new TipoExame(rs.getInt(1), rs.getString(2), rs.getString(3)));
        }
        return l;
    }

    // ------------------------------------------------------------ auxiliares de leitura

    private static List<Antecedente> antecedentes(Connection c, int numSns) throws SQLException {
        List<Antecedente> l = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT num_seq, tipo, descricao, data_antecedente FROM Antecedente WHERE num_sns = ? ORDER BY num_seq")) {
            ps.setInt(1, numSns);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(new Antecedente(rs.getInt(1), rs.getString(2), rs.getString(3),
                                                        rs.getObject(4, LocalDate.class)));
            }
        }
        return l;
    }

    private static List<String> planos(Connection c, int numSns) throws SQLException {
        List<String> l = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT pv.nome FROM Utente_PlanoVacinacao up
                  JOIN PlanoVacinacao pv ON pv.id_plano = up.id_plano
                 WHERE up.num_sns = ? ORDER BY pv.nome
                """)) {
            ps.setInt(1, numSns);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(rs.getString(1));
            }
        }
        return l;
    }

    /** Lê os atos indicados (pela ordem dada) com todos os detalhes. */
    private static List<Ato> atos(Connection c, List<Integer> ids) throws SQLException {
        Map<Integer, Ato> res = new LinkedHashMap<>();
        // `sintomas` vai entre acentos graves: o Connector/J 9.5 confunde nomes que contêm "into"
        // (s-INTO-mas) com SELECT ... INTO e recusa o executeQuery().
        String sql = """
            SELECT a.id_ato, a.data_hora, a.estado, a.localidade, a.codigo_categoria, cc.nome,
                   a.id_responsavel, p.nome_clinico, a.num_sns, a.motivo, a.`sintomas`, a.notas_clinicas,
                   a.pressao_arterial, a.freq_cardiaca, a.temperatura, a.peso, a.altura,
                   av.data_avaliacao, av.opiniao, av.classificacao
              FROM AtoMedico a
              JOIN CategoriaCuidado cc ON cc.codigo = a.codigo_categoria
              JOIN Profissional p ON p.id_profissional = a.id_responsavel
              LEFT JOIN Avaliacao av ON av.id_ato = a.id_ato
             WHERE a.id_ato = ?
            """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int id : ids) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) continue;
                    LocalDateTime dataAval = rs.getObject(18, LocalDateTime.class);
                    res.put(id, new Ato(
                        rs.getInt(1), rs.getObject(2, LocalDateTime.class), rs.getString(3), rs.getString(4),
                        rs.getString(5), rs.getString(6), rs.getInt(7), rs.getString(8), rs.getInt(9),
                        rs.getString(10), rs.getString(11), rs.getString(12), rs.getString(13),
                        rs.getObject(14, Integer.class), rs.getBigDecimal(15), rs.getBigDecimal(16), rs.getBigDecimal(17),
                        diagnosticos(c, id), prescricoes(c, id), exames(c, id), vacinas(c, id), participantes(c, id),
                        dataAval == null ? null : new Avaliacao(dataAval, rs.getString(19), rs.getString(20))));
                }
            }
        }
        return new ArrayList<>(res.values());
    }

    private static List<Diagnostico> diagnosticos(Connection c, int idAto) throws SQLException {
        List<Diagnostico> l = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT d.codigo_icd11, d.descricao FROM AtoMedico_Diagnostico ad
                  JOIN Diagnostico d ON d.codigo_icd11 = ad.codigo_icd11
                 WHERE ad.id_ato = ? ORDER BY d.codigo_icd11
                """)) {
            ps.setInt(1, idAto);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(new Diagnostico(rs.getString(1), rs.getString(2)));
            }
        }
        return l;
    }

    private static List<Prescricao> prescricoes(Connection c, int idAto) throws SQLException {
        List<Prescricao> l = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT pr.num_linha, pr.id_medicamento, m.nome, pr.dosagem, pr.posologia, pr.duracao
                  FROM Prescricao pr JOIN Medicamento m ON m.id_medicamento = pr.id_medicamento
                 WHERE pr.id_ato = ? ORDER BY pr.num_linha
                """)) {
            ps.setInt(1, idAto);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(new Prescricao(rs.getInt(1), rs.getInt(2), rs.getString(3),
                                                       rs.getString(4), rs.getString(5), rs.getObject(6, Integer.class)));
            }
        }
        return l;
    }

    private static List<Exame> exames(Connection c, int idAto) throws SQLException {
        List<Exame> l = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT r.id_tipo_exame, t.nome, t.categoria, r.resultado, r.ficheiro_relatorio, r.id_ato_realizacao
                  FROM RequisicaoExame r JOIN TipoExame t ON t.id_tipo_exame = r.id_tipo_exame
                 WHERE r.id_ato = ? ORDER BY t.nome
                """)) {
            ps.setInt(1, idAto);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(new Exame(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                                                  rs.getString(5), rs.getObject(6, Integer.class)));
            }
        }
        return l;
    }

    private static List<Vacinacao> vacinas(Connection c, int idAto) throws SQLException {
        List<Vacinacao> l = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT ad.id_vacina, v.nome, ad.dose FROM Administracao ad
                  JOIN Vacina v ON v.id_vacina = ad.id_vacina
                 WHERE ad.id_ato = ? ORDER BY v.nome
                """)) {
            ps.setInt(1, idAto);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(new Vacinacao(rs.getInt(1), rs.getString(2), rs.getInt(3)));
            }
        }
        return l;
    }

    private static List<Participante> participantes(Connection c, int idAto) throws SQLException {
        List<Participante> l = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT ap.id_profissional, p.nome_clinico, ap.funcao FROM AtoMedico_Profissional ap
                  JOIN Profissional p ON p.id_profissional = ap.id_profissional
                 WHERE ap.id_ato = ? ORDER BY p.nome_clinico
                """)) {
            ps.setInt(1, idAto);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(new Participante(rs.getInt(1), rs.getString(2), rs.getString(3)));
            }
        }
        return l;
    }

    private static boolean participa(Connection c, int idAto, int idProfissional) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT 1 FROM AtoMedico a
                 WHERE a.id_ato = ?
                   AND (a.id_responsavel = ?
                        OR EXISTS (SELECT 1 FROM AtoMedico_Profissional ap
                                    WHERE ap.id_ato = a.id_ato AND ap.id_profissional = ?))
                """)) {
            ps.setInt(1, idAto);
            ps.setInt(2, idProfissional);
            ps.setInt(3, idProfissional);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // ------------------------------------------------------------ auxiliares de escrita

    /** Executa um INSERT/UPDATE/DELETE com parâmetros inteiros ou de texto. */
    private static void executar(String sql, Object... params) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            ps.executeUpdate();
        }
    }

    private static void texto(PreparedStatement ps, int i, String v) throws SQLException {
        if (v == null) ps.setNull(i, Types.VARCHAR); else ps.setString(i, v);
    }
}
