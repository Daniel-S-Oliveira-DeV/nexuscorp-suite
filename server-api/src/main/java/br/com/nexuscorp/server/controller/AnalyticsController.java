package br.com.nexuscorp.server.controller;

import br.com.nexuscorp.server.service.AnalyticsService;
import br.com.nexuscorp.shared.dto.AnalyticsContracts.DashboardAnalyticsResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/analytics")
@PreAuthorize("hasAuthority('RELATORIO_VER')")
public class AnalyticsController {

    private static final String XLSX_MEDIA_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardAnalyticsResponse> dashboard(
            @RequestParam(required = false) Instant inicio,
            @RequestParam(required = false) Instant fim
    ) {
        return ResponseEntity.ok(analyticsService.obterDashboard(inicio, fim));
    }

    @GetMapping("/export/pdf")
    public ResponseEntity<byte[]> exportarPdf(
            @RequestParam(required = false) Instant inicio,
            @RequestParam(required = false) Instant fim
    ) {
        byte[] pdf = analyticsService.exportarRelatorioPdf(inicio, fim);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"relatorio-nexuscorp.pdf\"")
                .body(pdf);
    }

    @GetMapping("/export/excel")
    public ResponseEntity<byte[]> exportarExcel(
            @RequestParam(required = false) Instant inicio,
            @RequestParam(required = false) Instant fim
    ) {
        byte[] xlsx = analyticsService.exportarRelatorioExcel(inicio, fim);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(XLSX_MEDIA_TYPE))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"relatorio-nexuscorp.xlsx\"")
                .body(xlsx);
    }
}