package com.anadumitrache.gatewayservice;

import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

@RestController
public class GatewayController {

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(1500))
            .build();

    @GetMapping("/movies/{id}")
    public Object getMovie(@PathVariable String id) {

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8081/movies/" + id))
                    .timeout(Duration.ofMillis(1500))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            return response.body();

        } catch (Exception e) {

            return new GatewayFallback(
                    "fallback",
                    "Movie Service temporarily unavailable",
                    "Please try again later.",
                    List.of(
                            "Trending Movie 1",
                            "Trending Movie 2",
                            "Trending Movie 3"
                    )
            );
        }
    }

    public record GatewayFallback(
            String status,
            String title,
            String description,
            List<String> similarMovies
    ) {}
}