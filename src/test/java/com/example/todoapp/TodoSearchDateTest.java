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
    void completionFilterCombinesWithExistingConditions() {
        Map<String, Object> params = new HashMap<>();
        params.put("keyword", "example");
        params.put("category", "work");
        params.put("order", "desc");
        params.put("includeCompleted", false);
        String sql = sql(params);
        assertTrue(sql.contains("completed = FALSE"));
        assertTrue(sql.contains("INSTR(title, ?)") && sql.contains("category = ?") && sql.contains("DESC"));

        params.put("includeCompleted", true);
        assertFalse(sql(params).contains("completed = FALSE"));
    }

    @Test
    void listPageAndCountUseSameFiltersAndPageUsesLimitAndOffset() {
        Map<String, Object> params = new HashMap<>();
        params.put("keyword", "example");
        params.put("category", "work");
        params.put("order", "desc");
        params.put("includeCompleted", false);
        params.put("offset", 10L);
        String pageSql = sql("searchPage", params);
        String countSql = sql("countForList", params);
        for (String condition : List.of("completed = FALSE", "INSTR(title, ?)", "category = ?")) {
            assertTrue(pageSql.contains(condition));
            assertTrue(countSql.contains(condition));
        }
        assertTrue(pageSql.contains("DESC , id ASC LIMIT 10 OFFSET ?"));
        assertTrue(pageSql.contains("ORDER BY pinned DESC, due_date DESC"));
        params.put("order", "asc");
        assertTrue(sql("searchPage", params).contains("ORDER BY pinned DESC, due_date ASC"));
        params.put("offset", null);
        String csvSql = sql("searchPage", params);
        assertFalse(csvSql.contains("LIMIT"));
        assertTrue(csvSql.contains("completed = FALSE") && csvSql.contains("deleted_at IS NULL"));
        assertFalse(countSql.contains("LIMIT"));
    }

    @Test
    void deletedItemsAreExcludedFromNormalQueriesAndShownOnlyInTrash() {
        Map<String, Object> params = new HashMap<>();
        params.put("includeCompleted", false);
        params.put("order", "asc");
        params.put("offset", 0L);
        params.put("trash", false);
        assertTrue(sql("search", params).contains("deleted_at IS NULL"));
        assertTrue(sql("searchPage", params).contains("deleted_at IS NULL"));
        assertTrue(sql("countForList", params).contains("deleted_at IS NULL"));
        assertTrue(sql("findById", 1L).contains("deleted_at IS NULL"));
        assertTrue(sql("update", new Todo()).contains("deleted_at IS NULL"));

        params.put("trash", true);
        String trashPage = sql("searchPage", params);
        assertTrue(trashPage.contains("deleted_at IS NOT NULL"));
        assertFalse(trashPage.contains("completed = FALSE"));
        assertTrue(sql("countForList", params).contains("deleted_at IS NOT NULL"));
        assertTrue(sql("deleteById", 1L).contains("UPDATE todos SET deleted_at = CURRENT_TIMESTAMP"));
        assertTrue(sql("restoreById", 1L).contains("UPDATE todos SET deleted_at = NULL"));
        assertTrue(sql("togglePin", 1L).contains("pinned = NOT pinned WHERE id = ? AND deleted_at IS NULL"));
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
        return sql("search", params);
    }

    private String sql(String statement, Object params) {
        return sqlSessionFactory.getConfiguration()
                .getMappedStatement("com.example.todoapp.TodoMapper." + statement)
                .getBoundSql(params).getSql().replaceAll("\\s+", " ");
    }
}
