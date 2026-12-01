package br.com.nexuscorp.server.controller;

import br.com.nexuscorp.server.service.PlanoPreventivaService;
import br.com.nexuscorp.shared.dto.CmdbContracts.PlanoPreventivaRequest;
import br.com.nexuscorp.shared.dto.CmdbContracts.PlanoPreventivaResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/preventivas")
public class PlanoPreventivaController {

    private final PlanoPreventivaService service;

    public PlanoPreventivaController(PlanoPreventivaService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ATIVO_VISUALIZAR')")
    public ResponseEntity<List<PlanoPreventivaResponse>> listar() {
        return ResponseEntity.ok(service.listarAtivos());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ATIVO_GERENCIAR')")
    public ResponseEntity<PlanoPreventivaResponse> criar(@Valid @RequestBody PlanoPreventivaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ATIVO_GERENCIAR')")
    public ResponseEntity<PlanoPreventivaResponse> atualizar(@PathVariable Long id, @Valid @RequestBody PlanoPreventivaRequest request) {
        return ResponseEntity.ok(service.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ATIVO_GERENCIAR')")
    public ResponseEntity<PlanoPreventivaResponse> desativar(@PathVariable Long id) {
        return ResponseEntity.ok(service.desativar(id));
    }
}