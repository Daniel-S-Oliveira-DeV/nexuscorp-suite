package br.com.nexuscorp.server.controller;

import br.com.nexuscorp.server.service.AtivoService;
import br.com.nexuscorp.shared.dto.CmdbContracts.AtivoRequest;
import br.com.nexuscorp.shared.dto.CmdbContracts.AtivoResponse;
import br.com.nexuscorp.shared.dto.CommonContracts.PageResponse;
import br.com.nexuscorp.shared.enums.EstadoAtivo;
import br.com.nexuscorp.shared.enums.TipoMobilidade;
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
@RequestMapping("/api/ativos")
public class AtivoController {

    private final AtivoService ativoService;

    public AtivoController(AtivoService ativoService) {
        this.ativoService = ativoService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ATIVO_VISUALIZAR')")
    public ResponseEntity<PageResponse<AtivoResponse>> pesquisar(
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) TipoMobilidade tipo,
            @RequestParam(required = false) EstadoAtivo estado,
            @RequestParam(required = false) Long espacoId,
            @PageableDefault(size = 20, sort = "nome") Pageable pageable
    ) {
        return ResponseEntity.ok(ativoService.pesquisar(busca, tipo, estado, espacoId, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ATIVO_VISUALIZAR')")
    public ResponseEntity<AtivoResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(ativoService.buscarPorId(id));
    }

    @GetMapping("/scanner/{codigo}")
    @PreAuthorize("hasAuthority('ATIVO_VISUALIZAR')")
    public ResponseEntity<AtivoResponse> buscarPorScanner(@PathVariable String codigo) {
        return ResponseEntity.ok(ativoService.buscarPorScanner(codigo));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ATIVO_GERENCIAR')")
    public ResponseEntity<AtivoResponse> criar(@Valid @RequestBody AtivoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ativoService.criar(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ATIVO_GERENCIAR')")
    public ResponseEntity<AtivoResponse> atualizar(@PathVariable Long id, @Valid @RequestBody AtivoRequest request) {
        return ResponseEntity.ok(ativoService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ATIVO_GERENCIAR')")
    public ResponseEntity<AtivoResponse> desativar(@PathVariable Long id) {
        return ResponseEntity.ok(ativoService.desativar(id));
    }

    @GetMapping("/{id}/etiqueta-pdf")
    @PreAuthorize("hasAuthority('ATIVO_GERENCIAR')")
    public ResponseEntity<byte[]> baixarEtiquetaPdf(@PathVariable Long id) {
        byte[] pdf = ativoService.gerarEtiquetaPdf(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"etiqueta-ativo-" + id + ".pdf\"")
                .body(pdf);
    }
}