package com.barriostock;

import com.barriostock.model.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class ModeloTest {
    static final Proveedor prov = new Proveedor("P1","Mercado","+56 9 0000 0000","test@example.org");
    static Producto pan(String codigo) {
        return new ProductoPerecible(codigo,"Pan",BigDecimal.TEN,0,prov,LocalDate.of(2030,3,1),BigDecimal.ZERO);
    }
    static Producto lata(String codigo) {
        return new ProductoNoPerecible(codigo,"Atún",BigDecimal.TEN,5,prov,"Lata",12);
    }

    @Test void contactos() {
        for (String telefono : java.util.List.of("abc", "()1-", "+", "12345", "123  456", "0000000000000000")) {
            assertThrows(IllegalArgumentException.class, () -> new Proveedor("X","Prueba",telefono,"a@example.org"));
        }
        for (String correo : java.util.List.of("a@b..cl", "a..b@example.org", "@ejemplo.cl", "a@-empresa.cl", "a@b.c", "a @ejemplo.cl")) {
            assertThrows(IllegalArgumentException.class, () -> new Proveedor("X","Prueba","000000",correo));
        }
        assertDoesNotThrow(() -> new Proveedor("X","Prueba","+56 9 0000-0000","ana.ventas+1@sub.example.org"));
    }

    @Test void precisionYRedondeo() {
        assertThrows(IllegalArgumentException.class, () ->
                new ProductoNoPerecible("PR-0001","Avena",new BigDecimal("1.000"),1,prov,"Bolsa",6));
        var producto = new ProductoNoPerecible("PR-0001","Avena",new BigDecimal("1000.50"),1,prov,"Bolsa",6);
        assertEquals(new BigDecimal("1350.68"),producto.calcularPrecioVenta());
    }

    @Test void precios() {
        Vendible a = pan("PR-0001"), b = lata("PR-0002");
        assertEquals(new BigDecimal("12.50"), a.calcularPrecioVenta());
        assertEquals(new BigDecimal("13.50"), b.calcularPrecioVenta());
        assertEquals(Estado.REGISTRADO, pan("PR-0003").getEstado());
    }

    @Test void validaciones() {
        assertThrows(IllegalArgumentException.class, () -> pan("pr-0001"));
        assertThrows(IllegalArgumentException.class, () -> lata("PR-1"));
        assertThrows(IllegalArgumentException.class, () -> new Proveedor("a","x","000123","mal"));
        assertThrows(IllegalArgumentException.class, () -> new ProductoPerecible("PR-0001","a",BigDecimal.ONE,1,prov,null,BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> new ProductoPerecible("PR-0001","a",BigDecimal.ONE,1,prov,LocalDate.now(),new BigDecimal("-274")));
        assertThrows(IllegalArgumentException.class, () -> new ProductoNoPerecible("PR-0001","a",BigDecimal.ONE,1,prov,"",2));
        assertThrows(IllegalArgumentException.class, () -> new ProductoNoPerecible("PR-0001","a",BigDecimal.ONE,1,prov,"x",0));
        assertThrows(IllegalArgumentException.class, () -> new ProductoNoPerecible("PR-0001"," ",BigDecimal.ONE,1,prov,"x",2));
        assertThrows(IllegalArgumentException.class, () -> new ProductoNoPerecible("PR-0001","a",BigDecimal.ZERO,1,prov,"x",2));
        assertThrows(IllegalArgumentException.class, () -> new ProductoNoPerecible("PR-0001","a",BigDecimal.ONE,-1,prov,"x",2));
    }
}
