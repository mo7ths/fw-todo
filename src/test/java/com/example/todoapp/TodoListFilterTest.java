package com.example.todoapp;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceView;

class TodoListFilterTest {
    @Test
    void filtersByDefaultAndKeepsOtherConditionsWhenIncludingCompleted() throws Exception {
        TodoService service = mock(TodoService.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new HomeController(service))
                .setViewResolvers((name, locale) -> new InternalResourceView("/WEB-INF/views/" + name + ".html"))
                .build();

        mvc.perform(get("/todos"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("includeCompleted", false));
        verify(service).countForList("", "", false, false);
        verify(service).searchPage("", "", "asc", false, false, 0);

        when(service.countForList("task", "work", true, false)).thenReturn(15L);
        mvc.perform(get("/todos").param("keyword", "task").param("category", "work")
                        .param("order", "desc").param("includeCompleted", "true", "false").param("page", "2"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("includeCompleted", true))
                .andExpect(model().attribute("currentPage", 2))
                .andExpect(model().attribute("totalPages", 2L));
        verify(service).searchPage("task", "work", "desc", true, false, 10);

        mvc.perform(get("/todos").param("keyword", "task").param("category", "work")
                        .param("order", "desc").param("includeCompleted", "true").param("page", "99"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("currentPage", 2));

        mvc.perform(get("/todos").param("includeCompleted", "false"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("includeCompleted", false));
    }

    @Test
    void csvSearchUsesAllMatchingRowsAndExcludesTrash() {
        TodoMapper mapper = mock(TodoMapper.class);
        TodoService service = new TodoService(mapper);
        service.searchForCsv("task", "work", "desc", true);
        verify(mapper).searchPage("task", "work", "desc", true, false, null);
    }
}
