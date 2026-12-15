package br.com.nexuscorp.server.controller;

import br.com.nexuscorp.server.service.WaitlistVisitanteService;
import br.com.nexuscorp.shared.dto.IwmsContracts.VisitanteCreateRequest;
import br.com.nexuscorp.shared.dto.IwmsContracts.VisitanteResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/visitantes")
public class VisitanteController {

    private final WaitlistVisitanteService service;

    public VisitanteController(WaitlistVisitanteService service) {
        this.service = service;
    }

    @PostMapping("/reserva/{reservaId}")
    public ResponseEntity<VisitanteResponse> adicionar(
            @PathVariable Long reservaId,
            @Valid @RequestBody VisitanteCreateRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.adicionarVisitante(reservaId, req));
    }

    @GetMapping("/reserva/{reservaId}")
    public ResponseEntity<List<VisitanteResponse>> listarPorReserva(@PathVariable Long reservaId) {
        return ResponseEntity.ok(service.listarPorReserva(reservaId));
    }

    @GetMapping("/recepcao")
    @PreAuthorize("hasAuthority('VISITANTE_RECEPCAO')")
    public ResponseEntity<List<VisitanteResponse>> agendaRecepcao(
            @RequestParam(required = false) LocalDate data,
            @RequestParam(required = false) String busca
    ) {
        return ResponseEntity.ok(service.agendaRecepcao(data, busca));
    }

    @PostMapping("/{id}/chegada")
    @PreAuthorize("hasAuthority('VISITANTE_RECEPCAO')")
    public ResponseEntity<VisitanteResponse> confirmarChegada(@PathVariable Long id) {
        return ResponseEntity.ok(service.confirmarChegada(id));
    }

    @PostMapping("/{id}/saida")
    @PreAuthorize("hasAuthority('VISITANTE_RECEPCAO')")
    public ResponseEntity<VisitanteResponse> registrarSaida(@PathVariable Long id) {
        return ResponseEntity.ok(service.registrarSaida(id));
    }
}