package com.barriostock.dao;

import com.barriostock.config.Conexion;
import com.barriostock.model.ResumenProducto;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class JdbcProductoDao implements ProductoDao {
    private final Conexion conexion;

    public JdbcProductoDao(Conexion conexion) {
        this.conexion = conexion;
    }

    @Override
    public List<ResumenProducto> listar() throws SQLException {
        String sql = """
                SELECT p.codigo, t.nombre AS tipo, e.dato, s.nombre AS estado
                FROM producto p
                JOIN tipo t ON t.id = p.tipo_id
                JOIN entidad e ON e.id = p.entidad_id
                JOIN estado s ON s.id = p.estado_id
                ORDER BY p.codigo
                """;
        List<ResumenProducto> productos = new ArrayList<>();
        try (var db = conexion.abrir();
             var consulta = db.prepareStatement(sql);
             var filas = consulta.executeQuery()) {
            while (filas.next()) {
                productos.add(new ResumenProducto(filas.getString("codigo"), filas.getString("tipo"),
                        filas.getString("dato"), filas.getString("estado")));
            }
        }
        return productos;
    }

    @Override
    public boolean eliminar(String codigo) throws SQLException {
        try (var db = conexion.abrir();
             var consulta = db.prepareStatement("DELETE FROM producto WHERE codigo = ?")) {
            consulta.setString(1, codigo);
            return consulta.executeUpdate() == 1;
        }
    }
}
