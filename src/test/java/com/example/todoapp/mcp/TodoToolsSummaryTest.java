package com.example.todoapp.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.todoapp.Todo;
import com.example.todoapp.TodoService;
import com.example.todoapp.api.HolidayClient;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;

class TodoToolsSummaryTest {
    @Test
    void summarizesCategoriesAndOnlyUnfinishedOverdueItems() {
        TodoService service = mock(TodoService.class);
        TodoTools tools = new TodoTools(service, mock(HolidayClient.class));
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Tokyo"));
        when(service.search(null, null, "asc", null, null)).thenReturn(List.of(
                todo("work", today.minusDays(1), false),
                todo("work", today.minusDays(1), true),
                todo("study", today, false),
                todo("study", null, false)));

        var summary = tools.summarizeWeek(null, null);
        assertEquals(4, summary.total());
        assertEquals(Map.of("work", 2L, "study", 2L), summary.byCategory());
        assertEquals(1, summary.overdue());
        verify(service).search(null, null, "asc", null, null);
    }

    @Test
    void acceptsEitherDateAndRejectsReversedRange() throws Exception {
        TodoService service = mock(TodoService.class);
        TodoTools tools = new TodoTools(service, mock(HolidayClient.class));
        tools.summarizeWeek("2026-04-06", null);
        tools.summarizeWeek(null, "2026-04-12");
        verify(service).search(null, null, "asc", LocalDate.of(2026, 4, 6), null);
        verify(service).search(null, null, "asc", null, LocalDate.of(2026, 4, 12));
        assertThrows(IllegalArgumentException.class, () -> tools.summarizeWeek("2026-04-12", "2026-04-06"));

        var method = TodoTools.class.getMethod("summarizeWeek", String.class, String.class);
        assertEquals("summarize_week", method.getAnnotation(McpTool.class).name());
        for (var parameter : method.getParameters()) {
            assertFalse(parameter.getAnnotation(McpToolParam.class).required());
        }
    }

    private static Todo todo(String category, LocalDate dueDate, boolean completed) {
        Todo todo = new Todo();
        todo.setCategory(category);
        todo.setDueDate(dueDate);
        todo.setCompleted(completed);
        return todo;
    }
}
