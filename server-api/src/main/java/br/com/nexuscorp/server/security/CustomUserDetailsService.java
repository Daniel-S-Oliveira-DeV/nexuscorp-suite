package br.com.nexuscorp.server.security;

import br.com.nexuscorp.server.domain.entity.Permissao;
import br.com.nexuscorp.server.domain.entity.Usuario;
import br.com.nexuscorp.server.domain.entity.UsuarioPermissaoOverride;
import br.com.nexuscorp.server.repository.UsuarioPermissaoOverrideRepository;
import br.com.nexuscorp.server.repository.UsuarioRepository;
import br.com.nexuscorp.shared.enums.OverrideTipo;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioPermissaoOverrideRepository overrideRepository;

    public CustomUserDetailsService(
            UsuarioRepository usuarioRepository,
            UsuarioPermissaoOverrideRepository overrideRepository
    ) {
        this.usuarioRepository = usuarioRepository;
        this.overrideRepository = overrideRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Usuario usuario = usuarioRepository.findDetailedByLoginIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado: " + username));
        return buildDetails(usuario);
    }

    @Transactional(readOnly = true)
    public NexusUserDetails loadById(Long userId) {
        Usuario usuario = usuarioRepository.findDetailedById(userId)
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado ID: " + userId));
        return buildDetails(usuario);
    }

    public Set<String> calcularPermissoesEfetivas(Usuario usuario) {
        Set<String> efetivas = usuario.getCargo().getPermissoes().stream()
                .map(Permissao::getCodigo)
                .collect(Collectors.toCollection(HashSet::new));

        List<UsuarioPermissaoOverride> overrides = overrideRepository.findByUsuarioId(usuario.getId());
        for (UsuarioPermissaoOverride ov : overrides) {
            String codigo = ov.getPermissao().getCodigo();
            if (ov.getTipo() == OverrideTipo.GRANT) {
                efetivas.add(codigo);
            } else if (ov.getTipo() == OverrideTipo.REVOKE) {
                efetivas.remove(codigo);
            }
        }
        return efetivas;
    }

    private NexusUserDetails buildDetails(Usuario u) {
        Set<String> permissoes = calcularPermissoesEfetivas(u);
        return new NexusUserDetails(
                u.getId(),
                u.getNome(),
                u.getEmail(),
                u.getLogin(),
                u.getSenhaHash(),
                u.getSetor().getId(),
                u.getSetor().getNome(),
                u.getSetor().getSigla(),
                u.getCargo().getId(),
                u.getCargo().getNome(),
                u.getTemaPreferido(),
                u.isAtivo(),
                permissoes
        );
    }
}