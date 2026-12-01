package br.com.nexuscorp.server.controller;

import br.com.nexuscorp.server.service.CargoPermissaoService;
import br.com.nexuscorp.shared.dto.GovernanceContracts.CargoRequest;
import br.com.nexuscorp.shared.dto.GovernanceContracts.CargoResponse;
import br.com.nexuscorp.shared.dto.GovernanceContracts.PermissaoResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CargoPermissaoController {

    private final CargoPermissaoService service;

    public CargoPermissaoController(CargoPermissaoService service) {
        this.service = service;
    }

    @GetMapping("/permissoes")
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    public ResponseEntity<List<PermissaoResponse>> listarPermissoes() {
        return ResponseEntity.ok(service.listarPermissoes());
    }

    @GetMapping("/cargos")
    public ResponseEntity<List<CargoResponse>> listarCargos() {
        return ResponseEntity.ok(service.listarCargosAtivos());
    }

    @GetMapping("/cargos/{id}")
    public ResponseEntity<CargoResponse> buscarCargo(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscarCargoPorId(id));
    }

    @PostMapping("/cargos")
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    public ResponseEntity<CargoResponse> criarCargo(@Valid @RequestBody CargoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criarCargo(request));
    }

    @PutMapping("/cargos/{id}")
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    public ResponseEntity<CargoResponse> atualizarCargo(@PathVariable Long id, @Valid @RequestBody CargoRequest request) {
        return ResponseEntity.ok(service.atualizarCargo(id, request));
    }

    @DeleteMapping("/cargos/{id}")
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    public ResponseEntity<CargoResponse> desativarCargo(@PathVariable Long id) {
        return ResponseEntity.ok(service.desativarCargo(id));
    }
}