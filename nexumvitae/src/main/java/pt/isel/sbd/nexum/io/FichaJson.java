package pt.isel.sbd.nexum.io;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import pt.isel.sbd.nexum.dao.FichaDao.Ficha;

/**
 * Exportar / importar a ficha clínica em JSON (4.4 / 4.5).
 *
 * O JDK não tem JSON, e o enunciado pede para não usar bibliotecas além do necessário,
 * por isso o escritor e o leitor (RFC 8259) estão aqui, em poucas linhas.
 * Os campos são os do FichaMapa (iguais aos do XML).
 *
 * Exemplo:
 *   String json = FichaJson.escrever(new FichaDao().ficha(numSns));     // exportar
 *   FichaDao.Ficha f = FichaJson.ler(textoDoFicheiro);                   // importar (valida)
 *   FichaDao.Importacao r = new FichaDao().importar(f);
 */
public final class FichaJson {

    private FichaJson() { }

    public static final String TIPO_MIME = "application/json";

    /** JSON indentado com 2 espaços. */
    public static String escrever(Ficha f) {
        StringBuilder sb = new StringBuilder();
        valor(sb, FichaMapa.paraMapa(f), 0);
        return sb.append('\n').toString();
    }

    /**
     * Lê e valida um documento JSON.
     * @throws IllegalArgumentException com mensagem para o utilizador se o JSON for inválido.
     */
    @SuppressWarnings("unchecked")
    public static Ficha ler(String json) {
        if (json == null || json.isBlank()) throw new IllegalArgumentException("O ficheiro está vazio.");
        Object raiz = new Leitor(json).documento();
        if (!(raiz instanceof Map)) throw new IllegalArgumentException("O JSON tem de ser um objeto { ... }.");
        return FichaMapa.deMapa((Map<String, Object>) raiz);
    }

    // ------------------------------------------------------------ escrita

    private static void valor(StringBuilder sb, Object v, int nivel) {
        if (v == null) sb.append("null");
        else if (v instanceof String s) texto(sb, s);
        else if (v instanceof BigDecimal b) sb.append(b.toPlainString());
        else if (v instanceof Number || v instanceof Boolean) sb.append(v);
        else if (v instanceof Map<?, ?> m) {
            if (m.isEmpty()) { sb.append("{}"); return; }
            sb.append("{\n");
            int i = 0;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                indentar(sb, nivel + 1);
                texto(sb, e.getKey().toString());
                sb.append(": ");
                valor(sb, e.getValue(), nivel + 1);
                sb.append(++i < m.size() ? ",\n" : "\n");
            }
            indentar(sb, nivel);
            sb.append('}');
        } else if (v instanceof List<?> l) {
            if (l.isEmpty()) { sb.append("[]"); return; }
            sb.append("[\n");
            for (int i = 0; i < l.size(); i++) {
                indentar(sb, nivel + 1);
                valor(sb, l.get(i), nivel + 1);
                sb.append(i + 1 < l.size() ? ",\n" : "\n");
            }
            indentar(sb, nivel);
            sb.append(']');
        } else texto(sb, v.toString());
    }

    private static void indentar(StringBuilder sb, int nivel) {
        sb.append("  ".repeat(nivel));
    }

    private static void texto(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"'  -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        sb.append('"');
    }

    // ------------------------------------------------------------ leitura

    /** Leitor recursivo: objeto → LinkedHashMap, array → ArrayList, número → BigDecimal. */
    private static final class Leitor {
        private static final int PROFUNDIDADE_MAX = 50;
        private final String s;
        private int i;
        private int profundidade;

        Leitor(String s) {
            this.s = s.startsWith("﻿") ? s.substring(1) : s;   // ignora o BOM do UTF-8
        }

        Object documento() {
            Object v = valor();
            espacos();
            if (i < s.length()) throw erro("conteúdo a mais depois do fim do documento");
            return v;
        }

        private Object valor() {
            espacos();
            if (i >= s.length()) throw erro("fim inesperado");
            char c = s.charAt(i);
            return switch (c) {
                case '{' -> objeto();
                case '[' -> lista();
                case '"' -> texto();
                case 't' -> palavra("true", Boolean.TRUE);
                case 'f' -> palavra("false", Boolean.FALSE);
                case 'n' -> palavra("null", null);
                default -> {
                    if (c == '-' || (c >= '0' && c <= '9')) yield numero();
                    throw erro("carácter inesperado '" + c + "'");
                }
            };
        }

        private Map<String, Object> objeto() {
            entrar();
            Map<String, Object> m = new LinkedHashMap<>();
            i++;   // {
            espacos();
            if (proximo('}')) { profundidade--; return m; }
            do {
                espacos();
                if (i >= s.length() || s.charAt(i) != '"') throw erro("era esperado o nome de um campo entre aspas");
                String k = texto();
                espacos();
                if (!proximo(':')) throw erro("era esperado ':' depois de \"" + k + "\"");
                if (m.containsKey(k)) throw erro("campo repetido \"" + k + "\"");
                m.put(k, valor());
                espacos();
            } while (proximo(','));
            if (!proximo('}')) throw erro("era esperado ',' ou '}'");
            profundidade--;
            return m;
        }

        private List<Object> lista() {
            entrar();
            List<Object> l = new ArrayList<>();
            i++;   // [
            espacos();
            if (proximo(']')) { profundidade--; return l; }
            do {
                l.add(valor());
                espacos();
            } while (proximo(','));
            if (!proximo(']')) throw erro("era esperado ',' ou ']'");
            profundidade--;
            return l;
        }

        private String texto() {
            i++;   // "
            StringBuilder sb = new StringBuilder();
            while (true) {
                if (i >= s.length()) throw erro("texto sem aspas de fecho");
                char c = s.charAt(i++);
                if (c == '"') return sb.toString();
                if (c < 0x20) throw erro("carácter de controlo dentro de um texto");
                if (c != '\\') { sb.append(c); continue; }
                if (i >= s.length()) throw erro("texto sem aspas de fecho");
                char e = s.charAt(i++);
                switch (e) {
                    case '"', '\\', '/' -> sb.append(e);
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> {
                        if (i + 4 > s.length()) throw erro("\\u incompleto");
                        try {
                            sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                        } catch (NumberFormatException x) {
                            throw erro("\\u inválido");
                        }
                        i += 4;
                    }
                    default -> throw erro("escape inválido \\" + e);
                }
            }
        }

        private BigDecimal numero() {
            int ini = i;
            if (s.charAt(i) == '-') i++;
            while (i < s.length() && "0123456789.eE+-".indexOf(s.charAt(i)) >= 0) i++;
            try {
                return new BigDecimal(s.substring(ini, i));
            } catch (NumberFormatException e) {
                throw erro("número inválido " + s.substring(ini, i));
            }
        }

        private Object palavra(String p, Object v) {
            if (!s.startsWith(p, i)) throw erro("valor inválido");
            i += p.length();
            return v;
        }

        private void entrar() {
            if (++profundidade > PROFUNDIDADE_MAX) throw erro("demasiados níveis encaixados");
        }

        private boolean proximo(char c) {
            if (i < s.length() && s.charAt(i) == c) { i++; return true; }
            return false;
        }

        private void espacos() {
            while (i < s.length() && " \t\r\n".indexOf(s.charAt(i)) >= 0) i++;
        }

        /** Erro com a linha e a coluna, para o utilizador encontrar o problema no ficheiro. */
        private IllegalArgumentException erro(String msg) {
            int linha = 1, col = 1;
            for (int k = 0; k < Math.min(i, s.length()); k++) {
                if (s.charAt(k) == '\n') { linha++; col = 1; } else col++;
            }
            return new IllegalArgumentException("JSON inválido (linha " + linha + ", coluna " + col + "): " + msg + ".");
        }
    }
}
