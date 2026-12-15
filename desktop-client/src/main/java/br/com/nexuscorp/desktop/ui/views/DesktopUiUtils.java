package br.com.nexuscorp.desktop.ui.views;

import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.util.StringConverter;

import java.awt.Desktop;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.function.Function;

public final class DesktopUiUtils {

    private static final DateTimeFormatter FMT_DATA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    private DesktopUiUtils() {
    }

    public static String fmtInstant(Instant instant) {
        return instant != null ? FMT_DATA_HORA.format(instant) : "-";
    }

    public static String urlEncode(String texto) {
        return URLEncoder.encode(texto == null ? "" : texto.trim(), StandardCharsets.UTF_8);
    }

    public static void mostrarInfo(String titulo, String mensagem) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(titulo);
        a.setHeaderText(null);
        a.setContentText(mensagem);
        a.showAndWait();
    }

    public static void mostrarErro(String titulo, Throwable ex) {
        String msg = ex != null && ex.getMessage() != null ? ex.getMessage() : "Erro inesperado.";
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle(titulo);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }

    public static void mostrarAviso(String titulo, String mensagem) {
        Alert a = new Alert(Alert.AlertType.WARNING);
        a.setTitle(titulo);
        a.setHeaderText(null);
        a.setContentText(mensagem);
        a.showAndWait();
    }

    public static <T> void configurarCombo(ComboBox<T> combo, Function<T, String> labelFn, String textoNulo) {
        combo.setConverter(new StringConverter<>() {
            @Override
            public String toString(T obj) {
                return obj == null ? textoNulo : labelFn.apply(obj);
            }

            @Override
            public T fromString(String s) {
                return null;
            }
        });
    }

    public static void abrirArquivoTemporario(String prefixo, String extensao, byte[] conteudo) {
        Thread t = new Thread(() -> {
            try {
                Path arquivo = Files.createTempFile(prefixo, extensao);
                Files.write(arquivo, conteudo);
                String os = System.getProperty("os.name", "").toLowerCase();
                if (os.contains("linux")) {
                    new ProcessBuilder("xdg-open", arquivo.toAbsolutePath().toString()).start();
                } else if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(arquivo.toFile());
                }
            } catch (Exception ignored) {
            }
        }, "nexuscorp-open-file");
        t.setDaemon(true);
        t.start();
    }
}