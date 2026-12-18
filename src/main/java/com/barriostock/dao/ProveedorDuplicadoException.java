package com.barriostock.dao;

import java.sql.SQLException;

/** Identifica la inserción que falló sin interpretar el texto del motor SQL. */
public final class ProveedorDuplicadoException extends SQLException {
    public ProveedorDuplicadoException(SQLException causa) {
        super("Identificador de proveedor repetido", causa.getSQLState(), causa.getErrorCode(), causa);
    }
}
