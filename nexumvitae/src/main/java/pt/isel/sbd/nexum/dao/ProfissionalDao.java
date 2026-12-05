package pt.isel.sbd.nexum.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import pt.isel.sbd.nexum.Db;

/**
 * Acesso aos profissionais de saúde (requisito 4.1).
 * Por agora só tem a leitura da fotografia (usada pelo FicheiroServlet);
 * o resto (listar, inserir, atualizar, guardar fotografia) vem no passo 5 do plano.
 */
public class ProfissionalDao {

    /** Fotografia do profissional, ou null se não tiver. */
    public Ficheiro fotografia(int idProfissional) throws SQLException {
        try (Connection c = Db.ligar();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT fotografia, fotografia_tipo FROM Profissional WHERE id_profissional = ?")) {
            ps.setInt(1, idProfissional);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                byte[] dados = rs.getBytes(1);
                return dados == null ? null : new Ficheiro(dados, rs.getString(2), null);
            }
        }
    }
}
