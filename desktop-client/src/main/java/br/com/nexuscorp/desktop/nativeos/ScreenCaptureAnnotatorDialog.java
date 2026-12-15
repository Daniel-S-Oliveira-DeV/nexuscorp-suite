package br.com.nexuscorp.desktop.nativeos;

import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import javax.imageio.ImageIO;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

public final class ScreenCaptureAnnotatorDialog {

    private enum Ferramenta { PINCEL, RETANGULO }

    private ScreenCaptureAnnotatorDialog() {
    }

    public static Optional<Path> capturarEAnotar(Window owner) {
        BufferedImage captura;
        try {
            Dimension tela = Toolkit.getDefaultToolkit().getScreenSize();
            Robot robot = new Robot();
            captura = robot.createScreenCapture(new Rectangle(tela));
        } catch (Throwable ex) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Captura de Tela");
            alert.setHeaderText("Não foi possível capturar a tela automaticamente.");
            alert.setContentText("Motivo: " + ex.getMessage() + "\nVocê pode anexar uma imagem salva usando 'Anexar Arquivo'.");
            alert.showAndWait();
            return Optional.empty();
        }

        WritableImage fxOriginal = SwingFXUtils.toFXImage(captura, null);
        double maxW = 1040;
        double maxH = 620;
        double escala = Math.min(maxW / fxOriginal.getWidth(), maxH / fxOriginal.getHeight());
        double canvasW = Math.max(400, fxOriginal.getWidth() * escala);
        double canvasH = Math.max(300, fxOriginal.getHeight() * escala);

        Canvas baseCanvas = new Canvas(canvasW, canvasH);
        baseCanvas.getGraphicsContext2D().drawImage(fxOriginal, 0, 0, canvasW, canvasH);

        Canvas drawCanvas = new Canvas(canvasW, canvasH);
        GraphicsContext gc = drawCanvas.getGraphicsContext2D();
        gc.setLineWidth(3.0);
        gc.setStroke(Color.CRIMSON);

        AtomicReference<Ferramenta> ferramenta = new AtomicReference<>(Ferramenta.PINCEL);
        AtomicReference<Color> corAtual = new AtomicReference<>(Color.CRIMSON);
        AtomicReference<Path> resultado = new AtomicReference<>();
        final double[] startPt = new double[2];

        drawCanvas.setOnMousePressed(e -> {
            gc.setStroke(corAtual.get());
            gc.setLineWidth(3.0);
            startPt[0] = e.getX();
            startPt[1] = e.getY();
            if (ferramenta.get() == Ferramenta.PINCEL) {
                gc.beginPath();
                gc.moveTo(e.getX(), e.getY());
                gc.stroke();
            }
        });

        drawCanvas.setOnMouseDragged(e -> {
            if (ferramenta.get() == Ferramenta.PINCEL) {
                gc.lineTo(e.getX(), e.getY());
                gc.stroke();
            }
        });

        drawCanvas.setOnMouseReleased(e -> {
            if (ferramenta.get() == Ferramenta.RETANGULO) {
                double x = Math.min(startPt[0], e.getX());
                double y = Math.min(startPt[1], e.getY());
                double w = Math.abs(e.getX() - startPt[0]);
                double h = Math.abs(e.getY() - startPt[1]);
                gc.strokeRect(x, y, w, h);
            }
        });

        ToggleGroup grpTool = new ToggleGroup();
        ToggleButton btnPincel = new ToggleButton("Traço Livre");
        btnPincel.setToggleGroup(grpTool);
        btnPincel.setSelected(true);
        btnPincel.setOnAction(e -> ferramenta.set(Ferramenta.PINCEL));

        ToggleButton btnRet = new ToggleButton("Retângulo Destaque");
        btnRet.setToggleGroup(grpTool);
        btnRet.setOnAction(e -> ferramenta.set(Ferramenta.RETANGULO));

        ComboBox<String> cbCor = new ComboBox<>();
        cbCor.getItems().addAll("Vermelho", "Amarelo", "Azul");
        cbCor.setValue("Vermelho");
        cbCor.setOnAction(e -> {
            String sel = cbCor.getValue();
            if ("Amarelo".equals(sel)) corAtual.set(Color.GOLD);
            else if ("Azul".equals(sel)) corAtual.set(Color.DODGERBLUE);
            else corAtual.set(Color.CRIMSON);
        });

        Button btnLimpar = new Button("Limpar Anotações");
        btnLimpar.setOnAction(e -> gc.clearRect(0, 0, canvasW, canvasH));

        StackPane canvasStack = new StackPane(baseCanvas, drawCanvas);
        canvasStack.setStyle("-fx-border-color: -color-border-default; -fx-border-width: 1;");

        Stage dialog = new Stage();
        dialog.initOwner(owner);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Anotar Captura de Tela — NexusCorp");

        Button btnCancelar = new Button("Cancelar");
        btnCancelar.setOnAction(e -> dialog.close());

        Button btnConfirmar = new Button("Salvar e Anexar Print");
        btnConfirmar.getStyleClass().add("accent");
        btnConfirmar.setOnAction(e -> {
            try {
                WritableImage composto = canvasStack.snapshot(new SnapshotParameters(), null);
                BufferedImage imgFinal = SwingFXUtils.fromFXImage(composto, null);
                Path tmp = Files.createTempFile("nexuscorp-print-", ".png");
                ImageIO.write(imgFinal, "png", tmp.toFile());
                resultado.set(tmp);
                dialog.close();
            } catch (Exception ex) {
                Alert err = new Alert(Alert.AlertType.ERROR, "Falha ao exportar PNG: " + ex.getMessage());
                err.showAndWait();
            }
        });

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox toolbar = new HBox(10, btnPincel, btnRet, new Label("Cor:"), cbCor, btnLimpar, spacer, btnCancelar, btnConfirmar);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(10, 14, 10, 14));

        ScrollPane scroll = new ScrollPane(canvasStack);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);

        BorderPane root = new BorderPane(scroll);
        root.setTop(toolbar);

        Scene scene = new Scene(root, Math.min(canvasW + 40, 1100), Math.min(canvasH + 90, 720));
        dialog.setScene(scene);
        dialog.showAndWait();

        return Optional.ofNullable(resultado.get());
    }
}