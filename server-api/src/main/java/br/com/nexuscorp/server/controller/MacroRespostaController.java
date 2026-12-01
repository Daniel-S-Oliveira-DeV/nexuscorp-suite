package br.com.nexuscorp.server.controller;

import br.com.nexuscorp.server.service.MacroRespostaService;
import br.com.nexuscorp.shared.dto.ItsmContracts.MacroRequest;
import br.com.nexuscorp.shared.dto.ItsmContracts.MacroResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/macros")
public class MacroRespostaController {

    private final MacroRespostaService service;

    public MacroRespostaController(MacroRespostaService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('CHAMADO_TRATAR', 'CHAMADO_TRATAR_GLOBAL')")
    public ResponseEntity<List<MacroResponse>> listar(@RequestParam(required = false) Long setorId) {
        return ResponseEntity.ok(service.listarDisponiveis(setorId));
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('CHAMADO_TRATAR', 'CHAMADO_TRATAR_GLOBAL')")
    public ResponseEntity<MacroResponse> criar(@Valid @RequestBody MacroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('CHAMADO_TRATAR', 'CHAMADO_TRATAR_GLOBAL')")
    public ResponseEntity<MacroResponse> atualizar(@PathVariable Long id, @Valid @RequestBody MacroRequest request) {
        return ResponseEntity.ok(service.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('CHAMADO_TRATAR', 'CHAMADO_TRATAR_GLOBAL')")
    public ResponseEntity<Void> desativar(@PathVariable Long id) {
        service.desativar(id);
        return ResponseEntity.noContent().build();
    }
}