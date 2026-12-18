package com.barriostock.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

public abstract class Producto implements Vendible {
    private final String codigo;
    private final String nombre;
    private final BigDecimal precioCompra;
    private final int stock;
    private Estado estado = Estado.REGISTRADO;
    private final Proveedor proveedor;

    protected Producto(String codigo, String nombre, BigDecimal precioCompra, int stock, Proveedor proveedor) {
        if (codigo == null || !codigo.matches("PR-[0-9]{4}"))
            throw new IllegalArgumentException("Usa el formato PR-0001.");
        if (stock < 0) throw new IllegalArgumentException("El stock no puede ser negativo.");
        if (proveedor == null) throw new IllegalArgumentException("Selecciona un proveedor.");
        this.codigo = codigo;
        this.nombre = Proveedor.texto(nombre, "Nombre del producto");
        this.precioCompra = decimal(precioCompra, "Precio de compra");
        if (precioCompra.signum() <= 0) throw new IllegalArgumentException("El precio debe ser mayor que cero.");
        this.stock = stock;
        this.proveedor = proveedor;
    }

    protected static BigDecimal decimal(BigDecimal valor, String campo) {
        if (valor == null || valor.scale() > 2
                || (long) valor.precision() - valor.scale() > 17)
            throw new IllegalArgumentException(campo + " admite hasta 17 enteros y 2 decimales.");
        return valor.setScale(2);
    }

    protected BigDecimal precioConFactor(String factor) {
        return precioCompra.multiply(new BigDecimal(factor)).setScale(2, RoundingMode.HALF_UP);
    }

    public abstract String getTipo();
    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public BigDecimal getPrecioCompra() { return precioCompra; }
    public int getStock() { return stock; }
    public Proveedor getProveedor() { return proveedor; }
    public Estado getEstado() { return estado; }
    public void setEstado(Estado estado) {
        if (estado == null) throw new IllegalArgumentException("Selecciona un estado.");
        this.estado = estado;
    }

    public boolean coincide(String texto) {
        String criterio = texto.strip().toLowerCase(Locale.ROOT);
        return codigo.toLowerCase(Locale.ROOT).contains(criterio)
                || nombre.toLowerCase(Locale.ROOT).contains(criterio)
                || proveedor.nombre().toLowerCase(Locale.ROOT).contains(criterio)
                || proveedor.identificador().toLowerCase(Locale.ROOT).contains(criterio);
    }
}
