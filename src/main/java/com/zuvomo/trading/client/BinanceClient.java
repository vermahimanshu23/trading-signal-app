package com.zuvomo.trading.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.math.BigDecimal;
import java.util.Map;

@Slf4j
@Component
public class BinanceClient {

    private final WebClient webClient;
    private final String priceEndpoint;

    public BinanceClient(
            @Value("${binance.base-url}") String baseUrl,
            @Value("${binance.price-endpoint}") String priceEndpoint) {
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .build();
        this.priceEndpoint = priceEndpoint;
    }

    /**
     * Fetches live price from Binance public API.
     * Result is cached for 10 seconds to avoid hammering the API during bulk evaluation.
     *
     * @param symbol trading pair e.g. BTCUSDT
     * @return current price as BigDecimal
     */
    @Cacheable(value = "binancePrices", key = "#symbol")
    public BigDecimal getLivePrice(String symbol) {
        log.debug("Fetching live price for symbol: {}", symbol);
        try {
            Map<?, ?> response = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path(priceEndpoint)
                            .queryParam("symbol", symbol.toUpperCase())
                            .build())
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();

            if (response == null || !response.containsKey("price")) {
                throw new BinancePriceException("Invalid response from Binance for symbol: " + symbol);
            }

            BigDecimal price = new BigDecimal(response.get("price").toString());
            log.debug("Live price for {}: {}", symbol, price);
            return price;

        } catch (WebClientResponseException e) {
            log.error("Binance API error for {}: {} - {}", symbol, e.getStatusCode(), e.getMessage());
            throw new BinancePriceException(
                    "Failed to fetch price for " + symbol + ": " + e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error fetching price for {}: {}", symbol, e.getMessage());
            throw new BinancePriceException(
                    "Failed to fetch price for " + symbol + ": " + e.getMessage());
        }
    }

    // Inner exception class for Binance-specific errors
    public static class BinancePriceException extends RuntimeException {
        public BinancePriceException(String message) {
            super(message);
        }
    }
}
