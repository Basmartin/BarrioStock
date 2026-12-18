package com.barriostock.controller;

import com.barriostock.model.*;
import com.barriostock.repository.ProductoRepository;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.util.converter.LocalDateStringConverter;
import java.math.BigDecimal;
import java.time.format.*;
import java.time.DateTimeException;
import java.util.List;

public final class FormularioController {
    @FXML private Label titulo, error;
    @FXML private TextField codigo, nombre, precio, stock, temperatura, envase, meses;
    @FXML private TextField identificador, empresa, telefono, correo;
    @FXML private DatePicker fecha;
    @FXML private ComboBox<String> tipo;
    @FXML private ComboBox<Proveedor> proveedor;
    @FXML private CheckBox nuevoProveedor;
    @FXML private Node perecible, noPerecible, datosProveedor, campos;
    @FXML private Button guardar, cancelar;
    private ProductoRepository repository;
    private Producto original;
    private boolean guardado;

    @FXML private void initialize() {
        for (var campo : List.of(codigo, nombre, precio, stock, temperatura, envase, meses,
                identificador, empresa, telefono, correo, fecha.getEditor())) {
            campo.textProperty().addListener((obs, antes, ahora) -> error.setText(""));
        }
        tipo.getItems().setAll("Perecible", "No perecible");
        tipo.getSelectionModel().selectFirst();
        var formato = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
        fecha.setConverter(new LocalDateStringConverter(formato, formato));
        perecible.visibleProperty().bind(tipo.valueProperty().isEqualTo("Perecible"));
        noPerecible.visibleProperty().bind(perecible.visibleProperty().not());
        proveedor.visibleProperty().bind(nuevoProveedor.selectedProperty().not());
        datosProveedor.visibleProperty().bind(nuevoProveedor.selectedProperty());
        for (Node nodo : List.of(perecible, noPerecible, proveedor, datosProveedor)) {
            nodo.managedProperty().bind(nodo.visibleProperty());
            nodo.disableProperty().bind(nodo.visibleProperty().not());
        }
    }

    public void configurar(ProductoRepository repository, List<Proveedor> proveedores, Producto producto) {
        this.repository = repository;
        original = producto;
        titulo.setText(producto == null ? "Nuevo producto" : "Editar producto");
        proveedor.getItems().setAll(proveedores);
        nuevoProveedor.setSelected(proveedores.isEmpty());
        nuevoProveedor.setDisable(proveedores.isEmpty());
        if (producto == null) return;
        codigo.setEditable(false);
        codigo.setText(producto.getCodigo());
        nombre.setText(producto.getNombre());
        precio.setText(producto.getPrecioCompra().toPlainString().replace('.', ','));
        stock.setText(Integer.toString(producto.getStock()));
        tipo.setValue(producto.getTipo());
        proveedor.setValue(producto.getProveedor());
        if (producto instanceof ProductoPerecible productoPerecible) {
            fecha.setValue(productoPerecible.getFechaVencimiento());
            temperatura.setText(productoPerecible.getTemperatura().toPlainString().replace('.', ','));
        } else if (producto instanceof ProductoNoPerecible productoNoPerecible) {
            envase.setText(productoNoPerecible.getTipoEnvase());
            meses.setText(Integer.toString(productoNoPerecible.getMesesConservacion()));
        }
    }

    private BigDecimal leerDecimal(TextField campo, String etiqueta) {
        String texto = campo.getText().strip();
        // Validar antes de convertir evita interpretar 1.000 como un peso.
        if (!texto.matches("-?[0-9]+([.,][0-9]{1,2})?"))
            throw new IllegalArgumentException("Revisa " + etiqueta
                    + ". Sin separador de miles y hasta dos decimales (1000 o 1000,50).");
        return new BigDecimal(texto.replace(',', '.'));
    }

    private int leerEntero(TextField campo, String etiqueta) {
        try { return Integer.parseInt(campo.getText().strip()); }
        catch (NumberFormatException ex) { throw new IllegalArgumentException("Ingresa un entero válido en " + etiqueta + "."); }
    }

    private Producto construirProducto() {
        Proveedor proveedorElegido = nuevoProveedor.isSelected()
                ? new Proveedor(identificador.getText(), empresa.getText(), telefono.getText(), correo.getText())
                : proveedor.getValue();
        String codigoProducto = original == null ? codigo.getText().strip() : original.getCodigo();
        BigDecimal costo = leerDecimal(precio, "precio de compra");
        int cantidad = leerEntero(stock, "stock");
        if ("Perecible".equals(tipo.getValue())) {
            try { fecha.commitValue(); }
            catch (DateTimeException ex) { throw new IllegalArgumentException("Usa una fecha válida en formato dd/mm/aaaa."); }
            return new ProductoPerecible(codigoProducto, nombre.getText(), costo, cantidad, proveedorElegido, fecha.getValue(), leerDecimal(temperatura, "temperatura"));
        }
        return new ProductoNoPerecible(codigoProducto, nombre.getText(), costo, cantidad, proveedorElegido, envase.getText(), leerEntero(meses, "meses"));
    }

    @FXML private void guardar() {
        Producto producto;
        try { producto = construirProducto(); }
        catch (IllegalArgumentException ex) { error.setText(ex.getMessage()); return; }
        boolean crearProveedor = nuevoProveedor.isSelected();
        Task<Void> tarea = new Task<>() {
            @Override protected Void call() {
                if (original == null) repository.registrar(producto, crearProveedor);
                else repository.editar(producto, crearProveedor);
                return null;
            }
        };
        ocupado(true);
        error.setText("");
        tarea.setOnSucceeded(e -> { guardado = true; cerrar(); });
        tarea.setOnFailed(e -> { ocupado(false); error.setText(tarea.getException().getMessage()); });
        Thread.startVirtualThread(tarea);
    }

    private void ocupado(boolean activo) {
        campos.setDisable(activo);
        guardar.setDisable(activo);
        cancelar.setDisable(activo);
    }

    public boolean guardado() { return guardado; }
    public boolean guardando() { return guardar.isDisabled(); }
    @FXML private void cerrar() { cancelar.getScene().getWindow().hide(); }
}
