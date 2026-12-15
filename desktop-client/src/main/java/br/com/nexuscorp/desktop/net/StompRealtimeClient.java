package br.com.nexuscorp.desktop.net;

import br.com.nexuscorp.desktop.config.ClientConfig;
import br.com.nexuscorp.desktop.session.SessionManager;
import br.com.nexuscorp.shared.dto.CommonContracts.WsEventPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

public class StompRealtimeClient {

    private static final Logger log = LoggerFactory.getLogger(StompRealtimeClient.class);

    private final ClientConfig config;
    private final SessionManager sessionManager;
    private final WebSocketStompClient stompClient;
    private final ScheduledExecutorService reconnectScheduler;

    private final List<Consumer<WsEventPayload>> eventListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<Boolean>> connectionListeners = new CopyOnWriteArrayList<>();

    private final AtomicBoolean ativo = new AtomicBoolean(false);
    private final AtomicBoolean reconexaoAgendada = new AtomicBoolean(false);
    private final AtomicInteger tentativas = new AtomicInteger(0);
    private volatile StompSession currentSession;

    public StompRealtimeClient(ClientConfig config, SessionManager sessionManager) {
        this.config = config;
        this.sessionManager = sessionManager;

        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(ApiClient.criarObjectMapper());

        this.stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        this.stompClient.setMessageConverter(converter);

        this.reconnectScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "nexuscorp-ws-reconnect");
            t.setDaemon(true);
            return t;
        });
    }

    public void addEventListener(Consumer<WsEventPayload> listener) {
        eventListeners.add(listener);
    }

    public void addConnectionListener(Consumer<Boolean> listener) {
        connectionListeners.add(listener);
    }

    public void conectar() {
        ativo.set(true);
        tentativas.set(0);
        executarConexao();
    }

    public void desconectar() {
        ativo.set(false);
        reconexaoAgendada.set(false);
        StompSession sess = currentSession;
        currentSession = null;
        if (sess != null && sess.isConnected()) {
            try {
                sess.disconnect();
            } catch (Exception ignored) {
            }
        }
        notificarConexao(false);
    }

    public void shutdown() {
        desconectar();
        reconnectScheduler.shutdownNow();
    }

    public boolean isConectado() {
        StompSession sess = currentSession;
        return sess != null && sess.isConnected();
    }

    private void executarConexao() {
        if (!ativo.get() || !sessionManager.isAutenticado()) {
            return;
        }
        String wsUrl = config.getWebSocketUrl();
        WebSocketHttpHeaders httpHeaders = new WebSocketHttpHeaders();
        String token = sessionManager.getAccessToken();
        if (token != null) {
            httpHeaders.add("Authorization", "Bearer " + token);
        }

        StompHeaders connectHeaders = new StompHeaders();
        if (token != null) {
            connectHeaders.add("Authorization", "Bearer " + token);
        }

        log.info("Conectando ao WebSocket STOMP em {}", wsUrl);
        stompClient.connectAsync(wsUrl, httpHeaders, connectHeaders, new InternalSessionHandler())
                .whenComplete((session, error) -> {
                    if (error != null) {
                        log.warn("Falha na conexão WebSocket: {}", error.getMessage());
                        notificarConexao(false);
                        agendarReconexaoExponencial();
                    }
                });
    }

    private void agendarReconexaoExponencial() {
        if (!ativo.get() || !sessionManager.isAutenticado()) {
            return;
        }
        if (!reconexaoAgendada.compareAndSet(false, true)) {
            return;
        }
        int attempt = tentativas.incrementAndGet();
        long delaySegundos = Math.min(60L, (long) Math.pow(2, Math.min(attempt, 6)));
        log.info("Agendando reconexão WebSocket em {} segundos (tentativa #{})", delaySegundos, attempt);

        reconnectScheduler.schedule(() -> {
            reconexaoAgendada.set(false);
            executarConexao();
        }, delaySegundos, TimeUnit.SECONDS);
    }

    private void notificarConexao(boolean online) {
        for (Consumer<Boolean> listener : connectionListeners) {
            try {
                listener.accept(online);
            } catch (Exception ignored) {
            }
        }
    }

    private void despacharEvento(WsEventPayload payload) {
        if (payload == null) {
            return;
        }
        for (Consumer<WsEventPayload> listener : eventListeners) {
            try {
                listener.accept(payload);
            } catch (Exception ex) {
                log.warn("Erro ao processar evento WebSocket {}: {}", payload.tipo(), ex.getMessage());
            }
        }
    }

    private class InternalSessionHandler extends StompSessionHandlerAdapter {

        @Override
        public void afterConnected(StompSession session, StompHeaders connectedHeaders) {
            currentSession = session;
            tentativas.set(0);
            notificarConexao(true);
            log.info("WebSocket STOMP conectado. Session ID: {}", session.getSessionId());

            StompFrameHandler frameHandler = new StompFrameHandler() {
                @Override
                public Type getPayloadType(StompHeaders headers) {
                    return WsEventPayload.class;
                }

                @Override
                public void handleFrame(StompHeaders headers, Object payload) {
                    if (payload instanceof WsEventPayload event) {
                        despacharEvento(event);
                    }
                }
            };

            session.subscribe("/topic/eventos", frameHandler);
            session.subscribe("/user/queue/notificacoes", frameHandler);
        }

        @Override
        public void handleTransportError(StompSession session, Throwable exception) {
            log.warn("Conexão WebSocket perdida: {}", exception.getMessage());
            currentSession = null;
            notificarConexao(false);
            agendarReconexaoExponencial();
        }

        @Override
        public void handleException(StompSession session, StompCommand command, StompHeaders headers, byte[] payload, Throwable exception) {
            log.error("Erro no frame STOMP {}: {}", command, exception.getMessage());
        }
    }
}