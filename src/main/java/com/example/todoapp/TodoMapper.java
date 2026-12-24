package com.example.todoapp;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface TodoMapper {

    List<Todo> search(@Param("keyword") String keyword,
                      @Param("category") String category,
                      @Param("order") String order,
                      @Param("from") LocalDate from,
                      @Param("to") LocalDate to,
                      @Param("includeCompleted") boolean includeCompleted);

    List<Todo> searchPage(@Param("keyword") String keyword,
                          @Param("category") String category,
                          @Param("order") String order,
                          @Param("includeCompleted") boolean includeCompleted,
                          @Param("trash") boolean trash,
                          @Param("offset") Long offset);

    long countForList(@Param("keyword") String keyword,
                      @Param("category") String category,
                      @Param("includeCompleted") boolean includeCompleted,
                      @Param("trash") boolean trash);

    Todo findById(Long id);

    void insert(Todo todo);

    void update(Todo todo);

    void deleteById(Long id);

    int restoreById(Long id);

    int togglePin(Long id);
}
