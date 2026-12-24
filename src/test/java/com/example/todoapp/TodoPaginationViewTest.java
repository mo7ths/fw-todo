package com.example.todoapp;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

import java.util.List;
import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class TodoPaginationViewTest {
    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private TodoService service;

    @Test
    void pageNumbersKeepSearchAndSortConditions() throws Exception {
        when(service.countForList("task", "work", true, false)).thenReturn(15L);
        when(service.searchPage("task", "work", "desc", true, false, 0)).thenReturn(List.of());

        MockMvcBuilders.webAppContextSetup(context).build()
                .perform(get("/todos").param("keyword", "task").param("category", "work")
                        .param("order", "desc").param("includeCompleted", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("page=2")))
                .andExpect(content().string(containsString("keyword=task")))
                .andExpect(content().string(containsString("category=work")))
                .andExpect(content().string(containsString("order=desc")))
                .andExpect(content().string(containsString("includeCompleted=true")));
    }

    @Test
    void completedDateAppearsInListAndApi() throws Exception {
        Todo todo = new Todo();
        todo.setId(1L);
        todo.setTitle("example");
        todo.setCategory("work");
        todo.setPriority(1);
        todo.setCompleted(true);
        todo.setCompletedAt(LocalDateTime.of(2026, 12, 24, 10, 30));
        when(service.countForList("", "", true, false)).thenReturn(1L);
        when(service.searchPage("", "", "asc", true, false, 0)).thenReturn(List.of(todo));
        when(service.search(null, null, null, null, null)).thenReturn(List.of(todo));

        var mvc = MockMvcBuilders.webAppContextSetup(context).build();
        mvc.perform(get("/todos").param("includeCompleted", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("2026-12-24")));
        mvc.perform(get("/api/todos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"completedAt\":\"2026-12-24T10:30:00\"")));
    }

    @Test
    void uncheckingCompletedIsPreservedThroughConfirmationAndSave() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).build();
        mvc.perform(post("/todos/1/confirm").param("title", "example")
                        .param("category", "work").param("priority", "1").param("_completed", "on"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("状態：<span>未完了</span>")))
                .andExpect(content().string(containsString("name=\"completed\" value=\"false\"")));

        mvc.perform(post("/todos/1").param("title", "example")
                        .param("category", "work").param("priority", "1").param("completed", "false"))
                .andExpect(status().is3xxRedirection());
        var captor = ArgumentCaptor.forClass(Todo.class);
        verify(service).update(captor.capture());
        assertEquals(Boolean.FALSE, captor.getValue().getCompleted());
    }

    @Test
    void trashShowsRestoreAndKeepsTrashAcrossPages() throws Exception {
        Todo todo = new Todo();
        todo.setId(42L);
        todo.setTitle("deleted example");
        todo.setCategory("work");
        todo.setPriority(2);
        todo.setCompleted(true);
        when(service.countForList("task", "work", false, true)).thenReturn(11L);
        when(service.searchPage("task", "work", "desc", false, true, 0)).thenReturn(List.of(todo));
        when(service.restore(42L)).thenReturn(true);

        var mvc = MockMvcBuilders.webAppContextSetup(context).build();
        mvc.perform(get("/todos").param("trash", "1").param("keyword", "task")
                        .param("category", "work").param("order", "desc"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("ごみ箱")))
                .andExpect(content().string(containsString("/todos/42/restore")))
                .andExpect(content().string(containsString("trash=1")))
                .andExpect(content().string(containsString("page=2")));
        mvc.perform(post("/todos/42/restore"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/todos?trash=1"));
        verify(service).restore(42L);
    }

    @Test
    void pinToggleKeepsSearchSortAndPage() throws Exception {
        Todo todo = new Todo();
        todo.setId(42L);
        todo.setTitle("example");
        todo.setCategory("work");
        todo.setPriority(1);
        todo.setCompleted(false);
        todo.setPinned(true);
        when(service.countForList("task", "work", true, false)).thenReturn(11L);
        when(service.searchPage("task", "work", "desc", true, false, 10)).thenReturn(List.of(todo));
        when(service.togglePin(42L)).thenReturn(true);

        var mvc = MockMvcBuilders.webAppContextSetup(context).build();
        mvc.perform(get("/todos").param("keyword", "task").param("category", "work")
                        .param("order", "desc").param("includeCompleted", "true").param("page", "2"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/todos/42/pin")))
                .andExpect(content().string(containsString("印を外す")))
                .andExpect(content().string(containsString("/api/todos.csv?keyword=task&amp;category=work&amp;order=desc&amp;includeCompleted=true")));
        mvc.perform(post("/todos/42/pin").param("keyword", "task").param("category", "work")
                        .param("order", "desc").param("includeCompleted", "true").param("page", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/todos?keyword=task&category=work&order=desc&includeCompleted=true&page=2"));
        verify(service).togglePin(42L);
    }

    @Test
    void csvDownloadIncludesAllRowsAndEscapesSpreadsheetFormulas() throws Exception {
        Todo todo = new Todo();
        todo.setTitle("=SUM(1,2)");
        todo.setDetail(" +cmd \"quoted\"");
        todo.setCategory("デザイン");
        todo.setPriority(1);
        todo.setCompleted(false);
        todo.setPinned(true);
        when(service.searchForCsv("task", "work", "desc", true))
                .thenReturn(Collections.nCopies(11, todo));

        var mvc = MockMvcBuilders.webAppContextSetup(context).build();
        MvcResult result = mvc.perform(get("/api/todos.csv").param("keyword", "task")
                        .param("category", "work").param("order", "desc")
                        .param("includeCompleted", "true", "false"))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals("attachment; filename=\"todos.csv\"", result.getResponse().getHeader("Content-Disposition"));
        assertTrue(result.getResponse().getContentType().startsWith("text/csv"));
        byte[] bytes = result.getResponse().getContentAsByteArray();
        assertTrue(bytes.length > 3 && (bytes[0] & 255) == 0xef && (bytes[1] & 255) == 0xbb && (bytes[2] & 255) == 0xbf);
        String csv = new String(bytes, StandardCharsets.UTF_8);
        assertTrue(csv.contains("\"印\",\"やること\",\"ジャンル\",\"優先度\",\"期限\",\"状態\",\"メモ\""));
        assertTrue(csv.contains("\"'=SUM(1,2)\""));
        assertTrue(csv.contains("\"' +cmd \"\"quoted\"\"\""));
        assertTrue(csv.contains("\"デザイン\""));
        assertEquals(12, csv.split("\r\n").length);
        verify(service).searchForCsv("task", "work", "desc", true);
    }
}
