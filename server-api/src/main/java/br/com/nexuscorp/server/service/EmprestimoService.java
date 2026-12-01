package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.audit.AuditContext;
import br.com.nexuscorp.server.audit.Auditable;
import br.com.nexuscorp.server.domain.entity.Ativo;
import br.com.nexuscorp.server.domain.entity.EmprestimoAtivo;
import br.com.nexuscorp.server.domain.entity.Usuario;
import br.com.nexuscorp.server.exception.BusinessException;
import br.com.nexuscorp.server.exception.ConflictException;
import br.com.nexuscorp.server.exception.ResourceNotFoundException;
import br.com.nexuscorp.server.repository.AtivoRepository;
import br.com.nexuscorp.server.repository.EmprestimoAtivoRepository;
import br.com.nexuscorp.server.repository.UsuarioRepository;
import br.com.nexuscorp.server.security.SecurityUtils;
import br.com.nexuscorp.shared.dto.CmdbContracts.*;
import br.com.nexuscorp.shared.dto.CommonContracts.PageResponse;
import br.com.nexuscorp.shared.enums.EstadoAtivo;
import br.com.nexuscorp.shared.enums.StatusEmprestimo;
import br.com.nexuscorp.shared.enums.TipoMobilidade;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.Year;
import java.util.List;
import java.util.UUID;

@Service
public class EmprestimoService {

    private static final List<StatusEmprestimo> STATUS_EM_ABERTO =
            List.of(StatusEmprestimo.EM_POSSE, StatusEmprestimo.ATRASADO);

    private final EmprestimoAtivoRepository emprestimoRepository;
    private final AtivoRepository ativoRepository;
    private final UsuarioRepository usuarioRepository;
    private final QrCodePdfService qrCodePdfService;
    private final ObjectMapper objectMapper;

    public EmprestimoService(
            EmprestimoAtivoRepository emprestimoRepository,
            AtivoRepository ativoRepository,
            UsuarioRepository usuarioRepository,
            QrCodePdfService qrCodePdfService,
            ObjectMapper objectMapper
    ) {
        this.emprestimoRepository = emprestimoRepository;
        this.ativoRepository = ativoRepository;
        this.usuarioRepository = usuarioRepository;
        this.qrCodePdfService = qrCodePdfService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<EmprestimoResponse> listar(Pageable pageable) {
        Page<EmprestimoAtivo> page = emprestimoRepository.findAllByOrderByRetiradoEmDesc(pageable);
        List<EmprestimoResponse> content = page.getContent().stream().map(this::toResponse).toList();
        return new PageResponse<>(
                content, page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast()
        );
    }

    @Transactional(readOnly = true)
    public EmprestimoResponse buscarPorId(Long id) {
        return toResponse(buscarEntidade(id));
    }

    @Transactional
    @Auditable(acao = "CRIAR_EMPRESTIMO", entidade = "EmprestimoAtivo")
    public EmprestimoResponse registrarRetirada(EmprestimoCreateRequest req) {
        Ativo ativo = ativoRepository.findDetailedById(req.ativoId())
                .orElseThrow(() -> new ResourceNotFoundException("Ativo não encontrado: ID " + req.ativoId()));

        if (!ativo.isAtivo() || ativo.getEstado() != EstadoAtivo.OPERACIONAL) {
            throw new BusinessException("ATIVO_INDISPONIVEL", "O ativo não está em estado OPERACIONAL para empréstimo.");
        }
        if (ativo.getTipoMobilidade() != TipoMobilidade.MOVEL) {
            throw new BusinessException("ATIVO_FIXO_NAO_EMPRESTAVEL", "Apenas ativos do tipo MOVEL podem ser emprestados por cautela.");
        }
        if (emprestimoRepository.existsByAtivoIdAndStatusIn(ativo.getId(), STATUS_EM_ABERTO)) {
            throw new ConflictException("ATIVO_JA_EMPRESTADO", "Este ativo já possui um empréstimo em aberto.");
        }

        Instant agora = Instant.now();
        if (req.previstoDevolucaoEm().isBefore(agora)) {
            throw new BusinessException("DATA_DEVOLUCAO_INVALIDA", "A previsão de devolução deve ser futura.");
        }

        Usuario solicitante = usuarioRepository.findById(req.usuarioSolicitanteId())
                .orElseThrow(() -> new ResourceNotFoundException("Solicitante não encontrado: ID " + req.usuarioSolicitanteId()));
        Usuario entregador = usuarioRepository.findById(SecurityUtils.requireCurrentUser().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário entregador não encontrado."));

        EmprestimoAtivo emp = new EmprestimoAtivo();
        emp.setCodigoTermo("CAU-" + Year.now().getValue() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        emp.setAtivo(ativo);
        emp.setUsuarioSolicitante(solicitante);
        emp.setUsuarioEntrega(entregador);
        emp.setReservaId(req.reservaId());
        emp.setRetiradoEm(agora);
        emp.setPrevistoDevolucaoEm(req.previstoDevolucaoEm());
        emp.setStatus(StatusEmprestimo.EM_POSSE);
        emp.setChecklistRetiradaJson(objectMapper.valueToTree(req.checklistRetirada()));
        emp.setObservacoes(req.observacoes());

        EmprestimoAtivo salvo = emprestimoRepository.save(emp);
        return toResponse(salvo);
    }

    @Transactional
    @Auditable(acao = "DEVOLVER_EMPRESTIMO", entidade = "EmprestimoAtivo")
    public EmprestimoResponse registrarDevolucao(Long id, EmprestimoDevolucaoRequest req) {
        EmprestimoAtivo emp = buscarEntidade(id);
        if (emp.getStatus() == StatusEmprestimo.DEVOLVIDO || emp.getStatus() == StatusEmprestimo.EXTRAVIADO) {
            throw new BusinessException("EMPRESTIMO_JA_ENCERRADO", "Este empréstimo já foi finalizado.");
        }
        AuditContext.capturarEstadoAnterior(id, toResponse(emp));

        Usuario recebedor = usuarioRepository.findById(SecurityUtils.requireCurrentUser().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário recebedor não encontrado."));

        emp.setUsuarioRecebimento(recebedor);
        emp.setDevolvidoEm(Instant.now());
        emp.setChecklistDevolucaoJson(objectMapper.valueToTree(req.checklistDevolucao()));
        if (req.observacoes() != null && !req.observacoes().isBlank()) {
            emp.setObservacoes(req.observacoes());
        }

        if (req.extraviado()) {
            emp.setStatus(StatusEmprestimo.EXTRAVIADO);
            emp.getAtivo().setEstado(EstadoAtivo.BAIXADO);
            ativoRepository.save(emp.getAtivo());
        } else {
            emp.setStatus(StatusEmprestimo.DEVOLVIDO);
            boolean temAvaria = req.checklistDevolucao().stream().anyMatch(item -> !item.ok());
            if (temAvaria) {
                emp.getAtivo().setEstado(EstadoAtivo.EM_MANUTENCAO);
                ativoRepository.save(emp.getAtivo());
            }
        }

        return toResponse(emprestimoRepository.save(emp));
    }

    @Transactional(readOnly = true)
    public byte[] gerarTermoCautelaPdf(Long id) {
        EmprestimoAtivo emp = buscarEntidade(id);
        return qrCodePdfService.gerarTermoCautelaPdf(emp, lerChecklist(emp.getChecklistRetiradaJson()));
    }

    private EmprestimoAtivo buscarEntidade(Long id) {
        return emprestimoRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Empréstimo não encontrado: ID " + id));
    }

    private List<ChecklistItem> lerChecklist(JsonNode node) {
        if (node == null || node.isNull()) {
            return List.of();
        }
        return objectMapper.convertValue(node, new TypeReference<>() {});
    }

    private EmprestimoResponse toResponse(EmprestimoAtivo e) {
        return new EmprestimoResponse(
                e.getId(),
                e.getCodigoTermo(),
                e.getAtivo().getId(),
                e.getAtivo().getCodigoPatrimonio(),
                e.getAtivo().getNome(),
                e.getUsuarioSolicitante().getId(),
                e.getUsuarioSolicitante().getNome(),
                e.getUsuarioEntrega().getId(),
                e.getUsuarioEntrega().getNome(),
                e.getUsuarioRecebimento() != null ? e.getUsuarioRecebimento().getId() : null,
                e.getUsuarioRecebimento() != null ? e.getUsuarioRecebimento().getNome() : null,
                e.getReservaId(),
                e.getRetiradoEm(),
                e.getPrevistoDevolucaoEm(),
                e.getDevolvidoEm(),
                e.getStatus(),
                lerChecklist(e.getChecklistRetiradaJson()),
                lerChecklist(e.getChecklistDevolucaoJson()),
                e.getObservacoes()
        );
    }
}