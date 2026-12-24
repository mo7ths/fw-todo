package com.example.todoapp.mcp;

import com.example.todoapp.Todo;
import com.example.todoapp.TodoService;
import com.example.todoapp.api.HolidayClient;
import com.example.todoapp.api.TodoDto;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class TodoTools {
    private final TodoService todoService;
    private final HolidayClient holidayClient;

    public TodoTools(TodoService todoService, HolidayClient holidayClient) {
        this.todoService = todoService;
        this.holidayClient = holidayClient;
    }

    @McpTool(name = "list_todos", description = "やることの一覧を返す（期間・ジャンルで絞れる）")
    public List<TodoDto> listTodos(
            @McpToolParam(required = false, description = "やることの名前") String keyword,
            @McpToolParam(required = false, description = "ジャンル") String category,
            @McpToolParam(required = false, description = "期限の開始日（yyyy-MM-dd）") String from,
            @McpToolParam(required = false, description = "期限の終了日（yyyy-MM-dd）") String to) {
        LocalDate fromDate = from == null ? null : LocalDate.parse(from);
        LocalDate toDate = to == null ? null : LocalDate.parse(to);
        return todoService.search(keyword, category, "asc", fromDate, toDate).stream()
                .map(TodoDto::from)
                .toList();
    }

    @McpTool(name = "summarize_week", description = "期限の期間に含まれるやることを数え、合計・ジャンル別の件数・未完了の期限切れ件数を要約する。省略した開始日または終了日は制限しない")
    public WeekSummary summarizeWeek(
            @McpToolParam(required = false, description = "期限の開始日（yyyy-MM-dd、省略可）") String from,
            @McpToolParam(required = false, description = "期限の終了日（yyyy-MM-dd、省略可）") String to) {
        LocalDate fromDate = from == null ? null : LocalDate.parse(from);
        LocalDate toDate = to == null ? null : LocalDate.parse(to);
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("開始日は終了日以前にしてください");
        }
        List<Todo> todos = todoService.search(null, null, "asc", fromDate, toDate);
        Map<String, Long> byCategory = todos.stream().collect(Collectors.groupingBy(
                Todo::getCategory, TreeMap::new, Collectors.counting()));
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Tokyo"));
        long overdue = todos.stream().filter(todo -> todo.getDueDate() != null
                && todo.getDueDate().isBefore(today) && !Boolean.TRUE.equals(todo.getCompleted())).count();
        return new WeekSummary(todos.size(), byCategory, overdue);
    }

    public record WeekSummary(long total, Map<String, Long> byCategory, long overdue) {}

    @McpTool(name = "get_todo", description = "やることを1件返す")
    public TodoDto getTodo(@McpToolParam(required = true, description = "やることのID") Long id) {
        Todo todo = todoService.findById(id);
        return todo == null ? null : TodoDto.from(todo);
    }

    @McpTool(name = "add_todo", description = "やることを1件足す")
    public TodoDto addTodo(
            @McpToolParam(required = true, description = "やることの名前") String title,
            @McpToolParam(required = true, description = "ジャンル") String category,
            @McpToolParam(required = true, description = "優先度（1:高、2:中、3:低）") Integer priority,
            @McpToolParam(required = false, description = "メモ") String detail,
            @McpToolParam(required = false, description = "期限（yyyy-MM-dd）") String dueDate) {
        validateTitle(title);
        validateCategory(category);
        validatePriority(priority);
        validateDetail(detail);
        Todo todo = new Todo();
        todo.setTitle(title);
        todo.setCategory(category);
        todo.setPriority(priority);
        todo.setDetail(detail);
        todo.setDueDate(dueDate == null ? null : LocalDate.parse(dueDate));
        todo.setCompleted(false);
        todoService.create(todo);
        return TodoDto.from(todoService.findById(todo.getId()));
    }

    @McpTool(name = "update_todo", description = "やることを1件直す（期限を変えるのもこれ）")
    public TodoDto updateTodo(
            @McpToolParam(required = true, description = "やることのID") Long id,
            @McpToolParam(required = false, description = "やることの名前") String title,
            @McpToolParam(required = false, description = "ジャンル") String category,
            @McpToolParam(required = false, description = "優先度（1:高、2:中、3:低）") Integer priority,
            @McpToolParam(required = false, description = "メモ") String detail,
            @McpToolParam(required = false, description = "期限（yyyy-MM-dd）") String dueDate) {
        Todo todo = requireTodo(id);
        if (title != null) { validateTitle(title); todo.setTitle(title); }
        if (category != null) { validateCategory(category); todo.setCategory(category); }
        if (priority != null) { validatePriority(priority); todo.setPriority(priority); }
        if (detail != null) { validateDetail(detail); todo.setDetail(detail); }
        if (dueDate != null) { todo.setDueDate(LocalDate.parse(dueDate)); }
        todoService.update(todo);
        return TodoDto.from(todoService.findById(id));
    }

    @McpTool(name = "complete_todo", description = "やることを完了にする")
    public TodoDto completeTodo(@McpToolParam(required = true, description = "やることのID") Long id) {
        Todo todo = requireTodo(id);
        todo.setCompleted(true);
        todoService.update(todo);
        return TodoDto.from(todoService.findById(id));
    }

    @McpTool(name = "delete_todo", description = "やることを1件消す")
    public void deleteTodo(@McpToolParam(required = true, description = "やることのID") Long id) {
        requireTodo(id);
        todoService.delete(id);
    }

    @McpTool(name = "find_free_days", description = "期間の中で、期限のやることが無く、土日でも祝日でもない「空いている日」を返す。やることの期限を動かす先を決めるのに使う")
    public List<LocalDate> findFreeDays(
            @McpToolParam(required = true, description = "開始日（yyyy-MM-dd）") String from,
            @McpToolParam(required = true, description = "終了日（yyyy-MM-dd）") String to) {
        LocalDate fromDate = LocalDate.parse(from);
        LocalDate toDate = LocalDate.parse(to);
        if (fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("開始日は終了日以前にしてください");
        }
        Set<LocalDate> busyDays = todoService.search(null, null, "asc", fromDate, toDate).stream()
                .map(Todo::getDueDate)
                .filter(date -> date != null)
                .collect(Collectors.toSet());
        var holidays = holidayClient.fetchHolidays().holidays();
        List<LocalDate> freeDays = new ArrayList<>();
        for (LocalDate date = fromDate; ; date = date.plusDays(1)) {
            if (!busyDays.contains(date)
                    && date.getDayOfWeek() != DayOfWeek.SATURDAY
                    && date.getDayOfWeek() != DayOfWeek.SUNDAY
                    && !holidays.containsKey(date.toString())) {
                freeDays.add(date);
            }
            if (date.equals(toDate)) break;
        }
        return freeDays;
    }

    private Todo requireTodo(Long id) {
        Todo todo = todoService.findById(id);
        if (todo == null) throw new IllegalArgumentException("やることが見つかりません: " + id);
        return todo;
    }

    private void validateTitle(String title) {
        if (title == null || title.isBlank() || title.length() > 255)
            throw new IllegalArgumentException("やることの名前は1〜255文字で入力してください");
    }

    private void validateCategory(String category) {
        if (category == null || !Set.of("デザイン", "マーケティング", "プログラミング", "資格", "就職活動").contains(category))
            throw new IllegalArgumentException("ジャンルは指定された5種類から選んでください");
    }

    private void validatePriority(Integer priority) {
        if (priority == null || priority < 1 || priority > 3)
            throw new IllegalArgumentException("優先度は1〜3で入力してください");
    }

    private void validateDetail(String detail) {
        if (detail != null && detail.length() > 255)
            throw new IllegalArgumentException("メモは255文字以内で入力してください");
    }
}
