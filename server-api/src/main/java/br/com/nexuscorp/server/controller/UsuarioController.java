package br.com.nexuscorp.server.controller;

import br.com.nexuscorp.server.service.UsuarioService;
import br.com.nexuscorp.shared.dto.CommonContracts.PageResponse;
import br.com.nexuscorp.shared.dto.GovernanceContracts.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<UsuarioResponse>> pesquisar(
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) Long setorId,
            @RequestParam(defaultValue = "true") boolean somenteAtivos,
            @PageableDefault(size = 20, sort = "nome") Pageable pageable
    ) {
        return ResponseEntity.ok(usuarioService.pesquisar(busca, setorId, somenteAtivos, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.buscarPorId(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    public ResponseEntity<UsuarioResponse> criar(@Valid @RequestBody UsuarioCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.criar(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    public ResponseEntity<UsuarioResponse> atualizar(@PathVariable Long id, @Valid @RequestBody UsuarioUpdateRequest request) {
        return ResponseEntity.ok(usuarioService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    public ResponseEntity<UsuarioResponse> desativar(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.desativar(id));
    }

    @PutMapping("/{id}/delegacao")
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR') or #id == authentication.principal.id")
    public ResponseEntity<UsuarioResponse> configurarDelegacao(
            @PathVariable Long id,
            @Valid @RequestBody DelegacaoRequest request
    ) {
        return ResponseEntity.ok(usuarioService.configurarDelegacao(id, request));
    }

    @GetMapping("/{id}/permissoes-override")
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    public ResponseEntity<List<PermissaoOverrideResponse>> listarOverrides(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.listarOverrides(id));
    }

    @PutMapping("/{id}/permissoes-override")
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    public ResponseEntity<PermissaoOverrideResponse> definirOverride(
            @PathVariable Long id,
            @Valid @RequestBody PermissaoOverrideRequest request
    ) {
        return ResponseEntity.ok(usuarioService.definirOverride(id, request));
    }

    @DeleteMapping("/{id}/permissoes-override/{permissaoId}")
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    public ResponseEntity<Void> removerOverride(@PathVariable Long id, @PathVariable Long permissaoId) {
        usuarioService.removerOverride(id, permissaoId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/me/tema")
    public ResponseEntity<Void> atualizarProprioTema(@Valid @RequestBody TemaUpdateRequest request) {
        usuarioService.atualizarProprioTema(request.tema());
        return ResponseEntity.noContent().build();
    }
}