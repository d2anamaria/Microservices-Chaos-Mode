package com.anadumitrache.recomm;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/recommendations")
public class RecommendationController {

    private static final Map<Integer, List<Integer>> RECOMMENDATIONS = Map.of(
            1, List.of(2, 3, 4),
            2, List.of(1, 3, 5),
            3, List.of(1, 2, 6)
    );

    @GetMapping("/{movieId}")
    public List<Integer> getRecommendations(@PathVariable int movieId) {
        return RECOMMENDATIONS.getOrDefault(movieId, List.of(10, 11, 12));
    }
}