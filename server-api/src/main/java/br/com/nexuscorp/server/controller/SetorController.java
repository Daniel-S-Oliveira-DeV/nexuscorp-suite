package br.com.nexuscorp.server.controller;

import br.com.nexuscorp.server.service.SetorService;
import br.com.nexuscorp.shared.dto.GovernanceContracts.SetorRequest;
import br.com.nexuscorp.shared.dto.GovernanceContracts.SetorResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/setores")
public class SetorController {

    private final SetorService setorService;

    public SetorController(SetorService setorService) {
        this.setorService = setorService;
    }

    @GetMapping
    public ResponseEntity<List<SetorResponse>> listar() {
        return ResponseEntity.ok(setorService.listarAtivos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SetorResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(setorService.buscarPorId(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    public ResponseEntity<SetorResponse> criar(@Valid @RequestBody SetorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(setorService.criar(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    public ResponseEntity<SetorResponse> atualizar(@PathVariable Long id, @Valid @RequestBody SetorRequest request) {
        return ResponseEntity.ok(setorService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    public ResponseEntity<SetorResponse> desativar(@PathVariable Long id) {
        return ResponseEntity.ok(setorService.desativar(id));
    }
}