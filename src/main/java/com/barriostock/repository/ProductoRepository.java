package com.barriostock.repository;

import com.barriostock.dao.ProductoDao;
import com.barriostock.dao.ProveedorDuplicadoException;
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
        } catch (SQLException error) {
            throw new IllegalStateException(mensajeSql(error), error);
        }
    }

    static String mensajeSql(SQLException error) {
        String estado = String.valueOf(error.getSQLState());
        int codigo = error.getErrorCode();
        if (error instanceof ProveedorDuplicadoException)
            return "El identificador del proveedor ya existe. Selecciónalo en la lista.";
        if (codigo == 1062 || estado.equals("23505"))
            return "El código del producto ya existe. Ingresa otro código.";
        if (estado.startsWith("08") || error instanceof java.sql.SQLTimeoutException)
            return "Sin conexión con la base de datos. Verifica el servidor y el puerto.";
        if (estado.startsWith("28") || codigo == 1045)
            return "Acceso rechazado. Revisa el usuario y la contraseña de MySQL.";
        if (codigo == 1452 || estado.equals("23506"))
            return "El proveedor no existe. Vuelve a seleccionarlo.";
        if (codigo == 1451 || estado.equals("23503"))
            return "No se puede eliminar el registro porque tiene datos asociados.";
        if (codigo == 3819 || estado.equals("23513"))
            return "Los datos incumplen una restricción de formato o rango de la base.";
        if (estado.startsWith("23"))
            return "La operación incumple una restricción de integridad.";
        if (codigo == 1142 || codigo == 1143)
            return "La cuenta no tiene permiso para esta operación.";
        return "No se completó la operación SQL. Revisa la estructura de la base de datos.";
    }

    public List<Producto> listar() { return ejecutar(dao::listar); }
    public List<Proveedor> listarProveedores() { return ejecutar(dao::listarProveedores); }

    public void registrar(Producto producto, boolean crearProveedor) {
        guardar(producto, false, crearProveedor);
    }

    public void editar(Producto producto, boolean crearProveedor) {
        guardar(producto, true, crearProveedor);
    }

    private void guardar(Producto producto, boolean editar, boolean nuevoProveedor) {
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
