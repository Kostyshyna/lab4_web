package com.kpi.lab2_web;

import com.kpi.lab2_web.proto.CryptoMessage;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;

import java.io.IOException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class CryptoWebSocketHandler extends AbstractWebSocketHandler {

    private final Map<WebSocketSession, Set<String>> sessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        sessions.put(session, Collections.synchronizedSet(new HashSet<>()));
        System.out.println("Нове підключення до WebSocket! ID сесії: " + session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        if (payload.startsWith("SUBSCRIBE:")) {
            String symbol = payload.split(":")[1];
            sessions.get(session).add(symbol);
            System.out.println("Сесія " + session.getId() + " підписалася на оновлення: " + symbol);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        sessions.remove(session);
        System.out.println("Відключення від WebSocket. ID сесії: " + session.getId());
    }

    public void broadcastMessage(String symbol, CryptoMessage.CryptoUpdate update) {
        BinaryMessage binaryMessage = new BinaryMessage(update.toByteArray());

        sessions.forEach((session, subscriptions) -> {
            if (session.isOpen() && subscriptions.contains(symbol)) {
                try {
                    session.sendMessage(binaryMessage);
                } catch (IOException e) {
                    System.out.println("Помилка відправки: " + e.getMessage());
                }
            }
        });
    }
}