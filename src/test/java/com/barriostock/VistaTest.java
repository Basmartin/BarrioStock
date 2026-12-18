package com.barriostock;

import com.barriostock.config.Conexion;
import com.barriostock.controller.*;
import com.barriostock.model.*;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class VistaTest {
    private static void fx(Runnable trabajo) throws Exception {
        var tarea = new FutureTask<Void>(trabajo, null);
        Platform.runLater(tarea);
        tarea.get(10, TimeUnit.SECONDS);
    }

    private void esperar(BooleanSupplier condicion) throws Exception {
        for (int i = 0; i < 100; i++) {
            var tarea = new FutureTask<Boolean>(condicion::getAsBoolean);
            Platform.runLater(tarea);
            if (tarea.get(5, TimeUnit.SECONDS)) return;
            Thread.sleep(50);
        }
        fail("No terminó la operación de la interfaz");
    }

    @BeforeAll static void inicio() { Platform.startup(() -> Platform.setImplicitExit(false)); }
    @AfterAll static void fin() { Platform.exit(); }

    private void responder(Button accion, String texto) throws Exception {
        Platform.runLater(accion::fire);
        esperar(() -> javafx.stage.Window.getWindows().stream()
                .anyMatch(w -> w.getScene().getRoot() instanceof DialogPane));
        fx(() -> {
            var panel = javafx.stage.Window.getWindows().stream().map(w -> w.getScene().getRoot())
                    .filter(DialogPane.class::isInstance).map(DialogPane.class::cast).findFirst().orElseThrow();
            if (texto.equals("Guardar")) {
                var opciones = (ComboBox<?>) panel.lookup(".combo-box");
                opciones.getSelectionModel().select(1);
            }
            panel.getButtonTypes().stream().map(panel::lookupButton).map(Button.class::cast)
                    .filter(b -> texto.equals(b.getText())).findFirst().orElseThrow().fire();
        });
    }

    private static Stage mostrar(FXMLLoader loader, int ancho, int alto) {
        Stage stage = new Stage();
        try { stage.setScene(new Scene(loader.load(), ancho, alto)); }
        catch (java.io.IOException ex) { throw new AssertionError(ex); }
        stage.show();
        assertFalse(stage.getScene().getRoot().getStylesheets().isEmpty());
        return stage;
    }

    private static void captura(Scene scene, String nombre) {
        if (!Boolean.getBoolean("capturas")) return;
        var img = scene.snapshot(null);
        var out = new java.awt.image.BufferedImage((int)img.getWidth(),(int)img.getHeight(),2);
        for (int y=0; y<out.getHeight(); y++)
            for (int x=0; x<out.getWidth(); x++) out.setRGB(x,y,img.getPixelReader().getArgb(x,y));
        try { javax.imageio.ImageIO.write(out,"png",new java.io.File("target/" + nombre + ".png")); }
        catch (java.io.IOException e) { throw new AssertionError(e); }
    }

    @Test void altaYTabla() throws Exception {
        var conexion = new Conexion("jdbc:h2:mem:vista;MODE=MySQL", "sa", "");
        try (var db = conexion.abrir()) {
            InventarioTest.esquema(db);
            var repo = InventarioTest.abrir(conexion);
            var f = new FXMLLoader(Main.class.getResource("view/formulario.fxml"));
            var n = f.getNamespace();
            fx(() -> {
                var ventana = mostrar(f,640,650);
                FormularioController ctrl = f.getController();
                ctrl.configurar(repo, java.util.List.of(), null);
                assertTrue(((CheckBox)n.get("nuevoProveedor")).isSelected());
                ((Button)n.get("guardar")).fire();
                assertFalse(((Label)n.get("error")).getText().isBlank());
                ((ComboBox<?>)n.get("tipo")).getSelectionModel().select(1);
                assertFalse(((javafx.scene.Node)n.get("perecible")).isVisible());
                assertTrue(((javafx.scene.Node)n.get("noPerecible")).isVisible());
                String[] ids = {"codigo","nombre","precio","stock","envase","meses","identificador","empresa","telefono","correo"};
                String[] datos = {"PR-0001","Arroz","1000,50","25","Bolsa","12","P1","Mercado","123","a@example.org"};
                for (int i=0;i<ids.length;i++) ((TextField)n.get(ids[i])).setText(datos[i]);
                captura(ventana.getScene(),"formulario");
                ((Button)n.get("guardar")).fire();
            });
            esperar(() -> ((FormularioController)f.getController()).guardado());
            repo.guardar(ModeloTest.pan("PR-0002"),false,false);
            var principal = new FXMLLoader(Main.class.getResource("view/inventario.fxml"));
            var m = principal.getNamespace();
            fx(() -> {
                mostrar(principal,1120,690);
                ((InventarioController)principal.getController()).conectar(repo);
            });
            esperar(() -> "2".equals(((Label)m.get("cantidad")).getText()));
            fx(() -> {
                TableView<?> tabla = (TableView<?>)m.get("tabla");
                assertEquals(7,tabla.getColumns().size());
                assertEquals("25", ((Label)m.get("unidades")).getText());
                captura(tabla.getScene(),"inventario");
                ((TextField)m.get("buscar")).setText("arroz");
                assertEquals(1, tabla.getItems().size());
                tabla.getSelectionModel().selectFirst();
                assertFalse(((Button)m.get("editar")).isDisabled());
            });
            responder((Button)m.get("cambiar"), "Guardar");
            esperar(() -> "Estado actualizado".equals(((Label)m.get("mensaje")).getText()));
            assertEquals(Estado.ACTIVO,repo.listar().getFirst().getEstado());
            fx(() -> ((TableView<?>)m.get("tabla")).getSelectionModel().selectFirst());
            responder((Button)m.get("eliminar"), "Cancelar");
            assertEquals(2,repo.listar().size());
            responder((Button)m.get("eliminar"), "Eliminar");
            esperar(() -> "1".equals(((Label)m.get("cantidad")).getText()));
            assertEquals(1,repo.listar().size());
            fx(() -> ((TableView<?>)m.get("tabla")).getScene().getWindow().hide());
            var edicion = new FXMLLoader(Main.class.getResource("view/formulario.fxml"));
            var productos = repo.listar();
            var proveedores = repo.proveedores();
            fx(() -> {
                var ventana = mostrar(edicion,640,580);
                ((FormularioController)edicion.getController()).configurar(repo, proveedores, productos.getLast());
                var campos = edicion.getNamespace();
                assertFalse(((TextField)campos.get("codigo")).isEditable());
                assertEquals("Pan", ((TextField)campos.get("nombre")).getText());
                assertEquals(1, ((ComboBox<?>)campos.get("proveedor")).getItems().size());
                ((TextField)campos.get("stock")).setText("9");
                ((Button)campos.get("guardar")).fire();
            });
            esperar(() -> ((FormularioController)edicion.getController()).guardado());
            assertEquals(9,repo.listar().getLast().getStock());
        }
    }
}
