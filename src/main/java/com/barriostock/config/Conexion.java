package com.barriostock.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Conexion {
    private final String url;
    private final String usuario;
    private final String clave;

    public Conexion(String url, String usuario, String clave) {
        this.url = url;
        this.usuario = usuario;
        this.clave = clave;
    }

    public static Conexion desdeEntorno() {
        String url = System.getenv().getOrDefault("BARRIO_DB_URL",
                "jdbc:mysql://localhost:3306/barriostock_db?connectTimeout=4000&socketTimeout=8000");
        return new Conexion(url.startsWith("jdbc:mysql://") ? url : null,
                System.getenv("BARRIO_DB_USER"), System.getenv("BARRIO_DB_PASSWORD"));
    }

    public Connection abrir() throws SQLException {
        if (url == null) throw new IllegalStateException("BARRIO_DB_URL debe comenzar con jdbc:mysql://");
        if (usuario == null || usuario.isBlank() || clave == null) {
            throw new IllegalStateException("Configura BARRIO_DB_USER y BARRIO_DB_PASSWORD y vuelve a abrir la aplicación.");
        }
        return DriverManager.getConnection(url, usuario, clave);
    }
}
