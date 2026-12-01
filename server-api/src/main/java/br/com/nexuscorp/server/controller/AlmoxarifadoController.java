package br.com.nexuscorp.server.controller;

import br.com.nexuscorp.server.service.AlmoxarifadoService;
import br.com.nexuscorp.shared.dto.CmdbContracts.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/almoxarifado")
public class AlmoxarifadoController {

    private final AlmoxarifadoService almoxarifadoService;

    public AlmoxarifadoController(AlmoxarifadoService almoxarifadoService) {
        this.almoxarifadoService = almoxarifadoService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ALMOXARIFADO_GERENCIAR')")
    public ResponseEntity<List<InsumoResponse>> listar() {
        return ResponseEntity.ok(almoxarifadoService.listarAtivos());
    }

    @GetMapping("/criticos")
    @PreAuthorize("hasAuthority('ALMOXARIFADO_GERENCIAR')")
    public ResponseEntity<List<InsumoResponse>> listarCriticos() {
        return ResponseEntity.ok(almoxarifadoService.listarAbaixoDoMinimo());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ALMOXARIFADO_GERENCIAR')")
    public ResponseEntity<InsumoResponse> criar(@Valid @RequestBody InsumoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(almoxarifadoService.criar(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ALMOXARIFADO_GERENCIAR')")
    public ResponseEntity<InsumoResponse> atualizar(@PathVariable Long id, @Valid @RequestBody InsumoRequest request) {
        return ResponseEntity.ok(almoxarifadoService.atualizar(id, request));
    }

    @PostMapping("/{id}/repor")
    @PreAuthorize("hasAuthority('ALMOXARIFADO_GERENCIAR')")
    public ResponseEntity<InsumoResponse> repor(@PathVariable Long id, @Valid @RequestBody InsumoReposicaoRequest request) {
        return ResponseEntity.ok(almoxarifadoService.reporEstoque(id, request));
    }
}