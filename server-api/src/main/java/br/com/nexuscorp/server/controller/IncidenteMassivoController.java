package br.com.nexuscorp.server.controller;

import br.com.nexuscorp.server.service.IncidenteMassivoService;
import br.com.nexuscorp.shared.dto.ItsmContracts.IncidenteMassivoCreateRequest;
import br.com.nexuscorp.shared.dto.ItsmContracts.IncidenteMassivoResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/incidentes-massivos")
public class IncidenteMassivoController {

    private final IncidenteMassivoService service;

    public IncidenteMassivoController(IncidenteMassivoService service) {
        this.service = service;
    }

    @GetMapping("/ativos")
    public ResponseEntity<List<IncidenteMassivoResponse>> listarAtivos() {
        return ResponseEntity.ok(service.listarAtivos());
    }

    @GetMapping
    @PreAuthorize("hasAuthority('INCIDENTE_MASSIVO_GERENCIAR')")
    public ResponseEntity<List<IncidenteMassivoResponse>> listarHistorico() {
        return ResponseEntity.ok(service.listarHistorico());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('INCIDENTE_MASSIVO_GERENCIAR')")
    public ResponseEntity<IncidenteMassivoResponse> ativar(@Valid @RequestBody IncidenteMassivoCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.ativar(request));
    }

    @PostMapping("/{id}/afetado")
    public ResponseEntity<IncidenteMassivoResponse> marcarAfetado(@PathVariable Long id) {
        return ResponseEntity.ok(service.marcarTambemAfetado(id));
    }

    @PostMapping("/{id}/resolver")
    @PreAuthorize("hasAuthority('INCIDENTE_MASSIVO_GERENCIAR')")
    public ResponseEntity<IncidenteMassivoResponse> resolver(@PathVariable Long id) {
        return ResponseEntity.ok(service.resolver(id));
    }
}