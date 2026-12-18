package com.barriostock.dao;

import com.barriostock.config.Conexion;
import com.barriostock.model.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class JdbcProductoDao implements ProductoDao {
    private final Conexion conexion;

    public JdbcProductoDao(Conexion conexion) { this.conexion = conexion; }

    private Proveedor leerProveedor(ResultSet r) throws SQLException {
        return new Proveedor(r.getString("identificador"), r.getString("empresa"),
                r.getString("telefono"), r.getString("correo"));
    }

    @Override public List<Proveedor> proveedores() throws SQLException {
        List<Proveedor> lista = new ArrayList<>();
        try (var db = conexion.abrir();
             var q = db.prepareStatement("SELECT identificador, nombre AS empresa, telefono, correo FROM proveedor ORDER BY nombre");
             var r = q.executeQuery()) {
            while (r.next()) lista.add(leerProveedor(r));
        }
        return lista;
    }

    @Override public List<Producto> listar() throws SQLException {
        String sql = """
                SELECT p.*, v.identificador, v.nombre AS empresa, v.telefono, v.correo
                FROM producto p JOIN proveedor v ON p.proveedor_id = v.identificador
                ORDER BY p.codigo
                """;
        List<Producto> lista = new ArrayList<>();
        try (var db = conexion.abrir(); var q = db.prepareStatement(sql); var r = q.executeQuery()) {
            while (r.next()) {
                String codigo = r.getString("codigo");
                String nombre = r.getString("nombre");
                var precio = r.getBigDecimal("precio_compra");
                int stock = r.getInt("stock");
                LocalDate fecha = r.getObject("fecha_vencimiento", LocalDate.class);
                Producto p = fecha != null
                        ? new ProductoPerecible(codigo, nombre, precio, stock, leerProveedor(r), fecha, r.getBigDecimal("temperatura"))
                        : new ProductoNoPerecible(codigo, nombre, precio, stock, leerProveedor(r), r.getString("tipo_envase"), r.getInt("meses_conservacion"));
                p.setEstado(Estado.valueOf(r.getString("estado")));
                lista.add(p);
            }
        }
        return lista;
    }

    private void insertarProveedor(Connection db, Proveedor v) throws SQLException {
        try (var q = db.prepareStatement("INSERT INTO proveedor (identificador,nombre,telefono,correo) VALUES (?,?,?,?)")) {
            q.setString(1, v.identificador());
            q.setString(2, v.nombre());
            q.setString(3, v.telefono());
            q.setString(4, v.correo());
            if (q.executeUpdate() != 1) throw new SQLException("No se registró el proveedor.");
        }
    }

    @Override public void guardar(Producto p, boolean editar, boolean nuevoProveedor) throws SQLException {
        String sql = editar
                ? "UPDATE producto SET nombre=?,precio_compra=?,stock=?,proveedor_id=?,fecha_vencimiento=?,temperatura=?,tipo_envase=?,meses_conservacion=? WHERE codigo=?"
                : "INSERT INTO producto (nombre,precio_compra,stock,proveedor_id,fecha_vencimiento,temperatura,tipo_envase,meses_conservacion,codigo) VALUES (?,?,?,?,?,?,?,?,?)";
        try (var db = conexion.abrir()) {
            db.setAutoCommit(false);
            try (var q = db.prepareStatement(sql)) {
                if (nuevoProveedor) insertarProveedor(db, p.getProveedor());
                q.setString(1, p.getNombre());
                q.setBigDecimal(2, p.getPrecioCompra());
                q.setInt(3, p.getStock());
                q.setString(4, p.getProveedor().identificador());
                if (p instanceof ProductoPerecible a) {
                    q.setObject(5, a.getFechaVencimiento());
                    q.setBigDecimal(6, a.getTemperatura());
                    q.setNull(7, Types.VARCHAR);
                    q.setNull(8, Types.INTEGER);
                } else if (p instanceof ProductoNoPerecible b) {
                    q.setNull(5, Types.DATE);
                    q.setNull(6, Types.DECIMAL);
                    q.setString(7, b.getTipoEnvase());
                    q.setInt(8, b.getMesesConservacion());
                }
                q.setString(9, p.getCodigo());
                if (q.executeUpdate() != 1) throw new SQLException("Producto inexistente.");
                db.commit();
            } catch (SQLException ex) {
                db.rollback();
                throw ex;
            }
        }
    }

    @Override public boolean cambiarEstado(String codigo, Estado estado) throws SQLException {
        try (var db = conexion.abrir(); var q = db.prepareStatement("UPDATE producto SET estado=? WHERE codigo=?")) {
            q.setString(1, estado.name());
            q.setString(2, codigo);
            return q.executeUpdate() == 1;
        }
    }

    @Override public boolean eliminar(String codigo) throws SQLException {
        try (var db = conexion.abrir(); var q = db.prepareStatement("DELETE FROM producto WHERE codigo=?")) {
            q.setString(1, codigo);
            return q.executeUpdate() == 1;
        }
    }
}
