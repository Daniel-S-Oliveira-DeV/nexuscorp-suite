package br.com.nexuscorp.server.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "nexuscorp")
public class AppProperties {

    private Storage storage = new Storage();
    private Jobs jobs = new Jobs();
    private Client client = new Client();

    public Storage getStorage() { return storage; }
    public void setStorage(Storage storage) { this.storage = storage; }
    public Jobs getJobs() { return jobs; }
    public void setJobs(Jobs jobs) { this.jobs = jobs; }
    public Client getClient() { return client; }
    public void setClient(Client client) { this.client = client; }

    public static class Storage {
        private String uploadDir = "./data/uploads";
        private String floorplanDir = "./data/floorplans";

        public String getUploadDir() { return uploadDir; }
        public void setUploadDir(String uploadDir) { this.uploadDir = uploadDir; }
        public String getFloorplanDir() { return floorplanDir; }
        public void setFloorplanDir(String floorplanDir) { this.floorplanDir = floorplanDir; }
    }

    public static class Jobs {
        private int noShowTimeoutMinutes = 15;
        private int ticketAutoCloseHours = 48;
        private long pingWatchdogIntervalMs = 120_000L;
        private int pingWatchdogFailureThreshold = 3;

        public int getNoShowTimeoutMinutes() { return noShowTimeoutMinutes; }
        public void setNoShowTimeoutMinutes(int noShowTimeoutMinutes) { this.noShowTimeoutMinutes = noShowTimeoutMinutes; }
        public int getTicketAutoCloseHours() { return ticketAutoCloseHours; }
        public void setTicketAutoCloseHours(int ticketAutoCloseHours) { this.ticketAutoCloseHours = ticketAutoCloseHours; }
        public long getPingWatchdogIntervalMs() { return pingWatchdogIntervalMs; }
        public void setPingWatchdogIntervalMs(long pingWatchdogIntervalMs) { this.pingWatchdogIntervalMs = pingWatchdogIntervalMs; }
        public int getPingWatchdogFailureThreshold() { return pingWatchdogFailureThreshold; }
        public void setPingWatchdogFailureThreshold(int pingWatchdogFailureThreshold) { this.pingWatchdogFailureThreshold = pingWatchdogFailureThreshold; }
    }

    public static class Client {
        private String latestVersion = "1.0.0";
        private String minSupportedVersion = "1.0.0";
        private String releaseNotes = "";
        private String downloadBaseUrl = "http://localhost:8080/api/client/download";

        public String getLatestVersion() { return latestVersion; }
        public void setLatestVersion(String latestVersion) { this.latestVersion = latestVersion; }
        public String getMinSupportedVersion() { return minSupportedVersion; }
        public void setMinSupportedVersion(String minSupportedVersion) { this.minSupportedVersion = minSupportedVersion; }
        public String getReleaseNotes() { return releaseNotes; }
        public void setReleaseNotes(String releaseNotes) { this.releaseNotes = releaseNotes; }
        public String getDownloadBaseUrl() { return downloadBaseUrl; }
        public void setDownloadBaseUrl(String downloadBaseUrl) { this.downloadBaseUrl = downloadBaseUrl; }
    }
}