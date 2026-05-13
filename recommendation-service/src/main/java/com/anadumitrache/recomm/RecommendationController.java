package com.anadumitrache.recomm;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Random;

@RestController
@RequestMapping("/recommendations")
public class RecommendationController {

    private static final Map<Integer, List<Integer>> RECOMMENDATIONS = Map.of(
            1, List.of(2, 3, 4),
            2, List.of(1, 3, 5),
            3, List.of(1, 2, 6)
    );

    private final Random random = new Random();

    @GetMapping("/{movieId}")
    public List<Integer> getRecommendations(@PathVariable int movieId) {

        boolean chaosMode = "true".equalsIgnoreCase(System.getenv("CHAOS_MODE"));

        if (chaosMode) {
            int chance = random.nextInt(100);

            if (chance < 20) {
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Chaos mode failure"
                );
            }

            try {
                if (chance < 60) {
                    int delay = 3000 + random.nextInt(7000);
                    Thread.sleep(delay);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        return RECOMMENDATIONS.getOrDefault(movieId, List.of(10, 11, 12));
    }
}