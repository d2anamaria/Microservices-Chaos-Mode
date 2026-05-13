package com.anadumitrache.movieservice;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.*;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.util.*;
import java.time.Duration;
import java.time.Instant;

@RestController
@RequestMapping("/movies")
public class MovieController {

    private final Map<String, Movie> movies;
    private final Map<String, List<String>> recommendationCache = new HashMap<>();

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(1500))
            .build();

    private CircuitState circuitState = CircuitState.CLOSED;
    private int failureCount = 0;
    private Instant lastFailureTime = Instant.MIN;

    private static final int FAILURE_THRESHOLD = 3;
    private static final Duration OPEN_DURATION = Duration.ofSeconds(5);


    public MovieController() throws Exception {
        ObjectMapper mapper = new ObjectMapper();

        InputStream inputStream = getClass()
                .getClassLoader()
                .getResourceAsStream("movies.json");

        movies = mapper.readValue(
                inputStream,
                new TypeReference<Map<String, Movie>>() {}
        );
    }

    @GetMapping("/{id}")
    public MoviePage getMovie(@PathVariable String id) throws Exception {
        Movie movie = movies.get(id);

        if (movie == null) {
            return new MoviePage(
                    id,
                    "Unknown movie",
                    "No description available.",
                    List.of("Trending Movie 1", "Trending Movie 2")
            );
        }

        List<String> similarMovies = getRecommendedMovies(id);

        return new MoviePage(
                id,
                movie.title(),
                movie.description(),
                similarMovies
        );
    }

    private List<String> getRecommendedMovies(String movieId) {

        if (circuitState == CircuitState.OPEN) {
            if (Duration.between(lastFailureTime, Instant.now()).compareTo(OPEN_DURATION) < 0) {
                return fallbackMovies(movieId,"timeout");
            }


            circuitState = CircuitState.HALF_OPEN;
            System.out.println("["+java.time.LocalTime.now().withNano(0)+"] " + "[Circuit Breaker] State changed to HALF OPEN");

        }

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8082/recommendations/" + movieId))
                    .timeout(Duration.ofMillis(1500))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() >= 500) { // service failure
                throw new RuntimeException("Recommendation Service failed with status " + response.statusCode());
            }

            ObjectMapper mapper = new ObjectMapper();

            List<Integer> recommendedIds = mapper.readValue(
                    response.body(),
                    new TypeReference<List<Integer>>() {}
            );

            List<String> recommendedTitles = new ArrayList<>();

            for (Integer id : recommendedIds) {
                Movie movie = movies.get(String.valueOf(id));

                if (movie != null) {
                    recommendedTitles.add(movie.title());
                }
            }

            if ("true".equalsIgnoreCase(System.getenv("CACHE_ENABLED"))) {
                List<String> cachedTitles = recommendedTitles.stream()
                        .map(title -> "C" + movieId + " cached: " + title)
                        .toList();

                recommendationCache.put(movieId, cachedTitles);
            }

            onSuccess();
            return recommendedTitles;

        } catch (HttpTimeoutException e) {
            onFailure();
            return fallbackMovies(movieId, "recommendation time exceeded");

        } catch (Exception e) {
            onFailure();
            return fallbackMovies(movieId,"recommendation failure");
        }
    }

    private void onSuccess() {
        failureCount = 0;
        circuitState = CircuitState.CLOSED;
        System.out.println("["+java.time.LocalTime.now().withNano(0)+"] " + "[Circuit Breaker] State changed to CLOSED");
    }

    private void onFailure() {
        failureCount++;
        lastFailureTime = Instant.now();
        System.out.println("["+java.time.LocalTime.now().withNano(0)+"] " + "[Circuit Breaker] "+ failureCount + " failures");


        if (failureCount >= FAILURE_THRESHOLD || circuitState == CircuitState.HALF_OPEN) {
            circuitState = CircuitState.OPEN;
            System.out.println("["+java.time.LocalTime.now().withNano(0)+"] " + "[Circuit Breaker] State changed to OPEN after "+ failureCount + " failures");
        }
    }

    private List<String> fallbackMovies(String movieId, String reason) {
        if ("true".equalsIgnoreCase(System.getenv("CACHE_ENABLED"))
                && recommendationCache.containsKey(movieId)) {

            return recommendationCache.get(movieId)
                    .stream()
                    .map(title -> title + " (" + reason + ")")
                    .toList();
        }

        return List.of(
                "Trending Movie 1 (" + reason + ")",
                "Trending Movie 2 (" + reason + ")",
                "Trending Movie 3 (" + reason + ")"
        );
    }

    enum CircuitState {
        CLOSED,
        OPEN,
        HALF_OPEN
    }

    public record Movie(
            String title,
            String description
    ) {}

    public record MoviePage(
            String id,
            String title,
            String description,
            List<String> similarMovies
    ) {}
}