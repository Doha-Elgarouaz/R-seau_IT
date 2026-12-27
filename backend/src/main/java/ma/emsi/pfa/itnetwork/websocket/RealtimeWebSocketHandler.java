package ma.emsi.pfa.itnetwork.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.emsi.pfa.itnetwork.dto.OffreDtos.NotificationResponse;
import ma.emsi.pfa.itnetwork.dto.SalonDtos.MessageResponse;
import ma.emsi.pfa.itnetwork.security.CompteUserDetailsService;
import ma.emsi.pfa.itnetwork.security.JwtService;
import ma.emsi.pfa.itnetwork.security.AuthenticatedUser;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
@Slf4j
public class RealtimeWebSocketHandler extends TextWebSocketHandler {

    private final JwtService jwtService;
    private final CompteUserDetailsService userDetailsService;
    private final ObjectMapper objectMapper;

    private final Map<String, ClientConnection> connections = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(@NonNull WebSocketSession session) throws Exception {
        String token = extractQueryParam(session.getUri(), "token");
        if (token == null || token.isBlank()) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        try {
            String email = jwtService.extractEmail(token);
            AuthenticatedUser user = (AuthenticatedUser) userDetailsService.loadUserByUsername(email);
            if (!jwtService.isTokenValid(token, user)) {
                session.close(CloseStatus.POLICY_VIOLATION);
                return;
            }
            connections.put(session.getId(), new ClientConnection(session, user.getUserId()));
            log.debug("WebSocket connecté : userId={}, wsSession={}", user.getUserId(), session.getId());
        } catch (Exception ex) {
            session.close(CloseStatus.POLICY_VIOLATION);
        }
    }

    @Override
    protected void handleTextMessage(@NonNull WebSocketSession session, @NonNull TextMessage message) {
        ClientConnection conn = connections.get(session.getId());
        if (conn == null) return;
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = objectMapper.readValue(message.getPayload(), Map.class);
            if ("SUBSCRIBE_SESSION".equals(payload.get("type")) && payload.get("sessionId") != null) {
                conn.activeChatSessionId = Long.valueOf(String.valueOf(payload.get("sessionId")));
            }
        } catch (Exception ignored) {
            // Ignorer les trames JSON malformées
        }
    }

    @Override
    public void afterConnectionClosed(@NonNull WebSocketSession session, @NonNull CloseStatus status) {
        connections.remove(session.getId());
    }

    public void broadcastChatMessage(Long chatSessionId, MessageResponse msg) {
        sendEvent(
                conn -> chatSessionId.equals(conn.activeChatSessionId),
                Map.of("type", "CHAT_MESSAGE", "sessionId", chatSessionId, "payload", msg)
        );
    }

    public void sendNotification(Long userId, NotificationResponse notif) {
        sendEvent(
                conn -> userId.equals(conn.userId),
                Map.of("type", "NOTIFICATION", "payload", notif)
        );
    }

    private void sendEvent(java.util.function.Predicate<ClientConnection> predicate, Object data) {
        String json;
        try {
            json = objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            return;
        }
        TextMessage frame = new TextMessage(json);
        for (ClientConnection conn : connections.values()) {
            if (predicate.test(conn) && conn.session.isOpen()) {
                try {
                    synchronized (conn.session) {
                        conn.session.sendMessage(frame);
                    }
                } catch (IOException ignored) {
                }
            }
        }
    }

    private String extractQueryParam(URI uri, String key) {
        if (uri == null || uri.getQuery() == null) return null;
        for (String pair : uri.getQuery().split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2 && key.equals(parts[0])) {
                return java.net.URLDecoder.decode(parts[1], java.nio.charset.StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    private static final class ClientConnection {
        final WebSocketSession session;
        final Long userId;
        volatile Long activeChatSessionId;

        ClientConnection(WebSocketSession session, Long userId) {
            this.session = session;
            this.userId = userId;
        }
    }
}
