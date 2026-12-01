package br.com.nexuscorp.server.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Optional;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<NexusUserDetails> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof NexusUserDetails details) {
            return Optional.of(details);
        }
        return Optional.empty();
    }

    public static NexusUserDetails requireCurrentUser() {
        return getCurrentUser()
                .orElseThrow(() -> new IllegalStateException("Nenhum usuário autenticado no contexto atual"));
    }

    public static String getCurrentClientIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return extrairIp(attrs.getRequest());
        }
        return "SYSTEM";
    }

    public static String extrairIp(HttpServletRequest request) {
        if (request == null) {
            return "UNKNOWN";
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}