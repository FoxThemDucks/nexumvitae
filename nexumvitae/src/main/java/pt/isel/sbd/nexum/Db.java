package pt.isel.sbd.nexum;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

import jakarta.servlet.ServletContext;

/**
 * Ligacao JDBC a base de dados nexumvitae.
 * As credenciais sao lidas de /WEB-INF/db_config.properties (cada elemento do
 * grupo tem o seu ficheiro). Chaves: db.server, db.port, db.name, db.user, db.password.
 */
public final class Db {

    private static volatile String url;
    private static volatile String user;
    private static volatile String password;

    private Db() { }

    /** Le o ficheiro de configuracao uma unica vez (chamado a partir dos JSP). */
    public static void configurar(ServletContext ctx) {
        if (url != null) return;
        synchronized (Db.class) {
            if (url != null) return;
            Properties p = new Properties();
            try (InputStream in = ctx.getResourceAsStream("/WEB-INF/db_config.properties")) {
                if (in != null) p.load(in);
            } catch (java.io.IOException e) {
                ctx.log("Nao foi possivel ler db_config.properties", e);
            }
            String server = p.getProperty("db.server", "localhost").trim();
            String port   = p.getProperty("db.port", "3306").trim();
            String name   = p.getProperty("db.name", "nexumvitae").trim();
            user     = p.getProperty("db.user", "root").trim();
            password = p.getProperty("db.password", "").trim();
            url = "jdbc:mysql://" + server + ":" + port + "/" + name
                + "?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Europe/Lisbon";
        }
    }

    public static Connection ligar() throws SQLException {
        if (url == null) throw new SQLException("Db.configurar(application) ainda nao foi chamado.");
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver MySQL nao encontrado em WEB-INF/lib.", "08001", e);
        }
        return DriverManager.getConnection(url, user, password);
    }

    /** URL e utilizador (sem a password), para mostrar na pagina de teste. */
    public static String descricao() {
        return user + " @ " + (url == null ? "?" : url.substring(0, url.indexOf('?')));
    }
}
