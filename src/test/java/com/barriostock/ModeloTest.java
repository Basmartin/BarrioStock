package com.barriostock;

import com.barriostock.model.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class ModeloTest {
    static final Proveedor prov = new Proveedor("P1","Mercado","+56 123","test@example.org");
    static Producto pan(String codigo) {
        return new ProductoPerecible(codigo,"Pan",BigDecimal.TEN,0,prov,LocalDate.of(2030,3,1),BigDecimal.ZERO);
    }
    static Producto lata(String codigo) {
        return new ProductoNoPerecible(codigo,"Atún",BigDecimal.TEN,5,prov,"Lata",12);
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
        assertThrows(IllegalArgumentException.class, () -> new Proveedor("a","x","123","mal"));
        assertThrows(IllegalArgumentException.class, () -> new ProductoPerecible("PR-0001","a",BigDecimal.ONE,1,prov,null,BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> new ProductoPerecible("PR-0001","a",BigDecimal.ONE,1,prov,LocalDate.now(),new BigDecimal("-274")));
        assertThrows(IllegalArgumentException.class, () -> new ProductoNoPerecible("PR-0001","a",BigDecimal.ONE,1,prov,"",2));
        assertThrows(IllegalArgumentException.class, () -> new ProductoNoPerecible("PR-0001","a",BigDecimal.ONE,1,prov,"x",0));
        assertThrows(IllegalArgumentException.class, () -> new ProductoNoPerecible("PR-0001"," ",BigDecimal.ONE,1,prov,"x",2));
        assertThrows(IllegalArgumentException.class, () -> new ProductoNoPerecible("PR-0001","a",BigDecimal.ZERO,1,prov,"x",2));
        assertThrows(IllegalArgumentException.class, () -> new ProductoNoPerecible("PR-0001","a",BigDecimal.ONE,-1,prov,"x",2));
    }
}
