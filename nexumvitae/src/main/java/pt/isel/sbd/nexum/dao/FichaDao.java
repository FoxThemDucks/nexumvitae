package pt.isel.sbd.nexum;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Funções de apoio às páginas JSP:
 *  - escape de HTML (proteção contra XSS);
 *  - formatação de datas, horas e números no formato português;
 *  - leitura de datas vindas de formulários;
 *  - mensagens de erro legíveis a partir de SQLException.
 *
 * Exemplo num JSP:
 *   <td><%= Html.esc(u.nome()) %></td>
 *   <td><%= Html.data(u.dataNascimento()) %></td>
 */
public final class Html {

    private static final DateTimeFormatter DATA      = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter HORA      = DateTimeFormatter.ofPattern("HH:mm");
    /** Formato usado por <input type="datetime-local">. */
    private static final DateTimeFormatter INPUT_DH  = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private Html() { }

    // ------------------------------------------------------------ escape

    /**
     * Escapa texto para ser escrito em HTML (conteúdo ou valor de atributo).
     * Usar SEMPRE em dados vindos da base de dados ou do utilizador.
     */
    public static String esc(Object o) {
        if (o == null) return "";
        String s = o.toString();
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&'  -> sb.append("&amp;");
                case '<'  -> sb.append("&lt;");
                case '>'  -> sb.append("&gt;");
                case '"'  -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default   -> sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Escapa texto para uma string JSON (sem as aspas exteriores). Útil para o autocomplete. */
    public static String json(Object o) {
        if (o == null) return "";
        String s = o.toString();
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"'  -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '<'  -> sb.append("\\u003c");   // evita fechar um <script> por engano
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.toString();
    }

    // ------------------------------------------------------------ formatação

    /** 05/12/2026 */
    public static String data(LocalDate d)          { return d == null ? "" : d.format(DATA); }
    /** 05/12/2026 14:30 */
    public static String dataHora(LocalDateTime dh) { return dh == null ? "" : dh.format(DATA_HORA); }
    /** 14:30 */
    public static String hora(LocalTime h)          { return h == null ? "" : h.format(HORA); }

    /** Valor para <input type="date"> (yyyy-MM-dd). */
    public static String inputData(LocalDate d)          { return d == null ? "" : d.toString(); }
    /** Valor para <input type="datetime-local"> (yyyy-MM-ddTHH:mm). */
    public static String inputDataHora(LocalDateTime dh) { return dh == null ? "" : dh.format(INPUT_DH); }
    /** Valor para <input type="time"> (HH:mm). */
    public static String inputHora(LocalTime h)          { return h == null ? "" : h.format(HORA); }

    /** Número com casas decimais e vírgula: num(78.5, 1) → "78,5". */
    public static String num(BigDecimal n, int casas) {
        return n == null ? "" : n.setScale(casas, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    public static String num(double n, int casas) {
        return num(BigDecimal.valueOf(n), casas);
    }

    // ------------------------------------------------------------ formulários

    /** "selected" se a condição for verdadeira (para <option>). */
    public static String sel(boolean b) { return b ? "selected" : ""; }

    /** "checked" se a condição for verdadeira (para checkbox e radio). */
    public static String chk(boolean b) { return b ? "checked" : ""; }

    /** Texto nulo ou só com espaços passa a null; caso contrário, sem espaços nas pontas. */
    public static String vazioNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** Lê "yyyy-MM-dd" (de <input type="date">); devolve null se vazio ou inválido. */
    public static LocalDate lerData(String s) {
        s = vazioNull(s);
        if (s == null) return null;
        try {
            return LocalDate.parse(s);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Lê "yyyy-MM-ddTHH:mm" (de <input type="datetime-local">); devolve null se vazio ou inválido. */
    public static LocalDateTime lerDataHora(String s) {
        s = vazioNull(s);
        if (s == null) return null;
        try {
            return LocalDateTime.parse(s);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Lê "HH:mm" (de <input type="time">); devolve null se vazio ou inválido. */
    public static LocalTime lerHora(String s) {
        s = vazioNull(s);
        if (s == null) return null;
        try {
            return LocalTime.parse(s);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Lê um inteiro; devolve null se vazio ou inválido. */
    public static Integer lerInt(String s) {
        s = vazioNull(s);
        if (s == null) return null;
        try {
            return Integer.valueOf(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Lê um decimal aceitando vírgula ou ponto ("78,5" ou "78.5"); devolve null se vazio ou inválido. */
    public static BigDecimal lerDecimal(String s) {
        s = vazioNull(s);
        if (s == null) return null;
        try {
            return new BigDecimal(s.replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ------------------------------------------------------------ erros

    /**
     * Mensagem legível para o utilizador a partir de uma SQLException.
     * Os triggers usam SQLSTATE 45000 com mensagens "RIAn: ...", que são mostradas tal como estão.
     */
    public static String mensagem(SQLException e) {
        String estado = e.getSQLState();
        if ("45000".equals(estado)) return e.getMessage();
        // erros lançados pelos próprios DAO (sem código do MySQL): a mensagem já é para o utilizador
        if (e.getErrorCode() == 0 && (estado == null || !estado.startsWith("08"))) return e.getMessage();
        return switch (e.getErrorCode()) {
            case 1062       -> "Já existe um registo com esse identificador (valor repetido).";
            case 1451       -> "Não é possível apagar: existem registos que dependem deste.";
            case 1452       -> "Referência inválida: o registo associado não existe.";
            case 3819       -> "Dados inválidos (restrição de integridade violada): " + e.getMessage();
            case 1406       -> "Um dos valores é demasiado comprido para o campo.";
            case 1048       -> "Falta preencher um campo obrigatório.";
            case 1044, 1045 -> "Sem acesso à base de dados (verifique WEB-INF/db_config.properties).";
            case 0          -> "Não foi possível ligar à base de dados: " + e.getMessage();
            default         -> "Erro na base de dados (" + e.getErrorCode() + "): " + e.getMessage();
        };
    }
}
