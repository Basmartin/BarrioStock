package com.barriostock;

import com.barriostock.config.Conexion;
import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.stage.Window;
import java.math.BigDecimal;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static com.barriostock.VistaTest.*;

class AltaRevisionIT {
    private Stage inicio;
    private Stage formulario;

    @Test void registroCompleto() throws Exception {
        var conexion = Conexion.desdeEntorno();
        try (var db = conexion.abrir();
             var q = db.prepareStatement("SELECT @@port, (SELECT COUNT(*) FROM proveedor), (SELECT COUNT(*) FROM producto)");
             var r = q.executeQuery()) {
            assertEquals("MySQL", db.getMetaData().getDatabaseProductName());
            assertEquals("barriostock_db",db.getCatalog());
            assertTrue(r.next());
            assertEquals(13307,r.getInt(1));
            assertEquals(0,r.getInt(2));
            assertEquals(0,r.getInt(3));
        }
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            fx(() -> {
                inicio = new Stage();
                try { new Main().start(inicio); }
                catch (Exception e) { throw new AssertionError(e); }
            });
            esperar(() -> "0".equals(((Label)inicio.getScene().lookup("#cantidad")).getText()));
            fx(() -> ((Button)inicio.getScene().lookup("#nuevo")).fire());
            esperar(() -> Window.getWindows().stream().anyMatch(w -> w instanceof Stage s && "Nuevo producto".equals(s.getTitle())));
            fx(() -> {
                formulario = (Stage)Window.getWindows().stream()
                    .filter(w -> w instanceof Stage s && "Nuevo producto".equals(s.getTitle())).findFirst().orElseThrow();
                var vista = formulario.getScene();
                ((ComboBox<?>)vista.lookup("#tipo")).getSelectionModel().select(1);
                assertTrue(((CheckBox)vista.lookup("#nuevoProveedor")).isSelected());
                String[] ids = {"codigo","nombre","precio","stock","envase","meses","identificador","empresa","telefono","correo"};
                String[] valores = {"PR-0821","Avena integral 500 g","1200","14","Bolsa","12","REV-01","Molino del Barrio","000000000","molino@example.org"};
                for (int i=0; i<ids.length; i++) ((TextField)vista.lookup("#"+ids[i])).setText(valores[i]);
                captura(vista,"alta-formulario");
                ((Button)vista.lookup("#guardar")).fire();
            });
            esperar(() -> !formulario.isShowing() && "1".equals(((Label)inicio.getScene().lookup("#cantidad")).getText()));
            fx(() -> {
                var vista = inicio.getScene();
                var tabla = (TableView<?>)vista.lookup("#tabla");
                assertEquals(1,tabla.getItems().size());
                assertEquals("PR-0821",tabla.getColumns().get(0).getCellData(0));
                assertEquals("Molino del Barrio",tabla.getColumns().get(3).getCellData(0));
                assertEquals(new BigDecimal("1620.00"),tabla.getColumns().get(5).getCellData(0));
                assertEquals("14",((Label)vista.lookup("#unidades")).getText());
                captura(vista,"alta-resultado");
                inicio.close();
            });
            try (var db = conexion.abrir();
                 var q = db.prepareStatement("SELECT p.*,v.nombre AS empresa,v.telefono,v.correo FROM producto p JOIN proveedor v ON p.proveedor_id=v.identificador WHERE p.codigo=?")) {
                q.setString(1,"PR-0821");
                try (var r = q.executeQuery()) {
                    assertTrue(r.next());
                    assertEquals("REV-01",r.getString("proveedor_id"));
                    assertEquals("Molino del Barrio",r.getString("empresa"));
                    assertEquals("000000000",r.getString("telefono"));
                    assertEquals("molino@example.org",r.getString("correo"));
                    assertEquals("Avena integral 500 g",r.getString("nombre"));
                    assertEquals("Bolsa",r.getString("tipo_envase"));
                    assertEquals(12,r.getInt("meses_conservacion"));
                    assertEquals("REGISTRADO",r.getString("estado"));
                    assertEquals(14,r.getInt("stock"));
                    assertEquals(new BigDecimal("1200.00"),r.getBigDecimal("precio_compra"));
                    assertFalse(r.next());
                }
            }
        } finally { Platform.exit(); }
    }
}
