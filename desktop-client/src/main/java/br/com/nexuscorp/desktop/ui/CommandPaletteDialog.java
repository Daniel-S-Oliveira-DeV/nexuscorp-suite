package br.com.nexuscorp.desktop.ui;

import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;

import java.util.List;

public class CommandPaletteDialog {

    public record PaletteAction(String titulo, String categoria, String atalho, Runnable acao) {
    }

    public static void abrir(Window owner, List<PaletteAction> acoes) {
        Stage dialog = new Stage(StageStyle.UTILITY);
        dialog.initOwner(owner);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Busca Global (Ctrl+K)");

        TextField buscaField = new TextField();
        buscaField.setPromptText("Digite um comando, módulo ou ação...");
        buscaField.getStyleClass().add("palette-input");

        FilteredList<PaletteAction> filtrados = new FilteredList<>(FXCollections.observableArrayList(acoes), a -> true);
        ListView<PaletteAction> listView = new ListView<>(filtrados);
        listView.setPrefHeight(300);
        listView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(PaletteAction item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label titulo = new Label(item.titulo());
                    titulo.setStyle("-fx-font-weight: bold;");
                    Label sub = new Label(item.categoria() + (item.atalho() != null ? "  •  " + item.atalho() : ""));
                    sub.setStyle("-fx-opacity: 0.7; -fx-font-size: 11px;");
                    VBox box = new VBox(2, titulo, sub);
                    box.setPadding(new Insets(4, 6, 4, 6));
                    setGraphic(box);
                }
            }
        });

        if (!filtrados.isEmpty()) {
            listView.getSelectionModel().selectFirst();
        }

        buscaField.textProperty().addListener((obs, oldVal, newVal) -> {
            String termo = newVal == null ? "" : newVal.trim().toLowerCase();
            filtrados.setPredicate(item -> termo.isEmpty()
                    || item.titulo().toLowerCase().contains(termo)
                    || item.categoria().toLowerCase().contains(termo));
            if (!filtrados.isEmpty()) {
                listView.getSelectionModel().selectFirst();
            }
        });

        Runnable executarSelecionado = () -> {
            PaletteAction selecionado = listView.getSelectionModel().getSelectedItem();
            if (selecionado != null) {
                dialog.close();
                selecionado.acao().run();
            }
        };

        buscaField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DOWN) {
                listView.requestFocus();
                listView.getSelectionModel().selectNext();
            } else if (e.getCode() == KeyCode.ENTER) {
                executarSelecionado.run();
            } else if (e.getCode() == KeyCode.ESCAPE) {
                dialog.close();
            }
        });

        listView.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                executarSelecionado.run();
            } else if (e.getCode() == KeyCode.ESCAPE) {
                dialog.close();
            }
        });

        listView.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                executarSelecionado.run();
            }
        });

        VBox root = new VBox(10, buscaField, listView);
        root.setPadding(new Insets(14));
        root.setPrefWidth(520);

        Scene scene = new Scene(root);
        dialog.setScene(scene);
        dialog.setResizable(false);
        dialog.show();
        buscaField.requestFocus();
    }
}