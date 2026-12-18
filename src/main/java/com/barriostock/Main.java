package com.barriostock;

import com.barriostock.config.Conexion;
import com.barriostock.controller.InventarioController;
import com.barriostock.dao.JdbcProductoDao;
import com.barriostock.repository.ProductoRepository;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;

public class Main extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        var loader = new FXMLLoader(Main.class.getResource("view/inventario.fxml"));
        var scene = new Scene(loader.load(), 1120, 690);
        stage.setTitle("BarrioStock · Inventario");
        stage.setMinWidth(900);
        stage.setMinHeight(530);
        stage.setScene(scene);
        InventarioController controller = loader.getController();
        controller.conectar(new ProductoRepository(new JdbcProductoDao(Conexion.desdeEntorno())));
        stage.show();
    }

    public static void main(String[] args) {
        java.util.Locale.setDefault(java.util.Locale.forLanguageTag("es-CL"));
        launch(args);
    }
}

