package com.example.todoapp;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class CalendarWeekTest {
    @Autowired
    private WebApplicationContext context;

    @Test
    void weekCrossingYearHasExactlySevenDaysAndNavigation() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).build();
        var result = mvc.perform(get("/calendar").param("view", "week").param("date", "2026-01-01"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("rangeStart", LocalDate.of(2025, 12, 28)))
                .andExpect(model().attribute("rangeEnd", LocalDate.of(2026, 1, 3)))
                .andExpect(content().string(containsString("data-from=\"2025-12-28\"")))
                .andExpect(content().string(containsString("data-to=\"2026-01-03\"")))
                .andExpect(content().string(containsString("data-view=\"week\"")))
                .andExpect(content().string(containsString("date=2025-12-25")))
                .andExpect(content().string(containsString("date=2026-01-08")))
                .andExpect(content().string(containsString("year=2026&amp;month=1")))
                .andReturn();
        String html = result.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(7, Pattern.compile("<td[^>]*data-date=").matcher(html).results().count());
    }

    @Test
    void sundayStartsItsOwnWeekAndMonthViewIsUnchanged() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).build();
        mvc.perform(get("/calendar").param("view", "week").param("date", "2026-01-04"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("rangeStart", LocalDate.of(2026, 1, 4)))
                .andExpect(model().attribute("rangeEnd", LocalDate.of(2026, 1, 10)));
        mvc.perform(get("/calendar").param("year", "2026").param("month", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-from=\"2026-01-01\"")))
                .andExpect(content().string(containsString("data-to=\"2026-01-31\"")))
                .andExpect(content().string(containsString("view=week&amp;date=2026-01-01")));
    }
}
