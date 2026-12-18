package com.barriostock.repository;

import com.barriostock.dao.ProductoDao;
import com.barriostock.model.ResumenProducto;
import java.sql.SQLException;
import java.util.List;

public final class ProductoRepository {
    private final ProductoDao dao;

    public ProductoRepository(ProductoDao dao) {
        this.dao = dao;
    }

    public List<ResumenProducto> listar() {
        try {
            return dao.listar();
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo cargar el inventario. Revisa MySQL, el esquema y los permisos.", ex);
        }
    }

    public boolean eliminar(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("Selecciona un producto con código.");
        }
        try {
            return dao.eliminar(codigo);
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo confirmar la eliminación. Actualiza la tabla antes de repetir.", ex);
        }
    }
}
