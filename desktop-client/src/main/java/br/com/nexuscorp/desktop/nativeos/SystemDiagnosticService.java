package br.com.nexuscorp.desktop.nativeos;

import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.GlobalMemory;
import oshi.hardware.HardwareAbstractionLayer;
import oshi.software.os.OSFileStore;
import oshi.software.os.OperatingSystem;

import java.net.InetAddress;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SystemDiagnosticService {

    private SystemDiagnosticService() {
    }

    public static Map<String, Object> coletarDiagnosticoLocal() {
        Map<String, Object> info = new LinkedHashMap<>();
        try {
            SystemInfo si = new SystemInfo();
            OperatingSystem os = si.getOperatingSystem();
            HardwareAbstractionLayer hal = si.getHardware();
            CentralProcessor cpu = hal.getProcessor();
            GlobalMemory mem = hal.getMemory();

            String hostname = os.getNetworkParams().getHostName();
            String ipLocal = obterIpLocal();
            double ramTotalGb = bytesParaGb(mem.getTotal());
            double ramLivreGb = bytesParaGb(mem.getAvailable());

            long discoTotal = 0;
            long discoLivre = 0;
            List<OSFileStore> stores = os.getFileSystem().getFileStores();
            for (OSFileStore fs : stores) {
                if ("/".equals(fs.getMount()) || fs.getMount().startsWith("C:")) {
                    discoTotal = fs.getTotalSpace();
                    discoLivre = fs.getUsableSpace();
                    break;
                }
            }
            if (discoTotal == 0 && !stores.isEmpty()) {
                discoTotal = stores.get(0).getTotalSpace();
                discoLivre = stores.get(0).getUsableSpace();
            }

            Duration uptime = Duration.ofSeconds(os.getSystemUptime());
            String uptimeFmt = uptime.toHours() + "h " + uptime.toMinutesPart() + "m";

            info.put("hostname", hostname);
            info.put("ipLocal", ipLocal);
            info.put("sistemaOperacional", os.toString());
            info.put("usuarioSo", System.getProperty("user.name"));
            info.put("cpu", cpu.getProcessorIdentifier().getName().trim());
            info.put("nucleosLogicos", cpu.getLogicalProcessorCount());
            info.put("ramTotalGb", ramTotalGb);
            info.put("ramLivreGb", ramLivreGb);
            info.put("discoTotalGb", bytesParaGb(discoTotal));
            info.put("discoLivreGb", bytesParaGb(discoLivre));
            info.put("uptime", uptimeFmt);
        } catch (Throwable ex) {
            info.put("erroColeta", ex.getMessage());
            info.put("sistemaOperacional", System.getProperty("os.name") + " " + System.getProperty("os.version"));
            info.put("usuarioSo", System.getProperty("user.name"));
        }
        return info;
    }

    public static String formatarResumoLegivel(Map<String, Object> diag) {
        if (diag == null || diag.isEmpty()) {
            return "Nenhum diagnóstico anexado.";
        }
        StringBuilder sb = new StringBuilder();
        diag.forEach((k, v) -> sb.append(k).append(": ").append(v).append("\n"));
        return sb.toString().trim();
    }

    private static String obterIpLocal() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception ex) {
            return "indisponível";
        }
    }

    private static double bytesParaGb(long bytes) {
        return Math.round((bytes / (1024.0 * 1024.0 * 1024.0)) * 100.0) / 100.0;
    }
}