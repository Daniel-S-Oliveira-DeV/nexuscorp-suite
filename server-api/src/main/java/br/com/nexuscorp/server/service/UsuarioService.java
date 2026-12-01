package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.audit.AuditContext;
import br.com.nexuscorp.server.audit.Auditable;
import br.com.nexuscorp.server.domain.entity.*;
import br.com.nexuscorp.server.exception.BusinessException;
import br.com.nexuscorp.server.exception.ConflictException;
import br.com.nexuscorp.server.exception.ResourceNotFoundException;
import br.com.nexuscorp.server.repository.*;
import br.com.nexuscorp.server.security.CustomUserDetailsService;
import br.com.nexuscorp.server.security.SecurityUtils;
import br.com.nexuscorp.shared.dto.CommonContracts.PageResponse;
import br.com.nexuscorp.shared.dto.GovernanceContracts.*;
import br.com.nexuscorp.shared.enums.TemaUi;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final SetorRepository setorRepository;
    private final CargoRepository cargoRepository;
    private final PermissaoRepository permissaoRepository;
    private final UsuarioPermissaoOverrideRepository overrideRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final CustomUserDetailsService userDetailsService;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            SetorRepository setorRepository,
            CargoRepository cargoRepository,
            PermissaoRepository permissaoRepository,
            UsuarioPermissaoOverrideRepository overrideRepository,
            RefreshTokenRepository refreshTokenRepository,
            CustomUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder
    ) {
        this.usuarioRepository = usuarioRepository;
        this.setorRepository = setorRepository;
        this.cargoRepository = cargoRepository;
        this.permissaoRepository = permissaoRepository;
        this.overrideRepository = overrideRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.userDetailsService = userDetailsService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public PageResponse<UsuarioResponse> pesquisar(String busca, Long setorId, boolean somenteAtivos, Pageable pageable) {
        String filtro = (busca != null && !busca.isBlank()) ? busca.trim() : null;
        Page<Usuario> page = usuarioRepository.pesquisar(filtro, setorId, somenteAtivos, pageable);
        List<UsuarioResponse> itens = page.getContent().stream()
                .map(u -> toResponse(u, Set.of()))
                .toList();
        return new PageResponse<>(
                itens, page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast()
        );
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscarPorId(Long id) {
        Usuario u = usuarioRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado: ID " + id));
        return toResponse(u, userDetailsService.calcularPermissoesEfetivas(u));
    }

    @Transactional
    @Auditable(acao = "CRIAR", entidade = "Usuario")
    public UsuarioResponse criar(UsuarioCreateRequest req) {
        if (usuarioRepository.existsByLoginIgnoreCase(req.login().trim())) {
            throw new ConflictException("LOGIN_DUPLICADO", "Já existe um usuário com o login " + req.login());
        }
        if (usuarioRepository.existsByEmailIgnoreCase(req.email().trim())) {
            throw new ConflictException("EMAIL_DUPLICADO", "Já existe um usuário com o e-mail " + req.email());
        }

        Setor setor = setorRepository.findById(req.setorId())
                .orElseThrow(() -> new ResourceNotFoundException("Setor não encontrado: ID " + req.setorId()));
        Cargo cargo = cargoRepository.findWithPermissoesById(req.cargoId())
                .orElseThrow(() -> new ResourceNotFoundException("Cargo não encontrado: ID " + req.cargoId()));

        Usuario gestor = null;
        if (req.gestorId() != null) {
            gestor = usuarioRepository.findById(req.gestorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Gestor não encontrado: ID " + req.gestorId()));
        }

        Usuario u = new Usuario();
        u.setNome(req.nome().trim());
        u.setEmail(req.email().trim().toLowerCase());
        u.setLogin(req.login().trim().toLowerCase());
        u.setSenhaHash(passwordEncoder.encode(req.senha()));
        u.setMatricula(req.matricula());
        u.setTelefone(req.telefone());
        u.setSetor(setor);
        u.setCargo(cargo);
        u.setGestor(gestor);
        u.setTemaPreferido(TemaUi.PRIMER_LIGHT);
        u.setAtivo(true);

        Usuario salvo = usuarioRepository.save(u);
        return toResponse(salvo, userDetailsService.calcularPermissoesEfetivas(salvo));
    }

    @Transactional
    @Auditable(acao = "ATUALIZAR", entidade = "Usuario")
    public UsuarioResponse atualizar(Long id, UsuarioUpdateRequest req) {
        Usuario u = usuarioRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado: ID " + id));
        AuditContext.capturarEstadoAnterior(id, toResponse(u, Set.of()));

        if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(req.email().trim(), id)) {
            throw new ConflictException("EMAIL_DUPLICADO", "Já existe outro usuário com esse e-mail.");
        }
        if (req.gestorId() != null && req.gestorId().equals(id)) {
            throw new BusinessException("AUTO_GESTOR", "Um usuário não pode ser gestor de si mesmo.");
        }

        Setor setor = setorRepository.findById(req.setorId())
                .orElseThrow(() -> new ResourceNotFoundException("Setor não encontrado: ID " + req.setorId()));
        Cargo cargo = cargoRepository.findWithPermissoesById(req.cargoId())
                .orElseThrow(() -> new ResourceNotFoundException("Cargo não encontrado: ID " + req.cargoId()));

        Usuario gestor = null;
        if (req.gestorId() != null) {
            gestor = usuarioRepository.findById(req.gestorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Gestor não encontrado: ID " + req.gestorId()));
        }

        u.setNome(req.nome().trim());
        u.setEmail(req.email().trim().toLowerCase());
        u.setMatricula(req.matricula());
        u.setTelefone(req.telefone());
        u.setSetor(setor);
        u.setCargo(cargo);
        u.setGestor(gestor);
        if (req.temaPreferido() != null) {
            u.setTemaPreferido(req.temaPreferido());
        }

        Usuario salvo = usuarioRepository.save(u);
        return toResponse(salvo, userDetailsService.calcularPermissoesEfetivas(salvo));
    }

    @Transactional
    @Auditable(acao = "DESATIVAR", entidade = "Usuario")
    public UsuarioResponse desativar(Long id) {
        Long currentUserId = SecurityUtils.requireCurrentUser().getId();
        if (currentUserId.equals(id)) {
            throw new BusinessException("SELF_DEACTIVATION", "Você não pode desativar sua própria conta.");
        }
        Usuario u = usuarioRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado: ID " + id));
        AuditContext.capturarEstadoAnterior(id, toResponse(u, Set.of()));

        u.setAtivo(false);
        usuarioRepository.save(u);
        refreshTokenRepository.revogarTodosDoUsuario(id);
        return toResponse(u, Set.of());
    }

    @Transactional
    @Auditable(acao = "CONFIGURAR_DELEGACAO", entidade = "Usuario")
    public UsuarioResponse configurarDelegacao(Long usuarioId, DelegacaoRequest req) {
        Usuario u = usuarioRepository.findDetailedById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado: ID " + usuarioId));
        AuditContext.capturarEstadoAnterior(usuarioId, toResponse(u, Set.of()));

        if (req.substitutoId() == null) {
            u.setSubstituto(null);
            u.setDelegacaoInicio(null);
            u.setDelegacaoFim(null);
        } else {
            if (req.substitutoId().equals(usuarioId)) {
                throw new BusinessException("AUTO_DELEGACAO", "O substituto não pode ser o próprio usuário.");
            }
            if (req.delegacaoInicio() == null || req.delegacaoFim() == null || !req.delegacaoFim().isAfter(req.delegacaoInicio())) {
                throw new BusinessException("PERIODO_DELEGACAO_INVALIDO", "Informe início e fim válidos (fim posterior ao início).");
            }
            Usuario substituto = usuarioRepository.findById(req.substitutoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Substituto não encontrado: ID " + req.substitutoId()));
            if (!substituto.isAtivo()) {
                throw new BusinessException("SUBSTITUTO_INATIVO", "O usuário substituto está inativo.");
            }
            u.setSubstituto(substituto);
            u.setDelegacaoInicio(req.delegacaoInicio());
            u.setDelegacaoFim(req.delegacaoFim());
        }

        Usuario salvo = usuarioRepository.save(u);
        return toResponse(salvo, userDetailsService.calcularPermissoesEfetivas(salvo));
    }

    @Transactional(readOnly = true)
    public Usuario resolverAprovadorEfetivo(Long aprovadorOriginalId) {
        Usuario original = usuarioRepository.findDetailedById(aprovadorOriginalId)
                .orElseThrow(() -> new ResourceNotFoundException("Aprovador não encontrado: ID " + aprovadorOriginalId));
        if (original.possuiDelegacaoAtivaEm(Instant.now())) {
            return original.getSubstituto();
        }
        return original;
    }

    @Transactional(readOnly = true)
    public List<PermissaoOverrideResponse> listarOverrides(Long usuarioId) {
        return overrideRepository.findByUsuarioId(usuarioId).stream()
                .map(ov -> new PermissaoOverrideResponse(
                        ov.getPermissao().getId(),
                        ov.getPermissao().getCodigo(),
                        ov.getTipo(),
                        ov.getMotivo(),
                        ov.getConcedidoPorId(),
                        ov.getCriadoEm()
                ))
                .toList();
    }

    @Transactional
    @Auditable(acao = "DEFINIR_OVERRIDE_PERMISSAO", entidade = "UsuarioPermissaoOverride")
    public PermissaoOverrideResponse definirOverride(Long usuarioId, PermissaoOverrideRequest req) {
        Usuario u = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado: ID " + usuarioId));
        Permissao p = permissaoRepository.findById(req.permissaoId())
                .orElseThrow(() -> new ResourceNotFoundException("Permissão não encontrada: ID " + req.permissaoId()));

        UsuarioPermissaoOverrideId pk = new UsuarioPermissaoOverrideId(usuarioId, req.permissaoId());
        AuditContext.definirEntidadeId(usuarioId + ":" + req.permissaoId());

        UsuarioPermissaoOverride ov = overrideRepository.findById(pk).orElseGet(() -> {
            UsuarioPermissaoOverride novo = new UsuarioPermissaoOverride();
            novo.setId(pk);
            novo.setUsuario(u);
            novo.setPermissao(p);
            return novo;
        });

        ov.setTipo(req.tipo());
        ov.setMotivo(req.motivo());
        ov.setConcedidoPorId(SecurityUtils.requireCurrentUser().getId());

        UsuarioPermissaoOverride salvo = overrideRepository.save(ov);
        return new PermissaoOverrideResponse(
                p.getId(), p.getCodigo(), salvo.getTipo(), salvo.getMotivo(),
                salvo.getConcedidoPorId(), salvo.getCriadoEm()
        );
    }

    @Transactional
    @Auditable(acao = "REMOVER_OVERRIDE_PERMISSAO", entidade = "UsuarioPermissaoOverride")
    public void removerOverride(Long usuarioId, Long permissaoId) {
        UsuarioPermissaoOverrideId pk = new UsuarioPermissaoOverrideId(usuarioId, permissaoId);
        UsuarioPermissaoOverride existente = overrideRepository.findById(pk)
                .orElseThrow(() -> new ResourceNotFoundException("Sobrescrita de permissão não encontrada."));
        AuditContext.capturarEstadoAnterior(usuarioId + ":" + permissaoId,
                new PermissaoOverrideResponse(
                        existente.getPermissao().getId(),
                        existente.getPermissao().getCodigo(),
                        existente.getTipo(),
                        existente.getMotivo(),
                        existente.getConcedidoPorId(),
                        existente.getCriadoEm()
                ));
        overrideRepository.delete(existente);
    }

    @Transactional
    public void atualizarProprioTema(TemaUi tema) {
        Long currentId = SecurityUtils.requireCurrentUser().getId();
        Usuario u = usuarioRepository.findById(currentId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
        u.setTemaPreferido(tema);
        usuarioRepository.save(u);
    }

    private UsuarioResponse toResponse(Usuario u, Set<String> permissoesEfetivas) {
        return new UsuarioResponse(
                u.getId(),
                u.getNome(),
                u.getEmail(),
                u.getLogin(),
                u.getMatricula(),
                u.getTelefone(),
                u.getSetor().getId(),
                u.getSetor().getNome(),
                u.getSetor().getSigla(),
                u.getCargo().getId(),
                u.getCargo().getNome(),
                u.getGestor() != null ? u.getGestor().getId() : null,
                u.getGestor() != null ? u.getGestor().getNome() : null,
                u.getSubstituto() != null ? u.getSubstituto().getId() : null,
                u.getSubstituto() != null ? u.getSubstituto().getNome() : null,
                u.getDelegacaoInicio(),
                u.getDelegacaoFim(),
                u.getTemaPreferido(),
                u.isAtivo(),
                u.getUltimoLoginEm(),
                new TreeSet<>(permissoesEfetivas),
                u.getCriadoEm()
        );
    }
}