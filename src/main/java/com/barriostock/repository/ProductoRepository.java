package com.barriostock.repository;

import com.barriostock.dao.ProductoDao;
import com.barriostock.model.*;
import java.sql.SQLException;
import java.util.List;

public final class ProductoRepository {
    private final ProductoDao dao;

    public ProductoRepository(ProductoDao dao) { this.dao = dao; }

    @FunctionalInterface
    private interface Operacion<T> { T aplicar() throws SQLException; }

    private <T> T ejecutar(Operacion<T> accion) {
        try {
            return accion.aplicar();
        } catch (SQLException ex) {
            String mensaje = switch (String.valueOf(ex.getSQLState())) {
                case "23505", "23000" -> "Revisa el código único y el identificador del proveedor. Si ya existe, selecciónalo.";
                case "28000" -> "MySQL rechazó las credenciales. Revisa el usuario y la contraseña.";
                default -> "No se pudo completar la operación. Revisa MySQL, el esquema y los permisos.";
            };
            throw new IllegalStateException(mensaje, ex);
        }
    }

    public List<Producto> listar() { return ejecutar(dao::listar); }
    public List<Proveedor> proveedores() { return ejecutar(dao::proveedores); }

    public void guardar(Producto producto, boolean editar, boolean nuevoProveedor) {
        ejecutar(() -> {
            dao.guardar(producto, editar, nuevoProveedor);
            return null;
        });
    }

    public boolean cambiarEstado(String codigo, Estado estado) {
        if (estado == null) throw new IllegalArgumentException("Selecciona un estado.");
        return ejecutar(() -> dao.cambiarEstado(codigo, estado));
    }

    public boolean eliminar(String codigo) {
        if (codigo == null || codigo.isBlank()) throw new IllegalArgumentException("Selecciona un producto con código.");
        return ejecutar(() -> dao.eliminar(codigo));
    }
}
