package pt.isel.sbd.nexum;

import java.io.IOException;
import java.io.Serializable;
import java.util.Arrays;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Utilizador autenticado (guardado na sessão HTTP) e controlo de acesso por perfil.
 *
 * Perfis: "rececionista", "profissional", "utente", "gerente".
 *
 * Login (index.jsp), depois de o UtilizadorDao validar a password:
 *   Sessao.entrar(request, utilizador);
 *   response.sendRedirect(request.getContextPath() + Sessao.paginaInicial(utilizador));
 *
 * Proteger uma página (o _header.jspf faz isto com a variável "perfis"):
 *   if (!Sessao.exigir(request, response, "gerente")) return;
 *
 * Saber quem está autenticado:
 *   Sessao.Utilizador u = Sessao.atual(request);
 *   u.nome(), u.perfil(), u.numSns() (só utentes), u.idProfissional() (só profissionais)
 */
public final class Sessao {

    public static final String RECECIONISTA = "rececionista";
    public static final String PROFISSIONAL = "profissional";
    public static final String UTENTE       = "utente";
    public static final String GERENTE      = "gerente";

    private static final String ATRIBUTO = "utilizador";

    /**
     * Dados do utilizador autenticado.
     * numSns só existe para utentes; idProfissional só existe para profissionais.
     */
    public record Utilizador(String username, String perfil, String nome,
                             Integer numSns, Integer idProfissional) implements Serializable {

        public boolean is(String p) { return perfil.equals(p); }

        /** Nome do perfil para mostrar ("Rececionista", "Profissional de saúde", ...). */
        public String perfilTexto() {
            return switch (perfil) {
                case RECECIONISTA -> "Rececionista";
                case PROFISSIONAL -> "Profissional de saúde";
                case UTENTE       -> "Utente";
                case GERENTE      -> "Gerente";
                default           -> perfil;
            };
        }
    }

    private Sessao() { }

    /** Guarda o utilizador numa sessão nova (a antiga é descartada para evitar fixação de sessão). */
    public static void entrar(HttpServletRequest req, Utilizador u) {
        HttpSession antiga = req.getSession(false);
        if (antiga != null) antiga.invalidate();
        HttpSession nova = req.getSession(true);
        nova.setMaxInactiveInterval(30 * 60);   // 30 minutos sem atividade
        nova.setAttribute(ATRIBUTO, u);
    }

    /** Termina a sessão (logout). */
    public static void sair(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        if (s != null) s.invalidate();
    }

    /** Utilizador autenticado, ou null se ninguém estiver autenticado. */
    public static Utilizador atual(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        return s == null ? null : (Utilizador) s.getAttribute(ATRIBUTO);
    }

    /**
     * Garante que há um utilizador autenticado com um dos perfis indicados
     * (sem perfis indicados, basta estar autenticado).
     * Sem sessão: redireciona para o login. Perfil errado: responde 403.
     * @return true se a página pode continuar; false se a resposta já foi enviada (a página deve fazer return).
     */
    public static boolean exigir(HttpServletRequest req, HttpServletResponse resp, String... perfis)
            throws IOException {
        Utilizador u = atual(req);
        if (u == null) {
            resp.sendRedirect(req.getContextPath() + "/index.jsp");
            return false;
        }
        if (perfis != null && perfis.length > 0 && !Arrays.asList(perfis).contains(u.perfil())) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN,
                           "Esta página não está disponível para o perfil " + u.perfilTexto() + ".");
            return false;
        }
        return true;
    }

    /** Página para onde cada perfil vai depois do login (caminho relativo ao contexto). */
    public static String paginaInicial(Utilizador u) {
        return switch (u.perfil()) {
            case RECECIONISTA -> "/rececionista/utentes.jsp";
            case PROFISSIONAL -> "/profissional/chamada.jsp";
            case UTENTE       -> "/utente/ficha.jsp";
            case GERENTE      -> "/gerente/profissionais.jsp";
            default           -> "/index.jsp";
        };
    }
}
