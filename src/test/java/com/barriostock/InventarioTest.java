package com.barriostock;

import com.barriostock.config.Conexion;
import com.barriostock.dao.JdbcProductoDao;
import com.barriostock.model.*;
import com.barriostock.repository.ProductoRepository;
import java.math.BigDecimal;
import java.nio.file.*;
import java.sql.*;
import java.util.UUID;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static com.barriostock.ModeloTest.*;

class InventarioTest {
    private Conexion conexion;
    private Connection sesion;
    private ProductoRepository repo;

    static ProductoRepository abrir(Conexion conexion) {
        return new ProductoRepository(new JdbcProductoDao(conexion));
    }

    static void esquema(Connection db) throws Exception {
        for (String sql : Files.readString(Path.of("database/schema.sql")).split(";"))
            if (!sql.isBlank()) try (var q = db.prepareStatement(sql)) { q.execute(); }
    }

    @BeforeEach void iniciar() throws Exception {
        conexion = new Conexion("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL", "sa", "");
        sesion = conexion.abrir();
        esquema(sesion);
        repo = abrir(conexion);
    }

    @AfterEach void cerrar() throws Exception { sesion.close(); }

    @Test void configuracion() throws Exception {
        assertNotNull(DriverManager.getDriver("jdbc:mysql://localhost/barriostock_db"));
        assertThrows(IllegalStateException.class, () -> new Conexion("",null,null).abrir());
    }

    @Test void persistenciaTrasCerrarTodasLasConexiones(@org.junit.jupiter.api.io.TempDir Path dir) throws Exception {
        String url = "jdbc:h2:file:" + dir.resolve("prueba").toAbsolutePath() + ";MODE=MySQL";
        var primera = new Conexion(url, "sa", "");
        try (var db = primera.abrir()) { esquema(db); }
        abrir(primera).registrar(pan("PR-0007"), true);
        var segunda = abrir(new Conexion(url, "sa", ""));
        assertEquals("PR-0007", segunda.listar().getFirst().getCodigo());
        assertEquals(prov, segunda.listarProveedores().getFirst());
    }

    @Test void registroYBusqueda() {
        repo.registrar(pan("PR-0001"), true);
        repo.registrar(lata("PR-0002"), false);
        assertEquals(1, repo.listarProveedores().size());
        var lista = abrir(conexion).listar();
        assertEquals(2, lista.size());
        assertTrue(lista.getFirst().coincide(" pr-0001 "));
        assertTrue(lista.getLast().coincide("MERCADO"));
        assertTrue(lista.getLast().coincide("atún"));
        assertFalse(lista.getFirst().coincide("otra"));
        assertEquals(prov, lista.getFirst().getProveedor());
        assertInstanceOf(ProductoPerecible.class, lista.getFirst());
        assertInstanceOf(ProductoNoPerecible.class, lista.getLast());
    }

    @Test void edicionEstadoYEliminacion() {
        String id = "PR-0001";
        repo.registrar(pan(id), true);
        assertTrue(repo.cambiarEstado(id,Estado.RETIRADO));
        repo.editar(lata(id), false);
        var p = abrir(conexion).listar().getFirst();
        assertEquals(Estado.RETIRADO,p.getEstado());
        assertEquals(5,p.getStock());
        assertEquals("Lata", ((ProductoNoPerecible)p).getTipoEnvase());
        assertFalse(repo.eliminar("' OR '1'='1"));
        assertTrue(repo.eliminar(id));
        assertFalse(repo.eliminar(id));
        assertTrue(repo.listar().isEmpty());
        assertEquals(1,repo.listarProveedores().size());
    }

    @Test void duplicadoRevierteProveedor() {
        repo.registrar(pan("PR-0001"), true);
        var otro = new Proveedor("P2","Otro","000123","a@b.cl");
        var duplicado = new ProductoNoPerecible("PR-0001","Otro",BigDecimal.ONE,1,otro,"Caja",3);
        assertTrue(assertThrows(IllegalStateException.class, () -> repo.registrar(duplicado, true)).getMessage().contains("código del producto"));
        assertTrue(assertThrows(IllegalStateException.class, () -> repo.registrar(lata("PR-0002"), true)).getMessage().contains("identificador del proveedor"));
        assertEquals(1,repo.listarProveedores().size());
        assertEquals(1,repo.listar().size());
    }

    @Test void validacionesSqlDeContacto() throws SQLException {
        try (var sentencia = sesion.prepareStatement("INSERT INTO proveedor VALUES ('X','Ejemplo',?,?)")) {
            sentencia.setString(1,"abc");
            sentencia.setString(2,"a@example.org");
            assertThrows(SQLException.class, sentencia::executeUpdate);
            sentencia.setString(1,"+56 9 0000-0000");
            sentencia.setString(2,"a@b..cl");
            assertThrows(SQLException.class, sentencia::executeUpdate);
            sentencia.setString(2,"ana.ventas+1@sub.example.org");
            assertEquals(1,sentencia.executeUpdate());
        }
        assertEquals(1,repo.listarProveedores().size());
    }

    @Test void proveedorAusente() {
        var fallo = assertThrows(IllegalStateException.class, () -> repo.registrar(pan("PR-0005"),false));
        assertTrue(fallo.getMessage().contains("proveedor no existe"), fallo.getMessage());
    }

    @Test void restricciones() throws Exception {
        repo.registrar(pan("PR-0001"), true);
        try (var q = sesion.prepareStatement("UPDATE producto SET stock=-1")) {
            assertThrows(SQLException.class, q::executeUpdate);
        }
        try (var q = sesion.prepareStatement("UPDATE producto SET tipo_envase='Caja'")) {
            assertThrows(SQLException.class, q::executeUpdate);
        }
    }
}
