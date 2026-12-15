package br.com.nexuscorp.desktop.nativeos;

import javafx.application.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.*;
import java.awt.image.BufferedImage;

public class SystemTrayService {

    private static final Logger log = LoggerFactory.getLogger(SystemTrayService.class);

    private TrayIcon trayIcon;
    private boolean instalado = false;

    public boolean instalar(Runnable onAbrirJanela, Runnable onEncerrarApp) {
        try {
            if (GraphicsEnvironment.isHeadless() || !SystemTray.isSupported()) {
                log.info("SystemTray não suportado neste ambiente gráfico; rodando em modo janela padrão.");
                return false;
            }

            SystemTray tray = SystemTray.getSystemTray();
            PopupMenu popup = new PopupMenu();

            MenuItem abrirItem = new MenuItem("Abrir NexusCorp Suite");
            abrirItem.addActionListener(e -> Platform.runLater(onAbrirJanela));

            MenuItem sairItem = new MenuItem("Encerrar Completamente");
            sairItem.addActionListener(e -> Platform.runLater(onEncerrarApp));

            popup.add(abrirItem);
            popup.addSeparator();
            popup.add(sairItem);

            trayIcon = new TrayIcon(criarIconePadrao(), "NexusCorp Suite", popup);
            trayIcon.setImageAutoSize(true);
            trayIcon.addActionListener(e -> Platform.runLater(onAbrirJanela));

            tray.add(trayIcon);
            instalado = true;
            log.info("SystemTray instalado com sucesso.");
            return true;
        } catch (Throwable ex) {
            log.warn("Não foi possível instalar o SystemTray: {}", ex.getMessage());
            instalado = false;
            return false;
        }
    }

    public boolean isInstalado() {
        return instalado;
    }

    public void notificar(String titulo, String mensagem, TrayIcon.MessageType tipo) {
        if (!instalado || trayIcon == null) {
            return;
        }
        EventQueue.invokeLater(() -> trayIcon.displayMessage(
                titulo != null ? titulo : "NexusCorp Suite",
                mensagem != null ? mensagem : "",
                tipo != null ? tipo : TrayIcon.MessageType.INFO
        ));
    }

    public void remover() {
        if (instalado && trayIcon != null) {
            try {
                SystemTray.getSystemTray().remove(trayIcon);
            } catch (Exception ignored) {
            }
            instalado = false;
        }
    }

    private Image criarIconePadrao() {
        int size = 32;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(31, 111, 235));
        g.fillRoundRect(2, 2, size - 4, size - 4, 8, 8);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        g.drawString("N", 9, 22);
        g.dispose();
        return img;
    }
}