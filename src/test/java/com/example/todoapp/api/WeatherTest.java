package com.example.todoapp.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClient;

class WeatherTest {
    private static final String URL = "https://api.open-meteo.com/v1/forecast?latitude=35.68&longitude=139.76&daily=weather_code&timezone=Asia%2FTokyo&past_days=92&forecast_days=16";

    @Test
    void clientReadsOpenMeteoJsonAndHandlesNetworkFailure() {
        RestClient.Builder builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(URL)).andRespond(withSuccess("""
                {"daily":{"time":["2026-09-23", "2027-01-08"],
                 "weather_code":[0, 2]}}
                """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        WeatherClient client = new WeatherClient(builder.build());
        assertEquals(Map.of("2026-09-23", "快晴", "2027-01-08", "晴れ時々くもり"), client.getWeather().orElseThrow());
        assertTrue(client.getWeather().isEmpty());
        server.verify();
    }

    @Test
    void interpretsDailyCodesAndSkipsMissingOrInvalidValues() {
        Map<String, Object> response = Map.of("daily", Map.of(
                "time", List.of("2026-09-23", "2026-12-24", "2027-01-08", "2027-01-09", "bad-date"),
                "weather_code", Arrays.asList(3, 63, 95, null, 0)));
        assertEquals(Map.of("2026-09-23", "くもり", "2026-12-24", "雨", "2027-01-08", "雷雨"),
                WeatherClient.parseForecasts(response));
        assertTrue(WeatherClient.parseForecasts(Map.of()).isEmpty());
    }

    @Test
    void weatherEndpointFiltersDatesAndSurvivesUnavailableForecast() throws Exception {
        WeatherClient client = mock(WeatherClient.class);
        when(client.getWeather()).thenReturn(Optional.of(Map.of(
                "2026-12-25", "晴れ", "2026-12-27", "くもり")))
                .thenReturn(Optional.empty());
        var mvc = MockMvcBuilders.standaloneSetup(new WeatherApiController(client)).build();
        mvc.perform(get("/api/weather").param("from", "2026-12-26").param("to", "2026-12-31"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("2026-12-27")))
                .andExpect(content().string(not(containsString("2026-12-25"))));
        mvc.perform(get("/api/weather"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Weather-Unavailable", "true"))
                .andExpect(content().string("{}"));
    }
}
