package gestor;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

public class ManipluaDemo {
    
    /**
     * Executa comandos DDL e DML iniciais para configurar o ambiente de teste.
     * @param db A instância da classe Manipula.
     */
    private static void setupDatabase(Manipula db) {
        Console.writeLine("\n--- ⚙️ Configuração da Base de Dados ---");
        
        // 1. Comando DDL: Eliminar a tabela se já existir (para garantir um teste limpo)
        Console.writeLine("A tentar eliminar a tabela FANTASMA (se existir)...");
        // Nota: O método xDirectiva sem parâmetros é usado para DDL/DML não seguros.
        db.xDirectiva("DROP TABLE FANTASMA");
        
        // 2. Comando DDL: Criar a tabela FANTASMA
        String createSQL = "CREATE TABLE FANTASMA ("
                         + "ID INT PRIMARY KEY, "
                         + "NOME VARCHAR(100) NOT NULL, "
                         + "IDADE INT, "
                         + "ALTURA DECIMAL(3,2))";
        
        Console.writeLine("A criar a tabela FANTASMA...");
        db.xDirectiva(createSQL);
        
        // 3. Inserir dados iniciais (DML não seguro, apenas para setup)
        Console.writeLine("A inserir dados iniciais...");
        db.xDirectiva("INSERT INTO FANTASMA VALUES (1, 'Ana Silva', 22, 1.65)");
        db.xDirectiva("INSERT INTO FANTASMA VALUES (2, 'Rui Costa', 25, 1.78)");
        db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (4, 'Dionísio Computação', 20, 1.80)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (5, 'Érica Programadora', 21, 1.63)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (6, 'Zero Divisão', 18, 1.95)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (7, 'Gilberto Debugger', 24, 1.70)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (8, 'António Código', 22, 1.75)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (9, 'Lia SQL Injection', 19, 1.55)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (10, 'Manual Ajuda', 28, 1.79)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (11, 'Octávio Recursivo', 20, 1.82)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (12, 'P. P. Parênteses', 23, 1.68)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (13, 'Rita Ctrl C', 21, 1.60)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (14, 'Salomé Stack Overflow', 25, 1.88)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (15, 'Telmo Testes', 20, 1.72)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (16, 'Úrsula Undefined', 19, 1.74)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (17, 'Vítor Vazio', 27, 1.85)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (18, 'Xavier XSS', 20, 1.76)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (19, 'Yara Y2K', 30, 1.69)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (20, 'Zack Overflow', 18, 1.81)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (21, 'Bento Bug', 26, 1.77)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (22, 'Custódia Cache', 22, 1.67)");
        	db.xDirectiva("INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (23, 'Élio Erro 404', 24, 1.84)");
        
        // 4. Configurar para modo transacional (AutoCommit = false)
        try {
            if (db.getLigacao() != null) {
                // A Configura.getConnection() usa autocommit=true por omissão.
                // Aqui forçamos a false para demonstrar o COMMIT no desligar().
                db.getLigacao().setAutoCommit(false);
                Console.writeLine("🔄 AutoCommit definido para false (Modo Transacional Ativo).");
            }
        } catch (SQLException e) {
            System.err.println("Aviso: Não foi possível definir AutoCommit: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        
        // 1. Inicialização da classe Manipula (que inicializa Configura por omissão)
        Manipula db = new Manipula(); // Utiliza a configuração por omissão (MySQL)
        
        // Configura o ambiente de teste
        setupDatabase(db);
        
        // -----------------------------------------------------------------
        // DEMONSTRAÇÃO 1: Execução Segura de DML (INSERT)
        // Usa o método xDirectiva com List<Object>
        // -----------------------------------------------------------------
        Console.writeLine("\n--- 📝 Demonstração 1: DML Seguro (INSERT) ---");
        
        String insertSQL = "INSERT INTO FANTASMA (ID, NOME, IDADE, ALTURA) VALUES (?, ?, ?, ?)";
        // Demonstra a passagem de um valor NULL para a altura (mapeado para Types.NULL)
        List<Object> params = Arrays.asList(3, "Carlos Dias", 30, null);
        
        Console.writeLine("A executar INSERT seguro: " + insertSQL);
        boolean sucessoInsert = db.xDirectiva(insertSQL, params);
        
        if (sucessoInsert) {
            Console.writeLine("✅ Inserção segura concluída. Linhas afetadas: " + db.linhasAfetadas);
        }
        
        // -----------------------------------------------------------------
        // DEMONSTRAÇÃO 2: Execução de Queries Simples (getVString)
        // -----------------------------------------------------------------
        Console.writeLine("\n--- 📚 Demonstração 2: Leitura Simples (getVString) ---");
        
        try {
            String nomeFANTASMA = db.getVString("SELECT NOME FROM FANTASMA WHERE ID = 2");
            Console.writeLine("➡️ Resultado (ID 2): " + (nomeFANTASMA != null ? nomeFANTASMA : "Não encontrado"));
            
            // Tentativa de obter um valor inexistente (deve retornar NULL)
            String nomeInexistente = db.getVString("SELECT NOME FROM FANTASMA WHERE ID = 999");
            Console.writeLine("➡️ Resultado (ID 999): " + (nomeInexistente == null ? "NULL (Correto)" : nomeInexistente));
            
        } catch (SQLException e) {
            System.err.println("❌ Erro de leitura: " + e.getMessage());
        }
        
        // -----------------------------------------------------------------
        // DEMONSTRAÇÃO 3: Leitura Completa de ResultSet (getResultado)
        // -----------------------------------------------------------------
        Console.writeLine("\n--- 📄 Demonstração 3: Leitura Completa (getResultado) ---");
        
        ResultSet rs = db.getResultado("SELECT ID, NOME, IDADE, ALTURA FROM FANTASMA ORDER BY ID");
        
        try {
            if (rs != null) {
                Console.writeLine("Tabela FANTASMA (Registos):");
                while (rs.next()) {
                    int id = rs.getInt("ID");
                    String nome = rs.getString("NOME");
                    int idade = rs.getInt("IDADE");
                    String altura = rs.getString("ALTURA"); // Usar String para lidar com NULL
                    Console.writeLine(String.format("   - ID: %d, Nome: %s, Idade: %d, Altura: %s", id, nome, idade, altura));
                }
                rs.close(); // Fechar o ResultSet após a iteração
            }
        } catch (SQLException e) {
            System.err.println("❌ Erro ao iterar o ResultSet: " + e.getMessage());
        }
        
        // -----------------------------------------------------------------
        // DEMONSTRAÇÃO 4: Desconexão e COMMIT
        // -----------------------------------------------------------------
        Console.writeLine("\n--- 👋 Demonstração 4: Desconexão e Commit ---");
        
        // Como o AutoCommit foi definido como false, este desligar() executa um COMMIT
        // antes de fechar a conexão, persistindo o INSERT da Demonstração 1.
        db.desligar(); 
    }
}
