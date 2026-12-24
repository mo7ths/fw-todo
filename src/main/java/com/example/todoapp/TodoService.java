package com.example.todoapp;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class TodoService {

    private final TodoMapper todoMapper;

    public TodoService(TodoMapper todoMapper) {
        this.todoMapper = todoMapper;
    }

    public List<Todo> search(String keyword, String category, String order) {
        return search(keyword, category, order, null, null);
    }

    public List<Todo> search(String keyword, String category, String order, LocalDate from, LocalDate to) {
        return todoMapper.search(keyword, category, order, from, to, true);
    }

    public List<Todo> search(String keyword, String category, String order, boolean includeCompleted) {
        return todoMapper.search(keyword, category, order, null, null, includeCompleted);
    }

    public long countForList(String keyword, String category, boolean includeCompleted, boolean trash) {
        return todoMapper.countForList(keyword, category, includeCompleted, trash);
    }

    public List<Todo> searchPage(String keyword, String category, String order, boolean includeCompleted, boolean trash, long offset) {
        return todoMapper.searchPage(keyword, category, order, includeCompleted, trash, offset);
    }

    public List<Todo> searchForCsv(String keyword, String category, String order, boolean includeCompleted) {
        return todoMapper.searchPage(keyword, category, order, includeCompleted, false, null);
    }

    public Todo findById(Long id) {
        return todoMapper.findById(id);
    }

    public void create(Todo todo) {
        todoMapper.insert(todo);
        log.info("登録 id={}", todo.getId());
    }

    public void update(Todo todo) {
        todoMapper.update(todo);
        log.info("編集 id={}", todo.getId());
    }

    public void delete(Long id) {
        todoMapper.deleteById(id);
        log.info("削除 id={}", id);
    }

    public boolean restore(Long id) {
        return todoMapper.restoreById(id) > 0;
    }

    public boolean togglePin(Long id) {
        return todoMapper.togglePin(id) > 0;
    }
}
