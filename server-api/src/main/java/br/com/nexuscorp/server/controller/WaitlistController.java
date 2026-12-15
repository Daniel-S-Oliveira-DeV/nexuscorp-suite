package br.com.nexuscorp.server.controller;

import br.com.nexuscorp.server.service.WaitlistVisitanteService;
import br.com.nexuscorp.shared.dto.IwmsContracts.WaitlistCreateRequest;
import br.com.nexuscorp.shared.dto.IwmsContracts.WaitlistResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/waitlist")
public class WaitlistController {

    private final WaitlistVisitanteService service;

    public WaitlistController(WaitlistVisitanteService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SALA_RESERVAR')")
    public ResponseEntity<WaitlistResponse> entrar(@Valid @RequestBody WaitlistCreateRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.entrarNaFila(req));
    }

    @GetMapping("/minhas")
    public ResponseEntity<List<WaitlistResponse>> minhas() {
        return ResponseEntity.ok(service.minhasInscricoes());
    }

    @GetMapping("/espaco/{espacoId}")
    public ResponseEntity<List<WaitlistResponse>> porEspaco(@PathVariable Long espacoId) {
        return ResponseEntity.ok(service.listarPorEspaco(espacoId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelar(@PathVariable Long id) {
        service.cancelarInscricao(id);
        return ResponseEntity.noContent().build();
    }
}