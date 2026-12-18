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
    private boolean hayConsultaValida;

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

    @FXML private void recargar() { recargar(null); }

    private void recargar(String operacionConfirmada) {
        ejecutar(repository::listar, datos -> {
            productos.setAll(datos);
            hayConsultaValida = true;
            cantidad.setText(Integer.toString(datos.size()));
            unidades.setText(Long.toString(datos.stream().mapToLong(Producto::getStock).sum()));
            vacio.setText(datos.isEmpty() ? "Aún no hay productos registrados" : "Sin coincidencias");
            mensaje.setText(operacionConfirmada == null ? "Inventario actualizado" : operacionConfirmada);
        }, operacionConfirmada);
    }

    @FXML private void crear() { formulario(null); }
    @FXML private void modificar() { formulario(tabla.getSelectionModel().getSelectedItem()); }

    private void formulario(Producto producto) {
        ejecutar(repository::listarProveedores, lista -> {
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
        Producto seleccionado = tabla.getSelectionModel().getSelectedItem();
        var dialogo = new ChoiceDialog<>(seleccionado.getEstado(), Estado.values());
        preparar(dialogo, "Cambiar estado de " + seleccionado.getCodigo());
        dialogo.setContentText("Estado");
        ((Button) dialogo.getDialogPane().lookupButton(ButtonType.OK)).setText("Guardar");
        ((Button) dialogo.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Cancelar");
        dialogo.showAndWait().ifPresent(valor -> ejecutar(() -> repository.cambiarEstado(seleccionado.getCodigo(), valor),
                ok -> recargar(ok ? "Estado actualizado" : "El producto ya no existe")));
    }

    @FXML private void confirmar() {
        Producto seleccionado = tabla.getSelectionModel().getSelectedItem();
        var aceptar = new ButtonType("Eliminar", ButtonBar.ButtonData.OK_DONE);
        var dialogo = new Alert(Alert.AlertType.CONFIRMATION, "Esta acción es permanente.",
                new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE), aceptar);
        preparar(dialogo, "¿Eliminar " + seleccionado.getNombre() + " (" + seleccionado.getCodigo() + ")?");
        if (dialogo.showAndWait().orElse(null) == aceptar)
            ejecutar(() -> repository.eliminar(seleccionado.getCodigo()),
                    ok -> recargar(ok ? "Producto eliminado" : "El producto ya no existe"));
    }

    private <T> void ejecutar(Callable<T> operacion, Consumer<T> alCompletar) {
        ejecutar(operacion, alCompletar, null);
    }

    private <T> void ejecutar(Callable<T> operacion, Consumer<T> alCompletar, String operacionConfirmada) {
        actualizar.setDisable(true);
        mensaje.setText("Consultando inventario…");
        if (!hayConsultaValida) vacio.setText("Cargando…");
        Task<T> tarea = new Task<>() {
            @Override protected T call() throws Exception { return operacion.call(); }
        };
        tarea.setOnSucceeded(event -> {
            actualizar.setDisable(false);
            alCompletar.accept(tarea.getValue());
        });
        tarea.setOnFailed(event -> {
            actualizar.setDisable(false);
            if (!hayConsultaValida) vacio.setText("Inventario no disponible");
            String aviso = hayConsultaValida ? " Se muestran los últimos datos disponibles. Pulsa Actualizar." : "";
            String confirmado = operacionConfirmada == null ? "" : operacionConfirmada + ". ";
            mensaje.setText(confirmado + tarea.getException().getMessage() + aviso);
        });
        Thread.startVirtualThread(tarea);
    }
}
