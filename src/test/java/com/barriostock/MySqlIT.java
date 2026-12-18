package com.barriostock;

import com.barriostock.config.Conexion;
import com.barriostock.model.*;
import com.barriostock.repository.ProductoRepository;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static com.barriostock.VistaTest.*;

/** Solo por invocación explícita. Las pruebas normales usan H2. */
class MySqlIT {
    private final Conexion conexion = Conexion.desdeEntorno();
    private final ProductoRepository repo = InventarioTest.abrir(conexion);
    private static final Proveedor NORTE = new Proveedor("DEMO-A", "Huerta Norte", "000001", "norte@example.org");
    private static final Proveedor SUR = new Proveedor("DEMO-B", "Despensa Sur", "000002", "sur@example.org");
    private static final Proveedor VALLE = new Proveedor("DEMO-C", "Valle Verde", "000003", "valle@example.org");
    private Stage ventana;

    private static void rechazar(Connection db, int error, String sql, Object... valores) throws SQLException {
        try (var q = db.prepareStatement(sql)) {
            for (int i = 0; i < valores.length; i++) q.setObject(i+1, valores[i]);
            var fallo = assertThrows(SQLException.class, q::executeUpdate);
            assertEquals(error, fallo.getErrorCode(), fallo::getMessage);
        }
    }

    @Test void restricciones() throws SQLException {
        try (var db = conexion.abrir()) {
            db.setAutoCommit(false);
            try {
                String proveedor = "INSERT INTO proveedor (identificador,nombre,telefono,correo) VALUES (?,?,?,?)";
                rechazar(db,3819,proveedor,"","Nombre","000123","a@example.org");
                rechazar(db,3819,proveedor,"DEMO-TEST","","000123","a@example.org");
                rechazar(db,3819,proveedor,"DEMO-TEST","Nombre","","a@example.org");
                rechazar(db,3819,proveedor,"DEMO-TEST","Nombre","000123","correo");
                rechazar(db,1062,proveedor,"DEMO-A","Nombre","000123","a@example.org");
                rechazar(db,3819,proveedor,"DEMO-TEST","Nombre","()1-","a@example.org");
                rechazar(db,3819,proveedor,"DEMO-TEST","Nombre","abc","a@example.org");
                rechazar(db,3819,proveedor,"DEMO-TEST","Nombre","000000","a@b..cl");
                rechazar(db,3819,proveedor,"DEMO-TEST","Nombre","000000","a..b@example.org");
                String sql = "INSERT INTO producto (codigo,nombre,precio_compra,stock,estado,proveedor_id,tipo_envase,meses_conservacion) VALUES (?,?,?,?,?,?,?,?)";
                Object[] datos = {"PR-9903","Prueba",1000,1,"REGISTRADO","DEMO-A","Caja",12};
                Object[] invalidos = {"pr-9903","",0,-1,"ERROR","AUSENTE","",0};
                for (int i=0; i<invalidos.length; i++) {
                    var fila = datos.clone();
                    fila[i] = invalidos[i];
                    rechazar(db,i == 5 ? 1452 : 3819,sql,fila);
                }
                rechazar(db,1143,"UPDATE producto SET codigo=? WHERE codigo=?","PR-9903","PR-0101");
            } finally { db.rollback(); }
        }
    }

    @BeforeAll static void iniciar() { Platform.startup(() -> Platform.setImplicitExit(false)); }
    @AfterAll static void fin() { Platform.exit(); }

    @BeforeEach void verificarServidor() throws Exception {
        try (var db = conexion.abrir()) {
            assertEquals("MySQL",db.getMetaData().getDatabaseProductName());
            assertEquals("barriostock_db",db.getCatalog());
            try (var q = db.prepareStatement("SELECT CURRENT_USER(), @@port"); var r = q.executeQuery()) {
                assertTrue(r.next());
                assertEquals("barriostock@127.0.0.1",r.getString(1));
                assertEquals(Integer.getInteger("puertoPruebas",3307).intValue(),r.getInt(2));
            }
            try (var q = db.prepareStatement("SHOW SESSION STATUS LIKE 'Ssl_cipher'"); var r = q.executeQuery()) {
                assertTrue(r.next());
                assertFalse(r.getString(2).isBlank());
            }
        }
    }

    private static Producto fresco(String id, String nombre, int precio, int stock, Proveedor v, int temp) {
        return new ProductoPerecible(id,nombre,BigDecimal.valueOf(precio),stock,v,LocalDate.of(2028,5,15),BigDecimal.valueOf(temp));
    }
    private static Producto seco(String id, String nombre, int precio, int stock, Proveedor v, String envase) {
        return new ProductoNoPerecible(id,nombre,BigDecimal.valueOf(precio),stock,v,envase,12);
    }

    @Test void ejemplos() {
        var ejemplos = List.of(
                fresco("PR-0101","Leche entera 1 L",1000,24,VALLE,4),
                seco("PR-0102","Arroz grado 1",1000,38,SUR,"Bolsa"),
                fresco("PR-0103","Tomate larga vida",1200,16,NORTE,10),
                seco("PR-0104","Aceite de maravilla",1800,12,SUR,"Botella"),
                fresco("PR-0105","Yogur natural",480,30,VALLE,5),
                seco("PR-0106","Lentejas 1 kg",1600,22,SUR,"Bolsa"),
                fresco("PR-0107","Queso fresco",2400,8,VALLE,4),
                seco("PR-0108","Avena integral",1400,18,SUR,"Caja"));
        var actuales = repo.listar();
        for (Producto p : ejemplos) {
            if (actuales.stream().anyMatch(a -> a.getCodigo().equals(p.getCodigo()))) continue;
            repo.registrar(p, !repo.listarProveedores().contains(p.getProveedor()));
            if (List.of("PR-0101","PR-0102","PR-0105","PR-0106").contains(p.getCodigo())) assertTrue(repo.cambiarEstado(p.getCodigo(),Estado.ACTIVO));
        }
        assertTrue(repo.listarProveedores().containsAll(List.of(NORTE,SUR,VALLE)));
    }

    private Scene escena() { return ventana.getScene(); }
    private Label etiqueta(String id) { return (Label)escena().lookup("#" + id); }
    private Button boton(String id) { return (Button)escena().lookup("#" + id); }
    private TableView<?> tabla() { return (TableView<?>)escena().lookup("#tabla"); }
    private void abrir(int cantidad) throws Exception {
        fx(() -> {
            ventana = new Stage();
            try { new Main().start(ventana); }
            catch (Exception ex) { throw new AssertionError(ex); }
        });
        esperar(() -> Integer.toString(cantidad).equals(etiqueta("cantidad").getText()));
    }

    @Test void flujo() throws Exception {
        var antes = repo.listar();
        int unidades = antes.stream().mapToInt(Producto::getStock).sum();
        assertTrue(repo.listarProveedores().contains(SUR), "Carga los ejemplos antes de probar.");
        assertTrue(antes.stream().noneMatch(p -> p.getCodigo().equals("PR-9901") || p.getCodigo().equals("PR-9902")),
                "Los códigos de prueba ya están ocupados. No se modificaron.");
        var a = fresco("PR-9901","Muestra fría",1000,4,SUR,3);
        var b = seco("PR-9902","Muestra seca",1000,5,SUR,"Lata");
        repo.registrar(a, false);
        try {
            repo.registrar(b, false);
            try {
                var repetido = fresco("PR-9901","Duplicado",500,2,
                        new Proveedor("DEMO-ROLLBACK","Prueba","000000","prueba@example.org"),4);
                var duplicado = assertThrows(IllegalStateException.class, () -> repo.registrar(repetido, true));
                assertTrue(duplicado.getMessage().contains("código del producto"));
                var proveedorRepetido = assertThrows(IllegalStateException.class, () -> repo.registrar(b, true));
                assertTrue(proveedorRepetido.getMessage().contains("identificador del proveedor"));
                var sinProveedor = assertThrows(IllegalStateException.class, () ->
                        repo.registrar(seco("PR-9903","Prueba",1000,1,repetido.getProveedor(),"Bolsa"), false));
                assertTrue(sinProveedor.getMessage().contains("proveedor no existe"), sinProveedor.getMessage());
                assertFalse(repo.listarProveedores().contains(repetido.getProveedor()));
                abrir(antes.size()+2);
                fx(() -> {
                    assertEquals(String.valueOf(unidades+9),etiqueta("unidades").getText());
                    TextField buscar = (TextField)escena().lookup("#buscar");
                    buscar.setText("muestra");
                    assertEquals(2,tabla().getItems().size());
                    assertEquals(new BigDecimal("1250.00"), tabla().getColumns().get(5).getCellData(0));
                    assertEquals(new BigDecimal("1350.00"), tabla().getColumns().get(5).getCellData(1));
                    buscar.setText("PR-9902");
                    assertEquals(1,tabla().getItems().size());
                    tabla().getSelectionModel().selectFirst();
                });
                responder(boton("cambiar"),"Guardar");
                esperar(() -> "Estado actualizado".equals(etiqueta("mensaje").getText()));
                assertEquals(Estado.ACTIVO,repo.listar().stream().filter(p -> p.getCodigo().equals("PR-9902")).findFirst().orElseThrow().getEstado());
                fx(() -> {
                    tabla().getSelectionModel().selectFirst();
                    boton("editar").fire();
                });
                esperar(() -> Window.getWindows().stream().anyMatch(w -> w instanceof Stage s && "Editar producto".equals(s.getTitle())));
                fx(() -> {
                    var editor = Window.getWindows().stream().filter(w -> w instanceof Stage s && "Editar producto".equals(s.getTitle())).findFirst().orElseThrow().getScene();
                    assertFalse(((TextField)editor.lookup("#codigo")).isEditable());
                    ((TextField)editor.lookup("#stock")).setText("11");
                    ((Button)editor.lookup("#guardar")).fire();
                });
                esperar(() -> Integer.toString(unidades+15).equals(etiqueta("unidades").getText()));
                fx(() -> ventana.close());
                abrir(antes.size()+2);
                fx(() -> {
                    assertEquals(String.valueOf(unidades+15),etiqueta("unidades").getText());
                    ((TextField)escena().lookup("#buscar")).setText("PR-9902");
                    tabla().getSelectionModel().selectFirst();
                    var p = (Producto)tabla().getItems().getFirst();
                    assertEquals(11,p.getStock());
                    assertEquals(Estado.ACTIVO,p.getEstado());
                });
                responder(boton("eliminar"),"Cancelar");
                assertEquals(antes.size()+2,repo.listar().size());
                responder(boton("eliminar"),"Eliminar");
                esperar(() -> Integer.toString(antes.size()+1).equals(etiqueta("cantidad").getText()));
                fx(() -> {
                    assertEquals(String.valueOf(unidades+4),etiqueta("unidades").getText());
                    ventana.close();
                });
            } finally { repo.eliminar(b.getCodigo()); }
        } finally { repo.eliminar(a.getCodigo()); }
        assertEquals(antes.size(),repo.listar().size());
    }

    @Test void reapertura() throws Exception {
        var lista = repo.listar();
        assertEquals(8,lista.size());
        assertEquals(168,lista.stream().mapToInt(Producto::getStock).sum());
        abrir(8);
        fx(() -> {
            assertEquals("168",etiqueta("unidades").getText());
            captura(escena(),"mysql-inventario");
            ((TextField)escena().lookup("#buscar")).setText("Valle Verde");
            assertEquals(3,tabla().getItems().size());
            tabla().getSelectionModel().selectFirst();
            captura(escena(),"mysql-busqueda");
            boton("editar").fire();
        });
        esperar(() -> Window.getWindows().stream().anyMatch(w -> w instanceof Stage s && "Editar producto".equals(s.getTitle())));
        fx(() -> {
            var editor = Window.getWindows().stream().filter(w -> w instanceof Stage s && "Editar producto".equals(s.getTitle())).findFirst().orElseThrow();
            captura(editor.getScene(),"mysql-edicion");
            editor.hide();
            ventana.close();
        });
    }
}
