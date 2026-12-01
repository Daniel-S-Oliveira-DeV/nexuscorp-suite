package br.com.nexuscorp.server.audit;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

@Aspect
@Component
public class AuditAspect {

    private final AuditService auditService;

    public AuditAspect(AuditService auditService) {
        this.auditService = auditService;
    }

    @Around("@annotation(auditable)")
    public Object auditarOperacao(ProceedingJoinPoint joinPoint, Auditable auditable) throws Throwable {
        AuditContext.init();
        try {
            Object resultado = joinPoint.proceed();

            AuditContext.Holder holder = AuditContext.get();
            String entidadeId = holder != null && holder.entidadeId != null
                    ? holder.entidadeId
                    : extrairId(resultado, joinPoint.getArgs());
            Object estadoAnterior = holder != null ? holder.estadoAnterior : null;

            auditService.registrar(
                    auditable.acao(),
                    auditable.entidade(),
                    entidadeId,
                    estadoAnterior,
                    resultado
            );
            return resultado;
        } finally {
            AuditContext.clear();
        }
    }

    private String extrairId(Object resultado, Object[] args) {
        if (resultado != null) {
            String fromResult = tentarLerId(resultado);
            if (fromResult != null) {
                return fromResult;
            }
        }
        if (args != null && args.length > 0 && args[0] instanceof Long idArg) {
            return String.valueOf(idArg);
        }
        return "N/A";
    }

    private String tentarLerId(Object obj) {
        for (String methodName : new String[]{"id", "getId"}) {
            try {
                Method m = obj.getClass().getMethod(methodName);
                Object value = m.invoke(obj);
                if (value != null) {
                    return String.valueOf(value);
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }
}