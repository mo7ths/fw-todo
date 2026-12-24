package com.example.todoapp.api;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WeatherApiController {
    private final WeatherClient weatherClient;

    public WeatherApiController(WeatherClient weatherClient) {
        this.weatherClient = weatherClient;
    }

    @GetMapping("/api/weather")
    public ResponseEntity<Map<String, String>> weather(
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        Map<String, String> result = new LinkedHashMap<>();
        var weather = weatherClient.getWeather();
        if (weather.isEmpty()) {
            return ResponseEntity.ok().header("X-Weather-Unavailable", "true").body(result);
        }
        weather.get().forEach((date, forecast) -> {
            LocalDate day = LocalDate.parse(date);
            if ((from == null || !day.isBefore(from)) && (to == null || !day.isAfter(to))) {
                result.put(date, forecast);
            }
        });
        return ResponseEntity.ok(result);
    }
}
