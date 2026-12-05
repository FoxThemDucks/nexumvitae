package pt.isel.sbd.nexum.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import pt.isel.sbd.nexum.Db;

/**
 * Agendamento de cuidados de saúde (requisitos 1.2, 2.3 e 3.2).
 *
 * As regras de negócio (RIA 7, 9–16, 23, 24) são validadas pelos triggers da BD;
 * quando uma falha, a SQLException traz a mensagem "RIAn: ..." (mostrar com Html.mensagem(e)).
 *
 * Exemplos:
 *   AgendaDao dao = new AgendaDao();
 *   int id = dao.agendar(100000001, "Lisboa", "CONS", 1, null, dataHora, "Dor de cabeça");
 *   dao.cancelar(id, null);                 // rececionista
 *   dao.cancelar(id, u.numSns());           // utente: só pode cancelar os seus
 *   dao.reagendar(id, novaDataHora, null);
 *   List<AgendaDao.Agendamento> chamada = dao.listaChamada(LocalDate.now(), "Lisboa", null);
 *   List<LocalDateTime> livres = dao.horariosLivres("Lisboa", "CONS", 1, dia, 100000001);
 */
public class AgendaDao {

    // ------------------------------------------------------------ records

    /** Um ato médico visto do lado da agenda. */
    public record Agendamento(
            int idAto, LocalDateTime dataHora, String estado, String motivo,
            int numSns, String nomeUtente,
            String localidade, String codigoCategoria, String nomeCategoria,
            int idResponsavel, String nomeResponsavel, Integer idPreferido) {

        /** true se ainda pode ser cancelado ou reagendado (RIA 15). */
        public boolean alteravel() {
            return ("agendado".equals(estado) || "adiado".equals(estado))
                && dataHora.isAfter(LocalDateTime.now());
        }
    }

    public record Categoria(String codigo, String nome) { }

    public record ProfissionalOpcao(int id, String nomeClinico, String categoria) { }

    /** Duração de cada vaga da agenda, em minutos. */
    public static final int DURACAO_VAGA = 30;

    // ------------------------------------------------------------ consultas

    private static final String SELECT = """
        SELECT a.id_ato, a.data_hora, a.estado, a.motivo, a.num_sns, u.nome,
               a.localidade, a.codigo_categoria, c.nome, a.id_responsavel, p.nome_clinico, a.id_preferido
          FROM AtoMedico a
          JOIN Utente           u ON u.num_sns         = a.num_sns
          JOIN CategoriaCuidado c ON c.codigo          = a.codigo_categoria
          JOIN Profissional     p ON p.id_profissional = a.id_responsavel
        """;

    /** Ato com este id, ou null. */
    public Agendamento obter(int idAto) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(SELECT + " WHERE a.id_ato = ?")) {
            ps.setInt(1, idAto);
            List<Agendamento> l = lista(ps);
            return l.isEmpty() ? null : l.get(0);
        }
    }

    /** Agendamentos ativos (agendado/adiado) de um utente, do mais próximo para o mais distante. */
    public List<Agendamento> ativosDoUtente(int numSns) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(SELECT
                 + " WHERE a.num_sns = ? AND a.estado IN ('agendado','adiado') ORDER BY a.data_hora")) {
            ps.setInt(1, numSns);
            return lista(ps);
        }
    }

    /** Todos os atos de um utente (qualquer estado), do mais recente para o mais antigo. */
    public List<Agendamento> historicoDoUtente(int numSns) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(SELECT
                 + " WHERE a.num_sns = ? ORDER BY a.data_hora DESC")) {
            ps.setInt(1, numSns);
            return lista(ps);
        }
    }

    /**
     * Lista de chamada (2.3): utentes com agendamento (agendado/adiado) num dia, por ordem de hora.
     * localidade e idResponsavel são filtros opcionais (null = todos).
     */
    public List<Agendamento> listaChamada(LocalDate dia, String localidade, Integer idResponsavel)
            throws SQLException {
        return listaChamada(dia.atStartOfDay(), dia.plusDays(1).atStartOfDay(), localidade, idResponsavel);
    }

    /** Lista de chamada num intervalo [inicio, fim[ (ex.: uma data-hora concreta: inicio = dh, fim = dh + 1 min). */
    public List<Agendamento> listaChamada(LocalDateTime inicio, LocalDateTime fim,
                                          String localidade, Integer idResponsavel) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT)
            .append(" WHERE a.estado IN ('agendado','adiado') AND a.data_hora >= ? AND a.data_hora < ?");
        if (localidade != null) sql.append(" AND a.localidade = ?");
        if (idResponsavel != null) sql.append(" AND a.id_responsavel = ?");
        sql.append(" ORDER BY a.data_hora, u.nome");
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            int i = 1;
            ps.setObject(i++, inicio);
            ps.setObject(i++, fim);
            if (localidade != null) ps.setString(i++, localidade);
            if (idResponsavel != null) ps.setInt(i, idResponsavel);
            return lista(ps);
        }
    }

    // ------------------------------------------------------------ opções para formulários

    public List<Categoria> categorias() throws SQLException {
        List<Categoria> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement("SELECT codigo, nome FROM CategoriaCuidado ORDER BY nome");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) l.add(new Categoria(rs.getString(1), rs.getString(2)));
        }
        return l;
    }

    public List<String> clinicas() throws SQLException {
        List<String> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement("SELECT localidade FROM Clinica ORDER BY localidade");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) l.add(rs.getString(1));
        }
        return l;
    }

    /**
     * Profissionais que podem ser responsáveis por um cuidado numa clínica:
     * ativos, afetos à clínica (RIA 7) e com a categoria profissional certa (RIA 11).
     */
    public List<ProfissionalOpcao> profissionaisElegiveis(String localidade, String codigoCategoria)
            throws SQLException {
        String sql = """
            SELECT p.id_profissional, p.nome_clinico, p.categoria
              FROM Profissional p
              JOIN Afetacao af ON af.id_profissional = p.id_profissional
             WHERE af.localidade = ?
               AND p.estado = 'Ativo'
               AND p.categoria = CASE ?
                     WHEN 'CONS' THEN 'Médico' WHEN 'CIR' THEN 'Médico' WHEN 'MED' THEN 'Médico'
                     WHEN 'ECD'  THEN 'Técnico Superior de Diagnóstico e Terapêutica'
                     WHEN 'ENF'  THEN 'Enfermeiro'
                     WHEN 'REA'  THEN 'Fisioterapeuta'
                     WHEN 'PSI'  THEN 'Psicólogo'
                   END
             ORDER BY p.nome_clinico
            """;
        List<ProfissionalOpcao> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, localidade);
            ps.setString(2, codigoCategoria);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(new ProfissionalOpcao(rs.getInt(1), rs.getString(2), rs.getString(3)));
            }
        }
        return l;
    }

    /**
     * Vagas livres de 30 minutos num dia (melhoria: sugestão de horários ao agendar).
     * Uma vaga é válida se: não é fim de semana nem feriado; a clínica oferece a categoria nesse dia
     * e está aberta; está dentro de um turno do profissional nessa clínica; é futura; o profissional
     * e o utente (se indicado) não têm outro ato ativo a essa hora.
     */
    public List<LocalDateTime> horariosLivres(String localidade, String codigoCategoria,
                                              int idResponsavel, LocalDate dia, Integer numSns)
            throws SQLException {
        List<LocalDateTime> livres = new ArrayList<>();
        String diaSemana = diaSemana(dia.getDayOfWeek());
        if (diaSemana == null) return livres;                         // fim de semana

        try (Connection c = Db.ligar()) {
            // feriado?
            try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM Feriado WHERE data = ?")) {
                ps.setObject(1, dia);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return livres;
                }
            }
            // horário da clínica nesse dia, se oferecer a categoria
            LocalTime abre, fecha;
            try (PreparedStatement ps = c.prepareStatement("""
                    SELECT h.hora_abertura, h.hora_fecho
                      FROM HorarioClinica h
                      JOIN HorarioClinica_CategoriaCuidado hc
                        ON hc.localidade = h.localidade AND hc.dia_semana = h.dia_semana
                     WHERE h.localidade = ? AND h.dia_semana = ? AND hc.codigo = ?
                    """)) {
                ps.setString(1, localidade);
                ps.setString(2, diaSemana);
                ps.setString(3, codigoCategoria);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return livres;
                    abre = rs.getObject(1, LocalTime.class);
                    fecha = rs.getObject(2, LocalTime.class);
                }
            }
            // horas já ocupadas (profissional e, se indicado, utente)
            Set<LocalDateTime> ocupadas = new HashSet<>();
            String sqlOcupadas = "SELECT data_hora FROM AtoMedico WHERE estado IN ('agendado','adiado')"
                + " AND data_hora >= ? AND data_hora < ? AND (id_responsavel = ?"
                + (numSns != null ? " OR num_sns = ?" : "") + ")";
            try (PreparedStatement ps = c.prepareStatement(sqlOcupadas)) {
                ps.setObject(1, dia.atStartOfDay());
                ps.setObject(2, dia.plusDays(1).atStartOfDay());
                ps.setInt(3, idResponsavel);
                if (numSns != null) ps.setInt(4, numSns);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) ocupadas.add(rs.getObject(1, LocalDateTime.class));
                }
            }
            // percorrer os turnos do profissional
            LocalDateTime agora = LocalDateTime.now();
            try (PreparedStatement ps = c.prepareStatement("""
                    SELECT hora_inicio, hora_fim FROM Turno
                     WHERE id_profissional = ? AND localidade = ? AND dia_semana = ?
                     ORDER BY hora_inicio
                    """)) {
                ps.setInt(1, idResponsavel);
                ps.setString(2, localidade);
                ps.setString(3, diaSemana);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        LocalTime t = rs.getObject(1, LocalTime.class);
                        LocalTime fim = rs.getObject(2, LocalTime.class);
                        while (t.isBefore(fim)) {
                            LocalDateTime vaga = dia.atTime(t);
                            if (!t.isBefore(abre) && t.isBefore(fecha)
                                    && vaga.isAfter(agora) && !ocupadas.contains(vaga)) {
                                livres.add(vaga);
                            }
                            LocalTime seguinte = t.plusMinutes(DURACAO_VAGA);
                            if (seguinte.isBefore(t)) break;                  // passou da meia-noite
                            t = seguinte;
                        }
                    }
                }
            }
        }
        return livres;
    }

    // ------------------------------------------------------------ alterações (1.2 / 3.2)

    /**
     * Agenda um cuidado de saúde e devolve o id do ato criado.
     * Além das regras da BD, verifica que o profissional não tem outro ato ativo à mesma hora.
     */
    public int agendar(int numSns, String localidade, String codigoCategoria, int idResponsavel,
                       Integer idPreferido, LocalDateTime dataHora, String motivo) throws SQLException {
        try (Connection c = Db.ligar()) {
            verificarProfissionalLivre(c, idResponsavel, dataHora, null);
            return inserir(c, numSns, localidade, codigoCategoria, idResponsavel, idPreferido, dataHora, motivo);
        }
    }

    /**
     * Cancela um agendamento. Se numSnsDono não for null (perfil utente), só cancela se o ato for desse utente.
     * A BD garante que só se cancelam atos agendados/adiados que ainda não ocorreram (RIA 15).
     */
    public void cancelar(int idAto, Integer numSnsDono) throws SQLException {
        String sql = "UPDATE AtoMedico SET estado = 'cancelado' WHERE id_ato = ? AND estado IN ('agendado','adiado')"
                   + (numSnsDono != null ? " AND num_sns = ?" : "");
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idAto);
            if (numSnsDono != null) ps.setInt(2, numSnsDono);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Não existe um agendamento ativo com esse número que possa ser cancelado.");
            }
        }
    }

    /**
     * Reagenda um ato para outra data/hora e devolve o id do ato que fica ativo.
     *  - Nova data posterior à atual: o ato passa a 'adiado' com a nova data (o mesmo id).
     *  - Nova data anterior: a RIA 15 não permite adiar "para trás", por isso, numa só transação,
     *    o ato atual é cancelado e é criado um novo agendamento igual com a nova data (id novo).
     * Se numSnsDono não for null (perfil utente), só reagenda atos desse utente.
     */
    public int reagendar(int idAto, LocalDateTime novaDataHora, Integer numSnsDono) throws SQLException {
        Agendamento a = obter(idAto);
        if (a == null || (numSnsDono != null && a.numSns() != numSnsDono)) {
            throw new SQLException("Não existe um agendamento com esse número.");
        }
        if (!a.alteravel()) {
            throw new SQLException("RIA15: só se podem reagendar atos agendados/adiados que ainda não ocorreram.");
        }
        try (Connection c = Db.ligar()) {
            c.setAutoCommit(false);
            try {
                verificarProfissionalLivre(c, a.idResponsavel(), novaDataHora, idAto);
                int resultado;
                if (novaDataHora.isAfter(a.dataHora())) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE AtoMedico SET estado = 'adiado', data_hora = ? WHERE id_ato = ?")) {
                        ps.setObject(1, novaDataHora);
                        ps.setInt(2, idAto);
                        ps.executeUpdate();
                    }
                    resultado = idAto;
                } else {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE AtoMedico SET estado = 'cancelado' WHERE id_ato = ?")) {
                        ps.setInt(1, idAto);
                        ps.executeUpdate();
                    }
                    resultado = inserir(c, a.numSns(), a.localidade(), a.codigoCategoria(),
                                        a.idResponsavel(), a.idPreferido(), novaDataHora, a.motivo());
                }
                c.commit();
                return resultado;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    // ------------------------------------------------------------ auxiliares

    private static int inserir(Connection c, int numSns, String localidade, String codigoCategoria,
                               int idResponsavel, Integer idPreferido, LocalDateTime dataHora,
                               String motivo) throws SQLException {
        String sql = """
            INSERT INTO AtoMedico (data_hora, estado, motivo, num_sns, localidade,
                                   codigo_categoria, id_responsavel, id_preferido)
            VALUES (?, 'agendado', ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setObject(1, dataHora);
            if (motivo == null || motivo.isBlank()) ps.setNull(2, Types.VARCHAR); else ps.setString(2, motivo.trim());
            ps.setInt(3, numSns);
            ps.setString(4, localidade);
            ps.setString(5, codigoCategoria);
            ps.setInt(6, idResponsavel);
            if (idPreferido == null) ps.setNull(7, Types.INTEGER); else ps.setInt(7, idPreferido);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                k.next();
                return k.getInt(1);
            }
        }
    }

    /** O mesmo profissional não pode ter dois atos ativos à mesma hora. */
    private static void verificarProfissionalLivre(Connection c, int idResponsavel, LocalDateTime dataHora,
                                                   Integer excetoAto) throws SQLException {
        String sql = "SELECT 1 FROM AtoMedico WHERE id_responsavel = ? AND data_hora = ?"
                   + " AND estado IN ('agendado','adiado')" + (excetoAto != null ? " AND id_ato <> ?" : "");
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idResponsavel);
            ps.setObject(2, dataHora);
            if (excetoAto != null) ps.setInt(3, excetoAto);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) throw new SQLException("O profissional já tem um ato marcado a essa hora.");
            }
        }
    }

    /** Nome do dia útil usado na BD ('segunda' ... 'sexta'), ou null ao fim de semana. */
    public static String diaSemana(DayOfWeek d) {
        return switch (d) {
            case MONDAY -> "segunda";
            case TUESDAY -> "terça";
            case WEDNESDAY -> "quarta";
            case THURSDAY -> "quinta";
            case FRIDAY -> "sexta";
            default -> null;
        };
    }

    private static List<Agendamento> lista(PreparedStatement ps) throws SQLException {
        List<Agendamento> l = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                l.add(new Agendamento(
                    rs.getInt(1), rs.getObject(2, LocalDateTime.class), rs.getString(3), rs.getString(4),
                    rs.getInt(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9),
                    rs.getInt(10), rs.getString(11), rs.getObject(12, Integer.class)));
            }
        }
        return l;
    }
}
