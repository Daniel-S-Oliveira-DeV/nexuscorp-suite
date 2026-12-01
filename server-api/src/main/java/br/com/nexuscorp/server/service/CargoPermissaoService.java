package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.audit.AuditContext;
import br.com.nexuscorp.server.audit.Auditable;
import br.com.nexuscorp.server.domain.entity.Cargo;
import br.com.nexuscorp.server.domain.entity.Permissao;
import br.com.nexuscorp.server.exception.BusinessException;
import br.com.nexuscorp.server.exception.ConflictException;
import br.com.nexuscorp.server.exception.ResourceNotFoundException;
import br.com.nexuscorp.server.repository.CargoRepository;
import br.com.nexuscorp.server.repository.PermissaoRepository;
import br.com.nexuscorp.shared.dto.GovernanceContracts.CargoRequest;
import br.com.nexuscorp.shared.dto.GovernanceContracts.CargoResponse;
import br.com.nexuscorp.shared.dto.GovernanceContracts.PermissaoResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
public class CargoPermissaoService {

    private final CargoRepository cargoRepository;
    private final PermissaoRepository permissaoRepository;

    public CargoPermissaoService(CargoRepository cargoRepository, PermissaoRepository permissaoRepository) {
        this.cargoRepository = cargoRepository;
        this.permissaoRepository = permissaoRepository;
    }

    @Transactional(readOnly = true)
    public List<PermissaoResponse> listarPermissoes() {
        return permissaoRepository.findAllByOrderByModuloAscCodigoAsc().stream()
                .map(p -> new PermissaoResponse(p.getId(), p.getCodigo(), p.getDescricao(), p.getModulo()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CargoResponse> listarCargosAtivos() {
        return cargoRepository.findAllByAtivoTrueOrderByNomeAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CargoResponse buscarCargoPorId(Long id) {
        Cargo cargo = cargoRepository.findWithPermissoesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cargo não encontrado: ID " + id));
        return toResponse(cargo);
    }

    @Transactional
    @Auditable(acao = "CRIAR", entidade = "Cargo")
    public CargoResponse criarCargo(CargoRequest request) {
        String nomeNormalizado = request.nome().trim().toUpperCase();
        if (cargoRepository.existsByNomeIgnoreCase(nomeNormalizado)) {
            throw new ConflictException("CARGO_DUPLICADO", "Já existe um cargo com o nome " + nomeNormalizado);
        }

        Cargo cargo = new Cargo();
        cargo.setNome(nomeNormalizado);
        cargo.setDescricao(request.descricao());
        cargo.setAtivo(true);
        cargo.setPermissoes(carregarPermissoes(request.permissaoIds()));
        return toResponse(cargoRepository.save(cargo));
    }

    @Transactional
    @Auditable(acao = "ATUALIZAR", entidade = "Cargo")
    public CargoResponse atualizarCargo(Long id, CargoRequest request) {
        Cargo cargo = cargoRepository.findWithPermissoesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cargo não encontrado: ID " + id));
        AuditContext.capturarEstadoAnterior(id, toResponse(cargo));

        String nomeNormalizado = request.nome().trim().toUpperCase();
        if (cargoRepository.existsByNomeIgnoreCaseAndIdNot(nomeNormalizado, id)) {
            throw new ConflictException("CARGO_DUPLICADO", "Já existe outro cargo com o nome " + nomeNormalizado);
        }

        cargo.setNome(nomeNormalizado);
        cargo.setDescricao(request.descricao());
        cargo.setPermissoes(carregarPermissoes(request.permissaoIds()));
        return toResponse(cargoRepository.save(cargo));
    }

    @Transactional
    @Auditable(acao = "DESATIVAR", entidade = "Cargo")
    public CargoResponse desativarCargo(Long id) {
        Cargo cargo = cargoRepository.findWithPermissoesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cargo não encontrado: ID " + id));
        if ("ADMIN".equalsIgnoreCase(cargo.getNome())) {
            throw new BusinessException("PROTECTED_ROLE", "O cargo ADMIN não pode ser desativado.");
        }
        AuditContext.capturarEstadoAnterior(id, toResponse(cargo));
        cargo.setAtivo(false);
        return toResponse(cargoRepository.save(cargo));
    }

    private Set<Permissao> carregarPermissoes(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }
        List<Permissao> encontradas = permissaoRepository.findAllById(ids);
        if (encontradas.size() != ids.size()) {
            throw new BusinessException("PERMISSAO_INVALIDA", "Uma ou mais permissões informadas não existem.");
        }
        return new HashSet<>(encontradas);
    }

    private CargoResponse toResponse(Cargo c) {
        Set<String> codigos = c.getPermissoes().stream()
                .map(Permissao::getCodigo)
                .collect(Collectors.toCollection(TreeSet::new));
        return new CargoResponse(c.getId(), c.getNome(), c.getDescricao(), c.isAtivo(), codigos, c.getCriadoEm());
    }
}