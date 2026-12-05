<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8"
         import="java.sql.*, java.util.*, pt.isel.sbd.nexum.Db" %>
<%!
    static String esc(Object o) {
        if (o == null) return "";
        return o.toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
%>
<!DOCTYPE html>
<html lang="pt">
<head>
<meta charset="UTF-8">
<title>Teste de ligação – NexumVitae</title>
<style>
  body { font-family: system-ui, sans-serif; margin: 2rem; }
  .ok { color: #0a7d32; } .erro { color: #b00020; }
  table { border-collapse: collapse; margin-top: 1rem; }
  td, th { border: 1px solid #ccc; padding: .3rem .8rem; }
  td.n { text-align: right; }
</style>
</head>
<body>
<h1>Teste de ligação à base de dados</h1>
<%
    Db.configurar(application);
%>
<p>Configuração: <code><%= esc(Db.descricao()) %></code></p>
<%
    try (Connection c = Db.ligar()) {
        DatabaseMetaData md = c.getMetaData();
%>
<p class="ok"><strong>Ligação estabelecida.</strong></p>
<ul>
  <li>SGBD: <%= esc(md.getDatabaseProductName()) %> <%= esc(md.getDatabaseProductVersion()) %></li>
  <li>Driver: <%= esc(md.getDriverName()) %> <%= esc(md.getDriverVersion()) %></li>
  <li>Servidor aplicacional: <%= esc(application.getServerInfo()) %></li>
  <li>Servlet <%= application.getMajorVersion() %>.<%= application.getMinorVersion() %>,
      JSP <%= esc(JspFactory.getDefaultFactory().getEngineInfo().getSpecificationVersion()) %>,
      Java <%= esc(System.getProperty("java.version")) %></li>
</ul>
<h2>Tabelas da base de dados</h2>
<table>
  <tr><th>Tabela</th><th>Linhas</th></tr>
<%
        List<String> tabelas = new ArrayList<>();
        try (ResultSet rs = md.getTables(c.getCatalog(), null, "%", new String[] {"TABLE"})) {
            while (rs.next()) tabelas.add(rs.getString("TABLE_NAME"));
        }
        try (Statement st = c.createStatement()) {
            for (String t : tabelas) {
                try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM `" + t + "`")) {
                    rs.next();
%>
  <tr><td><%= esc(t) %></td><td class="n"><%= rs.getInt(1) %></td></tr>
<%
                }
            }
        }
%>
</table>
<%
    } catch (SQLException e) {
%>
<p class="erro"><strong>Falhou a ligação:</strong> <%= esc(e.getMessage()) %></p>
<p>Código MySQL: <%= e.getErrorCode() %> · SQLState: <%= esc(e.getSQLState()) %></p>
<ul>
  <li><strong>1045 (Access denied)</strong>: o utilizador ou a password em <code>WEB-INF/db_config.properties</code> estão errados.</li>
  <li><strong>1049 (Unknown database)</strong>: a base de dados <code>nexumvitae</code> não existe (correr <code>criar.sql</code>).</li>
  <li><strong>Communications link failure</strong>: o serviço MySQL80 não está a correr.</li>
  <li><strong>Driver não encontrado</strong>: falta o <code>mysql-connector-j</code> em <code>WEB-INF/lib</code>.</li>
</ul>
<%
    }
%>
</body>
</html>
