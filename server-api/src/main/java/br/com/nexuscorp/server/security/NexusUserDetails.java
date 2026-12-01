package br.com.nexuscorp.server.security;

import br.com.nexuscorp.shared.enums.TemaUi;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class NexusUserDetails implements UserDetails {

    private final Long id;
    private final String nome;
    private final String email;
    private final String login;
    private final String senhaHash;
    private final Long setorId;
    private final String setorNome;
    private final String setorSigla;
    private final Long cargoId;
    private final String cargoNome;
    private final TemaUi temaPreferido;
    private final boolean ativo;
    private final Set<String> permissoes;
    private final Collection<? extends GrantedAuthority> authorities;

    public NexusUserDetails(
            Long id, String nome, String email, String login, String senhaHash,
            Long setorId, String setorNome, String setorSigla,
            Long cargoId, String cargoNome, TemaUi temaPreferido,
            boolean ativo, Set<String> permissoes
    ) {
        this.id = id;
        this.nome = nome;
        this.email = email;
        this.login = login;
        this.senhaHash = senhaHash;
        this.setorId = setorId;
        this.setorNome = setorNome;
        this.setorSigla = setorSigla;
        this.cargoId = cargoId;
        this.cargoNome = cargoNome;
        this.temaPreferido = temaPreferido;
        this.ativo = ativo;
        this.permissoes = Collections.unmodifiableSet(new HashSet<>(permissoes));

        Set<GrantedAuthority> auths = new HashSet<>();
        auths.add(new SimpleGrantedAuthority("ROLE_" + cargoNome));
        for (String p : permissoes) {
            auths.add(new SimpleGrantedAuthority(p));
        }
        this.authorities = Collections.unmodifiableSet(auths);
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getLogin() { return login; }
    public Long getSetorId() { return setorId; }
    public String getSetorNome() { return setorNome; }
    public String getSetorSigla() { return setorSigla; }
    public Long getCargoId() { return cargoId; }
    public String getCargoNome() { return cargoNome; }
    public TemaUi getTemaPreferido() { return temaPreferido; }
    public Set<String> getPermissoes() { return permissoes; }

    public boolean hasPermission(String codigo) {
        return permissoes.contains(codigo);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }
    @Override
    public String getPassword() { return senhaHash; }
    @Override
    public String getUsername() { return login; }
    @Override
    public boolean isAccountNonExpired() { return true; }
    @Override
    public boolean isAccountNonLocked() { return ativo; }
    @Override
    public boolean isCredentialsNonExpired() { return true; }
    @Override
    public boolean isEnabled() { return ativo; }
}