package com.barriostock.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class ProductoPerecible extends Producto {
    private final LocalDate fechaVencimiento;
    private final BigDecimal temperatura;

    public ProductoPerecible(String codigo, String nombre, BigDecimal precio, int stock, Proveedor proveedor,
                             LocalDate fechaVencimiento, BigDecimal temperatura) {
        super(codigo, nombre, precio, stock, proveedor);
        if (fechaVencimiento == null || fechaVencimiento.getYear() < 1000 || fechaVencimiento.getYear() > 9999)
            throw new IllegalArgumentException("Ingresa una fecha de vencimiento válida.");
        this.fechaVencimiento = fechaVencimiento;
        this.temperatura = decimal(temperatura, "Temperatura");
        if (temperatura.compareTo(new BigDecimal("-273.15")) < 0)
            throw new IllegalArgumentException("La temperatura mínima es −273,15 °C.");
    }

    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public BigDecimal getTemperatura() { return temperatura; }
    @Override public String getTipo() { return "Perecible"; }
    @Override public BigDecimal calcularPrecioVenta() { return precioConFactor("1.25"); }
}
