package br.com.nexuscorp.server.audit;

public final class AuditContext {

    private static final ThreadLocal<Holder> CONTEXT = new ThreadLocal<>();

    private AuditContext() {
    }

    static void init() {
        CONTEXT.set(new Holder());
    }

    public static void capturarEstadoAnterior(Object entidadeId, Object estadoAnterior) {
        Holder holder = CONTEXT.get();
        if (holder != null) {
            holder.entidadeId = entidadeId != null ? String.valueOf(entidadeId) : null;
            holder.estadoAnterior = estadoAnterior;
        }
    }

    public static void definirEntidadeId(Object entidadeId) {
        Holder holder = CONTEXT.get();
        if (holder != null && entidadeId != null) {
            holder.entidadeId = String.valueOf(entidadeId);
        }
    }

    static Holder get() {
        return CONTEXT.get();
    }

    static void clear() {
        CONTEXT.remove();
    }

    static final class Holder {
        String entidadeId;
        Object estadoAnterior;
    }
}