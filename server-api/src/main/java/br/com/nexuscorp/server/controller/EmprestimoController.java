package br.com.nexuscorp.server.controller;

import br.com.nexuscorp.server.service.EmprestimoService;
import br.com.nexuscorp.shared.dto.CmdbContracts.*;
import br.com.nexuscorp.shared.dto.CommonContracts.PageResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/emprestimos")
public class EmprestimoController {

    private final EmprestimoService emprestimoService;

    public EmprestimoController(EmprestimoService emprestimoService) {
        this.emprestimoService = emprestimoService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ATIVO_VISUALIZAR')")
    public ResponseEntity<PageResponse<EmprestimoResponse>> listar(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(emprestimoService.listar(pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ATIVO_VISUALIZAR')")
    public ResponseEntity<EmprestimoResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(emprestimoService.buscarPorId(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ATIVO_GERENCIAR')")
    public ResponseEntity<EmprestimoResponse> registrarRetirada(@Valid @RequestBody EmprestimoCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(emprestimoService.registrarRetirada(request));
    }

    @PostMapping("/{id}/devolver")
    @PreAuthorize("hasAuthority('ATIVO_GERENCIAR')")
    public ResponseEntity<EmprestimoResponse> registrarDevolucao(
            @PathVariable Long id,
            @Valid @RequestBody EmprestimoDevolucaoRequest request
    ) {
        return ResponseEntity.ok(emprestimoService.registrarDevolucao(id, request));
    }

    @GetMapping("/{id}/termo-pdf")
    @PreAuthorize("hasAuthority('ATIVO_VISUALIZAR')")
    public ResponseEntity<byte[]> baixarTermoPdf(@PathVariable Long id) {
        byte[] pdf = emprestimoService.gerarTermoCautelaPdf(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"termo-cautela-" + id + ".pdf\"")
                .body(pdf);
    }
}