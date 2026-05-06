package com.kpi.lab2_web;

import jakarta.servlet.http.Cookie;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

public class JwtHandshakeInterceptor implements HandshakeInterceptor {

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {

        if (request instanceof ServletServerHttpRequest servletRequest) {
            Cookie[] cookies = servletRequest.getServletRequest().getCookies();

            if (cookies != null) {
                System.out.println("WebSocket: Перевірка кукі");
                for (Cookie cookie : cookies) {
                    System.out.println("Знайдено кукі: " + cookie.getName());

                    if (cookie.getName().contains("JSESSION") || cookie.getName().contains("casdoor") || cookie.getName().contains("token")) {
                        System.out.println("WebSocket: Користувач авторизований! Дозволяємо підключення.");
                        return true;
                    }
                }
            }
        }

        System.out.println("WebSocket: Відхилено! Жодних авторизаційних кукі не знайдено.");
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        return false;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Exception exception) {
    }
}