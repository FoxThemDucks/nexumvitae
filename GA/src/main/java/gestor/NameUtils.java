package gestor;

/**
 * Utilitários para limpeza e formatação de nomes próprios.
 * Inclui lógica específica para a língua portuguesa.
 */
final public class NameUtils {

    /**
     * Converte uma string para Title Case, onde cada palavra começa com maiúscula.
     * Lida com delimitadores como espaço, hífen e apóstrofo.
     */
    public static String convertToTitleCaseIteratingChars(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        StringBuilder converted = new StringBuilder();
        boolean convertNext = true;
        
        for (char ch : text.toCharArray()) {
            if (Character.isSpaceChar(ch) || ch == '-' || ch == '\'') {
                convertNext = true;
            } else if (convertNext) {
                ch = Character.toTitleCase(ch);
                convertNext = false;
            } else {
                ch = Character.toLowerCase(ch);
            }
            converted.append(ch);
        }

        return converted.toString();
    }

    /**
     * Formata um nome próprio, aplicando Title Case e corrigindo 
     * partículas comuns em Português ("das", "dos", "e", etc.) e acentuação.
     * @param nm Nome a formatar.
     * @return Nome formatado.
     */
    public static String proper(String nm) {
        nm = convertToTitleCaseIteratingChars(nm);
        
        // Corrigir partículas comuns (específico de PT)
        nm = nm.replaceAll(" Das ", " das ");
        nm = nm.replaceAll(" Dos ", " dos ");
        nm = nm.replaceAll(" Do ", " do ");
        nm = nm.replaceAll(" Da ", " da ");
        nm = nm.replaceAll(" De ", " de ");
        nm = nm.replaceAll(" D'", " d'"); // Cuidado com D'
        nm = nm.replaceAll(" D' ", " d' ");
        nm = nm.replaceAll(" E ", " e "); // Conj.
        nm = nm.replaceAll("'S", "'s"); // Possessivo

        // Corrigir possíveis erros de digitação de nomes com acentos
        // (Manter a lógica original do professor)
        nm = nm.replaceAll("Profirio", "Porfírio");
        nm = nm.replaceAll("Porfirio", "Porfírio");
        nm = nm.replaceAll("Acacio", "Acácio");
        nm = nm.replaceAll("Abilio", "Abílio");
        nm = nm.replaceAll("Osorio", "Osório");
        nm = nm.replaceAll("Patrao", "Patrão");
        nm = nm.replaceAll("Goncalves", "Gonçalves");
        
        return nm;
    }
}