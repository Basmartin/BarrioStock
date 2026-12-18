package com.barriostock.dao;

import com.barriostock.model.*;
import java.sql.SQLException;
import java.util.List;

public interface ProductoDao {
    List<Producto> listar() throws SQLException;
    List<Proveedor> listarProveedores() throws SQLException;
    void guardar(Producto producto, boolean editar, boolean nuevoProveedor) throws SQLException;
    boolean cambiarEstado(String codigo, Estado estado) throws SQLException;
    boolean eliminar(String codigo) throws SQLException;
}
