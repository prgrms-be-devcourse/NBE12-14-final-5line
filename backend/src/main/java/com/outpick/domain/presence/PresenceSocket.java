package com.outpick.domain.presence;

import com.outpick.global.config.CorsProperties;
import org.springframework.context.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.messaging.*;
import org.springframework.messaging.simp.config.*;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.messaging.support.*;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.web.socket.*;
import org.springframework.web.socket.config.annotation.*;
import org.springframework.web.socket.handler.WebSocketHandlerDecorator;
import org.springframework.web.socket.server.support.OriginHandshakeInterceptor;
import java.util.*;
import java.util.regex.Pattern;

@Configuration(proxyBeanMethods=false)
@EnableWebSocketMessageBroker
@ConditionalOnWebApplication(type=ConditionalOnWebApplication.Type.SERVLET)
class PresenceSocket implements WebSocketMessageBrokerConfigurer {
    static final String GLOBAL="/topic/presence/global", PLACES="/topic/presence/places/";
    private static final Pattern ID=Pattern.compile("[1-9][0-9]{0,17}");
    private final CorsProperties origins;
    private final PresenceRegistry registry;
    private final PresenceAccess access;
    private final ViewLedger ledger;
    private final ThreadPoolTaskScheduler pulse;

    PresenceSocket(CorsProperties origins, PresenceRegistry registry, PresenceAccess access, ViewLedger ledger,
                   @org.springframework.beans.factory.annotation.Qualifier("presencePulse") ThreadPoolTaskScheduler pulse) {
        this.origins=origins; this.registry=registry; this.access=access; this.ledger=ledger; this.pulse=pulse;
    }
    @Bean(defaultCandidate=false) static ThreadPoolTaskScheduler presencePulse() {
        var scheduler=new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(2); scheduler.setThreadNamePrefix("presence-pulse-"); return scheduler;
    }
    @Override public void registerStompEndpoints(StompEndpointRegistry endpoints) {
        endpoints.setPreserveReceiveOrder(true);
        endpoints.addEndpoint("/ws").setAllowedOrigins(origins.allowedOrigins().toArray(String[]::new))
            .addInterceptors(new OriginHandshakeInterceptor(origins.allowedOrigins()) {
                @Override public boolean beforeHandshake(org.springframework.http.server.ServerHttpRequest req,
                      org.springframework.http.server.ServerHttpResponse res, WebSocketHandler handler, Map<String,Object> attrs) throws Exception {
                    return origins.allowedOrigins().contains(req.getHeaders().getOrigin())
                            && super.beforeHandshake(req,res,handler,attrs);
                }
            });
    }
    @Override public void configureMessageBroker(MessageBrokerRegistry broker) {
        broker.setApplicationDestinationPrefixes("/app");
        broker.enableSimpleBroker("/topic").setTaskScheduler(pulse).setHeartbeatValue(new long[]{10000,10000});
        broker.setPreservePublishOrder(true);
    }
    @Override public void configureWebSocketTransport(WebSocketTransportRegistration transport) {
        transport.setMessageSizeLimit(4096).setSendBufferSizeLimit(32768).setSendTimeLimit(5000)
            .setTimeToFirstMessage(8000).addDecoratorFactory(handler -> new WebSocketHandlerDecorator(handler) {
                @Override public void afterConnectionEstablished(WebSocketSession socket) throws Exception {
                    if (!registry.open(socket)) { socket.close(CloseStatus.SERVICE_OVERLOAD); return; }
                    try { super.afterConnectionEstablished(socket); }
                    catch(Exception e) { registry.close(socket.getId()); throw e; }
                }
                @Override public void afterConnectionClosed(WebSocketSession socket,CloseStatus status) throws Exception {
                    registry.close(socket.getId()); super.afterConnectionClosed(socket,status);
                }
            });
    }
    private static Long placeFromSubscription(String id) {
        if ("global".equals(id)) return null;
        if (id==null || !id.startsWith("place-") || !ID.matcher(id.substring(6)).matches())
            throw new IllegalArgumentException("Unsupported subscription");
        return Long.valueOf(id.substring(6));
    }
    private void closeFailedSubscription(String sid, Long place) {
        WebSocketSession socket = registry.discardFailedRegistration(sid, place);
        if (socket == null) return;
        try {
            socket.close(CloseStatus.SERVER_ERROR);
        } catch (java.io.IOException ignored) {
            // A concurrent disconnect already removed the session.
        }
    }

    @Override public void configureClientInboundChannel(ChannelRegistration channel) {
        channel.interceptors(new ExecutorChannelInterceptor() {
            @Override public void afterMessageHandled(Message<?> message, MessageChannel channel,
                    MessageHandler handler, Exception failure) {
                if (!(handler instanceof org.springframework.messaging.simp.broker.SimpleBrokerMessageHandler)) return;
                var frame=MessageHeaderAccessor.getAccessor(message,StompHeaderAccessor.class);
                if (frame == null || frame.getCommand() != StompCommand.SUBSCRIBE) return;
                String sid = frame.getSessionId();
                Long place = placeFromSubscription(frame.getSubscriptionId());
                if (failure != null) {
                    closeFailedSubscription(sid, place);
                    return;
                }
                String browser = registry.pendingBrowser(sid, place);
                try {
                    if (browser != null) ledger.visit(place, browser);
                    registry.refreshAfterRegistration(sid, place);
                } catch (RuntimeException ex) {
                    closeFailedSubscription(sid, place);
                    throw ex;
                }
            }
            @Override public Message<?> preSend(Message<?> message, MessageChannel target) {
                var frame=MessageHeaderAccessor.getAccessor(message,StompHeaderAccessor.class);
                if (frame==null || frame.getCommand()==null) return message;
                String sid=frame.getSessionId();
                switch(frame.getCommand()) {
                    case CONNECT, STOMP -> {
                        String ticket=frame.getFirstNativeHeader("ticket");
                        frame.removeNativeHeader("ticket");
                        registry.connect(sid,access.consume(ticket));
                    }
                    case SUBSCRIBE -> {
                        registry.admit(sid);
                        Long place=placeFromSubscription(frame.getSubscriptionId());
                        if (!Objects.equals(frame.getDestination(),place==null ? GLOBAL : PLACES+place)
                                || frame.getFirstNativeHeader("selector")!=null) throw new IllegalArgumentException("Invalid destination");
                        if (place!=null) ledger.requirePublished(place);
                        registry.subscribe(sid,place);
                    }
                    case UNSUBSCRIBE -> {
                        registry.admit(sid); registry.unsubscribe(sid,placeFromSubscription(frame.getSubscriptionId()));
                    }
                    case SEND -> {
                        registry.admit(sid);
                        if (!"/app/presence/heartbeat".equals(frame.getDestination())) throw new IllegalArgumentException("Invalid destination");
                        registry.heartbeat(sid);
                    }
                    case DISCONNECT -> registry.close(sid);
                    default -> throw new IllegalArgumentException("Unsupported command");
                }
                return message;
            }
        });
    }
}
