package com.example.todoapp.api;

import java.net.URI;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class WeatherClient {
    private static final URI FORECAST_URL = URI.create(
            "https://api.open-meteo.com/v1/forecast?latitude=35.68&longitude=139.76&daily=weather_code&timezone=Asia%2FTokyo&past_days=92&forecast_days=16");

    // Open-Meteo の WMO 天気コード。
    private static final Map<Integer, String> WEATHER_CODES = Map.ofEntries(
            Map.entry(0, "快晴"), Map.entry(1, "おおむね晴れ"),
            Map.entry(2, "晴れ時々くもり"), Map.entry(3, "くもり"),
            Map.entry(45, "霧"), Map.entry(48, "霧氷を伴う霧"),
            Map.entry(51, "弱い霧雨"), Map.entry(53, "霧雨"), Map.entry(55, "強い霧雨"),
            Map.entry(56, "弱い着氷性の霧雨"), Map.entry(57, "強い着氷性の霧雨"),
            Map.entry(61, "弱い雨"), Map.entry(63, "雨"), Map.entry(65, "強い雨"),
            Map.entry(66, "弱い着氷性の雨"), Map.entry(67, "強い着氷性の雨"),
            Map.entry(71, "弱い雪"), Map.entry(73, "雪"), Map.entry(75, "強い雪"),
            Map.entry(77, "霧雪"), Map.entry(80, "弱いにわか雨"),
            Map.entry(81, "にわか雨"), Map.entry(82, "激しいにわか雨"),
            Map.entry(85, "弱いにわか雪"), Map.entry(86, "強いにわか雪"),
            Map.entry(95, "雷雨"), Map.entry(96, "ひょうを伴う雷雨"),
            Map.entry(97, "激しい雷雨"), Map.entry(99, "強いひょうを伴う雷雨"));

    private final RestClient restClient;

    public WeatherClient() {
        this(createRestClient());
    }

    WeatherClient(RestClient restClient) {
        this.restClient = restClient;
    }

    private static RestClient createRestClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        return RestClient.builder().requestFactory(factory).build();
    }

    public Optional<Map<String, String>> getWeather() {
        try {
            Map<String, Object> response = restClient.get().uri(FORECAST_URL).retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
            if (response == null) return Optional.empty();
            Map<String, String> forecasts = parseForecasts(response);
            return forecasts.isEmpty() ? Optional.empty() : Optional.of(forecasts);
        } catch (RestClientException ex) {
            return Optional.empty();
        }
    }

    static Map<String, String> parseForecasts(Map<String, Object> response) {
        Map<String, String> result = new LinkedHashMap<>();
        if (!(response.get("daily") instanceof Map<?, ?> daily)
                || !(daily.get("time") instanceof List<?> dates)
                || !(daily.get("weather_code") instanceof List<?> codes)) return result;

        for (int i = 0; i < Math.min(dates.size(), codes.size()); i++) {
            if (!(dates.get(i) instanceof String date) || !(codes.get(i) instanceof Number code)) continue;
            String description = WEATHER_CODES.get(code.intValue());
            if (description == null) continue;
            try {
                result.put(LocalDate.parse(date).toString(), description);
            } catch (DateTimeParseException ex) {
                // Ignore a malformed date while keeping other valid forecasts.
            }
        }
        return result;
    }
}
