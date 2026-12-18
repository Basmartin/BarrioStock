package com.barriostock.repository;

import java.sql.SQLException;
import java.sql.SQLTimeoutException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MensajesSqlTest {
    private String mensaje(String estado, int codigo) {
        return ProductoRepository.mensajeSql(new SQLException("Detalle interno", estado, codigo));
    }

    @Test void distingueConexionCredencialesYPermisos() {
        assertTrue(mensaje("08S01",0).contains("Sin conexión"));
        assertTrue(ProductoRepository.mensajeSql(new SQLTimeoutException()).contains("Sin conexión"));
        assertTrue(mensaje("28000",1045).contains("Acceso rechazado"));
        assertTrue(mensaje("42000",1143).contains("permiso"));
    }

    @Test void distingueRestriccionesSinMostrarSqlInterno() {
        assertTrue(mensaje("23000",1062).contains("código del producto"));
        assertTrue(mensaje("23000",1452).contains("proveedor no existe"));
        assertTrue(mensaje("23000",1451).contains("datos asociados"));
        assertTrue(mensaje("HY000",3819).contains("formato o rango"));
        assertTrue(mensaje("23513",0).contains("formato o rango"));
        assertTrue(mensaje("23000",0).contains("integridad"));
        assertFalse(mensaje(null,0).contains("Detalle interno"));
    }
}
