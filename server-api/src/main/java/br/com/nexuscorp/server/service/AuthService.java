package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.audit.AuditService;
import br.com.nexuscorp.server.domain.entity.RefreshToken;
import br.com.nexuscorp.server.domain.entity.Usuario;
import br.com.nexuscorp.server.exception.BusinessException;
import br.com.nexuscorp.server.repository.RefreshTokenRepository;
import br.com.nexuscorp.server.repository.UsuarioRepository;
import br.com.nexuscorp.server.security.CustomUserDetailsService;
import br.com.nexuscorp.server.security.JwtService;
import br.com.nexuscorp.server.security.LoginRateLimitService;
import br.com.nexuscorp.server.security.NexusUserDetails;
import br.com.nexuscorp.server.security.SecurityUtils;
import br.com.nexuscorp.shared.dto.AuthContracts.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final LoginRateLimitService rateLimitService;
    private final CustomUserDetailsService userDetailsService;
    private final UsuarioRepository usuarioRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            LoginRateLimitService rateLimitService,
            CustomUserDetailsService userDetailsService,
            UsuarioRepository usuarioRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.rateLimitService = rateLimitService;
        this.userDetailsService = userDetailsService;
        this.usuarioRepository = usuarioRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional
    public AuthResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        String ip = SecurityUtils.extrairIp(httpRequest);
        String userAgent = limitarTamanho(httpRequest.getHeader("User-Agent"), 255);

        rateLimitService.verificarTentativa(ip, request.login());

        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.login(), request.senha())
        );

        rateLimitService.limparAposSucesso(ip, request.login());

        NexusUserDetails userDetails = (NexusUserDetails) auth.getPrincipal();
        Usuario usuario = usuarioRepository.findById(userDetails.getId())
                .orElseThrow(() -> new BadCredentialsException("Usuário inválido"));
        usuario.setUltimoLoginEm(Instant.now());
        usuarioRepository.save(usuario);

        UUID familiaToken = UUID.randomUUID();
        AuthResponse response = emitirParDeTokens(userDetails, usuario, familiaToken, ip, userAgent);

        auditService.registrar("LOGIN", "Usuario", String.valueOf(usuario.getId()), null,
                Map.of("login", usuario.getLogin(), "ip", ip));
        return response;
    }

    @Transactional(noRollbackFor = BadCredentialsException.class)
    public AuthResponse refresh(RefreshRequest request, HttpServletRequest httpRequest) {
        String hash = jwtService.hashSha256(request.refreshToken());
        RefreshToken tokenAtual = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BadCredentialsException("Refresh token inválido"));

        if (tokenAtual.isRevogado()) {
            refreshTokenRepository.revogarFamilia(tokenAtual.getFamiliaToken());
            throw new BadCredentialsException("Reuso de refresh token detectado. Sessão encerrada por segurança.");
        }

        if (tokenAtual.getExpiraEm().isBefore(Instant.now())) {
            tokenAtual.setRevogado(true);
            refreshTokenRepository.save(tokenAtual);
            throw new BadCredentialsException("Refresh token expirado. Faça login novamente.");
        }

        Usuario usuario = tokenAtual.getUsuario();
        if (!usuario.isAtivo()) {
            refreshTokenRepository.revogarTodosDoUsuario(usuario.getId());
            throw new BadCredentialsException("Usuário desativado.");
        }

        String ip = SecurityUtils.extrairIp(httpRequest);
        String userAgent = limitarTamanho(httpRequest.getHeader("User-Agent"), 255);

        NexusUserDetails userDetails = userDetailsService.loadById(usuario.getId());
        Instant agora = Instant.now();
        Instant accessExp = agora.plusMillis(jwtService.getAccessTokenExpirationMs());
        Instant refreshExp = agora.plusMillis(jwtService.getRefreshTokenExpirationMs());

        String novoAccess = jwtService.gerarAccessToken(userDetails, agora, accessExp);
        String novoRefreshPuro = jwtService.gerarRefreshTokenOpaco();

        RefreshToken novoEntity = new RefreshToken();
        novoEntity.setId(UUID.randomUUID());
        novoEntity.setUsuario(usuario);
        novoEntity.setTokenHash(jwtService.hashSha256(novoRefreshPuro));
        novoEntity.setFamiliaToken(tokenAtual.getFamiliaToken());
        novoEntity.setIpOrigem(ip);
        novoEntity.setUserAgent(userAgent);
        novoEntity.setExpiraEm(refreshExp);
        refreshTokenRepository.save(novoEntity);

        tokenAtual.setRevogado(true);
        tokenAtual.setSubstituidoPorId(novoEntity.getId());
        refreshTokenRepository.save(tokenAtual);

        return new AuthResponse(
                "Bearer",
                novoAccess,
                accessExp,
                novoRefreshPuro,
                refreshExp,
                toSessionInfo(userDetails)
        );
    }

    @Transactional
    public void logout(LogoutRequest request) {
        String hash = jwtService.hashSha256(request.refreshToken());
        refreshTokenRepository.findByTokenHash(hash).ifPresent(rt -> {
            refreshTokenRepository.revogarFamilia(rt.getFamiliaToken());
            auditService.registrar("LOGOUT", "Usuario", String.valueOf(rt.getUsuario().getId()), null,
                    Map.of("familiaToken", rt.getFamiliaToken().toString()));
        });
    }

    @Transactional(readOnly = true)
    public UserSessionInfo getSessaoAtual() {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        NexusUserDetails fresh = userDetailsService.loadById(current.getId());
        return toSessionInfo(fresh);
    }

    @Transactional
    public void alterarPropriaSenha(ChangePasswordRequest request) {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        Usuario usuario = usuarioRepository.findById(current.getId())
                .orElseThrow(() -> new BadCredentialsException("Usuário não encontrado"));

        if (!passwordEncoder.matches(request.senhaAtual(), usuario.getSenhaHash())) {
            throw new BusinessException("INVALID_CURRENT_PASSWORD", "A senha atual informada está incorreta.");
        }

        usuario.setSenhaHash(passwordEncoder.encode(request.novaSenha()));
        usuarioRepository.save(usuario);
        refreshTokenRepository.revogarTodosDoUsuario(usuario.getId());

        auditService.registrar("ALTERAR_SENHA", "Usuario", String.valueOf(usuario.getId()), null,
                Map.of("sessoesRevogadas", true));
    }

    private AuthResponse emitirParDeTokens(
            NexusUserDetails userDetails,
            Usuario usuario,
            UUID familiaToken,
            String ip,
            String userAgent
    ) {
        Instant agora = Instant.now();
        Instant accessExp = agora.plusMillis(jwtService.getAccessTokenExpirationMs());
        Instant refreshExp = agora.plusMillis(jwtService.getRefreshTokenExpirationMs());

        String accessToken = jwtService.gerarAccessToken(userDetails, agora, accessExp);
        String refreshPuro = jwtService.gerarRefreshTokenOpaco();

        RefreshToken rt = new RefreshToken();
        rt.setId(UUID.randomUUID());
        rt.setUsuario(usuario);
        rt.setTokenHash(jwtService.hashSha256(refreshPuro));
        rt.setFamiliaToken(familiaToken);
        rt.setIpOrigem(ip);
        rt.setUserAgent(userAgent);
        rt.setExpiraEm(refreshExp);
        refreshTokenRepository.save(rt);

        return new AuthResponse("Bearer", accessToken, accessExp, refreshPuro, refreshExp, toSessionInfo(userDetails));
    }

    private UserSessionInfo toSessionInfo(NexusUserDetails u) {
        return new UserSessionInfo(
                u.getId(), u.getNome(), u.getEmail(), u.getLogin(),
                u.getSetorId(), u.getSetorNome(), u.getSetorSigla(),
                u.getCargoId(), u.getCargoNome(), u.getTemaPreferido(),
                u.getPermissoes()
        );
    }

    private String limitarTamanho(String valor, int max) {
        if (valor == null) return null;
        return valor.length() > max ? valor.substring(0, max) : valor;
    }
}