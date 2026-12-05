package gestor;

import java.io.File;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import gestor.Configura.SGBD;

/**
 * Este projeto, promovido pelo Eng.º Porfírio Filipe, 
 * surge no âmbito da unidade curricular de Sistemas de Bases de Dados, 
 * enquadrada na Licenciatura em Engenharia Informática e Multimédia. 
 * Consiste na implementação parcial (em desenvolvimento) do protótipo de um gestor académico que, 
 * essencialmente, manipula inscrições de alunos em disciplinas de forma minimalista, 
 * com o objetivo de demonstrar possíveis abordagens de concretização, 
 * harmonizando tecnologias em evolução.
 * 
 * A classe Gestor atua como a 🎓 Camada de Lógica de Negócio (Business Logic) da aplicação, 
 * orquestrando as operações de alto nível, como a gestão da estrutura da base de dados 
 * e a importação de dados. 
 * Depende dos objetos Configura e Manipula para gerir a conexão e executar o SQL.
 * NOTA: Esta classe não é thread-safe.
 * 
 */
public class Gestor {
	static Configura cfg 	= new Configura();  // Configuração da BD (driver, url, credenciais)
	static Manipula dados   	= new Manipula(cfg); // Wrapper JDBC para acesso à BD
	static String pathFotos 	= cfg.getRealPath()+"pessoas"+File.separator; // Caminho base para fotos
	
	/**
	 * 🗑️ Apaga, no contexto de uma transação, as tabelas 'aluno', 'disciplina', 'foto' e
	 * 'inscricao'. Caso ocorra algum erro, a transação é desfeita (ROLLBACK), 
	 * repondo a situação anterior à execução.
	 * @return true se todas as tabelas forem apagadas com sucesso.
	 */
	public static boolean apagarTabelas() {
		boolean ok = false;// Flag para rastrear o sucesso da operação
		try {
			dados.getLigacao().setAutoCommit(false);
			Console.writeLine("⚙️ A transação de remoção de tabelas está a começar...");
		} catch (SQLException e) {
			Console.writeLine("❌ Erro ao desativar o AutoCommit (Modo Transacional).");
			System.err.println("SQLException: " + e.getMessage());
			return false;
		}
		Console.writeLine("Apagamento das Tabelas 'aluno', 'disciplina', 'foto' e 'inscricao'...");
		Console.writeLine("Apagar Tabela 'inscricao'...");
		if (dados.xDirectiva("DELETE FROM INSCRICAO")) {
			Console.writeLine("✅ Tabela 'inscricao' apagada com sucesso!");
			Console.writeLine("Apagar Tabela 'foto'...");
			if (dados.xDirectiva("DELETE FROM FOTO")) {
				Console.writeLine("✅ Tabela 'foto' apagada com sucesso!");
				Console.writeLine("Apagar Tabela 'aluno'...");
				if (dados.xDirectiva("DELETE FROM ALUNO")) {
					Console.writeLine("✅ Tabela 'aluno' apagada com sucesso!");
					Console.writeLine("Apagar Tabela 'disciplina'...");
					if (dados.xDirectiva("DELETE FROM DISCIPLINA")) {
						Console.writeLine("✅ Tabela 'disciplina' apagada com sucesso!");
						ok = true;
					}
				}
			}
		}
		if (ok)
			try {
				dados.getLigacao().commit();
				Console.writeLine(
						"👍 O apagamento das Tabelas 'aluno', 'disciplina', 'foto' e 'inscricao' foi concluido com sucesso.");
			} catch (SQLException e) {
				System.err.println("Commit, SQLException: " + e.getMessage());
				ok = false;
			}
		else
			try {
				dados.getLigacao().rollback();
				Console.writeLine("↩️ O apagamento das Tabelas 'aluno', 'disciplina', 'foto' e 'inscricao' não teve sucesso.");
			} catch (SQLException e) {
				System.err.println("Rollback, SQLException: " + e.getMessage());
			}
		try {
			dados.getLigacao().setAutoCommit(true);
		} catch (SQLException e) {
			System.err.println("Autocommit, SQLException: " + e.getMessage());
		}
		return ok;
	}

	/**
	 * Carrega o conteudo da tabela 'aluno'. 
	 * Não faz commit nem rollback, porque vai ser executada no contexto de uma transação
	 * 
	 * @return true se correr bem
	 */
	public static boolean carregarAluno() {
		return dados.xDirectiva("""
				INSERT INTO ALUNO (numero, nome, genero, nascido) VALUES
				(1,'ABEL ALVES BOTELHO','M','19801020'), 
				(2,'Abel Alves da Costa Pina','M','19710504'), 
				(3,'ABILIO DOS SANTOS PINTO BRANCO','M','19640114'),
				(4,'Abílio Pires dos Santos','M','19750106'), 
				(5,'ACACIO CARDOSO DA ROCHA','M','19771216'), 
				(6,'Acácio Cardoso do Nascimento','M','19670201'),
				(7,'Adalberto Luís Marques Rabaça','M','19661227'), 
				(8,'ADALBERTO LUIS MARTINHO DE MELO','M','19661215'), 
				(9,'ADAO DE ALMEIDA SILVARES','M','19740228'),
				(10,'Adao de Almeida Vasconcelos','M','19680608'), 
				(11,'ADAO FINO DA COSTA','M','19650930'), 
				(12,'Adélia Oliveira Pereira','F','19650730'),
				(13,'ADELIA MARIA VAZ PESTANA SETE DIAS','F','19731030'), 
				(14,'ADERITO AUGUSTO FERREIRINHA','M','19630318'), 
				(15,'Adérito Augusto Figueira','M','19720707'),
				(16,'ZACARIAS MACHADO FERREIRA','M','19720407'), 
				(17,'ZACARIAS MAGALHAES FERNANDES','M','19720416'), 
				(18,'Zélia Maria Lima da Costa','F','19710702'),
				(19,'Zélia Maria Lopes Dias Moreira','F','19570807'), 
				(20,'Álvaro Silva d''Almeida','M','19580907'), 
				(21,'António Fagundes Fraga','M','19591107'),
				(22,'Abreu Oliveira Antunes','M','19600107'), 
				(23,'ABEL JORGE DE ALPOIM E OSORIO DE VALDOLEIROS','M','20000101'), 
				(24,'ADILSON SALVE-RAINHA VICENTE','M','20000401'),
				(25,'AFONSO MARIA PERESTRELLO CORTE-REAL PERDIGÃO','M','20000301'), 
				(26,'VASCO DE VASCONCELOS DIAS DOS SANTOS CARNEIRO','M','20000501'), 
				(27,'Abreu Poças PETAVY','M','19990107'),
				(28,'ABEL JORGE DE ALPOIM E OSORIO DE VALDOLEIROS','M','20010803'), 
				(29,'ADILSON SALVE-RAINHA VICENTE','M','20021006'), 
				(30,'AFONSO MARIA PERESTRELLO CORTE-REAL PERDIGÃO','M','19980509'),
				(31,'PROFIRIO DIAS AGUIAR MOTA','M','19970108'), 
				(32,'Procópio Tinta Fina Taniças PATRAO CARNEIRO','M','20010701'), 
				(33,'PRIYESKUMAR PRAVINCHANDRA NANDVANA DA SILVA','M','19990401'),
				(34,'PROTÁSIO DE MATOS CARNEIRO LEÃO','M','20000501'), 
				(35,'BERNARDO PANTALEÃO NICO LOJA','M','19980903'),
				(36,'Maria AmÉlia Augusta EugÉnia Josefina LuÍsa Teodolinda HeloÍsa Francisca Xavier de Paula Gabriela Rafaela Gonzaga de BraganÇa','F','18530204')""");
	}

	/**
	 * Carrega o conteudo da tabela 'foto'. Não faz commit nem rollback, porque vai
	 * ser executada no contexto de uma transacção.
	 *
	 * @return true se correr bem
	 */
	public static boolean carregarFoto(String path) {
		boolean status=false;
		Connection conn=dados.getLigacao();
		try {// necessário para desbloquear o acesso á tabela aluno
			conn.commit();
		} catch (SQLException e) {
			System.err.println("-----SQLException-----");
			System.err.println("SQLState:  " + e.getSQLState());
			System.err.println("Message:  " + e.getMessage());
			System.err.println("Vendor:  " + e.getErrorCode());
		}
		try (Statement stm = conn.createStatement();){
			ResultSet rs = stm.executeQuery("select numero from aluno order by numero");
			while (rs != null && rs.next()) {
				Integer numero = rs.getInt("numero");
				String fich=path + "p" + numero + ".jpg";
				// Console.writeLine("Carrega fotos em '"+path+"'!");
				File f = new File(fich);	 
		        // Checking if the specified file exists
		        if (f.exists())
		        	status=Alunos.alterarFoto(fich, numero);
		        else {
		        	Console.writeLine("A foto '"+fich+"' não existe!");
		        	continue;
		        }
				if(status)
					Console.writeLine("Carregou a foto '"+fich+"'!");
				else {
					Console.writeLine("Falha no carregamento da foto '"+fich+"'...");
					break;
				}
			}
		} catch (SQLException e) {
			System.err.println("-----SQLException-----");
			System.err.println("SQLState:  " + e.getSQLState());
			System.err.println("Message:  " + e.getMessage());
			System.err.println("Vendor:  " + e.getErrorCode());
			status=false;
		}
		return status;
	}
	
	/**
	 * Carrega o conteudo da tabela 'disciplina'. Não faz commit nem rollback,
	 * porque vai ser executada no contexto de uma transação.
	 * 
	 * @return true se correr bem
	 */
	public static boolean carregarDisciplina() {
		if (!dados.xDirectiva("insert into Disciplina values ('SBD', 'Sistemas de Bases de Dados')"))
			return false;
		if (!dados.xDirectiva("insert into disciplina values ('SdI','Sistemas de Informação')"))
			return false;
		if (!dados.xDirectiva("insert into disciplina values ('SCD','Sistemas Computacionais Distribuídos')"))
			return false;
		if (!dados.xDirectiva("insert into Disciplina values ('ICD', 'Infraestruturas\" Computacionais Distribuídas')"))
			return false;
		if (!dados.xDirectiva("insert into Disciplina values ('CPS', 'Comunicações e Processamento de Sinais')"))
			return false;
		if (!dados.xDirectiva("insert into Disciplina values ('FSO', 'Fundamentos, de Sistemas Operativos')"))
			return false;
		if (!dados.xDirectiva("insert into Disciplina values ('IPM', 'Interfaces'' Pessoa-Máquina')"))
			return false;
		if (!dados.xDirectiva("insert into Disciplina values ('MAE', 'Matemática Aplicada à Engenharia')"))
			return false;
		if (!dados.xDirectiva("insert into Disciplina values ('MDP', 'Matemática Discreta e Programação')"))
			return false;
		if (!dados.xDirectiva("insert into Disciplina values ('MSSN', 'Modelação e Simulação de Sistemas Naturais')"))
			return false;
		if (!dados.xDirectiva("insert into Disciplina values ('PCM', 'Produção de Conteúdos Multimédia')"))
			return false;
		if (!dados.xDirectiva("insert into Disciplina values ('PIV', 'Processamento de Imagem e Visão')"))
			return false;
		if (!dados.xDirectiva("insert into Disciplina values ('RI', 'Redes de Internet')"))
			return false;
		if (!dados.xDirectiva("insert into Disciplina values ('RSCM', 'Redes e Serviços de Comunicação Multimédia')"))
			return false;
		if (!dados.xDirectiva("insert into Disciplina values ('SA', 'Sensores e Atuadores')"))
			return false;
		if (!dados.xDirectiva("insert into Disciplina values ('TI', 'Tecnologias de Informação')"))
			return false;
		return true;
	}

	/**
	 * Carrega o conteudo da tabela 'inscricao', recorrendo à execução de 'Batch'.
	 * Não faz commit nem rollback, porque vai ser executada no contexto de uma transação
	 * 
	 * @return true se correr bem
	 */
	public static boolean carregarInscricao() {
		String[] inserts = { 
				"insert into inscricao (numero, ano, nota, codigo) values (1, 2021, NULL, 'SBD')",
				"insert into inscricao (numero, ano, nota, codigo) values (2, 2020, 10.0, 'SBD')",
				"insert into inscricao (numero, ano, nota, codigo) values (3, 2020, 15.0, 'SBD')",
				"insert into inscricao (numero, ano, nota, codigo) values (4, 2020, 10.0, 'SBD')",
				"insert into inscricao (numero, ano, nota, codigo) values (6, 2021, NULL, 'SBD')",
				"INSERT INTO INSCRICAO (numero, codigo, ano, nota) VALUES (7, 'SBD', 2018, NULL),"+ 
																		 "(7, 'SBD', 2019, 18.0),"+
																		 "(7, 'SBD', 2020, 19.0),"+
																		 "(7, 'SBD', 2021, 17.0),"+
																		 "(7, 'SBD', 2023, NULL),"+
																		 "(7, 'SBD', 2022, 13.0),"+
																		 "(7, 'SdI', 2019, NULL),"+
																		 "(7, 'SdI', 2020, 12.0),"+
																		 "(7, 'SdI', 2021, 9.0),"+
																		 "(7, 'SdI', 2022, 7.0)",
				"insert into inscricao (numero, ano, nota, codigo) values (8, 2021, 15.0, 'SBD')",
				"insert into inscricao (numero, ano, nota, codigo) values (9, 2020, 13.0, 'SBD')",
				"insert into inscricao (numero, ano, nota, codigo) values (10,2021, NULL, 'SBD')",
				"insert into inscricao (numero, ano, nota, codigo) values (11,2021, 14.2, 'SBD')",
				"insert into inscricao (numero, ano, nota, codigo) values (12,2020, 18.0, 'SBD')",
				"insert into inscricao (numero, ano, nota, codigo) values (13,2020, 16.0, 'SBD')",
				"insert into inscricao (numero, ano, nota, codigo) values (14,2020, 14.0, 'SdI')",
				"insert into inscricao (numero, ano, nota, codigo) values (15,2020, 15.0, 'SdI')",
				"insert into inscricao (numero, ano, nota, codigo) values (16,2021, 11.0, 'SdI')",
				"insert into inscricao (numero, ano, nota, codigo) values (18,2020, 11.0, 'SdI')",
				"insert into inscricao (numero, ano, nota, codigo) values (19,2021, 13.1, 'SdI')",
				"insert into inscricao (numero, ano, nota, codigo) values (20,2021, 16.0, 'SdI')",
				"insert into inscricao (numero, ano, nota, codigo) values (21,2021, 17.0, 'SdI')",
				"insert into inscricao (numero, ano, nota, codigo) values (22,2021, 12.0, 'SdI')",
				"insert into inscricao (numero, ano, nota, codigo) values (14,2020, 13.0, 'ICD')",
				"insert into inscricao (numero, ano, nota, codigo) values (15,2020, 8.0, 'ICD')",
				"insert into inscricao (numero, ano, nota, codigo) values (15,2021, NULL, 'ICD')",
				"insert into inscricao (numero, ano, nota, codigo) values (16,2021, 13.0, 'ICD')",
				"insert into inscricao (numero, ano, nota, codigo) values (16,2022, NULL, 'SdI')",
				"insert into inscricao (numero, ano, nota, codigo) values (18,2020, 10.0, 'ICD')",
				"insert into inscricao (numero, ano, nota, codigo) values (19,2021, 18.1, 'ICD')",
				"insert into inscricao (numero, ano, nota, codigo) values (20,2020, 7.0, 'ICD')",
				"insert into inscricao (numero, ano, nota, codigo) values (21,2021, 15.0, 'ICD')",
				"insert into inscricao (numero, ano, nota, codigo) values (22,2021, 14.0, 'ICD')"};
		return dados.executaBatch(inserts);
	}

	/**
	 * 📝 Cria/Atualiza comentários de metadados para tabelas e colunas na base de dados 
	 * dentro do contexto de uma Transação.
	 * ⚠️ Nota: O MySQL executa um COMMIT implícito em comandos ALTER TABLE,
	 * o que limita a eficácia do rollback para a operação de comentar.
	 *
	 * @return true se todos os comentários foram aplicados e commitados com sucesso, 
	 * false caso contrário (rollback ou falha na conexão).
	 */
	public static boolean criarComentarios() {
	    Configura cfg = new Configura();
	    // Mapa de comentários permanece inalterado
	    Map<String, String> comentarios = Map.ofEntries(
	        Map.entry("aluno", "Armazena dados sobre os alunos"),              
	        Map.entry("aluno.numero", "Número único do aluno (Chave Primária)"),
	        Map.entry("aluno.nome", "Nome completo do aluno"),
	        Map.entry("aluno.genero","Género do aluno: \"f\" (feminino), \"m\" (masculino) ou \"x\" (desconhecido/default)"),
	        Map.entry("aluno.nascido","Data de nascimento do aluno. Deve ser no passado"),
	        Map.entry("disciplina","Armazena dados sobre as disciplinas"),
	        Map.entry("disciplina.codigo","Código único da disciplina (Chave Primária)"),
	        Map.entry("disciplina.designacao","Nome único da disciplina. (Chave Candidata)"),
	        Map.entry("inscricao","Regista as inscrições/avaliações dos alunos nas disciplinas"),
	        Map.entry("inscricao.numero","Número do aluno inscrito (Chave Estrangeira para ALUNO)"),
	        Map.entry("inscricao.codigo","Código da disciplina (Chave Estrangeira para DISCIPLINA)"),
	        Map.entry("inscricao.ano","Ano letivo da inscrição."),
	        Map.entry("inscricao.nota","Nota final na disciplina (NULL se não avaliado). Deve ser entre 10.00 e 20.00"),
	        Map.entry("foto","Fotografia do aluno"),
	        Map.entry("foto.numero","Número do aluno ao qual pertence a fotografia (Chave Estrangeira para ALUNO)"),
	        Map.entry("foto.conteudo", "Conteudo binário da fotografia em '.jpg'") );
	            
	    Connection con = null;
	    boolean sucesso = false;

	    try {
	        // ⚙️ Obtém a ligação à base de dados
	        con = cfg.getConnection();
	        
	        // 1. INICIAR TRANSAÇÃO: Desliga o auto-commit para controlo manual
	        con.setAutoCommit(false); 
	        System.out.println("🔄 A carregar comentários para " + cfg.getSGBD() + "... Transação iniciada.");
	        
	        for (Map.Entry<String, String> comentario : comentarios.entrySet()) {
	            String key = comentario.getKey();
	            String texto = comentario.getValue();
	            
	            // Verifica se é um comentário de coluna (contém o ponto '.')
	            if (key.contains(".")) {
	                int index = key.lastIndexOf('.');
	                String objeto = key.substring(0, index);        // Nome da Tabela/Vista
	                
	                // 🛠️ Extrai o nome da Coluna (à direita do ponto)
	                String coluna = key.substring(index + 1);       
	                
	                // Atualiza o comentário da Coluna
	                updateColumnComment(con, cfg.getSGBD(), objeto, coluna, texto);
	            } else {
	                // Atualiza o comentário da Tabela ou Vista
	                updateTableOrViewComment(con, cfg.getSGBD(), "TABLE", key, texto);
	            }
	        }
	        
	        // 2. COMMIT: Confirma todas as alterações se o loop for bem-sucedido
	        con.commit(); 
	        System.out.println("✅ Os comentários foram criados com sucesso.");
	        sucesso = true;
	        
	    } catch (SQLException e) {
	        System.err.println("❌ Falha de SQL no carregamento dos comentários. Tentando Rollback...");
	        System.err.println("Detalhes: " + e.getMessage());

	        // 3. ROLLBACK: Reverte todas as operações em caso de erro
	        if (con != null) {
	            try {
	                con.rollback();
	                System.err.println("🛑 Rollback executado com sucesso. Nenhuma alteração foi persistida na DB.");
	            } catch (SQLException rollbackEx) {
	                System.err.println("❌ Falha crítica ao executar o Rollback: " + rollbackEx.getMessage());
	            }
	        }
	    } finally {
	        // 4. FECHAR LIGAÇÃO
	        if (con != null) {
	            try {
	                // Restaura o auto-commit e fecha a conexão
	                if (!con.getAutoCommit()) {
	                    con.setAutoCommit(true);
	                }
	                con.close();
	            } catch (SQLException closeEx) {
	                System.err.println("❌ Erro ao fechar a conexão: " + closeEx.getMessage());
	            }
	        }
	    }
	    return sucesso;
	}
		/**
		 * 🛠️ Método de conveniência para atualizar o comentário de uma coluna,
		 * delegando a chamada para o método específico 
		 * da base de dados (MySQL ou SQL Server) com base no parâmetro dbType.
		 *
		 * @param con A ligação ativa à base de dados.
		 * @param dbType O tipo de SGBD (ex: "MySQL" ou "SQLServer").
		 * @param tableName O nome da tabela.
		 * @param columnName O nome da coluna a modificar.
		 * @param newComment O novo texto do comentário.
		 * @throws SQLException Se ocorrer um erro SQL durante a execução.
		 * @throws IllegalArgumentException Se o tipo de base de dados não for reconhecido.
		 */
		public static void updateColumnComment(Connection con, Configura.SGBD dbType, String tableName, String columnName, String newComment) throws SQLException {
					    
		    // O tipo de objeto a ser atualizado é sempre "COLUMN" neste método de conveniência
		    final String objectType = "COLUMN"; 
		    if (dbType==SGBD.MySQL) {
		        updateObjectCommentMySQL(con, objectType, tableName, columnName, newComment);		        
		    } else if (dbType==SGBD.SQLServer) {
		        updateObjectCommentSQLServer(con, objectType, tableName, columnName, newComment);		        
		    } else {
		    		System.err.println("Falha de configuração, Sistema de Gestão de Bases de Dados desconhecido!");
		    }
		}		
		/**
		 * 🛠️ Método de conveniência para atualizar o comentário de uma Tabela ou Vista.
		 *
		 * @param con A ligação ativa à base de dados MySQL.
		 * @param dbType Sistema de Gestão de Bases de Dados MySQL/SQLServer.
		 * @param objectType O tipo de objeto, deve ser "TABLE" ou "VIEW".
		 * @param objectName O nome da Tabela ou Vista.
		 * @param newComment O novo texto do comentário.
		 * @throws SQLException Se ocorrer um erro SQL.
		 * @throws IllegalArgumentException Se objectType não for "TABLE" ou "VIEW".
		 */
		public static void updateTableOrViewComment(Connection con, Configura.SGBD dbType, String objectType, String objectName, String newComment) throws SQLException {
		    
		    String type = objectType.toUpperCase();
		    
		    if (!type.equals("TABLE") && !type.equals("VIEW")) {
		        throw new IllegalArgumentException("Tipo de objeto inválido. Este método é apenas para 'TABLE' ou 'VIEW'.");
		    }
		    if(dbType==Configura.SGBD.MySQL)
		    		updateObjectCommentMySQL(con, type, objectName, null, newComment);
		    else if(dbType==Configura.SGBD.SQLServer)
		    			updateObjectCommentSQLServer(con, type, objectName, null, newComment);
		    		else
		    			System.err.println("Falha de configuração, Sistema de Gestão de Bases de Dados desconhecido!");
		}
		/**
		 * 📝 Atualiza o comentário de uma Coluna, Tabela ou Vista no MySQL.
		 * Usa uma abordagem híbrida (Metadados + SHOW CREATE TABLE) para garantir a integridade dos tipos 
		 * de dados (DECIMAL, DATE, BLOB/TEXT) e a validade sintática do comando ALTER TABLE, removendo 
		 * cláusulas inválidas e redundantes.
		 *
		 * @param con A ligação ativa à base de dados MySQL.
		 * @param objectType O tipo de objeto a comentar (ex: "TABLE", "VIEW", "COLUMN").
		 * @param objectName O nome da Tabela ou Vista.
		 * @param subObjectName O nome da Coluna (apenas necessário se objectType for "COLUMN", caso contrário null).
		 * @param newComment O novo texto do comentário.
		 * @throws SQLException Se ocorrer um erro SQL.
		 */
		public static void updateObjectCommentMySQL(Connection con, String objectType, String objectName, String subObjectName, String newComment) throws SQLException {

		    String safeComment = newComment.replace("'", "''"); 
		    String sqlAlter;
		    
		    // 1. Lógica para Tabela ou Vista (Sintaxe Simples)
		    if (objectType.equalsIgnoreCase("TABLE") || objectType.equalsIgnoreCase("VIEW")) {
		        sqlAlter = String.format("ALTER TABLE `%s` COMMENT = '%s'", objectName, safeComment);
		        
		    } 
		    
		    // 2. Lógica para Coluna (Híbrida: Metadados + Regex)
		    else if (objectType.equalsIgnoreCase("COLUMN")) {
		        if (subObjectName == null || subObjectName.isEmpty()) {
		             throw new IllegalArgumentException("O nome da coluna (subObjectName) é obrigatório para objectType 'COLUMN'.");
		        }
		        
		        // A. Obter DDL Completo da Tabela (Necessário para extrair cláusulas como DEFAULT)
		        String sqlShow = "SHOW CREATE TABLE `" + objectName + "`";
		        String createTableSQL = null;

		        try (Statement stm = con.createStatement();
		             ResultSet rs = stm.executeQuery(sqlShow)) {
		            if (rs.next()) 
		            		createTableSQL = rs.getString(2);
		            else throw new SQLException("Objeto não encontrado: " + objectName);
		        }

		        // B. EXTRAÇÃO HÍBRIDA: Obter tipo, precisão e nulidade do JDBC.
		        DatabaseMetaData metaData = con.getMetaData();
		        String tipoBase = null;
		        int tamanho = 0;
		        int escala = 0; 
		        String nulidade = "";
		        try (ResultSet rs = metaData.getColumns(cfg.getDTB(), null, objectName, subObjectName)) {
		            if (rs.next()) {
		                tipoBase = rs.getString("TYPE_NAME");
		                tamanho = rs.getInt("COLUMN_SIZE");
		                escala = rs.getInt("DECIMAL_DIGITS");
		                String isNullable = rs.getString("IS_NULLABLE");
		                
		                // Mapeamento de nulidade
		                nulidade = "NO".equalsIgnoreCase(isNullable) ? " NOT NULL" : ""; 
		            }
		        }
		        
		        if (tipoBase == null) {
		            throw new SQLException("Coluna '" + subObjectName + "' não encontrada nos metadados.");
		        }
		        
		        // C. RECONSTRUÇÃO SEGURA DO DDL (Garante (P,S) e evita (N) em tipos fixos)
		        StringBuilder ddlBuilder = new StringBuilder();
		        ddlBuilder.append(tipoBase);

		        // Tipos de dados que NÃO podem ter tamanho ou precisão (evita erros em DATE, BLOB, INT, etc.)
		        boolean isFixedSizeOrNoLengthType = tipoBase.matches("(?i)DATE|TIME|TIMESTAMP|YEAR|INT|BIGINT|TINYINT|MEDIUMBLOB|LONGBLOB|TINYBLOB|BLOB|MEDIUMTEXT|LONGTEXT|TINYTEXT|TEXT");

		        if (escala > 0) { // Tipo como DECIMAL(P, S)
		             ddlBuilder.append(String.format("(%d, %d)", tamanho, escala));
		        } else if (tamanho > 0 && !isFixedSizeOrNoLengthType) {
		             // Tipos como VARCHAR(L), CHAR(L), etc., que aceitam tamanho.
		             ddlBuilder.append(String.format("(%d)", tamanho));
		        }
		        
		        // D. EXTRAÇÃO DA CLÁUSULA DEFAULT (usando Regex no DDL completo)
		        String defaultRegex = "(?i)DEFAULT\\s+('.*?'|\\S+)";
		        Matcher defaultMatcher = Pattern.compile(defaultRegex).matcher(createTableSQL);
		        String defaultClause = "";
		        
		        if (defaultMatcher.find()) {
		            defaultClause = " " + defaultMatcher.group(0).trim();
		            
		            // Limpa o 'DEFAULT NULL' redundante se o campo já não for NOT NULL
		            if (nulidade.isEmpty() && defaultClause.toUpperCase().contains("NULL")) {
		                defaultClause = ""; 
		            }
		        }

		        // E. MONTAGEM INICIAL DA DEFINIÇÃO
		        String cleanDefinition = ddlBuilder.toString() + defaultClause + nulidade;
		        
		        // F. LIMPEZA FINAL: Remove cláusulas inválidas e redundâncias de sintaxe
		        
		        // Remove cláusulas de CHARSET e COLLATE (inválidas no CHANGE COLUMN)
		        cleanDefinition = cleanDefinition.replaceAll("(?i)\\s+DEFAULT\\s+CHARSET=\\S+", " ").trim();
		        cleanDefinition = cleanDefinition.replaceAll("(?i)\\s+CHARACTER\\s+SET\\s+\\S+", " ").trim();
		        cleanDefinition = cleanDefinition.replaceAll("(?i)\\s+COLLATE\\s+\\S+", " ").trim();

		        // Substitui a sequência inválida pelo DDL correto: ' NOT NULL'
		        cleanDefinition = cleanDefinition.replaceAll("(?i)\\s+DEFAULT\\s+NULL\\s*[,]\\s*NOT\\s+NULL", " NOT NULL").trim();
		        cleanDefinition = cleanDefinition.replaceAll("(?i)\\s+DEFAULT\\s+NULL\\s+NOT\\s+NULL", " NOT NULL").trim();
		        
		        // Remove cláusulas de chave (por segurança)
		        cleanDefinition = cleanDefinition.replaceAll("(?i)\\s+PRIMARY\\s+KEY", " ").trim();
		        cleanDefinition = cleanDefinition.replaceAll("(?i)\\s+UNIQUE\\s+KEY", " ").trim();
		        cleanDefinition = cleanDefinition.replaceAll("(?i)\\s+AUTO_INCREMENT", " ").trim();
		        cleanDefinition = cleanDefinition.replaceAll("(?i)\\s+KEY", " ").trim(); 
		        cleanDefinition = cleanDefinition.replaceAll("(?i)\\s+REFERENCES.*", " ").trim(); 
		        cleanDefinition = cleanDefinition.replaceAll(",\\s*$", " ").trim(); // Remove vírgulas soltas no final
		        
		        cleanDefinition = cleanDefinition.trim() + " "; 

		        // G. Construir o Novo Comando ALTER TABLE CHANGE COLUMN
		        sqlAlter = String.format(
		            "ALTER TABLE `%s` CHANGE COLUMN `%s` `%s` %s COMMENT '%s'",
		            objectName,
		            subObjectName,
		            subObjectName,
		            cleanDefinition, 
		            safeComment
		        );
		        
		    } else {
		         throw new IllegalArgumentException("Tipo de objeto inválido. Use 'TABLE', 'VIEW' ou 'COLUMN'.");
		    }

		    // 3. Executar o Comando
		    System.out.println("SQL a executar: " + sqlAlter);
		    try (Statement stm = con.createStatement()) {
		        stm.executeUpdate(sqlAlter);
		        
		        String logMessage = "Comentário de " + objectType + " '" + objectName;
		        if (subObjectName != null && !subObjectName.isEmpty()) {
		            logMessage += "." + subObjectName;
		        }
		        System.out.println("✅ " + logMessage + "' atualizado no MySQL.");
		    }
		}
	/**
	 * 📝 Atualiza o comentário (Extended Property 'MS_Description') de uma Tabela, 
	 * Vista ou Coluna no SQL Server.
	 * O método executa um bloco T-SQL que trata da lógica de ADD ou UPDATE.
	 *
	 * @param con A ligação ativa à base de dados SQL Server.
	 * @param objectType O tipo de objeto a comentar (ex: "TABLE", "VIEW", "COLUMN").
	 * @param objectName O nome da Tabela ou Vista.
	 * @param subObjectName O nome da Coluna (apenas necessário se objectType for "COLUMN", caso contrário null).
	 * @param newComment O novo texto do comentário.
	 * @throws SQLException Se ocorrer um erro SQL.
	 */
	public static void updateObjectCommentSQLServer(Connection con, String objectType, String objectName, String subObjectName, String newComment) throws SQLException {
	    
	    // 1. Preparação
	    String safeComment = newComment.replace("'", "''"); // Escapar aspas simples
	    String schemaName = "dbo"; // O schema padrão no SQL Server

	    String level1Type; // TABLE ou VIEW
	    String level2Type; // COLUMN ou NULL
	    String level2Name; // Nome da coluna ou NULL
	    
	    // 2. Determinar os Níveis de Propriedade
	    switch (objectType.toUpperCase()) {
	        case "VIEW":
	            level1Type = "VIEW";
	            level2Type = "NULL";
	            level2Name = "NULL";
	            break;
	        case "COLUMN":
	            level1Type = "TABLE"; // A coluna é um objeto de 2º nível de uma TABLE
	            level2Type = "COLUMN";
	            if (subObjectName == null || subObjectName.isEmpty()) {
	                 throw new IllegalArgumentException("O nome da coluna (subObjectName) é obrigatório para objectType 'COLUMN'.");
	            }
	            level2Name = subObjectName;
	            break;
	        case "TABLE":
	        default:
	            level1Type = "TABLE";
	            level2Type = "NULL";
	            level2Name = "NULL";
	            break;
	    }

	    // 3. Construção do Bloco T-SQL (Baseado no tipo de objeto)
	    // As variáveis @level1name (Tabela/Vista) e @level2name (Coluna) são injetadas.
	    String tsql = String.format(
	        // Bloco IF EXISTS (para verificar se o comentário já existe)
	        "IF EXISTS ( " +
	            "SELECT 1 FROM sys.extended_properties " +
	            "WHERE major_id = OBJECT_ID(N'%1$s') " +
	            "AND minor_id = %s " + // Lógica de identificação do objeto de nível 2 (coluna ou 0 para tabela/vista)
	            "AND name = N'MS_Description' " +
	        ") " +
	        "BEGIN " +
	            // UPDATE: Se o comentário existe
	            "EXEC sys.sp_updateextendedproperty " +
	                "@name=N'MS_Description', @value=N'%4$s', " +
	                "@level0type=N'SCHEMA', @level0name=N'%5$s', " +
	                "@level1type=N'%6$s', @level1name=N'%1$s', " +
	                "@level2type=%7$s, @level2name=%8$s; " +
	        "END " +
	        "ELSE " +
	        "BEGIN " +
	            // ADD: Se o comentário não existe
	            "EXEC sys.sp_addextendedproperty " +
	                "@name=N'MS_Description', @value=N'%4$s', " +
	                "@level0type=N'SCHEMA', @level0name=N'%5$s', " +
	                "@level1type=N'%6$s', @level1name=N'%1$s', " +
	                "@level2type=%7$s, @level2name=%8$s; " +
	        "END",
	        
	        objectName, // %1$s: Nome da Tabela/Vista
	        level2Name.equals("NULL") ? "0" : "COLUMNPROPERTY(OBJECT_ID(N'" + objectName + "'), N'" + level2Name + "', 'ColumnID')", // Lógica para minor_id (0 para Tabela/Vista, ColumnID para Coluna)
	        "", // Posição 3 não usada
	        safeComment, // %4$s: O valor do novo comentário
	        schemaName, // %5$s: dbo
	        level1Type, // %6$s: TABLE ou VIEW
	        level2Type.equals("NULL") ? "NULL" : "N'" + level2Type + "'", // %7$s: COLUMN ou NULL
	        level2Name.equals("NULL") ? "NULL" : "N'" + level2Name + "'"  // %8$s: Nome da Coluna ou NULL
	    );
	    
	    // 4. Executar o Bloco T-SQL
	    System.out.println("T-SQL a executar (bloco completo omitido por brevidade)...");
	    try (Statement stm = con.createStatement()) {
	        // Execute o SQL de forma segura
	        stm.executeUpdate(tsql);
	        
	        String logMessage = "Comentário de " + objectType + " '" + objectName;
	        if (!level2Name.equals("NULL")) {
	            logMessage += "." + level2Name;
	        }
	        System.out.println("✅ " + logMessage + "' atualizado no SQL Server.");
	    }
	}
	/**
	 * Carrega, no contexto de uma transacção as tabelas 'aluno', 'disciplina' e
	 * 'inscricao'. Caso ocorra algum erro a transacção é desfeita, repondo a
	 * situação anterior à execução.
	 * 
	 * @return true se correu bem
	 */
	public static boolean carregarTabelas() {
		boolean ok = false;
		Connection con=dados.getLigacao();
		try {
			con.setAutoCommit(false);
		} catch (SQLException e) {
			Console.writeLine("O carregamento das Tabelas 'aluno', 'disciplina', 'foto' e 'inscricao' não teve sucesso.");
			System.err.println("-----SQLException-----");
			System.err.println("SQLState:  " + e.getSQLState());
			System.err.println("Message:  " + e.getMessage());
			System.err.println("Vendor:  " + e.getErrorCode());
			System.err.println("Autocommit, SQLException: " + e.getMessage());
			return false;
		}
		Console.writeLine("Carregamento das Tabelas 'aluno', 'disciplina', 'foto' e 'inscricao'...");
		Console.writeLine("Carregar Tabela 'aluno'...");
		if (carregarAluno()) {
			Console.writeLine("Tabela 'aluno' carregada com sucesso!");
			Console.writeLine("Carregar Tabela 'disciplina'...");
			if (carregarDisciplina()) {
				Console.writeLine("Tabela 'disciplina' carregada com sucesso!");
				Console.writeLine("Carregar Tabela 'inscricao'...");
				if (carregarInscricao()) {
					Console.writeLine("Tabela 'inscricao' carregada com sucesso!");
					Console.writeLine("Carregar Tabela 'foto'...");
					if (carregarFoto(pathFotos)) {
						Console.writeLine("Tabela 'foto' carregada com sucesso!");
						ok = true;
					}
				}
			}
		}
		if (ok)
			try {
				con.commit();
				Console.writeLine(
						"O carregamento das Tabelas 'aluno', 'disciplina', 'inscricao' e 'foto' foi concluido com sucesso.");
			} catch (SQLException e) {
				System.err.println("Commit, SQLException: " + e.getMessage());
				ok = false;
			}
		else
			try {
				con.rollback();
				Console.writeLine(
						"O carregamento das Tabelas 'aluno', 'disciplina', 'foto' e 'inscricao' não teve sucesso.");
			} catch (SQLException e) {
				System.err.println("Rollback, SQLException: " + e.getMessage());
			}
		try {
			con.setAutoCommit(true);
		} catch (SQLException e) {
			System.err.println("Autocommit, SQLException: " + e.getMessage());
			ok=false;
		}
		dados.desligar();
		return ok;
	}

	/**
	 * Cria a tabela 'aluno'. Não faz commit nem rollback, porque vai ser executada
	 * no contexto de uma transação
	 * 
	 * @return true se correr bem
	 */
	public static boolean criarTabAluno() {
		return dados.xDirectiva("create table aluno (" 
				+ "numero               decimal(5) not null,"
				+ "nome                 varchar(150) not null," 
				+ "genero               char(1) not null,"
				+ "nascido              date not null," 
				+ "constraint pk_aluno primary key (numero),"
				+ "constraint ck_genero check (genero IN ('f','m','x','F','M','X'))" 
				+ ")");
	}
	
	/**
	 * Cria a vista 'Inscricoes'. Não faz commit nem rollback, porque vai ser executada
	 * no contexto de uma transação
	 * 
	 * @return true se correu bem
	 */
	public static boolean criarVistaInscricoes() {
		return dados.xDirectiva("CREATE VIEW Inscricoes AS"+
				" SELECT  I.NUMERO,"+
						" I.CODIGO,"+
						" (SELECT DESIGNACAO FROM DISCIPLINA S WHERE S.CODIGO=I.CODIGO) DESIGNACAO,"+
						" MAX(I.ANO) ANO"+
					" FROM INSCRICAO I, DISCIPLINA D"+
					" WHERE I.CODIGO=D.CODIGO AND NOTA IS NULL"+ 
					" GROUP BY 1, 2"+
					" HAVING ANO=(SELECT MAX(ANO) FROM INSCRICAO N WHERE N.NUMERO=I.NUMERO AND N.CODIGO=I.CODIGO)"+ 
					" ORDER BY 1, 2"
					);
	}
	
	/**
	 * Cria a vista 'avaliacoes'. Não faz commit nem rollback, porque vai ser executada
	 * no contexto de uma transação
	 * 
	 * @return true se correu bem
	 */
	public static boolean criarVistaAvaliacoes() {
		return dados.xDirectiva("CREATE VIEW Avaliacoes AS"+
			" SELECT "+
		        " x.numero AS NUMERO,"+
				" MIN(x.ano) AS ANO,"+
				" z.DESIGNACAO,"+
				" x.nota AS NOTA"+
		    " FROM"+
				" (inscricao x,"+ 
		        " (SELECT i.numero AS numero, i.codigo AS codigo, MAX(i.nota) AS MaxNota"+
					" FROM inscricao i"+
					" WHERE i.nota >= 10 AND i.nota <= 20"+
					" GROUP BY 1 , 2) y),"+ 
				" disciplina z"+
			" WHERE"+
					" x.codigo 	= 	z.codigo"+
				" AND x.numero 	= 	y.numero"+
		        " AND x.codigo 	= 	y.codigo"+
		        " AND x.nota 	= 	y.MaxNota"+
		    " GROUP BY 1 , 3 , 4"+
		    " ORDER BY 1 , 2 , 3");		
	}
	
	/**
	 * Cria a vista  que lista os registos em forma de tabela. 
	 * Não faz commit nem rollback, porque vai ser executada
	 * no contexto de uma transação
	 * 
	 * @return true se correu bem
	 */
	public static boolean criarVistaLista() {
		String diretiva= "CREATE VIEW lista AS"+
				" select a.numero, nome,"+
				" if(codigo is null, '-',codigo) codigo,"+
				" if(nota is null,if(ano is null, '-','--?--'),nota) as nota,"+ 
				" if(ano is null, '-',ano) ano,"+ 
				" YEAR(curdate())-YEAR(nascido) -"+
				" ((MONTH(nascido) > MONTH(curdate())) OR"+
				" (MONTH(nascido) = MONTH(curdate())) AND"+
				" (DAY(nascido) > DAY(curdate()))) as idade,"+
				" nascido,"+
				" (select count(*) from disciplina where codigo not in (select codigo from inscricao n where nota is not null and n.numero=a.numero)) as faltam"+
				" from aluno a left join inscricao i on a.numero=i.numero"+ 
				" order by faltam, numero, codigo, nota desc, ano desc";

			if(new Configura().isSQLServer())
				diretiva = diretiva.replaceAll("if(", "iif(");
		return dados.xDirectiva(diretiva);
	}
	
	/**
	 * Cria a tabela 'disciplina'. Não faz commit nem rollback, porque vai ser
	 * executada no contexto de uma transação
	 * 
	 * @return true se correu bem
	 */
	public static boolean criarTabDisciplina() {
		return dados.xDirectiva("create table disciplina (" 
				+ "codigo               char(4) not null,"
				+ "designacao           char(60) not null," 
				+ "constraint pk_disciplina primary key (codigo),"
				+ "constraint ak_designacao UNIQUE (designacao)" 
				+ ")");
	}

	/**
	 * Cria a tabela 'foto'. Não faz commit nem rollback, porque vai ser executada
	 * no contexto de uma transacção.
	 * 
	 * @return true se correu bem
	 */
	public static boolean criarTabFoto() {
		if(new Configura().isMySQL())
			return dados.xDirectiva("CREATE TABLE foto (" + "  numero decimal(5) NOT NULL COMMENT 'Número do estudante',"
					+ "  conteudo mediumblob NOT NULL COMMENT 'Conteudo da fotografia',"
					+ "  CONSTRAINT pk_foto PRIMARY KEY (numero),"
					+ "  CONSTRAINT fk_aluno FOREIGN KEY (numero) REFERENCES aluno (numero) ON DELETE CASCADE ON UPDATE CASCADE"
					+ ") COMMENT='Fotografias dos alunos'");
		else if(new Configura().isSQLServer())
			return dados.xDirectiva("CREATE TABLE foto (" + "  numero decimal(5) NOT NULL,"
				+ "  conteudo varbinary(max) NOT NULL," + "  CONSTRAINT pk_foto PRIMARY KEY (numero),"
				+ "  CONSTRAINT fk_foto FOREIGN KEY (numero) REFERENCES aluno (numero) ON DELETE CASCADE ON UPDATE CASCADE" + ")");
		return false;
	}
	
	/**
	 * Cria a tabela 'inscricao'. Não faz commit nem rollback, porque vai ser
	 * executada no contexto de uma transação
	 * 
	 * @return true se correu bem
	 */
	public static boolean criarTabInscricao() {
		return dados.xDirectiva("create table inscricao (" 
				+ "numero               decimal(5) not null,"
				+ "codigo               char(4) not null," 
				+ "ano                  int not null,"
				+ "nota                 decimal(4,2) null,"
				+ "constraint pk_inscricao primary key (numero, codigo, ano),"
				+ "constraint fk1_inscricao FOREIGN KEY (codigo) REFERENCES disciplina (codigo) ON UPDATE CASCADE ON DELETE CASCADE,"
				+ "constraint fk2_inscricao FOREIGN KEY (numero) REFERENCES aluno (numero) ON UPDATE CASCADE,"
				+ "constraint ck_nota CHECK (nota IS NULL OR nota >= 0 AND nota<=20)" 
				+ ")");
	}

	/**
	 * 🏗️ Cria, no contexto de uma transação, as tabelas 'aluno', 'disciplina', 'foto' e
	 * 'inscricao'. Caso ocorra algum erro a transação é desfeita, 
	 * repondo a situação anterior à execução.
	 * @return true se todas as tabelas forem criadas com sucesso.
	 */
	public static boolean criarTabelas() {
	    boolean sucesso = false;    
	    // 1. Iniciar a Transação (Desligar AutoCommit)
	    Connection con=dados.getLigacao();
	    try {
	    		if (con == null) {
	    			System.err.println("❌ Falha crítica: A ligação à base de dados é nula.");
	            return false;
	        }
	        con.setAutoCommit(false);
	        Console.writeLine("Iniciando Transação... 🚀");
	    } catch (SQLException e) {
	    		System.err.println("❌ Falha crítica ao desativar AutoCommit: " + e.getMessage());
	        return false;
	    }

	    // 2. Executar Criação das Tabelas
	    try {
	        Console.writeLine("Criação das Tabelas 'aluno', 'disciplina', 'foto' e 'inscricao'...");

	        // Usamos uma abordagem sequencial e simples, verificando o sucesso em cada passo.
	        if (!executarCriacao("aluno", () -> criarTabAluno())) return false;
	        if (!executarCriacao("disciplina", () -> criarTabDisciplina())) return false;
	        if (!executarCriacao("foto", () -> criarTabFoto())) return false;
	        if (!executarCriacao("inscricao", () -> criarTabInscricao())) return false;
	        
	        // Se todas as tabelas foram criadas, criar os comentários
	        if (criarComentarios()) {
	            sucesso = true;
	        } else {
	        		System.err.println("⚠️ Falha ao criar os comentários!");
	        }

	    } catch (Exception e) {
	        // Captura quaisquer exceções de tempo de execução nos métodos criarTab...()
	        System.err.println("❌ Erro inesperado durante a criação das tabelas: " + e.getMessage());
	        sucesso = false;
	    }

	    // 3. Finalizar a Transação (Commit ou Rollback)
	    try {
	        if (sucesso) {
	            con.commit();
	            Console.writeLine("✅ Sucesso! Todas as Tabelas e comentários foram criados.");
	        } else {
	            con.rollback();
	            System.err.println("↩️ Rollback! A criação das Tabelas não teve sucesso. Nenhuma alteração foi gravada.");
	        }
	    } catch (SQLException e) {
	    		System.err.println("🚨 Falha ao finalizar a transação (commit/rollback): " + e.getMessage());
	        return false;
	    } finally {
	        // 4. Restaurar AutoCommit
	        try {
	            con.setAutoCommit(true);
	        } catch (SQLException e) {
	        		System.err.println("🚨 Falha ao restaurar AutoCommit: " + e.getMessage());
	             return false;
	        }
	    }
	    
	    return sucesso;
	}

	/**
	 * Método auxiliar para encapsular a lógica de criação de tabela e feedback.
	 * Assumindo que 'Runnable' ou uma interface funcional similar pode ser usada.
	 * @param nome O nome da tabela.
	 * @param criacao O método que executa a criação da tabela (ex: criarTabAluno()).
	 * @return true se a criação foi bem-sucedida, false caso contrário.
	 */
	private static boolean executarCriacao(String nome, java.util.function.Supplier<Boolean> criacao) {
	    Console.writeLine("Criar Tabela '" + nome + "'...");
	    if (criacao.get()) {
	        Console.writeLine("Tabela '" + nome + "' criada. ✔️");
	        return true;
	    } else {
	        Console.writeLine("❌ Falhou a criação da tabela '" + nome + "'!");
	        return false;
	    }
	}
	
	/**
	 * 👁️ Cria, no contexto de uma transacção, as vistas 'inscricoes', 'avaliações' e 'lista'.
	 * Em caso de erro, a transacção é desfeita, repondo o estado anterior.
	 * * @return true se todas as vistas forem criadas com sucesso, false caso contrário.
	 */
	public static boolean criarVistas() {
	    // 💡 Assume-se que 'dados.getLigacao()' devolve a conexão ativa.
	    Connection con = dados.getLigacao(); 
	    boolean sucesso = false;
	    
	    // 1. Iniciar a Transação (Desligar AutoCommit)
	    try {
	        con.setAutoCommit(false);
	        Console.writeLine("Iniciando Transação para Vistas... 🚀");
	    } catch (SQLException e) {
	        Console.writeLine("❌ Falha crítica ao desativar AutoCommit.");
	        return false;
	    }

	    // 2. Executar Criação das Vistas (Fluxo Linear)
	    try {
	        Console.writeLine("Criação das Vistas 'inscricoes', 'avaliações' e 'lista'...");

	        // Verifica a criação sequencialmente. Se uma falhar, retorna false imediatamente.
	        if (!executarCriacaoDeVista("inscricoes", () -> criarVistaInscricoes())) return false;
	        if (!executarCriacaoDeVista("avaliações", () -> criarVistaAvaliacoes())) return false;
	        
	        // A última vista é criada e define o sucesso se não houver retorno antecipado
	        if (executarCriacaoDeVista("lista", () -> criarVistaLista())) {
	            sucesso = true;
	        }

	    } catch (Exception e) {
	        // Captura quaisquer exceções de tempo de execução nos métodos de criação
	        Console.writeLine("❌ Erro inesperado durante a criação das vistas: " + e.getMessage());
	        sucesso = false;
	    }

	    // 3. Finalizar a Transação (Commit ou Rollback)
	    try {
	        if (sucesso) {
	            con.commit();
	            Console.writeLine("✅ Sucesso! Todas as Vistas foram criadas.");
	        } else {
	            con.rollback();
	            Console.writeLine("↩️ Rollback! A criação das Vistas não teve sucesso. Nenhuma alteração foi gravada.");
	        }
	    } catch (SQLException e) {
	        Console.writeLine("🚨 Falha ao finalizar a transação (commit/rollback): " + e.getMessage());
	        return false;
	    } finally {
	        // 4. Restaurar AutoCommit
	        try {
	            con.setAutoCommit(true);
	        } catch (SQLException e) {
	             Console.writeLine("🚨 Falha ao restaurar AutoCommit: " + e.getMessage());
	             return false;
	        }
	    }
	    
	    return sucesso;
	}

	// ----------------------------------------------------

	/**
	 * Método auxiliar para encapsular a lógica de criação de vista e feedback.
	 * * @param nome O nome da vista.
	 * @param criacao O método que executa a criação da vista (ex: criarVistaInscricoes()).
	 * @return true se a criação foi bem-sucedida, false caso contrário.
	 */
	private static boolean executarCriacaoDeVista(String nome, java.util.function.Supplier<Boolean> criacao) {
	    Console.writeLine("Criar Vista '" + nome + "'...");
	    if (criacao.get()) {
	        Console.writeLine("Vista '" + nome + "' criada. ✔️");
	        return true;
	    } else {
	        Console.writeLine("❌ Falhou a criação da Vista '" + nome + "'!");
	        return false;
	    }
	}
	
    /**
     * Obtém os nomes de todas as tabelas (e views) existentes na base de dados, 
     * retornando o resultado como uma lista de strings.
     * Requer que a base de dados esteja configurada na instância.
     * @return Uma lista de strings, onde cada string representa uma linha de output.
     */
    public static List<String> getObjectos() {     
		return getObjectos(false);
    }

    public static List<String> getObjectos(boolean comenta) {     
		return Configura.getObjetos(comenta);
    }
    
    /**
     * Lista as tabelas/views da base de dados e imprime cada linha na consola.
     */
    public static void listarObjectos() {
        List<String> tableNames = Configura.getObjetos(true);;
        if (tableNames.isEmpty()) {
            Console.writeLine("⚠️ Nenhuma tabela ou view encontrada, ou houve algum erro.");
            return;
        }
        Console.writeLine("🔍 A consultar tabelas na base de dados: ");
        for (String name : tableNames)
            Console.writeLine("-> "+name); 
        Console.writeLine("⚙️ Tabelas e Views encontradas (" + tableNames.size() +")");
    }
    
	/**
	 * Executa a aplicação de Gestor Académico, apresentando o menu principal
	 * e submenus para as operações de administração, gestão de dados e relatórios.
	 * @param args nenhum
	 */
	public static void main(String[] args) {
	    char opcao; // Variável para armazenar a opção selecionada pelo utilizador.
	    do {
	        // 🏫 Menu Principal
	        Console.writeLine("\n🏫 *** Menu do Gestor Académico ***");
	        Console.writeLine("🛑 0. Terminar");
	        Console.writeLine("⚙️ 1. Administração");
	        Console.writeLine("🎓 2. Alunos");
	        Console.writeLine("📚 3. #Disciplinas");
	        Console.writeLine("💯 4. Avaliações");
	        Console.writeLine("📊 5. Relatórios");
            	        
	        Console.writeLine("Opção: ");
	        opcao = Console.readChar(); // Lê a opção
	        
	        switch (opcao) {
	            case '1':
	                // --- SUBMENU ADMINISTRAÇÃO ---
	                do {
	                    Console.writeLine("\n⚙️ > Administração");
	                    Console.writeLine("🧱  a. Criar base de dados");
	                    Console.writeLine("➕  b. Criar tabelas/vistas");
	                    Console.writeLine("📑  c. Listar tabelas/vistas");
	                    Console.writeLine("🗄️  d. Carregar tabelas");
	                    Console.writeLine("🗑️  e. Apagar tabelas");
	                    Console.writeLine("➖  f. Remover tabelas/vistas");
	                    Console.writeLine("🧹  g. #Eliminar base de dados");
	                    Console.writeLine("🔄  h. #Exportar/Importar tabelas");
	                    Console.writeLine("🔙  z. Voltar ao Menu Principal");
	                    
	                    Console.writeLine("Opção: ");
	                    opcao = Console.readChar();
	                    
	                    // Instância temporária para operações DDL/DML, usando a configuração por omissão
	                    Configura cfg = new Configura(); 
	                    
	                    switch (Character.toLowerCase(opcao)) {
	                        case 'a':
	                            // ⚠️ Criação de Base de Dados
	                            System.out.println("⚠️ Tipicamente, a criação de bases de dados não acontece em produção!");
	                            System.out.println("🛢️ A criar a base de dados...");
	                            if (cfg.criarBaseDeDados()) {
	                                System.out.println("✅ Operação de Criação de DB concluída.");
	                            }
	                            break;
	                        case 'b':
	                            // ⚠️ Criação de Tabelas/Vistas (DDL)
	                            System.out.println("⚠️ Tipicamente, a criação de tabelas/vistas não acontece em produção!");
	                            if(criarTabelas()) {
	                                System.out.println("➕ Tabelas criadas. A criar vistas...");
	                                criarVistas();
	                                System.out.println("✅ Tabelas e Vistas criadas.");
	                            } else {
	                                System.err.println("❌ Falha na criação de tabelas.");
	                            }
	                            break;
	                        case 'c':
	                            // Consultar Catalogo
	                            System.out.println("📑 A consultar a lista de tabelas/vistas...");
	                            listarObjectos();
	                            System.out.println("✅ Lista de tabelas/vistas completa.");
	                            break;
	                        case 'd':
	                            // Carregamento de Dados (DML)
	                            System.out.println("🗄️ A carregar dados iniciais nas tabelas...");
	                            carregarTabelas();
	                            System.out.println("✅ Dados carregados.");
	                            break;
	                        case 'e':
	                            // Apagar (Limpar) Dados (DML - DELETE)
	                            System.out.println("🗑️ A apagar todos os registos das tabelas...");
	                            apagarTabelas();
	                            System.out.println("✅ Dados apagados (Tabelas vazias).");
	                            break;
	                        case 'f':
								// ⚠️ Remoção de Tabelas/Vistas (DDL - DROP)
								System.out.println(
										"⚠️ Tipicamente, a remoção de tabelas/vistas não acontece em produção!");
								if (removerTabelas()) {
									System.out.println("➖ Tabelas removidas. A remover vistas...");
									removerVistas();
									System.out.println("✅ Tabelas e Vistas removidas.");
								} else {
									System.err.println("❌ Falha na remoção de tabelas.");
								}
	                            break;
	                        case 'g':
								// ⚠️ Eliminação de Base de Dados
								System.out.println(
										"⚠️ Tipicamente, a eliminação de bases de dados não acontece em produção!");
								System.out.println("🧹 A eliminar a base de dados...");
								System.out.println("*** 🚧 Falta implementar ❓ ***");
	                            break;
	                        case 'h':
								// Exportação/Importação de Dados
								System.out.println(
										"⚠️ Tipicamente, a exportação/importação de dados não acontece em produção!");
								System.out.println("🔄 A iniciar exportação/importação de tabelas...");
								System.out.println("*** 🚧 Falta implementar ❓ ***");
								break;
	                        case 'z':
	                            System.out.println("↩️ Voltando ao menu principal...");
	                            break;
	                        default:
	                            Console.writeLine("❌ Opção inválida. Tente outra vez.");
	                    }
		                if (opcao != 'z') {
		                    Console.writeLine("\n[Pressione ENTER para continuar...]");
		                    Console.readLine();
		               }
	                } while (opcao != 'z');
	                break;
	            case '2':
	            		Alunos.main(null);
	                break;
	            case '3':
                    System.out.println("*** 🚧 Falta implementar ❓ ***");
	                break;
	            case '4':
	                Inscricoes.main(null);
	                break;
	            case '5':
	            		Relatorios.main(null);
	                break;
	            case '0':
	                System.out.println("🛑 A preparar o término da aplicação...");
	                break;
	            default:
	                Console.writeLine("❌ Opção inválida. Tente outra vez.");
	        }
	    } while (opcao != '0');
	    
	    // Mensagem de término final
	    Console.writeLine("\n🏁 Terminou a execução do Gestor Académico.");
	}

	

	/**
	 * Remove, no contexto de uma transacção as tabelas 'aluno', 'disciplina', 'foto' e
	 * 'inscricao'. Caso ocorra algum erro a transacção é desfeita, repondo a
	 * situação anterior à execução.
	 * 
	 * @return true se correu bem
	 */
	public static boolean removerTabelas() {
		boolean ok = false;
		try {
			dados.getLigacao().setAutoCommit(false);
		} catch (SQLException e) {
			Console.writeLine("A remoção das Tabelas 'aluno', 'disciplina', 'foto' e 'inscricao' não teve sucesso.");
			System.err.println("Autocommit, SQLException: " + e.getMessage());
			return false;
		}
		Console.writeLine("Removoção das Tabelas 'aluno', 'disciplina', 'foto' e 'inscricao'...");
		Console.writeLine("Remover Tabela 'inscricao'...");
		if (dados.xDirectiva("DROP TABLE INSCRICAO")) {
			Console.writeLine("Tabela 'inscricao' removida com sucesso!");
			Console.writeLine("Remover Tabela 'foto'...");
			if (dados.xDirectiva("DROP TABLE FOTO")) {
				Console.writeLine("Tabela 'foto' removida com sucesso!");
				Console.writeLine("Remover Tabela 'aluno'...");
				if (dados.xDirectiva("DROP TABLE ALUNO")) {
					Console.writeLine("Tabela 'aluno' removida com sucesso!");
					Console.writeLine("Remover Tabela 'disciplina'...");
					if (dados.xDirectiva("DROP TABLE DISCIPLINA")) {
						Console.writeLine("Tabela 'disciplina' removida com sucesso!");
						ok = true;
					}
				}
			}
		}
		if (ok)
			try {
				dados.getLigacao().commit();
				Console.writeLine(
						"A remoção das Tabelas 'aluno', 'disciplina', 'foto' e 'inscricao' foi concluida com sucesso.");
			} catch (SQLException e) {
				System.err.println("Commit, SQLException: " + e.getMessage());
				ok = false;
			}
		else
			try {
				dados.getLigacao().rollback();
				Console.writeLine(
						"A remoção das Tabelas 'aluno', 'disciplina', 'foto' e 'inscricao' não teve sucesso.");
			} catch (SQLException e) {
				System.err.println("Rollback, SQLException: " + e.getMessage());
			}
		try {
			dados.getLigacao().setAutoCommit(true);
		} catch (SQLException e) {
			System.err.println("Autocommit, SQLException: " + e.getMessage());
		}
		return ok;
	}
	/**
	 * Remove, no contexto de uma transacção as vistas 'inscricoes', 'avaliacoes' e 'resumo'
	 * Caso ocorra algum erro a transacção é desfeita, repondo a
	 * situação anterior à execução.
	 * 
	 * @return 		true se correu bem
	 */
	public static boolean removerVistas() {
		boolean ok = false;
		try {
			dados.getLigacao().setAutoCommit(false);
		} catch (SQLException e) {
			Console.writeLine("A remoção das Vistas 'inscricoes', 'avaliacoes' e 'resumo' não teve sucesso.");
			System.err.println("Autocommit, SQLException: " + e.getMessage());
			return false;
		}
		Console.writeLine("Removoção das Vistas inscricoes', 'avaliacoes' e 'lista'...");
		Console.writeLine("Remover Vista 'inscricoes'...");
		if (dados.xDirectiva("DROP VIEW inscricoes")) {
			Console.writeLine("Vista 'inscricoes' removida.");
			Console.writeLine("Remover Vista 'avaliacoes'...");
			if (dados.xDirectiva("DROP VIEW avaliacoes")) {
				Console.writeLine("Vista 'avaliacoes' removida.");
				Console.writeLine("Remover Vista 'lista'...");
				if (dados.xDirectiva("DROP VIEW lista")) {
					Console.writeLine("Vista 'lista' removida.");
					ok = true;
				}
			}
		}
		if (ok)
			try {
				dados.getLigacao().commit();
				Console.writeLine(
						"A remoção das Vistas 'inscricoes', 'avaliacoes' e 'lista' foi concluida.");
			} catch (SQLException e) {
				System.err.println("Commit, SQLException: " + e.getMessage());
				ok = false;
			}
		else
			try {
				dados.getLigacao().rollback();
				Console.writeLine(
						"A remoção das Vistas 'inscricoes', 'avaliacoes' e 'lista' não teve sucesso!");
			} catch (SQLException e) {
				System.err.println("Rollback, SQLException: " + e.getMessage());
			}
		try {
			dados.getLigacao().setAutoCommit(true);
		} catch (SQLException e) {
			System.err.println("Autocommit, SQLException: " + e.getMessage());
		}
		return ok;
	}
}