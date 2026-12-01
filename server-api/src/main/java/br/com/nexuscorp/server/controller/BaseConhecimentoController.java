package br.com.nexuscorp.server.controller;

import br.com.nexuscorp.server.service.BaseConhecimentoService;
import br.com.nexuscorp.shared.dto.ItsmContracts.ArtigoKbRequest;
import br.com.nexuscorp.shared.dto.ItsmContracts.ArtigoKbResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/kb")
public class BaseConhecimentoController {

    private final BaseConhecimentoService service;

    public BaseConhecimentoController(BaseConhecimentoService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<ArtigoKbResponse>> listar() {
        return ResponseEntity.ok(service.listarAtivos());
    }

    @GetMapping("/sugerir")
    public ResponseEntity<List<ArtigoKbResponse>> sugerir(
            @RequestParam String termo,
            @RequestParam(defaultValue = "5") int limite
    ) {
        return ResponseEntity.ok(service.sugerir(termo, limite));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ArtigoKbResponse> visualizar(@PathVariable Long id) {
        return ResponseEntity.ok(service.visualizar(id));
    }

    @PostMapping("/{id}/votar-util")
    public ResponseEntity<ArtigoKbResponse> votarUtil(@PathVariable Long id) {
        return ResponseEntity.ok(service.votarUtil(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('BASE_CONHECIMENTO_GERENCIAR')")
    public ResponseEntity<ArtigoKbResponse> criar(@Valid @RequestBody ArtigoKbRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('BASE_CONHECIMENTO_GERENCIAR')")
    public ResponseEntity<ArtigoKbResponse> atualizar(@PathVariable Long id, @Valid @RequestBody ArtigoKbRequest request) {
        return ResponseEntity.ok(service.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('BASE_CONHECIMENTO_GERENCIAR')")
    public ResponseEntity<Void> desativar(@PathVariable Long id) {
        service.desativar(id);
        return ResponseEntity.noContent().build();
    }
}