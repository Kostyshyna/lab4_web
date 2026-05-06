package com.kpi.lab2_web;

import com.kpi.lab2_web.proto.CryptoMessage;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.security.cert.X509Certificate;
import java.util.concurrent.CompletionStage;

@Service
public class BinanceIntegrationService {

    private final CryptoWebSocketHandler cryptoWebSocketHandler;

    public BinanceIntegrationService(CryptoWebSocketHandler cryptoWebSocketHandler) {
        this.cryptoWebSocketHandler = cryptoWebSocketHandler;
    }

    @PostConstruct
    public void startListening() {
        try {
            TrustManager[] trustAllCerts = new TrustManager[]{
                    new X509TrustManager() {
                        public X509Certificate[] getAcceptedIssuers() { return null; }
                        public void checkClientTrusted(X509Certificate[] certs, String authType) {}
                        public void checkServerTrusted(X509Certificate[] certs, String authType) {}
                    }
            };

            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, trustAllCerts, new java.security.SecureRandom());
            HttpClient httpClient = HttpClient.newBuilder()
                    .sslContext(sslContext)
                    .build();

            String binanceUrl = "wss://stream.binance.com:9443/stream?streams=btcusdt@miniTicker/ethusdt@miniTicker";
            System.out.println("Пробуємо підключитися до Binance.");

            httpClient.newWebSocketBuilder()
                    .buildAsync(URI.create(binanceUrl), new WebSocket.Listener() {
                        StringBuilder partialMessage = new StringBuilder();

                        @Override
                        public void onOpen(WebSocket webSocket) {
                            System.out.println("BINANCE: З'єднання успішне!");
                            webSocket.request(1);
                        }

                        @Override
                        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                            partialMessage.append(data);
                            if (last) {
                                try {
                                    ObjectMapper mapper = new ObjectMapper();
                                    JsonNode rootNode = mapper.readTree(partialMessage.toString());
                                    partialMessage.setLength(0);

                                    JsonNode dataNode = rootNode.path("data");
                                    if (!dataNode.isMissingNode()) {
                                        String symbol = dataNode.path("s").asText();
                                        String price = dataNode.path("c").asText();

                                        System.out.println("Binance надіслав: " + symbol + " = " + price);

                                        CryptoMessage.CryptoUpdate update = CryptoMessage.CryptoUpdate.newBuilder()
                                                .setSymbol(symbol)
                                                .setPrice(price)
                                                .build();

                                        cryptoWebSocketHandler.broadcastMessage(symbol, update);
                                    }
                                } catch (Exception e) {
                                    System.out.println(" Помилка парсингу Binance: " + e.getMessage());
                                }
                            }
                            webSocket.request(1);
                            return null;
                        }

                        @Override
                        public void onError(WebSocket webSocket, Throwable error) {
                            System.out.println("BINANCE Помилка: " + error.getMessage());
                        }

                        @Override
                        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
                            System.out.println("BINANCE: З'єднання закрито. Статус: " + statusCode);
                            return null;
                        }
                    }).exceptionally(ex -> {
                        System.out.println(" КРИТИЧНА ПОМИЛКА З'ЄДНАННЯ: " + ex.getMessage());
                        return null;
                    });

        } catch (Exception e) {
            System.out.println(" Помилка ініціалізації: " + e.getMessage());
            e.printStackTrace();
        }
    }
}