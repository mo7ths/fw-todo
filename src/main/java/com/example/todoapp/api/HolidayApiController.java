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
public class HolidayApiController {
    private final HolidayClient holidayClient;

    public HolidayApiController(HolidayClient holidayClient) {
        this.holidayClient = holidayClient;
    }

    @GetMapping("/api/holidays")
    public ResponseEntity<Map<String, String>> holidays(
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        Map<String, String> result = new LinkedHashMap<>();
        var holidays = holidayClient.getHolidays();
        if (holidays.isEmpty()) {
            return ResponseEntity.ok().header("X-Holidays-Unavailable", "true").body(result);
        }
        holidays.get().forEach((date, name) -> {
            LocalDate day = LocalDate.parse(date);
            if ((from == null || !day.isBefore(from)) && (to == null || !day.isAfter(to))) {
                result.put(date, name);
            }
        });
        return ResponseEntity.ok(result);
    }
}
