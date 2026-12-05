package pt.isel.sbd.nexum;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Idade de um utente (requisito 2.2), expressa em dias, semanas, meses ou anos.
 * A referência é a data de falecimento, se existir; caso contrário, a data de hoje.
 *
 * Escalões etários (decisão do grupo):
 *   bebé   : menos de 2 anos
 *   jovem  : 2 a 17 anos
 *   adulto : 18 a 64 anos
 *   idoso  : 65 ou mais anos
 *
 * Exemplo num JSP:
 *   Idade i = Idade.de(u.dataNascimento(), u.dataFalecimento());
 *   Idade.Unidade un = Idade.unidade(request.getParameter("unidade"));
 *   <%= i.texto(un) %>  (<%= i.escalao() %>)      →  "34 anos (adulto)"
 */
public record Idade(LocalDate nascimento, LocalDate referencia, boolean falecido) {

    public enum Unidade {
        DIAS("dias"), SEMANAS("semanas"), MESES("meses"), ANOS("anos");

        private final String nome;
        Unidade(String nome) { this.nome = nome; }

        /** Valor a usar em parâmetros e em <option value="...">. */
        public String param() { return nome; }
    }

    public Idade {
        if (nascimento == null) throw new IllegalArgumentException("Falta a data de nascimento.");
        if (referencia.isBefore(nascimento)) referencia = nascimento;
    }

    /** Idade a partir da data de nascimento, até ao falecimento (se existir) ou até hoje. */
    public static Idade de(LocalDate nascimento, LocalDate falecimento) {
        boolean f = falecimento != null;
        return new Idade(nascimento, f ? falecimento : LocalDate.now(), f);
    }

    public long dias()    { return ChronoUnit.DAYS.between(nascimento, referencia); }
    public long semanas() { return ChronoUnit.WEEKS.between(nascimento, referencia); }
    public long meses()   { return ChronoUnit.MONTHS.between(nascimento, referencia); }
    public long anos()    { return ChronoUnit.YEARS.between(nascimento, referencia); }

    /** Valor na unidade pedida. */
    public long em(Unidade u) {
        return switch (u) {
            case DIAS    -> dias();
            case SEMANAS -> semanas();
            case MESES   -> meses();
            case ANOS    -> anos();
        };
    }

    /** Texto como "34 anos", "1 mês", "15 semanas". */
    public String texto(Unidade u) {
        long n = em(u);
        String nome = switch (u) {
            case DIAS    -> n == 1 ? "dia"    : "dias";
            case SEMANAS -> n == 1 ? "semana" : "semanas";
            case MESES   -> n == 1 ? "mês"    : "meses";
            case ANOS    -> n == 1 ? "ano"    : "anos";
        };
        return n + " " + nome;
    }

    /** "bebé", "jovem", "adulto" ou "idoso". */
    public String escalao() {
        long a = anos();
        if (a < 2)  return "bebé";
        if (a < 18) return "jovem";
        if (a < 65) return "adulto";
        return "idoso";
    }

    /** Lê a unidade de um parâmetro ("dias", "semanas", "meses", "anos"); por omissão, anos. */
    public static Unidade unidade(String param) {
        if (param != null) {
            for (Unidade u : Unidade.values()) {
                if (u.param().equalsIgnoreCase(param.trim())) return u;
            }
        }
        return Unidade.ANOS;
    }
}
