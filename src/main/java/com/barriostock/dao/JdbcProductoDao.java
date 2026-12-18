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

    private Proveedor leerProveedor(ResultSet resultado) throws SQLException {
        return new Proveedor(resultado.getString("identificador"), resultado.getString("empresa"),
                resultado.getString("telefono"), resultado.getString("correo"));
    }

    @Override public List<Proveedor> listarProveedores() throws SQLException {
        List<Proveedor> lista = new ArrayList<>();
        try (Connection conexionSql = conexion.abrir();
             PreparedStatement sentencia = conexionSql.prepareStatement("SELECT identificador, nombre AS empresa, telefono, correo FROM proveedor ORDER BY nombre");
             ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) lista.add(leerProveedor(resultado));
        }
        return lista;
    }

    @Override public List<Producto> listar() throws SQLException {
        String sql = """
                SELECT producto.codigo, producto.nombre, producto.precio_compra, producto.stock, producto.estado,
                       producto.fecha_vencimiento, producto.temperatura, producto.tipo_envase, producto.meses_conservacion,
                       proveedor.identificador, proveedor.nombre AS empresa, proveedor.telefono, proveedor.correo
                FROM producto JOIN proveedor ON producto.proveedor_id = proveedor.identificador
                ORDER BY producto.codigo
                """;
        List<Producto> lista = new ArrayList<>();
        try (Connection conexionSql = conexion.abrir();
             PreparedStatement sentencia = conexionSql.prepareStatement(sql);
             ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) lista.add(leerProducto(resultado));
        }
        return lista;
    }

    private Producto leerProducto(ResultSet resultado) throws SQLException {
        String codigo = resultado.getString("codigo");
        String nombre = resultado.getString("nombre");
        var precio = resultado.getBigDecimal("precio_compra");
        int stock = resultado.getInt("stock");
        LocalDate fecha = resultado.getObject("fecha_vencimiento", LocalDate.class);
        Producto producto = fecha != null
                ? new ProductoPerecible(codigo, nombre, precio, stock, leerProveedor(resultado), fecha, resultado.getBigDecimal("temperatura"))
                : new ProductoNoPerecible(codigo, nombre, precio, stock, leerProveedor(resultado), resultado.getString("tipo_envase"), resultado.getInt("meses_conservacion"));
        producto.setEstado(Estado.valueOf(resultado.getString("estado")));
        return producto;
    }

    private void insertarProveedor(Connection conexionSql, Proveedor proveedor) throws SQLException {
        try (PreparedStatement sentencia = conexionSql.prepareStatement("INSERT INTO proveedor (identificador,nombre,telefono,correo) VALUES (?,?,?,?)")) {
            sentencia.setString(1, proveedor.identificador());
            sentencia.setString(2, proveedor.nombre());
            sentencia.setString(3, proveedor.telefono());
            sentencia.setString(4, proveedor.correo());
            try {
                if (sentencia.executeUpdate() != 1) throw new SQLException("No se registró el proveedor.");
            } catch (SQLException error) {
                if (error.getErrorCode() == 1062 || "23505".equals(error.getSQLState()))
                    throw new ProveedorDuplicadoException(error);
                throw error;
            }
        }
    }

    @Override public void guardar(Producto producto, boolean editar, boolean nuevoProveedor) throws SQLException {
        String sql = editar
                ? "UPDATE producto SET nombre=?,precio_compra=?,stock=?,proveedor_id=?,fecha_vencimiento=?,temperatura=?,tipo_envase=?,meses_conservacion=? WHERE codigo=?"
                : "INSERT INTO producto (nombre,precio_compra,stock,proveedor_id,fecha_vencimiento,temperatura,tipo_envase,meses_conservacion,codigo) VALUES (?,?,?,?,?,?,?,?,?)";
        try (Connection conexionSql = conexion.abrir()) {
            conexionSql.setAutoCommit(false);
            try (PreparedStatement sentencia = conexionSql.prepareStatement(sql)) {
                if (nuevoProveedor) insertarProveedor(conexionSql, producto.getProveedor());
                sentencia.setString(1, producto.getNombre());
                sentencia.setBigDecimal(2, producto.getPrecioCompra());
                sentencia.setInt(3, producto.getStock());
                sentencia.setString(4, producto.getProveedor().identificador());
                if (producto instanceof ProductoPerecible perecible) {
                    sentencia.setObject(5, perecible.getFechaVencimiento());
                    sentencia.setBigDecimal(6, perecible.getTemperatura());
                    sentencia.setNull(7, Types.VARCHAR);
                    sentencia.setNull(8, Types.INTEGER);
                } else if (producto instanceof ProductoNoPerecible noPerecible) {
                    sentencia.setNull(5, Types.DATE);
                    sentencia.setNull(6, Types.DECIMAL);
                    sentencia.setString(7, noPerecible.getTipoEnvase());
                    sentencia.setInt(8, noPerecible.getMesesConservacion());
                }
                sentencia.setString(9, producto.getCodigo());
                if (sentencia.executeUpdate() != 1) throw new SQLException("Producto inexistente.");
                conexionSql.commit();
            } catch (SQLException ex) {
                conexionSql.rollback();
                throw ex;
            }
        }
    }

    @Override public boolean cambiarEstado(String codigo, Estado estado) throws SQLException {
        try (Connection conexionSql = conexion.abrir();
             PreparedStatement sentencia = conexionSql.prepareStatement("UPDATE producto SET estado=? WHERE codigo=?")) {
            sentencia.setString(1, estado.name());
            sentencia.setString(2, codigo);
            return sentencia.executeUpdate() == 1;
        }
    }

    @Override public boolean eliminar(String codigo) throws SQLException {
        try (Connection conexionSql = conexion.abrir();
             PreparedStatement sentencia = conexionSql.prepareStatement("DELETE FROM producto WHERE codigo=?")) {
            sentencia.setString(1, codigo);
            return sentencia.executeUpdate() == 1;
        }
    }
}
