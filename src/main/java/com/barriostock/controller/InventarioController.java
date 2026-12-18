package com.barriostock.controller;

import com.barriostock.model.Producto;
import com.barriostock.repository.ProductoRepository;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class InventarioController {
    @FXML private TextField buscar;
    @FXML private TableView<Producto> tabla;
    @FXML private TableColumn<Producto, String> codigo, tipo, entidad, estado;
    @FXML private Button actualizar, eliminar;
    @FXML private Label mensaje, vacio;
    private final ObservableList<Producto> productos = FXCollections.observableArrayList();
    private ProductoRepository repository;

    @FXML
    private void initialize() {
        codigo.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getCodigo()));
        tipo.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getTipo()));
        entidad.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getProveedor().nombre()));
        estado.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getEstado().name()));
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        var filtrados = new FilteredList<>(productos);
        var ordenados = new SortedList<>(filtrados);
        ordenados.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(ordenados);
        buscar.textProperty().addListener((obs, anterior, texto) -> {
            filtrados.setPredicate(p -> p.coincide(texto));
            if (!productos.isEmpty()) vacio.setText("Sin coincidencias");
        });
        eliminar.disableProperty().bind(tabla.getSelectionModel().selectedItemProperty().isNull()
                .or(actualizar.disableProperty()));
    }

    public void conectar(ProductoRepository repository) {
        this.repository = repository;
        recargar();
    }

    @FXML
    private void recargar() {
        recargar("Inventario actualizado");
    }

    private void recargar(String resultado) {
        ejecutar(repository::listar, datos -> {
            productos.setAll(datos);
            vacio.setText(datos.isEmpty() ? "Aún no hay productos registrados" : "Sin coincidencias");
            mensaje.setText(resultado);
        });
    }

    @FXML
    private void confirmar() {
        var seleccionado = tabla.getSelectionModel().getSelectedItem();
        if (seleccionado == null) return;
        var aceptar = new ButtonType("Eliminar", ButtonBar.ButtonData.OK_DONE);
        var dialogo = new Alert(Alert.AlertType.CONFIRMATION, "Esta acción es permanente.",
                new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE), aceptar);
        dialogo.initOwner(tabla.getScene().getWindow());
        dialogo.getDialogPane().getStylesheets().addAll(tabla.getScene().getRoot().getStylesheets());
        dialogo.setTitle("BarrioStock");
        dialogo.setHeaderText("¿Eliminar el producto " + seleccionado.getCodigo() + "?");
        if (dialogo.showAndWait().orElse(null) == aceptar) {
            ejecutar(() -> repository.eliminar(seleccionado.getCodigo()),
                    borrado -> recargar(borrado ? "Producto eliminado" : "El producto ya no existe"));
        }
    }

    private <T> void ejecutar(Callable<T> operacion, Consumer<T> alCompletar) {
        actualizar.setDisable(true);
        mensaje.setText("Consultando inventario…");
        vacio.setText("Cargando…");
        Task<T> tarea = new Task<>() {
            @Override protected T call() throws Exception { return operacion.call(); }
        };
        tarea.setOnSucceeded(event -> {
            actualizar.setDisable(false);
            alCompletar.accept(tarea.getValue());
        });
        tarea.setOnFailed(event -> {
            productos.clear();
            actualizar.setDisable(false);
            vacio.setText("Inventario no disponible");
            mensaje.setText(tarea.getException().getMessage());
        });
        Thread.startVirtualThread(tarea);
    }
}

