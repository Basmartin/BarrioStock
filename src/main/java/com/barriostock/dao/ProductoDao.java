package com.barriostock.dao;

import com.barriostock.model.ResumenProducto;
import java.sql.SQLException;
import java.util.List;

public interface ProductoDao {
    List<ResumenProducto> listar() throws SQLException;
    boolean eliminar(String codigo) throws SQLException;
}
