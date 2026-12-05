package pt.isel.sbd.nexum.io;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import pt.isel.sbd.nexum.dao.FichaDao;
import pt.isel.sbd.nexum.dao.FichaDao.Antecedente;
import pt.isel.sbd.nexum.dao.FichaDao.Ato;
import pt.isel.sbd.nexum.dao.FichaDao.Avaliacao;
import pt.isel.sbd.nexum.dao.FichaDao.Diagnostico;
import pt.isel.sbd.nexum.dao.FichaDao.Exame;
import pt.isel.sbd.nexum.dao.FichaDao.Ficha;
import pt.isel.sbd.nexum.dao.FichaDao.Participante;
import pt.isel.sbd.nexum.dao.FichaDao.Prescricao;
import pt.isel.sbd.nexum.dao.FichaDao.Vacinacao;
import pt.isel.sbd.nexum.dao.UtenteDao;

/**
 * Converte a ficha clínica (FichaDao.Ficha) numa árvore de Map / List / valores simples, e vice-versa.
 * É a estrutura comum ao JSON e ao XML (4.4 / 4.5): os dois formatos têm exatamente os mesmos campos,
 * com os nomes das colunas da BD. Os valores são String, BigDecimal, Integer, Boolean ou null;
 * datas em ISO 8601 (2026-12-05 e 2026-12-05T10:30:00).
 *
 * Não inclui a fotografia nem o perfil genético (ficheiros binários, que se gerem no 1.1).
 * Os nomes (categoria, responsavel, medicamento, ...) vão no ficheiro para ser legível; na importação
 * usam-se os códigos/ids, e o nome serve para encontrar o registo se o id não existir.
 */
public final class FichaMapa {

    public static final String FORMATO = "nexumvitae.ficha";
    public static final int VERSAO = 1;

    /** Chaves cujo valor é uma lista, e o nome de cada elemento (usado no XML). */
    public static final Map<String, String> LISTAS = Map.of(
        "preferencias", "preferencia",
        "antecedentes", "antecedente",
        "planos_vacinacao", "plano",
        "atos", "ato",
        "diagnosticos", "diagnostico",
        "prescricoes", "prescricao",
        "exames", "exame",
        "vacinas", "vacina",
        "participantes", "participante");

    /** Campos do utente, pela ordem da tabela. */
    private static final List<String> CAMPOS_UTENTE = List.of(
        "num_sns", "nome", "data_nascimento", "genero", "grupo_sanguineo", "fator_rh", "nif", "telefone",
        "email", "rua", "codigo_postal", "distrito", "concelho", "freguesia", "contacto_nome",
        "contacto_grau", "contacto_telefone", "data_falecimento");

    private FichaMapa() { }

    // ------------------------------------------------------------ Ficha → árvore (exportar)

    public static Map<String, Object> paraMapa(Ficha f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("formato", FORMATO);
        m.put("versao", VERSAO);
        m.put("exportado_em", iso(LocalDateTime.now()));

        UtenteDao.Utente u = f.utente();
        Map<String, Object> mu = new LinkedHashMap<>();
        mu.put("num_sns", u.numSns());
        mu.put("nome", u.nome());
        mu.put("data_nascimento", texto(u.dataNascimento()));
        mu.put("genero", u.genero());
        mu.put("grupo_sanguineo", u.grupoSanguineo());
        mu.put("fator_rh", u.fatorRh());
        mu.put("nif", u.nif());
        mu.put("telefone", u.telefone());
        mu.put("email", u.email());
        mu.put("rua", u.rua());
        mu.put("codigo_postal", u.codigoPostal());
        mu.put("distrito", u.distrito());
        mu.put("concelho", u.concelho());
        mu.put("freguesia", u.freguesia());
        mu.put("contacto_nome", u.contactoNome());
        mu.put("contacto_grau", u.contactoGrau());
        mu.put("contacto_telefone", u.contactoTelefone());
        mu.put("data_falecimento", texto(u.dataFalecimento()));
        m.put("utente", mu);

        m.put("preferencias", new ArrayList<Object>(f.preferencias()));

        List<Object> ants = new ArrayList<>();
        for (Antecedente a : f.antecedentes()) {
            Map<String, Object> ma = new LinkedHashMap<>();
            ma.put("tipo", a.tipo());
            ma.put("descricao", a.descricao());
            ma.put("data_antecedente", texto(a.data()));
            ants.add(ma);
        }
        m.put("antecedentes", ants);

        m.put("planos_vacinacao", new ArrayList<Object>(f.planosVacinacao()));

        // do mais antigo para o mais recente: é a ordem em que têm de ser importados
        List<Ato> atos = new ArrayList<>(f.atos());
        atos.sort((a, b) -> a.dataHora().compareTo(b.dataHora()));
        List<Object> la = new ArrayList<>();
        for (Ato a : atos) la.add(ato(a));
        m.put("atos", la);
        return m;
    }

    private static Map<String, Object> ato(Ato a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id_ato", a.idAto());
        m.put("data_hora", iso(a.dataHora()));
        m.put("estado", a.estado());
        m.put("localidade", a.localidade());
        m.put("codigo_categoria", a.codigoCategoria());
        m.put("categoria", a.nomeCategoria());
        m.put("id_responsavel", a.idResponsavel());
        m.put("responsavel", a.responsavel());
        m.put("motivo", a.motivo());
        m.put("sintomas", a.sintomas());
        m.put("notas_clinicas", a.notasClinicas());
        m.put("pressao_arterial", a.pressaoArterial());
        m.put("freq_cardiaca", a.freqCardiaca());
        m.put("temperatura", a.temperatura());
        m.put("peso", a.peso());
        m.put("altura", a.altura());
        m.put("imc", a.imc());   // derivado: só informativo, ignorado na importação

        List<Object> l = new ArrayList<>();
        for (Diagnostico d : a.diagnosticos()) l.add(mapa("codigo_icd11", d.codigo(), "descricao", d.descricao()));
        m.put("diagnosticos", l);

        l = new ArrayList<>();
        for (Prescricao p : a.prescricoes()) l.add(mapa("num_linha", p.numLinha(), "id_medicamento", p.idMedicamento(),
                "medicamento", p.medicamento(), "dosagem", p.dosagem(), "posologia", p.posologia(), "duracao", p.duracao()));
        m.put("prescricoes", l);

        l = new ArrayList<>();
        for (Exame e : a.exames()) l.add(mapa("id_tipo_exame", e.idTipoExame(), "nome", e.nome(), "categoria", e.categoria(),
                "resultado", e.resultado(), "ficheiro_relatorio", e.ficheiroRelatorio(), "id_ato_realizacao", e.idAtoRealizacao()));
        m.put("exames", l);

        l = new ArrayList<>();
        for (Vacinacao v : a.vacinas()) l.add(mapa("id_vacina", v.idVacina(), "vacina", v.vacina(), "dose", v.dose()));
        m.put("vacinas", l);

        l = new ArrayList<>();
        for (Participante p : a.participantes()) l.add(mapa("id_profissional", p.idProfissional(), "nome", p.nome(), "funcao", p.funcao()));
        m.put("participantes", l);

        Avaliacao av = a.avaliacao();
        m.put("avaliacao", av == null ? null : mapa("data_avaliacao", iso(av.data()),
                "opiniao", av.opiniao(), "classificacao", av.classificacao()));
        return m;
    }

    // ------------------------------------------------------------ árvore → Ficha (importar)

    /**
     * Valida a árvore lida do ficheiro e constrói a Ficha.
     * Os dados do utente passam pelas mesmas validações do formulário (UtenteDao.Utente.deParametros).
     * @throws IllegalArgumentException com uma mensagem para o utilizador se o ficheiro estiver mal formado.
     */
    public static Ficha deMapa(Map<String, Object> m) {
        Object formato = m.get("formato");
        if (formato != null && !FORMATO.equals(texto(formato)))
            throw new IllegalArgumentException("O ficheiro não é uma ficha clínica NexumVitae (formato " + formato + ").");
        Map<String, Object> mu = objeto(m.get("utente"), "utente");
        for (String k : mu.keySet())
            if (!CAMPOS_UTENTE.contains(k)) throw new IllegalArgumentException("Campo desconhecido no utente: " + k);
        UtenteDao.Utente u = UtenteDao.Utente.deParametros(k -> texto(mu.get(k)));

        List<String> prefs = new ArrayList<>();
        for (Object o : lista(m.get("preferencias"), "preferencias")) prefs.add(obrigatorio(texto(o), "preferência"));

        List<Antecedente> ants = new ArrayList<>();
        int seq = 0;
        for (Object o : lista(m.get("antecedentes"), "antecedentes")) {
            Map<String, Object> a = objeto(o, "antecedente");
            String tipo = obrigatorio(texto(a.get("tipo")), "tipo do antecedente");
            if (!FichaDao.TIPOS_ANTECEDENTE.contains(tipo)) throw new IllegalArgumentException("Tipo de antecedente inválido: " + tipo);
            ants.add(new Antecedente(++seq, tipo, obrigatorio(texto(a.get("descricao")), "descrição do antecedente"),
                                     data(a.get("data_antecedente"), "data_antecedente")));
        }

        List<String> planos = new ArrayList<>();
        for (Object o : lista(m.get("planos_vacinacao"), "planos_vacinacao")) planos.add(obrigatorio(texto(o), "plano de vacinação"));

        List<Ato> atos = new ArrayList<>();
        for (Object o : lista(m.get("atos"), "atos")) atos.add(ato(objeto(o, "ato"), u.numSns()));
        return new Ficha(u, prefs, ants, planos, atos);
    }

    private static Ato ato(Map<String, Object> m, int numSns) {
        Integer id = inteiro(m.get("id_ato"), "id_ato");
        LocalDateTime dh = dataHora(m.get("data_hora"), "data_hora");
        if (id == null || dh == null) throw new IllegalArgumentException("Cada ato precisa de id_ato e data_hora.");
        String ctx = "Ato " + id + ": ";
        String estado = texto(m.get("estado"));
        if (estado != null && !estado.equals("realizado"))
            throw new IllegalArgumentException(ctx + "só se importam atos realizados (estado = " + estado + ").");
        String localidade = obrigatorio(texto(m.get("localidade")), ctx + "localidade");
        String categoria = obrigatorio(texto(m.get("codigo_categoria")), ctx + "codigo_categoria");
        Integer resp = inteiro(m.get("id_responsavel"), "id_responsavel");
        if (resp == null) throw new IllegalArgumentException(ctx + "falta o id_responsavel.");

        List<Diagnostico> diags = new ArrayList<>();
        for (Object o : lista(m.get("diagnosticos"), "diagnosticos")) {
            Map<String, Object> d = objeto(o, "diagnostico");
            diags.add(new Diagnostico(obrigatorio(texto(d.get("codigo_icd11")), ctx + "código do diagnóstico"),
                                      texto(d.get("descricao"))));
        }
        List<Prescricao> presc = new ArrayList<>();
        for (Object o : lista(m.get("prescricoes"), "prescricoes")) {
            Map<String, Object> p = objeto(o, "prescricao");
            Integer linha = inteiro(p.get("num_linha"), "num_linha");
            Integer idMed = inteiro(p.get("id_medicamento"), "id_medicamento");
            String nomeMed = texto(p.get("medicamento"));
            if (idMed == null && nomeMed == null) throw new IllegalArgumentException(ctx + "prescrição sem medicamento.");
            presc.add(new Prescricao(linha == null ? presc.size() + 1 : linha, idMed == null ? 0 : idMed, nomeMed,
                    texto(p.get("dosagem")), texto(p.get("posologia")), inteiro(p.get("duracao"), "duracao")));
        }
        List<Exame> exames = new ArrayList<>();
        for (Object o : lista(m.get("exames"), "exames")) {
            Map<String, Object> e = objeto(o, "exame");
            Integer idTipo = inteiro(e.get("id_tipo_exame"), "id_tipo_exame");
            String nome = texto(e.get("nome"));
            if (idTipo == null && nome == null) throw new IllegalArgumentException(ctx + "exame sem tipo.");
            exames.add(new Exame(idTipo == null ? 0 : idTipo, nome, texto(e.get("categoria")), texto(e.get("resultado")),
                    texto(e.get("ficheiro_relatorio")), inteiro(e.get("id_ato_realizacao"), "id_ato_realizacao")));
        }
        List<Vacinacao> vacinas = new ArrayList<>();
        for (Object o : lista(m.get("vacinas"), "vacinas")) {
            Map<String, Object> v = objeto(o, "vacina");
            Integer idVac = inteiro(v.get("id_vacina"), "id_vacina");
            Integer dose = inteiro(v.get("dose"), "dose");
            String nome = texto(v.get("vacina"));
            if (dose == null || (idVac == null && nome == null))
                throw new IllegalArgumentException(ctx + "vacina sem identificação ou sem dose.");
            vacinas.add(new Vacinacao(idVac == null ? 0 : idVac, nome, dose));
        }
        List<Participante> parts = new ArrayList<>();
        for (Object o : lista(m.get("participantes"), "participantes")) {
            Map<String, Object> p = objeto(o, "participante");
            Integer idProf = inteiro(p.get("id_profissional"), "id_profissional");
            if (idProf == null) throw new IllegalArgumentException(ctx + "participante sem id_profissional.");
            parts.add(new Participante(idProf, texto(p.get("nome")),
                    obrigatorio(texto(p.get("funcao")), ctx + "função do participante")));
        }
        Avaliacao av = null;
        if (m.get("avaliacao") != null) {
            Map<String, Object> a = objeto(m.get("avaliacao"), "avaliacao");
            LocalDateTime d = dataHora(a.get("data_avaliacao"), "data_avaliacao");
            String cl = texto(a.get("classificacao"));
            if (d == null || cl == null) throw new IllegalArgumentException(ctx + "avaliação sem data ou classificação.");
            av = new Avaliacao(d, texto(a.get("opiniao")), cl);
        }
        return new Ato(id, dh, "realizado", localidade, categoria, texto(m.get("categoria")), resp,
                texto(m.get("responsavel")), numSns, texto(m.get("motivo")), texto(m.get("sintomas")),
                texto(m.get("notas_clinicas")), texto(m.get("pressao_arterial")),
                inteiro(m.get("freq_cardiaca"), "freq_cardiaca"), decimal(m.get("temperatura"), "temperatura"),
                decimal(m.get("peso"), "peso"), decimal(m.get("altura"), "altura"),
                diags, presc, exames, vacinas, parts, av);
    }

    // ------------------------------------------------------------ auxiliares

    private static Map<String, Object> mapa(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    private static String texto(LocalDate d) { return d == null ? null : d.toString(); }

    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    /** 2026-12-05T10:30:00 (sempre com segundos). */
    private static String iso(LocalDateTime d) { return d == null ? null : d.format(ISO); }

    /** Valor como texto (sem espaços nas pontas), ou null se ausente/vazio. Números passam a texto. */
    static String texto(Object o) {
        if (o == null) return null;
        if (o instanceof Map || o instanceof List)
            throw new IllegalArgumentException("Era esperado um valor simples e veio um objeto/lista.");
        String s = o instanceof BigDecimal b ? b.toPlainString() : o.toString();
        s = s.trim();
        return s.isEmpty() ? null : s;
    }

    private static String obrigatorio(String s, String nome) {
        if (s == null) throw new IllegalArgumentException("Falta: " + nome + ".");
        return s;
    }

    private static Integer inteiro(Object o, String campo) {
        String s = texto(o);
        if (s == null) return null;
        try {
            return new BigDecimal(s).intValueExact();
        } catch (ArithmeticException | NumberFormatException e) {
            throw new IllegalArgumentException("Número inteiro inválido em " + campo + ": " + s);
        }
    }

    private static BigDecimal decimal(Object o, String campo) {
        String s = texto(o);
        if (s == null) return null;
        try {
            return new BigDecimal(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número inválido em " + campo + ": " + s);
        }
    }

    private static LocalDate data(Object o, String campo) {
        String s = texto(o);
        if (s == null) return null;
        try {
            return LocalDate.parse(s);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Data inválida em " + campo + " (use aaaa-mm-dd): " + s);
        }
    }

    private static LocalDateTime dataHora(Object o, String campo) {
        String s = texto(o);
        if (s == null) return null;
        try {
            return LocalDateTime.parse(s.replace(' ', 'T'));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Data/hora inválida em " + campo + " (use aaaa-mm-ddThh:mm:ss): " + s);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> objeto(Object o, String nome) {
        if (o instanceof Map) return (Map<String, Object>) o;
        throw new IllegalArgumentException("Falta ou está mal formado: " + nome + ".");
    }

    @SuppressWarnings("unchecked")
    private static List<Object> lista(Object o, String nome) {
        if (o == null) return List.of();
        if (o instanceof List) return (List<Object>) o;
        throw new IllegalArgumentException("Era esperada uma lista em " + nome + ".");
    }

    /** Chaves cujo valor é um objeto (e não texto nem lista); usado pelo XML. */
    static final Set<String> OBJETOS = Set.of("utente", "avaliacao");

    /** Elementos das listas que são objetos (os outros, como preferencia e plano, são texto). */
    static final Set<String> LISTAS_DE_TEXTO = Set.of("preferencias", "planos_vacinacao");
}
