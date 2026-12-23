package com.example.todoapp;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.todoapp.api.TodoApiController;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@SpringBootTest
class TodoSearchDateTest {
    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    @Test
    void dateConditionsAreAddedOnlyWhenProvided() {
        Map<String, Object> params = new HashMap<>();
        params.put("keyword", "example");
        params.put("category", "work");
        params.put("order", "desc");
        String sql = sql(params);
        assertTrue(sql.contains("INSTR(title, ?)") && sql.contains("category = ?") && sql.contains("DESC"));
        assertFalse(sql.contains("due_date >= ?") || sql.contains("due_date <= ?"));

        params.put("from", LocalDate.of(2026, 4, 1));
        sql = sql(params);
        assertTrue(sql.contains("due_date >= ?"));
        assertFalse(sql.contains("due_date <= ?"));

        params.put("to", LocalDate.of(2026, 4, 30));
        sql = sql(params);
        assertTrue(sql.contains("due_date >= ?") && sql.contains("due_date <= ?"));

        params.remove("from");
        sql = sql(params);
        assertFalse(sql.contains("due_date >= ?"));
        assertTrue(sql.contains("due_date <= ?"));
    }

    @Test
    void apiParsesDatesAndRejectsInvalidDates() throws Exception {
        TodoService service = mock(TodoService.class);
        LocalDate from = LocalDate.of(2026, 4, 1);
        LocalDate to = LocalDate.of(2026, 4, 30);
        when(service.search(null, null, null, from, to)).thenReturn(List.of());
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new TodoApiController(service)).build();
        mvc.perform(get("/api/todos").param("from", "2026-04-01").param("to", "2026-04-30"))
                .andExpect(status().isOk());
        verify(service).search(isNull(), isNull(), isNull(), org.mockito.ArgumentMatchers.eq(from),
                org.mockito.ArgumentMatchers.eq(to));
        mvc.perform(get("/api/todos").param("from", "invalid")).andExpect(status().isBadRequest());
    }

    private String sql(Map<String, Object> params) {
        return sqlSessionFactory.getConfiguration()
                .getMappedStatement("com.example.todoapp.TodoMapper.search")
                .getBoundSql(params).getSql().replaceAll("\\s+", " ");
    }
}
