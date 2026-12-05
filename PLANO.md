# SBD – 3.ª parte do trabalho prático (NexumVitae Web)

**Entrega:** 3 de janeiro de 2027. Um `.zip` com o relatório (`.pdf`, máx. 20 págs.), os scripts (`.sql`) e a aplicação (`.war`).

**Tecnologias:** JSP + classes Java + JDBC (`PreparedStatement`). Sem bibliotecas além do driver MySQL. Autocomplete em JavaScript simples (`fetch` + `<datalist>`). XML com o que vem no JDK; JSON escrito à mão.

**Ambiente:** Eclipse IDE for Enterprise Java and Web Developers 2025-06 · Apache Tomcat 11.0.x (Jakarta Servlet 6.1 / JSP 4.0) · MySQL 8.0 · Java 21+ (aqui 25)

---

## 1. Configuração (cada um no seu PC)

1. **Tomcat no Eclipse:** Window → Preferences → Server → Runtime Environments → Add → *Apache Tomcat v11.0* → apontar para a pasta do Tomcat.
2. **Criar o projeto:** File → New → Dynamic Web Project
   - Project name: `nexumvitae`
   - Target runtime: Apache Tomcat v11.0
   - Dynamic web module version: a mais alta disponível (6.0/6.1)
   - Next → Next → marcar **Generate web.xml deployment descriptor** → Finish
3. **Driver JDBC:** copiar `mysql-connector-j-9.5.0.jar` (vem dentro do `GA.war` das aulas) para `src/main/webapp/WEB-INF/lib/`.
4. **Base de dados:** no MySQL Workbench, correr por ordem `sql/criar.sql` e depois `sql/carregar.sql`.
5. **Credenciais:** editar `src/main/webapp/WEB-INF/db_config.properties` com o utilizador e a password do **vosso** MySQL. Este ficheiro não se partilha: cada um tem o seu.
6. **Correr:** botão direito no projeto → Run As → Run on Server → Tomcat v11.0 e abrir `http://localhost:8080/nexumvitae/`.
7. **Exportar no fim:** botão direito no projeto → Export → WAR file.

---

## 2. Estrutura do projeto

```
nexumvitae/
├── sql/
│   ├── criar.sql            # DDL da fase 2 + alterações da fase 3 (modelo revisto)
│   ├── carregar.sql         # dados de demonstração com datas relativas a hoje
│   └── eliminar.sql
│
├── src/main/java/pt/isel/sbd/nexum/
│   ├── Db.java              # ligação JDBC (lê WEB-INF/db_config.properties)
│   ├── Html.java            # escape de HTML, formatação de datas e números
│   ├── Sessao.java          # login, perfil do utilizador, proteger páginas
│   ├── Idade.java           # idade em dias/semanas/meses/anos + escalão etário
│   ├── dao/                 # todo o SQL fica aqui (nada de SQL nos JSP)
│   │   ├── UtilizadorDao.java
│   │   ├── UtenteDao.java
│   │   ├── ProfissionalDao.java
│   │   ├── ClinicaDao.java      # horários da clínica, feriados, turnos
│   │   ├── AgendaDao.java       # agendar / cancelar / reagendar, lista de chamada
│   │   ├── FichaDao.java        # ficha clínica, registo do ato médico
│   │   └── RelatorioDao.java    # 2.5 e 4.6 – 4.10
│   └── io/
│       ├── FichaJson.java       # exportar/importar a ficha em JSON (4.4 / 4.5)
│       └── FichaXml.java        # exportar/importar a ficha em XML  (4.4 / 4.5)
│
└── src/main/webapp/
    ├── index.jsp            # login
    ├── logout.jsp
    ├── foto.jsp             # devolve a fotografia de um utente ou profissional
    ├── css/estilo.css
    ├── js/autocomplete.js
    ├── rececionista/
    │   ├── utentes.jsp          # lista e pesquisa de utentes
    │   ├── utente_form.jsp      # 1.1 criar/atualizar (foto + perfil genético)
    │   └── agenda.jsp           # 1.2 agendar/cancelar/reagendar
    ├── profissional/
    │   ├── procurar.jsp         # 2.1 autocomplete por nome
    │   ├── api_utentes.jsp      # 2.1 devolve JSON com os nomes ao autocomplete
    │   ├── ficha.jsp            # 2.2 ficha + idade + escalão etário
    │   ├── chamada.jsp          # 2.3 lista de chamada
    │   ├── ato.jsp              # 2.4 registar o cuidado prestado
    │   └── top_medicamentos.jsp # 2.5
    ├── utente/
    │   ├── ficha.jsp            # 3.1
    │   └── agenda.jsp           # 3.2
    ├── gerente/
    │   ├── profissionais.jsp
    │   ├── profissional_form.jsp # 4.1
    │   ├── horario_clinica.jsp   # 4.2
    │   ├── turnos.jsp            # 4.3
    │   ├── exportar.jsp          # 4.4
    │   ├── importar.jsp          # 4.5
    │   └── relatorios.jsp        # 4.6 – 4.10
    └── WEB-INF/
        ├── web.xml
        ├── db_config.properties  # credenciais locais (NÃO partilhar)
        ├── jspf/_header.jspf     # cabeçalho + menu conforme o perfil
        ├── jspf/_footer.jspf
        └── lib/mysql-connector-j-9.5.0.jar
```

**Regras para trabalharmos os dois:**
- O SQL fica só nos DAO. Os JSP chamam métodos dos DAO e mostram os resultados.
- Usar sempre `PreparedStatement` com `?` quando há dados vindos do utilizador.
- Escrever sempre o texto vindo da BD com `Html.esc(...)`.
- Cada página começa com `Sessao.exigir(request, response, "perfil")`.

---

## 3. Alterações ao modelo (EA revisto)

| Alteração | Para que requisito |
|---|---|
| `Utente.fotografia`, `Utente.perfil_genetico` | 1.1 |
| `Utente.data_falecimento` | 2.2 (idade calculada até à data de falecimento) |
| Tabela `Feriado(data, descricao)` | 4.2 (a clínica não funciona em fins de semana nem feriados) |
| Tabela `ExpetativaVida(genero, anos)` | 4.6 |
| Tabela `Utilizador(username, password_hash, perfil, num_sns, id_profissional)` | login e perfis |
| Dados de demonstração com `CURDATE() ± INTERVAL` | 2.5, 4.8, 4.9 devolvem sempre resultados |

---

## 4. Divisão do trabalho

### Fase 0 – Base comum (Miguel, **antes** de dividir)
Tem de estar pronta primeiro, porque os dois trabalham por cima dela:
- `sql/criar.sql` + `sql/carregar.sql` revistos (secção 3) e `sql/utilizador_app.sql`
- `Db`, `Html`, `Sessao`, `Idade`
- login (`index.jsp`), `logout.jsp`, `_header.jspf` com o menu por perfil, `css/estilo.css`
- páginas vazias de cada requisito ligadas no menu (cada um só preenche as suas)
- repositório Git com `.gitignore` e `db_config.example.properties`

### Depois, cada um trabalha na sua parte

A divisão é feita por **tipo de dados**, para não mexermos nos mesmos ficheiros:

| | **Miguel – Agenda e cadastros** | **Tiago – Ficha clínica e relatórios** |
|---|---|---|
| Rececionista | 1.1 dados do utente + foto + perfil genético · 1.2 agendar/cancelar/reagendar | |
| Profissional | | 2.1 autocomplete · 2.2 ficha + idade + escalão · 2.3 lista de chamada · 2.4 atualizar a ficha no ato · 2.5 top 3 medicamentos |
| Utente | 3.2 agendar/cancelar/reagendar (reutiliza o 1.2) | 3.1 ver a ficha e os agendamentos (reutiliza o 2.2) |
| Gerente | 4.1 profissionais + foto · 4.2 horário da clínica (fins de semana/feriados) · 4.3 turnos · 4.8 cancelamentos no trimestre · 4.9 agendamentos da próxima semana · 4.10 top 5 menor média de utentes | 4.4 exportar ficha XML/JSON · 4.5 importar ficha XML/JSON · 4.6 acima da expetativa de vida · 4.7 excesso de peso |
| **DAO** | `UtenteDao`, `AgendaDao`, `ProfissionalDao`, `ClinicaDao` | `FichaDao`, `RelatorioDao`, `io/FichaJson`, `io/FichaXml` |
| **Pastas JSP** | `rececionista/`, `utente/agenda.jsp`, `gerente/` (profissionais, horário, turnos, relatórios de agenda) | `profissional/`, `utente/ficha.jsp`, `gerente/` (exportar, importar, relatórios de utentes) |
| **Melhoria** (1 cada) | ex.: sugerir horários livres ao agendar | ex.: gráfico da evolução do peso/IMC na ficha |

**Pontos de contacto (combinar antes):**
- O Tiago usa `UtenteDao.obter(numSns)` (Miguel) na ficha.
- O Miguel usa `Idade` (fase 0) na lista de utentes.
- Quem precisar de uma coluna/tabela nova **avisa o outro** e altera o `criar.sql` num commit separado.

### Relatório (máx. 20 págs.)
| Secção | Quem |
|---|---|
| Capa, tecnologias e versões, arquitetura da aplicação, EA revisto | Miguel |
| Requisitos 1.x, 3.2, 4.1–4.3, 4.8–4.10 (descrição + SQL principal + ecrã) | Miguel |
| Requisitos 2.x, 3.1, 4.4–4.7 (descrição + SQL principal + ecrã) | Tiago |
| Melhorias, conclusão | cada um a sua melhoria; conclusão em conjunto |

### Calendário sugerido (entrega 3 jan 2027)
| Até | O quê |
|---|---|
| 8 dez | Fase 0 pronta e no Git |
| 20 dez | Requisitos de cada um feitos |
| 27 dez | Melhorias + testes cruzados (cada um testa a parte do outro) |
| 2 jan | Relatório, ecrãs, `.war`, `.zip` final |

**Partilha de código:** um repositório Git (GitHub privado) é o mais simples. Fazer *commit* só de `src/` e `sql/`. Pôr `db_config.properties` no `.gitignore`.
