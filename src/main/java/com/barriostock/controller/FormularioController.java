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

    public void configurar(ProductoRepository repository, List<Proveedor> proveedores, Producto p) {
        this.repository = repository;
        original = p;
        titulo.setText(p == null ? "Nuevo producto" : "Editar producto");
        proveedor.getItems().setAll(proveedores);
        nuevoProveedor.setSelected(proveedores.isEmpty());
        nuevoProveedor.setDisable(proveedores.isEmpty());
        if (p == null) return;
        codigo.setEditable(false);
        codigo.setText(p.getCodigo());
        nombre.setText(p.getNombre());
        precio.setText(p.getPrecioCompra().toPlainString());
        stock.setText(Integer.toString(p.getStock()));
        tipo.setValue(p.getTipo());
        proveedor.setValue(p.getProveedor());
        if (p instanceof ProductoPerecible a) {
            fecha.setValue(a.getFechaVencimiento());
            temperatura.setText(a.getTemperatura().toPlainString());
        } else if (p instanceof ProductoNoPerecible b) {
            envase.setText(b.getTipoEnvase());
            meses.setText(Integer.toString(b.getMesesConservacion()));
        }
    }

    private BigDecimal decimal(TextField campo, String etiqueta) {
        String valor = campo.getText().strip().replace(',', '.');
        if (!valor.matches("-?[0-9]+([.][0-9]+)?"))
            throw new IllegalArgumentException("Ingresa un número sin separador de miles en " + etiqueta + ".");
        return new BigDecimal(valor);
    }

    private int entero(TextField campo, String etiqueta) {
        try { return Integer.parseInt(campo.getText().strip()); }
        catch (NumberFormatException ex) { throw new IllegalArgumentException("Ingresa un entero válido en " + etiqueta + "."); }
    }

    private Producto leer() {
        Proveedor v = nuevoProveedor.isSelected()
                ? new Proveedor(identificador.getText(), empresa.getText(), telefono.getText(), correo.getText())
                : proveedor.getValue();
        String id = original == null ? codigo.getText().strip() : original.getCodigo();
        BigDecimal costo = decimal(precio, "precio de compra");
        int cantidad = entero(stock, "stock");
        if (perecible.isVisible()) {
            try { fecha.commitValue(); }
            catch (DateTimeException ex) { throw new IllegalArgumentException("Usa una fecha válida en formato dd/mm/aaaa."); }
            return new ProductoPerecible(id, nombre.getText(), costo, cantidad, v, fecha.getValue(), decimal(temperatura, "temperatura"));
        }
        return new ProductoNoPerecible(id, nombre.getText(), costo, cantidad, v, envase.getText(), entero(meses, "meses"));
    }

    @FXML private void guardar() {
        Producto p;
        try { p = leer(); }
        catch (IllegalArgumentException ex) { error.setText(ex.getMessage()); return; }
        boolean registrar = nuevoProveedor.isSelected();
        Task<Void> tarea = new Task<>() {
            @Override protected Void call() {
                repository.guardar(p, original != null, registrar);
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
