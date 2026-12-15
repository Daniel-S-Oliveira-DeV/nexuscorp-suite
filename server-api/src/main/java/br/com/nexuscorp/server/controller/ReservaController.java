package br.com.nexuscorp.server.controller;

import br.com.nexuscorp.server.service.ReservaService;
import br.com.nexuscorp.shared.dto.CommonContracts.PageResponse;
import br.com.nexuscorp.shared.dto.IwmsContracts.*;
import br.com.nexuscorp.shared.enums.StatusReserva;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/reservas")
public class ReservaController {

    private final ReservaService reservaService;

    public ReservaController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<ReservaResponse>> pesquisar(
            @RequestParam(required = false) Long espacoId,
            @RequestParam(required = false) Long solicitanteId,
            @RequestParam(required = false) StatusReserva status,
            @RequestParam(required = false) Instant inicioDe,
            @RequestParam(required = false) Instant fimAte,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(reservaService.pesquisar(espacoId, solicitanteId, status, inicioDe, fimAte, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReservaResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(reservaService.buscarPorId(id));
    }

    @GetMapping("/pendentes-aprovacao")
    @PreAuthorize("hasAuthority('SALA_APROVAR')")
    public ResponseEntity<List<ReservaResponse>> pendentesAprovacao(@RequestParam(defaultValue = "false") boolean todas) {
        return ResponseEntity.ok(reservaService.listarPendentesAprovacao(todas));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SALA_RESERVAR')")
    public ResponseEntity<ReservaResponse> criar(@Valid @RequestBody ReservaCreateRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reservaService.criar(req));
    }

    @PostMapping("/{id}/decidir")
    public ResponseEntity<ReservaResponse> decidirAprovacao(
            @PathVariable Long id,
            @Valid @RequestBody DecisaoAprovacaoRequest req
    ) {
        return ResponseEntity.ok(reservaService.decidirAprovacao(id, req));
    }

    @PostMapping("/{id}/cancelar")
    public ResponseEntity<ReservaResponse> cancelar(@PathVariable Long id) {
        return ResponseEntity.ok(reservaService.cancelar(id));
    }

    @PostMapping("/{id}/checkin")
    public ResponseEntity<ReservaResponse> checkin(@PathVariable Long id) {
        return ResponseEntity.ok(reservaService.checkin(id));
    }

    @PostMapping("/checkin-qr/{codigoQr}")
    public ResponseEntity<ReservaResponse> checkinPorQr(@PathVariable String codigoQr) {
        return ResponseEntity.ok(reservaService.checkinPorQrSala(codigoQr));
    }

    @PostMapping("/{id}/checkout")
    public ResponseEntity<ReservaResponse> checkout(@PathVariable Long id) {
        return ResponseEntity.ok(reservaService.checkout(id));
    }

    @PostMapping("/{id}/vistorias")
    public ResponseEntity<VistoriaResponse> registrarVistoria(
            @PathVariable Long id,
            @Valid @RequestBody VistoriaRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reservaService.registrarVistoria(id, req));
    }

    @GetMapping("/{id}/vistorias")
    public ResponseEntity<List<VistoriaResponse>> listarVistorias(@PathVariable Long id) {
        return ResponseEntity.ok(reservaService.listarVistorias(id));
    }

    @PostMapping("/recorrencia/preview")
    @PreAuthorize("hasAuthority('SALA_RESERVAR')")
    public ResponseEntity<RecorrenciaPreviewResponse> previewRecorrencia(@Valid @RequestBody RecorrenciaPreviewRequest req) {
        return ResponseEntity.ok(reservaService.simularRecorrencia(req));
    }

    @PostMapping("/recorrencia/confirmar")
    @PreAuthorize("hasAuthority('SALA_RESERVAR')")
    public ResponseEntity<RecorrenciaConfirmResponse> confirmarRecorrencia(@Valid @RequestBody RecorrenciaConfirmRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reservaService.confirmarRecorrencia(req));
    }
}