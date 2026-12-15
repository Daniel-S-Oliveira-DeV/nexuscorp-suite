package br.com.nexuscorp.server.controller;

import br.com.nexuscorp.server.service.EspacoPlantaService;
import br.com.nexuscorp.shared.dto.IwmsContracts.*;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api")
public class EspacoPlantaController {

    private final EspacoPlantaService service;

    public EspacoPlantaController(EspacoPlantaService service) {
        this.service = service;
    }

    // --- PLANTAS BAIXAS ---

    @GetMapping("/plantas")
    public ResponseEntity<List<PlantaBaixaResponse>> listarPlantas() {
        return ResponseEntity.ok(service.listarPlantas());
    }

    @PostMapping("/plantas")
    @PreAuthorize("hasAuthority('MAPA_EDITAR')")
    public ResponseEntity<PlantaBaixaResponse> criarPlanta(@Valid @RequestBody PlantaBaixaRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criarPlanta(req));
    }

    @PutMapping("/plantas/{id}")
    @PreAuthorize("hasAuthority('MAPA_EDITAR')")
    public ResponseEntity<PlantaBaixaResponse> atualizarPlanta(@PathVariable Long id, @Valid @RequestBody PlantaBaixaRequest req) {
        return ResponseEntity.ok(service.atualizarPlanta(id, req));
    }

    @PostMapping(value = "/plantas/{id}/imagem", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('MAPA_EDITAR')")
    public ResponseEntity<PlantaBaixaResponse> uploadImagem(@PathVariable Long id, @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(service.uploadImagemPlanta(id, file));
    }

    @GetMapping("/plantas/{id}/imagem")
    public ResponseEntity<Resource> baixarImagem(@PathVariable Long id) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(service.carregarImagemPlanta(id));
    }

    @DeleteMapping("/plantas/{id}")
    @PreAuthorize("hasAuthority('MAPA_EDITAR')")
    public ResponseEntity<Void> desativarPlanta(@PathVariable Long id) {
        service.desativarPlanta(id);
        return ResponseEntity.noContent().build();
    }

    // --- ESPAÇOS, MAPA, GRADE, VISÃO "AGORA" E REQUISITOS ---

    @GetMapping("/espacos")
    public ResponseEntity<List<EspacoResponse>> listarEspacos(@RequestParam(required = false) Long plantaId) {
        return ResponseEntity.ok(service.listarEspacos(plantaId));
    }

    @GetMapping("/espacos/{id}")
    public ResponseEntity<EspacoResponse> buscarEspaco(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscarEspaco(id));
    }

    @GetMapping("/espacos/scanner/{codigoQr}")
    public ResponseEntity<EspacoResponse> buscarPorQr(@PathVariable String codigoQr) {
        return ResponseEntity.ok(service.buscarEspacoPorQr(codigoQr));
    }

    @PostMapping("/espacos")
    @PreAuthorize("hasAuthority('MAPA_EDITAR')")
    public ResponseEntity<EspacoResponse> criarEspaco(@Valid @RequestBody EspacoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criarEspaco(req));
    }

    @PutMapping("/espacos/{id}")
    @PreAuthorize("hasAuthority('MAPA_EDITAR')")
    public ResponseEntity<EspacoResponse> atualizarEspaco(@PathVariable Long id, @Valid @RequestBody EspacoRequest req) {
        return ResponseEntity.ok(service.atualizarEspaco(id, req));
    }

    @PatchMapping("/espacos/{id}/posicao")
    @PreAuthorize("hasAuthority('MAPA_EDITAR')")
    public ResponseEntity<EspacoResponse> atualizarPosicao(@PathVariable Long id, @Valid @RequestBody EspacoPosicaoRequest req) {
        return ResponseEntity.ok(service.atualizarPosicaoNoMapa(id, req));
    }

    @DeleteMapping("/espacos/{id}")
    @PreAuthorize("hasAuthority('MAPA_EDITAR')")
    public ResponseEntity<EspacoResponse> desativarEspaco(@PathVariable Long id) {
        return ResponseEntity.ok(service.desativarEspaco(id));
    }

    @GetMapping("/espacos/{id}/etiqueta-pdf")
    @PreAuthorize("hasAnyAuthority('MAPA_EDITAR', 'ATIVO_GERENCIAR')")
    public ResponseEntity<byte[]> etiquetaSalaPdf(@PathVariable Long id) {
        byte[] pdf = service.gerarEtiquetaSalaPdf(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"etiqueta-sala-" + id + ".pdf\"")
                .body(pdf);
    }

    @GetMapping("/espacos/mapa-status")
    public ResponseEntity<List<EspacoStatusMapaResponse>> mapaStatus(@RequestParam(required = false) Long plantaId) {
        return ResponseEntity.ok(service.obterMapaStatusAgora(plantaId));
    }

    @GetMapping("/espacos/grade")
    public ResponseEntity<GradeMatricialResponse> gradeMatricial(
            @RequestParam(required = false) Long plantaId,
            @RequestParam Instant inicio,
            @RequestParam Instant fim
    ) {
        return ResponseEntity.ok(service.obterGradeMatricial(plantaId, inicio, fim));
    }

    @GetMapping("/espacos/agora")
    public ResponseEntity<VisaoAgoraResponse> visaoAgora(@RequestParam(required = false) Long plantaId) {
        return ResponseEntity.ok(service.obterVisaoAgora(plantaId));
    }

    @PostMapping("/espacos/buscar-requisitos")
    public ResponseEntity<List<EspacoDisponivelResponse>> buscarPorRequisitos(@Valid @RequestBody BuscaRequisitosRequest req) {
        return ResponseEntity.ok(service.buscarPorRequisitos(req));
    }
}