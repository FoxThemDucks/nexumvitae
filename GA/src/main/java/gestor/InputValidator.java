package gestor;

import java.math.BigDecimal;
import java.text.ParseException;

/**
 * Lida com a interação com o utilizador (prompts) e a validação dos dados de entrada
 * (regras de negócio simples: tamanho, intervalo de valores, formato).
 * Utiliza Console para as operações básicas de I/O.
 */
final public class InputValidator {

    // --- Métodos de Validação de Disciplina ---

    /**
     * Pergunta ao utilizador o ano de funcionamento da disciplina (max 4 dígitos).
     * @return O ano de funcionamento.
     */
    public static Integer getCAnoDis() {
        String a = null;
        Integer ano = null;
        do {
            Console.writeLine("Indique o ano de funcionamento da disciplina:");
            a = Console.readLine().trim();
            if(a.isEmpty()) continue;
            
            try {
                ano = Integer.parseInt(a);
            } catch (NumberFormatException e) {
                Console.writeLine("❌ Erro: Formato do ano inválido. Use apenas números inteiros.");
                ano = null; 
                continue;
            }
            
            if (a.length() > 4) {
                Console.writeLine("❌ Erro: O ano deve ter no máximo 4 dígitos.");
                ano = null;
            }
        } while (ano == null);
        return ano;
    }

    /**
     * Pergunta ao utilizador o código da disciplina (max 4 caracteres).
     * @return Código da disciplina.
     */
    public static String getCCodDis() {
        String codigo = null;
        do {
            Console.writeLine("Indique o código da disciplina (max. 4 caracteres):");
            codigo = Console.readLine().trim();
            if (codigo.length() > 4 || codigo.isEmpty()) {
                Console.writeLine("❌ Erro: O código deve ter entre 1 e 4 caracteres.");
            }
        } while (codigo.length() > 4 || codigo.isEmpty());
        return codigo;
    }

    /**
     * Pergunta ao utilizador a designação da disciplina (max 60 caracteres).
     * @return a designação da disciplina.
     */
    public static String getCDsgDis() {
        String designacao = null;
        do {
            Console.writeLine("Indique a nova designação (max. 60 caracteres):");
            designacao = Console.readLine().trim();
            if (designacao.length() > 60 || designacao.isEmpty()) {
                Console.writeLine("❌ Erro: A designação deve ter entre 1 e 60 caracteres.");
            }
        } while (designacao.length() > 60 || designacao.isEmpty());
        return designacao;
    }
    
    // --- Métodos de Validação de Aluno e Nota ---

    /**
     * Pergunta ao utilizador o número do aluno (max 5 dígitos).
     * @return Número do aluno.
     */
    public static Integer getCNmrAluno() {
        String num = null;
        Integer numero = null;
        do {
            Console.writeLine("Indique o número do aluno (max. 5 digitos):");
            num = Console.readLine().trim();
            if(num.isEmpty()) continue;

            try {
                numero = Integer.parseInt(num);
            } catch (NumberFormatException e) {
                Console.writeLine("❌ Erro: Formato do número de aluno inválido. Use apenas números inteiros.");
                numero = null;
                continue;
            }
            
            if (num.length() > 5) {
                Console.writeLine("❌ Erro: O número de aluno deve ter no máximo 5 dígitos.");
                numero = null;
            }
        } while (numero == null);
        return numero;
    }

    /**
     * Pergunta ao utilizador o nome do aluno (max 100 caracteres).
     * @return o nome do aluno.
     */
    public static String getCNmAluno() {
        String nome = null;
        do {
            Console.writeLine("Indique o novo nome (max. 100 caracteres):");
            nome = Console.readLine().trim();
            if (nome.length() > 100 || nome.isEmpty()) {
                Console.writeLine("❌ Erro: O nome deve ter entre 1 e 100 caracteres.");
            }
        } while (nome.length() > 100 || nome.isEmpty());
        return nome;
    }

    /**
     * Pergunta ao utilizador o género do aluno.
     * @return género do aluno ('m', 'f' ou 'x').
     */
    public static String getCGnrAluno() {
        String genero = null;
        do {
            Console.writeLine("Indique o género do aluno (M/F/X):");
            genero = Console.readLine().trim().toLowerCase();

            if (genero.length() == 1) {
                char g = genero.charAt(0);
                if (g == 'm' || g == 'f' || g == 'x') {
                    break;
                }
            }
            Console.writeLine("❌ Erro: Género inválido. Use 'M', 'F' ou 'X'.");
        } while (true);
        return genero;
    }

    /**
     * Pergunta ao utilizador a data de nascimento do aluno.
     * @return data de nascimento do aluno.
     */
    public static java.sql.Date getCNascAluno() {
        String nascido = null;
        java.sql.Date parsed = null;
        do {
            Console.writeLine("Indique a data de nascimento do aluno ("
                    + DataFormatter.getInFormato() + "):");
            nascido = Console.readLine().trim();
            
            try {
                parsed = DataFormatter.StringToSqlDate(nascido);
                break;
            } catch (ParseException e) {
                Console.writeLine("❌ O formato da data '" + nascido
                        + "' é inválido. Esperado: " + DataFormatter.getInFormato()+"!");
            }
        } while (true);
        return parsed;
    }

    /**
     * Pergunta ao utilizador a nota do aluno [0.0...20.0].
     * Utiliza BigDecimal.compareTo() para comparação segura.
     * @return A nota do aluno.
     */
    public static BigDecimal getCNotaDis() {
        String nt = null;
        BigDecimal nota = null;
        do {
            Console.writeLine("Indique a nota [0.0...20.0]:");
            nt = Console.readLine().trim();
            
            // Validação preliminar do comprimento máximo da string (ex: 18.5)
            if (nt.isEmpty() || nt.length() > 4) {
                 if (!nt.isEmpty()) Console.writeLine("❌ Erro: Formato ou tamanho da nota inválido.");
                 nota = null;
                 continue; 
            }

            try {
                nota = new BigDecimal(nt);
            } catch (NumberFormatException e) {
                Console.writeLine("❌ Erro: Formato da nota inválido. Use formato numérico (ex: 12.5).");
                nota = null; 
                continue;
            }
            
            // Validação do intervalo de valores (0.0 a 20.0)
            if (nota.compareTo(BigDecimal.ZERO) < 0 || nota.compareTo(BigDecimal.valueOf(20.0)) > 0) {
                Console.writeLine("❌ Erro: A nota deve estar entre 0.0 e 20.0.");
                nota = null;
            }
            
        } while (nota == null);
        return nota;
    }
    /**
     * Solicita e lê uma string de input do utilizador, garantindo que não é vazia.
     * @param prompt A mensagem de solicitação a ser exibida ao utilizador.
     * @return A string de input validada (não vazia).
     */
    public static String getStringInput(String prompt) {
        String input;
        
        do {
            // 1. Exibir a mensagem de solicitação (prompt)
            Console.writeLine(prompt);
            
            // 2. Ler a linha de input (assumindo que Console.readLine() existe)
            //    A string deve ser cortada de espaços em branco (trim)
            input = Console.readLine().trim();

            if (input.isEmpty()) {
                Console.writeLine("⚠️ Aviso: A entrada não pode ser vazia. Por favor, tente outra vez.");
            }
            
        } while (input.isEmpty()); // Repetir enquanto a entrada for vazia

        return input;
    }
}