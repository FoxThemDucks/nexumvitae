package pt.isel.sbd.nexum.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import pt.isel.sbd.nexum.Db;
import pt.isel.sbd.nexum.Idade;

/**
 * Listagens só de leitura: 2.5 (profissional) e 4.6 – 4.10 (gerente).
 *
 * Os períodos ("semana passada", "próxima semana", "último trimestre") são calculados em Java
 * e passados como parâmetros, para a página poder mostrar exatamente que datas foram usadas.
 *
 * Exemplo (gerente/relatorios.jsp):
 *   RelatorioDao r = new RelatorioDao();
 *   for (RelatorioDao.Medicamento m : r.topMedicamentosSemanaPassada()) { ... m.nome() ... m.prescricoes() ... }
 *   Html.data(RelatorioDao.semanaPassada()[0]) + " a " + Html.data(RelatorioDao.semanaPassada()[1])
 */
public class RelatorioDao {

    // ------------------------------------------------------------ records

    /** 2.5 */
    public record Medicamento(int posicao, int idMedicamento, String nome, int prescricoes) { }

    /** 4.6: utente que viveu (ou já vive) mais do que a expetativa de vida do seu género. */
    public record UtenteLongevo(int numSns, String nome, String genero, LocalDate dataNascimento,
                                LocalDate dataFalecimento, BigDecimal expetativa) {
        public Idade idade()       { return Idade.de(dataNascimento, dataFalecimento); }
        public boolean falecido()  { return dataFalecimento != null; }
        /** Anos acima da expetativa (ex.: 92,3 - 84,0 = 8,3). */
        public double anosAcima() {
            return Math.round((idade().dias() / 365.2425 - expetativa.doubleValue()) * 10) / 10.0;
        }
    }

    /** 4.7: utente com o último IMC registado ≥ 25. */
    public record UtentePeso(int numSns, String nome, LocalDate dataNascimento, LocalDateTime dataMedicao,
                             BigDecimal peso, BigDecimal altura, BigDecimal imc) {
        public String classe() { return classeImc(imc); }
    }

    /** 4.7: um grupo (classe de peso da OMS) com os seus utentes. */
    public record GrupoPeso(String classe, List<UtentePeso> utentes) { }

    /** 4.8 */
    public record UtenteCancelamentos(int posicao, int numSns, String nome, int cancelados,
                                      LocalDateTime ultimoCancelado) { }

    /** 4.9 e 4.10: uma categoria de cuidado com um valor (quantidade ou média). */
    public record PorCuidado(String codigo, String nome, int quantidade, BigDecimal media, int dias) { }

    // ------------------------------------------------------------ períodos

    /** [segunda, domingo] da semana passada. */
    public static LocalDate[] semanaPassada() {
        LocalDate seg = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(1);
        return new LocalDate[] { seg, seg.plusDays(6) };
    }

    /** [segunda, domingo] da próxima semana. */
    public static LocalDate[] proximaSemana() {
        LocalDate seg = LocalDate.now().with(DayOfWeek.MONDAY).plusWeeks(1);
        return new LocalDate[] { seg, seg.plusDays(6) };
    }

    /** [hoje - 3 meses, hoje]. */
    public static LocalDate[] ultimoTrimestre() {
        LocalDate hoje = LocalDate.now();
        return new LocalDate[] { hoje.minusMonths(3), hoje };
    }

    // ------------------------------------------------------------ 2.5

    /**
     * Os 3 medicamentos com mais prescrições em atos realizados na semana passada (segunda a domingo).
     * Empates na 3.ª posição entram todos (RANK), por isso a lista pode ter mais de 3 linhas.
     */
    public List<Medicamento> topMedicamentosSemanaPassada() throws SQLException {
        LocalDate[] s = semanaPassada();
        String sql = """
            SELECT posicao, id_medicamento, nome, n FROM (
                SELECT m.id_medicamento, m.nome, COUNT(*) AS n,
                       RANK() OVER (ORDER BY COUNT(*) DESC) AS posicao
                  FROM Prescricao p
                  JOIN AtoMedico   a ON a.id_ato = p.id_ato
                  JOIN Medicamento m ON m.id_medicamento = p.id_medicamento
                 WHERE a.estado = 'realizado' AND a.data_hora >= ? AND a.data_hora < ?
                 GROUP BY m.id_medicamento, m.nome
            ) t
             WHERE posicao <= 3
             ORDER BY posicao, nome
            """;
        List<Medicamento> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, s[0].atStartOfDay());
            ps.setObject(2, s[1].plusDays(1).atStartOfDay());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(new Medicamento(rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getInt(4)));
            }
        }
        return l;
    }

    // ------------------------------------------------------------ 4.6

    /**
     * Utentes cuja idade (até hoje, ou até à data de falecimento) ultrapassa a expetativa de vida
     * do seu género (tabela ExpetativaVida), ordenados por idade, do mais velho para o mais novo.
     * A expetativa é convertida em meses (78,7 anos = 944 meses) para comparar com precisão.
     */
    public List<UtenteLongevo> acimaExpetativaVida() throws SQLException {
        String sql = """
            SELECT u.num_sns, u.nome, u.genero, u.data_nascimento, u.data_falecimento, e.anos
              FROM Utente u
              JOIN ExpetativaVida e ON e.genero = u.genero
             WHERE u.data_nascimento + INTERVAL ROUND(e.anos * 12) MONTH
                   < COALESCE(u.data_falecimento, CURDATE())
             ORDER BY DATEDIFF(COALESCE(u.data_falecimento, CURDATE()), u.data_nascimento) DESC, u.nome
            """;
        List<UtenteLongevo> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) l.add(new UtenteLongevo(rs.getInt(1), rs.getString(2), rs.getString(3),
                    rs.getObject(4, LocalDate.class), rs.getObject(5, LocalDate.class), rs.getBigDecimal(6)));
        }
        return l;
    }

    // ------------------------------------------------------------ 4.7

    /**
     * Utentes vivos e adultos (≥ 18 anos) cujo IMC mais recente (vista vw_imc_atual) é ≥ 25,
     * agrupados pela classe de peso da OMS (pré-obesidade, obesidade grau I, II, III),
     * da classe mais grave para a menos grave; dentro de cada grupo, por IMC decrescente.
     * Nas crianças a OMS não usa estas classes (usa percentis), por isso ficam de fora.
     */
    public List<GrupoPeso> excessoPeso() throws SQLException {
        String sql = """
            SELECT v.num_sns, v.nome, u.data_nascimento, v.data_hora, v.peso, v.altura, v.imc
              FROM vw_imc_atual v
              JOIN Utente u ON u.num_sns = v.num_sns
             WHERE v.imc >= 25
               AND u.data_falecimento IS NULL
               AND u.data_nascimento <= CURDATE() - INTERVAL 18 YEAR
             ORDER BY v.imc DESC, v.nome
            """;
        Map<String, List<UtentePeso>> grupos = new LinkedHashMap<>();
        for (String g : List.of("obesidade grau III", "obesidade grau II", "obesidade grau I", "pré-obesidade"))
            grupos.put(g, new ArrayList<>());
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                UtentePeso u = new UtentePeso(rs.getInt(1), rs.getString(2), rs.getObject(3, LocalDate.class),
                        rs.getObject(4, LocalDateTime.class), rs.getBigDecimal(5), rs.getBigDecimal(6),
                        rs.getBigDecimal(7));
                grupos.get(u.classe()).add(u);
            }
        }
        List<GrupoPeso> l = new ArrayList<>();
        grupos.forEach((classe, us) -> { if (!us.isEmpty()) l.add(new GrupoPeso(classe, List.copyOf(us))); });
        return l;
    }

    /** Classificação do IMC de adultos segundo a OMS. */
    public static String classeImc(BigDecimal imc) {
        if (imc == null) return "";
        double v = imc.doubleValue();
        if (v < 18.5) return "baixo peso";
        if (v < 25)   return "peso normal";
        if (v < 30)   return "pré-obesidade";
        if (v < 35)   return "obesidade grau I";
        if (v < 40)   return "obesidade grau II";
        return "obesidade grau III";
    }

    // ------------------------------------------------------------ 4.8

    /**
     * Utentes com agendamentos cancelados no último trimestre (atos cancelados com data entre
     * hoje - 3 meses e hoje), do que tem mais cancelamentos para o que tem menos.
     * posicao = 1 marca o(s) utente(s) com mais cancelamentos.
     */
    public List<UtenteCancelamentos> cancelamentosUltimoTrimestre() throws SQLException {
        LocalDate[] t = ultimoTrimestre();
        String sql = """
            SELECT RANK() OVER (ORDER BY COUNT(*) DESC) AS posicao,
                   u.num_sns, u.nome, COUNT(*) AS n, MAX(a.data_hora)
              FROM AtoMedico a
              JOIN Utente u ON u.num_sns = a.num_sns
             WHERE a.estado = 'cancelado' AND a.data_hora >= ? AND a.data_hora < ?
             GROUP BY u.num_sns, u.nome
             ORDER BY n DESC, u.nome
            """;
        List<UtenteCancelamentos> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, t[0].atStartOfDay());
            ps.setObject(2, t[1].plusDays(1).atStartOfDay());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(new UtenteCancelamentos(rs.getInt(1), rs.getInt(2), rs.getString(3),
                        rs.getInt(4), rs.getObject(5, LocalDateTime.class)));
            }
        }
        return l;
    }

    // ------------------------------------------------------------ 4.9

    /**
     * Por categoria de cuidado, quantos atos estão agendados (ou adiados) para a próxima semana.
     * Aparecem todas as categorias, mesmo com 0. localidade = null para todas as clínicas.
     */
    public List<PorCuidado> agendamentosProximaSemana(String localidade) throws SQLException {
        LocalDate[] s = proximaSemana();
        String sql = """
            SELECT cc.codigo, cc.nome, COUNT(a.id_ato) AS n
              FROM CategoriaCuidado cc
              LEFT JOIN AtoMedico a
                     ON a.codigo_categoria = cc.codigo
                    AND a.estado IN ('agendado', 'adiado')
                    AND a.data_hora >= ? AND a.data_hora < ?
                    AND (? IS NULL OR a.localidade = ?)
             GROUP BY cc.codigo, cc.nome
             ORDER BY n DESC, cc.nome
            """;
        List<PorCuidado> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, s[0].atStartOfDay());
            ps.setObject(2, s[1].plusDays(1).atStartOfDay());
            ps.setString(3, localidade);
            ps.setString(4, localidade);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(new PorCuidado(rs.getString(1), rs.getString(2), rs.getInt(3), null, 0));
            }
        }
        return l;
    }

    // ------------------------------------------------------------ 4.10

    /**
     * Top 5 das categorias de cuidado com menor média de utentes por dia de atividade.
     * Para cada categoria: em cada dia com atos realizados conta-se o número de utentes distintos,
     * e faz-se a média desses dias. Categorias sem nenhum ato realizado têm média 0 (e dias = 0),
     * por isso aparecem primeiro. quantidade = total de utentes distintos atendidos.
     */
    public List<PorCuidado> top5MenorMediaUtentes() throws SQLException {
        String sql = """
            SELECT cc.codigo, cc.nome,
                   (SELECT COUNT(DISTINCT a.num_sns) FROM AtoMedico a
                     WHERE a.codigo_categoria = cc.codigo AND a.estado = 'realizado') AS utentes,
                   COALESCE(ROUND(AVG(d.utentes), 2), 0) AS media,
                   COUNT(d.dia) AS dias
              FROM CategoriaCuidado cc
              LEFT JOIN (
                    SELECT codigo_categoria, DATE(data_hora) AS dia, COUNT(DISTINCT num_sns) AS utentes
                      FROM AtoMedico
                     WHERE estado = 'realizado'
                     GROUP BY codigo_categoria, DATE(data_hora)
                   ) d ON d.codigo_categoria = cc.codigo
             GROUP BY cc.codigo, cc.nome
             ORDER BY media ASC, utentes ASC, cc.nome
             LIMIT 5
            """;
        List<PorCuidado> l = new ArrayList<>();
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) l.add(new PorCuidado(rs.getString(1), rs.getString(2), rs.getInt(3),
                    rs.getBigDecimal(4), rs.getInt(5)));
        }
        return l;
    }
}
