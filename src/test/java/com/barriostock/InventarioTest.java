package com.barriostock;

import com.barriostock.config.Conexion;
import com.barriostock.dao.JdbcProductoDao;
import com.barriostock.model.ResumenProducto;
import com.barriostock.repository.ProductoRepository;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

class InventarioTest {
    @Test void filtro() {
        var p = new ResumenProducto("A01", "T", "Prueba", "E");
        assertTrue(p.coincide(" a0 "));
        assertTrue(p.coincide("UEB"));
        assertTrue(p.coincide(""));
        assertFalse(p.coincide("otro"));
    }

    @Test void configuracion() throws Exception {
        assertNotNull(DriverManager.getDriver("jdbc:mysql://localhost/barriostock"));
        var conexion = new Conexion("jdbc:mysql://localhost/barriostock", null, null);
        assertThrows(IllegalStateException.class, conexion::abrir);
    }

    @Test void operacionesJdbc() throws Exception {
        var conexion = new Conexion("jdbc:h2:mem:inventario;MODE=MySQL", "sa", "");
        var repo = new ProductoRepository(new JdbcProductoDao(conexion));
        try (var db = conexion.abrir(); var stmt = db.createStatement()) {
            for (String sql : Files.readString(Path.of("database/schema.sql")).split(";")) {
                if (!sql.isBlank()) stmt.execute(sql);
            }
            assertTrue(repo.listar().isEmpty());
            stmt.execute("INSERT INTO entidad VALUES (1, 'Prueba')");
            stmt.execute("INSERT INTO tipo VALUES (1, 'T')");
            stmt.execute("INSERT INTO estado VALUES (1, 'E', 1)");
            stmt.execute("INSERT INTO producto VALUES ('A',1,1,1), ('B',1,1,1)");
            assertEquals(new ResumenProducto("A","T","Prueba","E"), repo.listar().getFirst());
            assertThrows(IllegalArgumentException.class, () -> repo.eliminar(" "));
            assertFalse(repo.eliminar("' OR '1'='1"));
            assertEquals(2, repo.listar().size());
            assertTrue(repo.eliminar("A"));
            assertFalse(repo.eliminar("A"));
            assertEquals("B", repo.listar().getFirst().codigo());
        }
        assertThrows(IllegalStateException.class, repo::listar);
    }

    @Test void vista() throws Exception {
        FutureTask<Void> prueba = new FutureTask<>(() -> {
            var loader = new FXMLLoader(Main.class.getResource("view/inventario.fxml"));
            var scene = new Scene(loader.load(), 920, 560);
            scene.getRoot().applyCss();
            assertFalse(scene.getRoot().getStylesheets().isEmpty());
            TableView<?> tabla = (TableView<?>) loader.getNamespace().get("tabla");
            assertEquals(4, tabla.getColumns().size());
            assertTrue(((Button) loader.getNamespace().get("eliminar")).isDisabled());
            return null;
        });
        Platform.startup(prueba);
        try { prueba.get(15, TimeUnit.SECONDS); }
        finally { Platform.exit(); }
    }
}
