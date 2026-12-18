package com.barriostock.model;

import java.math.BigDecimal;

public final class ProductoNoPerecible extends Producto {
    private final String tipoEnvase;
    private final int mesesConservacion;

    public ProductoNoPerecible(String codigo, String nombre, BigDecimal precio, int stock, Proveedor proveedor,
                               String tipoEnvase, int mesesConservacion) {
        super(codigo, nombre, precio, stock, proveedor);
        this.tipoEnvase = Proveedor.texto(tipoEnvase, "Tipo de envase");
        if (mesesConservacion <= 0) throw new IllegalArgumentException("Los meses deben ser mayores que cero.");
        this.mesesConservacion = mesesConservacion;
    }

    public String getTipoEnvase() { return tipoEnvase; }
    public int getMesesConservacion() { return mesesConservacion; }
    @Override public String getTipo() { return "No perecible"; }
    @Override public BigDecimal calcularPrecioVenta() { return precioConFactor("1.35"); }
}
