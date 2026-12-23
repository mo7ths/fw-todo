package com.example.todoapp.api;

import java.util.Map;
import java.util.Optional;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class HolidayClient {
    private final RestClient restClient;

    public HolidayClient() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(3000);
        requestFactory.setReadTimeout(5000);
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    public Optional<Map<String, String>> getHolidays() {
        try {
            return Optional.ofNullable(restClient.get()
                    .uri("https://holidays-jp.github.io/api/v1/date.json")
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, String>>() {}));
        } catch (RestClientException ex) {
            return Optional.empty();
        }
    }

    public HolidayFetchResult fetchHolidays() {
        return new HolidayFetchResult(getHolidays()
                .orElseThrow(() -> new IllegalStateException("祝日を取得できませんでした")));
    }

    public record HolidayFetchResult(Map<String, String> holidays) {}
}
