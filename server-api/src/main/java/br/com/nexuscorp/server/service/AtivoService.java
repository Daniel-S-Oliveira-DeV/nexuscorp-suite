package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.audit.AuditContext;
import br.com.nexuscorp.server.audit.Auditable;
import br.com.nexuscorp.server.domain.entity.Ativo;
import br.com.nexuscorp.server.domain.entity.Espaco;
import br.com.nexuscorp.server.domain.entity.Setor;
import br.com.nexuscorp.server.exception.ConflictException;
import br.com.nexuscorp.server.exception.ResourceNotFoundException;
import br.com.nexuscorp.server.repository.AtivoRepository;
import br.com.nexuscorp.server.repository.EspacoRepository;
import br.com.nexuscorp.server.repository.SetorRepository;
import br.com.nexuscorp.shared.dto.CmdbContracts.AtivoRequest;
import br.com.nexuscorp.shared.dto.CmdbContracts.AtivoResponse;
import br.com.nexuscorp.shared.dto.CommonContracts.PageResponse;
import br.com.nexuscorp.shared.enums.EstadoAtivo;
import br.com.nexuscorp.shared.enums.TipoMobilidade;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AtivoService {

    private final AtivoRepository ativoRepository;
    private final EspacoRepository espacoRepository;
    private final SetorRepository setorRepository;
    private final QrCodePdfService qrCodePdfService;

    public AtivoService(
            AtivoRepository ativoRepository,
            EspacoRepository espacoRepository,
            SetorRepository setorRepository,
            QrCodePdfService qrCodePdfService
    ) {
        this.ativoRepository = ativoRepository;
        this.espacoRepository = espacoRepository;
        this.setorRepository = setorRepository;
        this.qrCodePdfService = qrCodePdfService;
    }

    @Transactional(readOnly = true)
    public PageResponse<AtivoResponse> pesquisar(
            String busca, TipoMobilidade tipo, EstadoAtivo estado, Long espacoId, Pageable pageable
    ) {
        String filtro = (busca != null && !busca.isBlank()) ? busca.trim() : null;
        Page<Ativo> page = ativoRepository.pesquisar(filtro, tipo, estado, espacoId, pageable);
        List<AtivoResponse> content = page.getContent().stream().map(this::toResponse).toList();
        return new PageResponse<>(
                content, page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast()
        );
    }

    @Transactional(readOnly = true)
    public AtivoResponse buscarPorId(Long id) {
        return toResponse(buscarEntidade(id));
    }

    @Transactional(readOnly = true)
    public AtivoResponse buscarPorScanner(String codigoLido) {
        String bruto = codigoLido.trim();
        final String limpo = bruto.startsWith("ATIVO:")
                ? bruto.substring("ATIVO:".length()).trim()
                : bruto;
        try {
            UUID qrUuid = UUID.fromString(limpo);
            return ativoRepository.findByCodigoQr(qrUuid)
                    .map(this::toResponse)
                    .orElseThrow(() -> new ResourceNotFoundException("Ativo não encontrado para o QR Code informado."));
        } catch (IllegalArgumentException ignored) {
            return ativoRepository.findByCodigoPatrimonioIgnoreCase(limpo)
                    .map(this::toResponse)
                    .orElseThrow(() -> new ResourceNotFoundException("Ativo não encontrado para o código: " + limpo));
        }
    }

    @Transactional
    @Auditable(acao = "CRIAR", entidade = "Ativo")
    public AtivoResponse criar(AtivoRequest req) {
        String codigo = req.codigoPatrimonio().trim().toUpperCase();
        if (ativoRepository.existsByCodigoPatrimonioIgnoreCase(codigo)) {
            throw new ConflictException("PATRIMONIO_DUPLICADO", "Já existe um ativo com o código " + codigo);
        }

        Ativo ativo = new Ativo();
        aplicarDados(ativo, req, codigo);
        ativo.setAtivo(true);
        return toResponse(ativoRepository.save(ativo));
    }

    @Transactional
    @Auditable(acao = "ATUALIZAR", entidade = "Ativo")
    public AtivoResponse atualizar(Long id, AtivoRequest req) {
        Ativo ativo = buscarEntidade(id);
        AuditContext.capturarEstadoAnterior(id, toResponse(ativo));

        String codigo = req.codigoPatrimonio().trim().toUpperCase();
        if (ativoRepository.existsByCodigoPatrimonioIgnoreCaseAndIdNot(codigo, id)) {
            throw new ConflictException("PATRIMONIO_DUPLICADO", "Já existe outro ativo com o código " + codigo);
        }

        aplicarDados(ativo, req, codigo);
        return toResponse(ativoRepository.save(ativo));
    }

    @Transactional
    @Auditable(acao = "DESATIVAR", entidade = "Ativo")
    public AtivoResponse desativar(Long id) {
        Ativo ativo = buscarEntidade(id);
        AuditContext.capturarEstadoAnterior(id, toResponse(ativo));
        ativo.setEstado(EstadoAtivo.BAIXADO);
        ativo.setAtivo(false);
        return toResponse(ativoRepository.save(ativo));
    }

    @Transactional(readOnly = true)
    public byte[] gerarEtiquetaPdf(Long id) {
        Ativo ativo = buscarEntidade(id);
        String subtitulo = ativo.getEspaco() != null
                ? "Local: " + ativo.getEspaco().getNome()
                : "Tipo: " + ativo.getTipoMobilidade().name();
        return qrCodePdfService.gerarEtiquetaQrPdf(
                ativo.getNome(),
                ativo.getCodigoPatrimonio(),
                subtitulo,
                "ATIVO:" + ativo.getCodigoQr()
        );
    }

    private void aplicarDados(Ativo ativo, AtivoRequest req, String codigoNormalizado) {
        ativo.setCodigoPatrimonio(codigoNormalizado);
        ativo.setNome(req.nome().trim());
        ativo.setCategoria(req.categoria().trim());
        ativo.setTipoMobilidade(req.tipoMobilidade());
        ativo.setMarca(req.marca());
        ativo.setModelo(req.modelo());
        ativo.setNumeroSerie(req.numeroSerie());
        ativo.setIpFixo(req.ipFixo() != null && !req.ipFixo().isBlank() ? req.ipFixo().trim() : null);
        ativo.setPortaMonitoramento(req.portaMonitoramento());
        if (req.estado() != null) {
            ativo.setEstado(req.estado());
        }
        ativo.setDataAquisicao(req.dataAquisicao());
        ativo.setObservacoes(req.observacoes());

        if (req.espacoId() != null) {
            Espaco espaco = espacoRepository.findById(req.espacoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Espaço não encontrado: ID " + req.espacoId()));
            ativo.setEspaco(espaco);
        } else {
            ativo.setEspaco(null);
        }

        if (req.setorResponsavelId() != null) {
            Setor setor = setorRepository.findById(req.setorResponsavelId())
                    .orElseThrow(() -> new ResourceNotFoundException("Setor não encontrado: ID " + req.setorResponsavelId()));
            ativo.setSetorResponsavel(setor);
        } else {
            ativo.setSetorResponsavel(null);
        }
    }

    private Ativo buscarEntidade(Long id) {
        return ativoRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ativo não encontrado: ID " + id));
    }

    private AtivoResponse toResponse(Ativo a) {
        return new AtivoResponse(
                a.getId(),
                a.getCodigoPatrimonio(),
                a.getCodigoQr(),
                a.getNome(),
                a.getCategoria(),
                a.getTipoMobilidade(),
                a.getMarca(),
                a.getModelo(),
                a.getNumeroSerie(),
                a.getIpFixo(),
                a.getPortaMonitoramento(),
                a.isOnlineStatus(),
                a.getFalhasPingConsecutivas(),
                a.getUltimoPingEm(),
                a.getEstado(),
                a.getEspaco() != null ? a.getEspaco().getId() : null,
                a.getEspaco() != null ? a.getEspaco().getNome() : null,
                a.getSetorResponsavel() != null ? a.getSetorResponsavel().getId() : null,
                a.getSetorResponsavel() != null ? a.getSetorResponsavel().getSigla() : null,
                a.getTotalIncidentes(),
                a.getDataAquisicao(),
                a.getObservacoes(),
                a.isAtivo(),
                a.getCriadoEm()
        );
    }
}