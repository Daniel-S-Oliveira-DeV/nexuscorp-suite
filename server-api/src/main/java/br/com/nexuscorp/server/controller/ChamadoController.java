package br.com.nexuscorp.server.controller;

import br.com.nexuscorp.server.service.AlmoxarifadoService;
import br.com.nexuscorp.server.service.ChamadoService;
import br.com.nexuscorp.shared.dto.CmdbContracts.BaixaInsumoRequest;
import br.com.nexuscorp.shared.dto.CmdbContracts.InsumoResponse;
import br.com.nexuscorp.shared.dto.CommonContracts.PageResponse;
import br.com.nexuscorp.shared.dto.ItsmContracts.*;
import br.com.nexuscorp.shared.enums.StatusChamado;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/chamados")
public class ChamadoController {

    private final ChamadoService chamadoService;
    private final AlmoxarifadoService almoxarifadoService;

    public ChamadoController(ChamadoService chamadoService, AlmoxarifadoService almoxarifadoService) {
        this.chamadoService = chamadoService;
        this.almoxarifadoService = almoxarifadoService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<ChamadoResumoResponse>> pesquisarFila(
            @RequestParam(defaultValue = "TODOS") String fila,
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) Long setorId,
            @RequestParam(required = false) StatusChamado status,
            @RequestParam(defaultValue = "true") boolean somenteAbertos,
            @PageableDefault(size = 20, sort = "criadoEm", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(chamadoService.pesquisarFila(fila, busca, setorId, status, somenteAbertos, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ChamadoDetalheResponse> buscarDetalhe(@PathVariable Long id) {
        return ResponseEntity.ok(chamadoService.buscarDetalhe(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('CHAMADO_CRIAR')")
    public ResponseEntity<ChamadoDetalheResponse> criar(@Valid @RequestBody ChamadoCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(chamadoService.criar(request));
    }

    @PostMapping("/{id}/assumir")
    @PreAuthorize("hasAnyAuthority('CHAMADO_TRATAR', 'CHAMADO_TRATAR_GLOBAL')")
    public ResponseEntity<ChamadoDetalheResponse> assumir(@PathVariable Long id) {
        return ResponseEntity.ok(chamadoService.assumir(id));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyAuthority('CHAMADO_TRATAR', 'CHAMADO_TRATAR_GLOBAL')")
    public ResponseEntity<ChamadoDetalheResponse> alterarStatus(
            @PathVariable Long id,
            @Valid @RequestBody ChamadoStatusRequest request
    ) {
        return ResponseEntity.ok(chamadoService.alterarStatus(id, request));
    }

    @PostMapping("/{id}/transferir")
    @PreAuthorize("hasAuthority('CHAMADO_TRANSFERIR')")
    public ResponseEntity<ChamadoDetalheResponse> transferir(
            @PathVariable Long id,
            @Valid @RequestBody ChamadoTransferirRequest request
    ) {
        return ResponseEntity.ok(chamadoService.transferirSetor(id, request));
    }

    @PostMapping("/{id}/interacoes")
    public ResponseEntity<ChamadoInteracaoResponse> adicionarInteracao(
            @PathVariable Long id,
            @Valid @RequestBody ChamadoInteracaoRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(chamadoService.adicionarInteracao(id, request));
    }

    @PostMapping(value = "/{id}/anexos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ChamadoAnexoResponse> uploadAnexo(
            @PathVariable Long id,
            @RequestPart("file") MultipartFile file
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(chamadoService.adicionarAnexo(id, file));
    }

    @GetMapping("/{chamadoId}/anexos/{anexoId}")
    public ResponseEntity<Resource> baixarAnexo(@PathVariable Long chamadoId, @PathVariable Long anexoId) {
        ChamadoService.AnexoDownload dl = chamadoService.baixarAnexo(chamadoId, anexoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(dl.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + dl.nomeOriginal() + "\"")
                .body(dl.resource());
    }

    @PostMapping("/{id}/insumos")
    @PreAuthorize("hasAuthority('ALMOXARIFADO_GERENCIAR')")
    public ResponseEntity<InsumoResponse> baixarInsumo(
            @PathVariable Long id,
            @Valid @RequestBody BaixaInsumoRequest request
    ) {
        return ResponseEntity.ok(almoxarifadoService.darBaixaEmChamado(id, request));
    }

    @PostMapping("/{id}/avaliar")
    public ResponseEntity<ChamadoDetalheResponse> avaliarEEncerrar(
            @PathVariable Long id,
            @Valid @RequestBody ChamadoCsatRequest request
    ) {
        return ResponseEntity.ok(chamadoService.avaliarEEncerrar(id, request));
    }

    @PostMapping("/{id}/reabrir")
    public ResponseEntity<ChamadoDetalheResponse> reabrir(
            @PathVariable Long id,
            @Valid @RequestBody ChamadoReabrirRequest request
    ) {
        return ResponseEntity.ok(chamadoService.reabrir(id, request));
    }
}