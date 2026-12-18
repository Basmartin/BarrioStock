package com.barriostock.controller;

import com.barriostock.Main;
import com.barriostock.model.*;
import com.barriostock.repository.ProductoRepository;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.*;
import javafx.collections.transformation.*;
import javafx.concurrent.Task;
import javafx.fxml.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class InventarioController {
    @FXML private TextField buscar;
    @FXML private TableView<Producto> tabla;
    @FXML private TableColumn<Producto, String> codigo, nombre, tipo, proveedor, estado;
    @FXML private TableColumn<Producto, Integer> stock;
    @FXML private TableColumn<Producto, BigDecimal> precio;
    @FXML private Button actualizar, eliminar, nuevo, editar, cambiar;
    @FXML private Label mensaje, vacio, cantidad, unidades;
    private final ObservableList<Producto> productos = FXCollections.observableArrayList();
    private ProductoRepository repository;

    @FXML private void initialize() {
        codigo.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getCodigo()));
        nombre.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getNombre()));
        tipo.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getTipo()));
        proveedor.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getProveedor().nombre()));
        estado.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getEstado().name()));
        stock.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getStock()));
        precio.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().calcularPrecioVenta()));
        var formato = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CL"));
        formato.setMinimumFractionDigits(2);
        precio.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(BigDecimal valor, boolean vacia) {
                super.updateItem(valor, vacia);
                setText(vacia || valor == null ? null : "$ " + formato.format(valor));
            }
        });
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        var filtrados = new FilteredList<>(productos);
        var ordenados = new SortedList<>(filtrados);
        ordenados.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(ordenados);
        buscar.textProperty().addListener((obs, anterior, texto) -> filtrados.setPredicate(p -> p.coincide(texto)));
        nuevo.disableProperty().bind(actualizar.disableProperty());
        var sinSeleccion = tabla.getSelectionModel().selectedItemProperty().isNull().or(actualizar.disableProperty());
        editar.disableProperty().bind(sinSeleccion);
        eliminar.disableProperty().bind(sinSeleccion);
        cambiar.disableProperty().bind(sinSeleccion);
    }

    public void conectar(ProductoRepository repository) {
        this.repository = repository;
        recargar();
    }

    @FXML private void recargar() { recargar("Inventario actualizado"); }

    private void recargar(String resultado) {
        ejecutar(repository::listar, datos -> {
            productos.setAll(datos);
            cantidad.setText(Integer.toString(datos.size()));
            unidades.setText(Long.toString(datos.stream().mapToLong(Producto::getStock).sum()));
            vacio.setText(datos.isEmpty() ? "Aún no hay productos registrados" : "Sin coincidencias");
            mensaje.setText(resultado);
        });
    }

    @FXML private void crear() { formulario(null); }
    @FXML private void modificar() { formulario(tabla.getSelectionModel().getSelectedItem()); }

    private void formulario(Producto producto) {
        ejecutar(repository::proveedores, lista -> {
            mensaje.setText("");
            var loader = new FXMLLoader(Main.class.getResource("view/formulario.fxml"));
            Stage ventana = new Stage();
            ventana.initOwner(tabla.getScene().getWindow());
            ventana.initModality(Modality.WINDOW_MODAL);
            ventana.setTitle(producto == null ? "Nuevo producto" : "Editar producto");
            try {
                ventana.setScene(new Scene(loader.load(), 640, Math.min(670, Screen.getPrimary().getVisualBounds().getHeight() - 80)));
            } catch (IOException ex) {
                mensaje.setText("No se pudo abrir el formulario.");
                return;
            }
            FormularioController controller = loader.getController();
            controller.configurar(repository, lista, producto);
            ventana.setOnCloseRequest(e -> { if (controller.guardando()) e.consume(); });
            ventana.showAndWait();
            if (controller.guardado()) {
                buscar.clear();
                recargar("Producto guardado");
            }
        });
    }

    private void preparar(Dialog<?> dialogo, String texto) {
        dialogo.initOwner(tabla.getScene().getWindow());
        dialogo.getDialogPane().getStylesheets().addAll(tabla.getScene().getRoot().getStylesheets());
        dialogo.setTitle("BarrioStock");
        dialogo.setHeaderText(texto);
    }

    @FXML private void cambiarEstado() {
        var p = tabla.getSelectionModel().getSelectedItem();
        var dialogo = new ChoiceDialog<>(p.getEstado(), Estado.values());
        preparar(dialogo, "Cambiar estado de " + p.getCodigo());
        dialogo.setContentText("Estado");
        ((Button) dialogo.getDialogPane().lookupButton(ButtonType.OK)).setText("Guardar");
        ((Button) dialogo.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Cancelar");
        dialogo.showAndWait().ifPresent(valor -> ejecutar(() -> repository.cambiarEstado(p.getCodigo(), valor),
                ok -> recargar(ok ? "Estado actualizado" : "El producto ya no existe")));
    }

    @FXML private void confirmar() {
        var p = tabla.getSelectionModel().getSelectedItem();
        var aceptar = new ButtonType("Eliminar", ButtonBar.ButtonData.OK_DONE);
        var dialogo = new Alert(Alert.AlertType.CONFIRMATION, "Esta acción es permanente.",
                new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE), aceptar);
        preparar(dialogo, "¿Eliminar " + p.getNombre() + " (" + p.getCodigo() + ")?");
        if (dialogo.showAndWait().orElse(null) == aceptar)
            ejecutar(() -> repository.eliminar(p.getCodigo()),
                    ok -> recargar(ok ? "Producto eliminado" : "El producto ya no existe"));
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
            cantidad.setText("—");
            unidades.setText("—");
            actualizar.setDisable(false);
            vacio.setText("Inventario no disponible");
            mensaje.setText(tarea.getException().getMessage());
        });
        Thread.startVirtualThread(tarea);
    }
}
