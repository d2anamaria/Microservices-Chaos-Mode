package com.anadumitrache.movieservice;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.*;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;
import java.time.Duration;

@RestController
@RequestMapping("/movies")
public class MovieController {

    private final Map<String, Movie> movies;
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(1500))
            .build();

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

            return recommendedTitles;

        } catch (Exception e) {
            return List.of("Trending Movie 1", "Trending Movie 2", "Trending Movie 3");
        }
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