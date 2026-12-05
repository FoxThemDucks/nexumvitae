package pt.isel.sbd.nexum;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/**
 * Ligação JDBC à base de dados nexumvitae.
 *
 * As credenciais são lidas de /WEB-INF/db_config.properties (cada elemento do grupo
 * tem o seu ficheiro, que não é partilhado). Chaves reconhecidas:
 *   db.server   (por omissão localhost)
 *   db.port     (por omissão 3306)
 *   db.name     (por omissão nexumvitae)
 *   db.user     (por omissão root)
 *   db.password (por omissão vazia)
 *
 * A configuração é carregada automaticamente quando a aplicação arranca no Tomcat
 * (@WebListener). Nas páginas basta usar:
 *
 *   try (Connection c = Db.ligar()) { ... }
 *
 * Só esta classe conhece o URL JDBC e o nome do driver: o resto da aplicação
 * depende apenas da interface java.sql (princípio do guia da 3.ª aula prática).
 */
@WebListener
public final class Db implements ServletContextListener {

    private static final String FICHEIRO = "/WEB-INF/db_config.properties";
    private static final String DRIVER   = "com.mysql.cj.jdbc.Driver";

    private static volatile String url;
    private static volatile String user;
    private static volatile String password;

    /** Usado apenas pelo Tomcat para registar o listener. */
    public Db() { }

    // ------------------------------------------------------------ arranque

    @Override
    public void contextInitialized(ServletContextEvent ev) {
        configurar(ev.getServletContext());
    }

    /** Lê o ficheiro de configuração uma única vez (chamar outra vez não tem efeito). */
    public static void configurar(ServletContext ctx) {
        if (url != null) return;
        synchronized (Db.class) {
            if (url != null) return;
            Properties p = new Properties();
            try (InputStream in = ctx.getResourceAsStream(FICHEIRO)) {
                if (in != null) {
                    p.load(in);
                } else {
                    ctx.log("Aviso: " + FICHEIRO + " não existe; a usar os valores por omissão.");
                }
            } catch (IOException e) {
                ctx.log("Não foi possível ler " + FICHEIRO, e);
            }
            String server = p.getProperty("db.server", "localhost").trim();
            String port   = p.getProperty("db.port", "3306").trim();
            String name   = p.getProperty("db.name", "nexumvitae").trim();
            user     = p.getProperty("db.user", "root").trim();
            password = p.getProperty("db.password", "").trim();
            // Sem serverTimezone: o MySQL e o Tomcat correm na mesma máquina e usam o mesmo fuso,
            // por isso as datas não devem ser convertidas (com serverTimezone=Europe/Lisbon e o
            // Windows noutro fuso, as horas ficavam deslocadas). Os DAO usam LocalDateTime.
            url = "jdbc:mysql://" + server + ":" + port + "/" + name
                + "?useUnicode=true&characterEncoding=UTF-8";
            ctx.log("Base de dados: " + descricao());
        }
    }

    // ------------------------------------------------------------ ligação

    /**
     * Abre uma nova ligação. Deve ser sempre usada dentro de try-with-resources,
     * para que a ligação seja fechada no fim.
     */
    public static Connection ligar() throws SQLException {
        if (url == null) {
            throw new SQLException("A configuração da base de dados não foi carregada.");
        }
        try {
            // Desde o JDBC 4.0 o driver regista-se sozinho; isto só dá um erro mais claro se faltar o .jar.
            Class.forName(DRIVER);
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver MySQL não encontrado em WEB-INF/lib.", "08001", e);
        }
        return DriverManager.getConnection(url, user, password);
    }

    /** Utilizador e URL (sem a password), para mostrar na página de teste e nos registos. */
    public static String descricao() {
        return user + " @ " + (url == null ? "?" : url.substring(0, url.indexOf('?')));
    }
}
