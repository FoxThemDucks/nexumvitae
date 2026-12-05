package pt.isel.sbd.nexum.dao;

import java.util.Set;

/**
 * Ficheiro guardado na base de dados (BLOB): fotografias e relatórios de perfil genético.
 *
 * @param dados conteúdo
 * @param tipo  tipo MIME (ex.: image/jpeg, application/pdf)
 * @param nome  nome original do ficheiro (pode ser null)
 */
public record Ficheiro(byte[] dados, String tipo, String nome) {

    /** Tamanho máximo aceite para fotografias: 2 MB. */
    public static final int MAX_FOTO = 2 * 1024 * 1024;
    /** Tamanho máximo aceite para o relatório do perfil genético: 10 MB. */
    public static final int MAX_DOCUMENTO = 10 * 1024 * 1024;

    private static final Set<String> IMAGENS =
        Set.of("image/jpeg", "image/png", "image/gif", "image/webp");
    private static final Set<String> DOCUMENTOS =
        Set.of("application/pdf", "text/plain", "text/csv", "application/json", "application/xml", "text/xml");

    public int tamanho() { return dados == null ? 0 : dados.length; }

    /** Lança IllegalArgumentException se não for uma imagem aceite. */
    public Ficheiro validarImagem() {
        if (tamanho() == 0) throw new IllegalArgumentException("A fotografia está vazia.");
        if (tamanho() > MAX_FOTO) throw new IllegalArgumentException("A fotografia não pode ter mais de 2 MB.");
        if (tipo == null || !IMAGENS.contains(tipo.toLowerCase()))
            throw new IllegalArgumentException("A fotografia tem de ser JPEG, PNG, GIF ou WebP.");
        return this;
    }

    /** Lança IllegalArgumentException se não for um documento aceite para o perfil genético. */
    public Ficheiro validarDocumento() {
        if (tamanho() == 0) throw new IllegalArgumentException("O ficheiro do perfil genético está vazio.");
        if (tamanho() > MAX_DOCUMENTO) throw new IllegalArgumentException("O perfil genético não pode ter mais de 10 MB.");
        if (tipo == null || !DOCUMENTOS.contains(tipo.toLowerCase()))
            throw new IllegalArgumentException("O perfil genético tem de ser PDF, TXT, CSV, JSON ou XML.");
        return this;
    }
}
