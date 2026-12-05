package pt.isel.sbd.nexum.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import pt.isel.sbd.nexum.Db;

/**
 * Clínicas: horário de funcionamento e categorias por dia (4.2), feriados (4.2) e turnos dos profissionais (4.3).
 *
 * As regras são verificadas na BD e chegam como SQLException (mostrar com Html.mensagem):
 *   RIA2  hora_fecho > hora_abertura (CHECK)
 *   RIA25 o horário não pode deixar de fora turnos já existentes
 *   RIA4  hora_fim > hora_inicio do turno (CHECK)
 *   RIA5  o turno tem de caber no horário da clínica nesse dia
 *   RIA6  o profissional não pode ter turnos sobrepostos no mesmo dia (mesmo em clínicas diferentes)
 *
 * Exemplo:
 *   ClinicaDao dao = new ClinicaDao();
 *   for (ClinicaDao.Horario h : dao.horario("Lisboa")) { ... h.dia() ... Html.hora(h.abertura()) ... }
 */
public class ClinicaDao {

    public record Clinica(String localidade, String morada, double latitude, double longitude) { }

    /** Um dia de funcionamento; abertura/fecho a null se a clínica estiver fechada nesse dia. */
    public record Horario(String dia, LocalTime abertura, LocalTime fecho, List<String> categorias) {
        public boolean aberto() { return abertura != null; }
    }

    public record Feriado(LocalDate data, String descricao) { }

    public record Turno(int idProfissional, String nomeProfissional, String localidade,
                        String dia, LocalTime inicio, LocalTime fim) { }

    /** Dias úteis, pela ordem da semana (iguais aos valores da coluna dia_semana). */
    public static final List<String> DIAS = List.of("segunda", "terça", "quarta", "quinta", "sexta");

    /** Ordena por dia da semana em SQL (o texto 'quarta' < 'quinta' < 'segunda' não serve). */
    private static final String ORDEM_DIA =
        "FIELD(dia_semana, 'segunda','terça','quarta','quinta','sexta')";

    // ------------------------------------------------------------ clínicas

    public List<Clinica> clinicas() throws SQLException {
        List<Clinica> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT localidade, morada, latitude, longitude FROM Clinica ORDER BY localidade");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) l.add(new Clinica(rs.getString(1), rs.getString(2), rs.getDouble(3), rs.getDouble(4)));
        }
        return l;
    }

    // ------------------------------------------------------------ horário (4.2)

    /** Os 5 dias úteis da clínica (sempre 5 elementos; os dias sem horário vêm com aberto() = false). */
    public List<Horario> horario(String localidade) throws SQLException {
        Map<String, LocalTime[]> horas = new LinkedHashMap<>();
        Map<String, List<String>> cats = new LinkedHashMap<>();
        for (String d : DIAS) cats.put(d, new ArrayList<>());
        try (Connection c = Db.ligar()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT dia_semana, hora_abertura, hora_fecho FROM HorarioClinica WHERE localidade = ?")) {
                ps.setString(1, localidade);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) horas.put(rs.getString(1), new LocalTime[] {
                        rs.getObject(2, LocalTime.class), rs.getObject(3, LocalTime.class) });
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT dia_semana, codigo FROM HorarioClinica_CategoriaCuidado WHERE localidade = ? ORDER BY codigo")) {
                ps.setString(1, localidade);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) cats.get(rs.getString(1)).add(rs.getString(2));
                }
            }
        }
        List<Horario> l = new ArrayList<>();
        for (String d : DIAS) {
            LocalTime[] h = horas.get(d);
            l.add(new Horario(d, h == null ? null : h[0], h == null ? null : h[1], List.copyOf(cats.get(d))));
        }
        return l;
    }

    /**
     * Define o horário de um dia (cria-o se não existir).
     * Erros possíveis: RIA2 (fecho antes da abertura) e RIA25 (deixaria turnos fora do horário).
     */
    public void definirHorario(String localidade, String dia, LocalTime abertura, LocalTime fecho) throws SQLException {
        validarDia(dia);
        if (abertura == null || fecho == null) throw new SQLException("Indique a hora de abertura e a de fecho.");
        if (!fecho.isAfter(abertura)) throw new SQLException("RIA2: a hora de fecho tem de ser posterior à de abertura.");
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement("""
                 INSERT INTO HorarioClinica (localidade, dia_semana, hora_abertura, hora_fecho) VALUES (?, ?, ?, ?)
                 ON DUPLICATE KEY UPDATE hora_abertura = VALUES(hora_abertura), hora_fecho = VALUES(hora_fecho)
                 """)) {
            ps.setString(1, localidade);
            ps.setString(2, dia);
            ps.setObject(3, abertura);
            ps.setObject(4, fecho);
            ps.executeUpdate();
        }
    }

    /**
     * Fecha a clínica nesse dia (apaga o horário e, em cascata, as categorias do dia).
     * Recusa se houver turnos nesse dia (que deixariam de caber no horário).
     */
    public void fecharDia(String localidade, String dia) throws SQLException {
        validarDia(dia);
        try (Connection c = Db.ligar()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT COUNT(*) FROM Turno WHERE localidade = ? AND dia_semana = ?")) {
                ps.setString(1, localidade);
                ps.setString(2, dia);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getInt(1) > 0) throw new SQLException("Há " + rs.getInt(1)
                        + " turno(s) nesse dia. Remova-os primeiro.");
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "DELETE FROM HorarioClinica WHERE localidade = ? AND dia_semana = ?")) {
                ps.setString(1, localidade);
                ps.setString(2, dia);
                ps.executeUpdate();
            }
        }
    }

    /** Substitui as categorias de cuidado disponíveis nesse dia (numa transação). O dia tem de ter horário. */
    public void definirCategoriasDia(String localidade, String dia, List<String> codigos) throws SQLException {
        validarDia(dia);
        try (Connection c = Db.ligar()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM HorarioClinica_CategoriaCuidado WHERE localidade = ? AND dia_semana = ?")) {
                    ps.setString(1, localidade);
                    ps.setString(2, dia);
                    ps.executeUpdate();
                }
                if (codigos != null && !codigos.isEmpty()) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO HorarioClinica_CategoriaCuidado (localidade, dia_semana, codigo) VALUES (?, ?, ?)")) {
                        ps.setString(1, localidade);
                        ps.setString(2, dia);
                        for (String cod : new java.util.LinkedHashSet<>(codigos)) {
                            ps.setString(3, cod);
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

    // ------------------------------------------------------------ feriados (4.2)

    /** Feriados de um ano, por data. */
    public List<Feriado> feriados(int ano) throws SQLException {
        return feriados(LocalDate.of(ano, 1, 1), LocalDate.of(ano, 12, 31));
    }

    /** Feriados entre duas datas (inclusive), por data. */
    public List<Feriado> feriados(LocalDate de, LocalDate ate) throws SQLException {
        List<Feriado> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT data, descricao FROM Feriado WHERE data BETWEEN ? AND ? ORDER BY data")) {
            ps.setObject(1, de);
            ps.setObject(2, ate);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(new Feriado(rs.getObject(1, LocalDate.class), rs.getString(2)));
            }
        }
        return l;
    }

    public boolean eFeriado(LocalDate d) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM Feriado WHERE data = ?")) {
            ps.setObject(1, d);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Acrescenta um feriado. Recusa se já houver atos agendados/adiados para esse dia
     * (teriam de ser reagendados primeiro; a RIA23 só impede novos agendamentos).
     */
    public void adicionarFeriado(LocalDate data, String descricao) throws SQLException {
        if (data == null) throw new SQLException("Indique a data do feriado.");
        if (descricao == null || descricao.isBlank()) throw new SQLException("Indique a descrição do feriado.");
        try (Connection c = Db.ligar()) {
            try (PreparedStatement ps = c.prepareStatement("""
                    SELECT COUNT(*) FROM AtoMedico
                     WHERE estado IN ('agendado','adiado') AND data_hora >= ? AND data_hora < ?
                    """)) {
                ps.setObject(1, data.atStartOfDay());
                ps.setObject(2, data.plusDays(1).atStartOfDay());
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getInt(1) > 0) throw new SQLException("Há " + rs.getInt(1)
                        + " ato(s) agendado(s) nesse dia. Reagende-os ou cancele-os antes de o marcar como feriado.");
                }
            }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO Feriado (data, descricao) VALUES (?, ?)")) {
                ps.setObject(1, data);
                ps.setString(2, descricao.trim());
                ps.executeUpdate();
            }
        }
    }

    public void removerFeriado(LocalDate data) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement("DELETE FROM Feriado WHERE data = ?")) {
            ps.setObject(1, data);
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------ turnos (4.3)

    /** Turnos de um profissional em todas as clínicas, por dia e hora. */
    public List<Turno> turnosDoProfissional(int idProfissional) throws SQLException {
        return turnos("t.id_profissional = ?", ps -> ps.setInt(1, idProfissional));
    }

    /** Turnos de todos os profissionais numa clínica, por dia, hora e nome. */
    public List<Turno> turnosDaClinica(String localidade) throws SQLException {
        return turnos("t.localidade = ?", ps -> ps.setString(1, localidade));
    }

    private interface Parametros { void aplicar(PreparedStatement ps) throws SQLException; }

    private List<Turno> turnos(String where, Parametros par) throws SQLException {
        String sql = """
            SELECT t.id_profissional, p.nome_clinico, t.localidade, t.dia_semana, t.hora_inicio, t.hora_fim
              FROM Turno t JOIN Profissional p ON p.id_profissional = t.id_profissional
            """ + " WHERE " + where + " ORDER BY " + ORDEM_DIA.replace("dia_semana", "t.dia_semana")
            + ", t.hora_inicio, p.nome_clinico";
        List<Turno> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql)) {
            par.aplicar(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(new Turno(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.getObject(5, LocalTime.class), rs.getObject(6, LocalTime.class)));
            }
        }
        return l;
    }

    /**
     * Novo turno. O profissional tem de estar afeto à clínica (FK → erro 1452).
     * Erros possíveis: RIA4, RIA5, RIA6.
     */
    public void adicionarTurno(int idProfissional, String localidade, String dia,
                               LocalTime inicio, LocalTime fim) throws SQLException {
        validarTurno(dia, inicio, fim);
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement("""
                 INSERT INTO Turno (id_profissional, localidade, dia_semana, hora_inicio, hora_fim) VALUES (?, ?, ?, ?, ?)
                 """)) {
            ps.setInt(1, idProfissional);
            ps.setString(2, localidade);
            ps.setString(3, dia);
            ps.setObject(4, inicio);
            ps.setObject(5, fim);
            ps.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1452)
                throw new SQLException("O profissional não está afeto à clínica de " + localidade
                    + ". Afete-o primeiro.", "23000", 0, e);
            throw e;
        }
    }

    /**
     * Altera um turno (identificado pela chave antiga: profissional, clínica, dia, hora de início).
     * Pode mudar o dia e as horas; a clínica mantém-se. Erros possíveis: RIA4, RIA5, RIA6.
     *
     * Faz-se DELETE + INSERT numa transação em vez de UPDATE: o trigger de update da RIA6 só exclui
     * a própria linha se a hora de início não mudar, por isso mudar 09:00-13:00 para 10:00-13:00
     * dava um falso "sobreposição" com o próprio turno antigo.
     */
    public void alterarTurno(int idProfissional, String localidade, String diaAntigo, LocalTime inicioAntigo,
                             String dia, LocalTime inicio, LocalTime fim) throws SQLException {
        validarTurno(dia, inicio, fim);
        try (Connection c = Db.ligar()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM Turno WHERE id_profissional = ? AND localidade = ? AND dia_semana = ? AND hora_inicio = ?")) {
                    ps.setInt(1, idProfissional);
                    ps.setString(2, localidade);
                    ps.setString(3, diaAntigo);
                    ps.setObject(4, inicioAntigo);
                    if (ps.executeUpdate() == 0)
                        throw new SQLException("O turno não existe (pode ter sido alterado entretanto).");
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO Turno (id_profissional, localidade, dia_semana, hora_inicio, hora_fim) VALUES (?, ?, ?, ?, ?)")) {
                    ps.setInt(1, idProfissional);
                    ps.setString(2, localidade);
                    ps.setString(3, dia);
                    ps.setObject(4, inicio);
                    ps.setObject(5, fim);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void removerTurno(int idProfissional, String localidade, String dia, LocalTime inicio) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(
                 "DELETE FROM Turno WHERE id_profissional = ? AND localidade = ? AND dia_semana = ? AND hora_inicio = ?")) {
            ps.setInt(1, idProfissional);
            ps.setString(2, localidade);
            ps.setString(3, dia);
            ps.setObject(4, inicio);
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------ validação

    private static void validarDia(String dia) throws SQLException {
        if (!DIAS.contains(dia)) throw new SQLException("Dia da semana inválido: " + dia);
    }

    private static void validarTurno(String dia, LocalTime inicio, LocalTime fim) throws SQLException {
        validarDia(dia);
        if (inicio == null || fim == null) throw new SQLException("Indique a hora de início e a de fim do turno.");
        if (!fim.isAfter(inicio)) throw new SQLException("RIA4: a hora de fim tem de ser posterior à de início.");
    }
}
