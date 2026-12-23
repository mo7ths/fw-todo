package com.example.todoapp;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class CalendarController {
    @GetMapping("/calendar")
    public String calendar(@RequestParam(name = "year", required = false) Integer year,
                           @RequestParam(name = "month", required = false) Integer month,
                           Model model) {
        YearMonth now = YearMonth.now();
        YearMonth selected;
        try {
            selected = YearMonth.of(year == null ? now.getYear() : year,
                    month == null ? now.getMonthValue() : month);
        } catch (DateTimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid year or month", ex);
        }

        int firstWeekday = selected.atDay(1).getDayOfWeek().getValue() % 7;
        int cellCount = ((firstWeekday + selected.lengthOfMonth() + 6) / 7) * 7;
        List<List<LocalDate>> weeks = new ArrayList<>();
        for (int i = 0; i < cellCount; i++) {
            if (i % 7 == 0) {
                weeks.add(new ArrayList<>());
            }
            int day = i - firstWeekday + 1;
            weeks.get(weeks.size() - 1).add(day >= 1 && day <= selected.lengthOfMonth()
                    ? selected.atDay(day) : null);
        }

        model.addAttribute("selected", selected);
        model.addAttribute("previous", selected.minusMonths(1));
        model.addAttribute("next", selected.plusMonths(1));
        model.addAttribute("weeks", weeks);
        return "calendar";
    }
}
