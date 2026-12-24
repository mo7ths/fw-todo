package com.example.todoapp.api;

import com.example.todoapp.Todo;
import com.example.todoapp.TodoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TodoApiController {
    private final TodoService todoService;

    public TodoApiController(TodoService todoService) {
        this.todoService = todoService;
    }

    @GetMapping("/api/todos")
    public List<TodoDto> list(
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "order", required = false) String order,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return todoService.search(keyword, category, order, from, to).stream()
                .map(TodoDto::from)
                .toList();
    }

    @GetMapping("/api/todos.csv")
    public ResponseEntity<byte[]> csv(
            @RequestParam(name = "keyword", defaultValue = "") String keyword,
            @RequestParam(name = "category", defaultValue = "") String category,
            @RequestParam(name = "order", defaultValue = "asc") String order,
            @RequestParam(name = "includeCompleted", defaultValue = "false") List<String> completedValues) {
        order = "desc".equals(order) ? "desc" : "asc";
        boolean includeCompleted = completedValues.contains("true");
        List<Todo> todos = todoService.searchForCsv(keyword, category, order, includeCompleted);
        StringBuilder csv = new StringBuilder("\uFEFF");
        appendCsvRow(csv, "印", "やること", "ジャンル", "優先度", "期限", "状態", "メモ");
        for (Todo todo : todos) {
            String priority = todo.getPriority() == null ? "" : switch (todo.getPriority()) {
                case 1 -> "★ 高";
                case 2 -> "中";
                default -> "低";
            };
            String status = Boolean.TRUE.equals(todo.getCompleted()) ? "完了" : "未完了";
            if (Boolean.TRUE.equals(todo.getCompleted()) && todo.getCompletedAt() != null) {
                status += "（" + todo.getCompletedAt().format(DateTimeFormatter.ISO_LOCAL_DATE) + "）";
            }
            appendCsvRow(csv, Boolean.TRUE.equals(todo.getPinned()) ? "あり" : "なし",
                    todo.getTitle(), todo.getCategory(), priority,
                    todo.getDueDate() == null ? "（入力なし）" : todo.getDueDate().toString(),
                    status, todo.getDetail());
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"todos.csv\"")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void appendCsvRow(StringBuilder csv, String... cells) {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) csv.append(',');
            String cell = cells[i] == null ? "" : cells[i];
            int pos = 0;
            while (pos < cell.length() && (Character.isWhitespace(cell.charAt(pos))
                    || Character.isSpaceChar(cell.charAt(pos)) || Character.isISOControl(cell.charAt(pos))
                    || cell.charAt(pos) == '\uFEFF')) pos++;
            if ((!cell.isEmpty() && Character.isISOControl(cell.charAt(0)))
                    || (pos < cell.length() && "=+-@＝＋－＠".indexOf(cell.charAt(pos)) >= 0)) {
                cell = "'" + cell;
            }
            csv.append('"').append(cell.replace("\"", "\"\"")).append('"');
        }
        csv.append("\r\n");
    }

    @GetMapping("/api/todos/{id}")
    public ResponseEntity<?> find(@PathVariable("id") Long id) {
        Todo todo = todoService.findById(id);
        if (todo == null) {
            return notFound(id);
        }
        return ResponseEntity.ok(TodoDto.from(todo));
    }

    @PostMapping("/api/todos")
    public ResponseEntity<?> create(@Valid @RequestBody TodoRequest input,
            BindingResult result, HttpServletRequest request) {
        if (result.hasErrors()) {
            return badRequest(result, request);
        }
        Todo todo = input.toTodo();
        todoService.create(todo);
        Todo created = todoService.findById(todo.getId());
        return ResponseEntity.created(URI.create("/api/todos/" + todo.getId()))
                .body(TodoDto.from(created));
    }

    @PutMapping("/api/todos/{id}")
    public ResponseEntity<?> update(@PathVariable("id") Long id, @Valid @RequestBody TodoRequest input,
            BindingResult result, HttpServletRequest request) {
        if (result.hasErrors()) {
            return badRequest(result, request);
        }
        if (todoService.findById(id) == null) {
            return notFound(id);
        }
        Todo todo = input.toTodo();
        todo.setId(id);
        todoService.update(todo);
        return ResponseEntity.ok(TodoDto.from(todoService.findById(id)));
    }

    @DeleteMapping("/api/todos/{id}")
    public ResponseEntity<?> delete(@PathVariable("id") Long id) {
        if (todoService.findById(id) == null) {
            return notFound(id);
        }
        todoService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<ProblemDetail> badRequest(BindingResult result, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "入力に誤りがあります");
        problem.setType(URI.create("about:blank"));
        problem.setInstance(URI.create(request.getRequestURI()));
        Map<String, String> messages = new LinkedHashMap<>();
        result.getFieldErrors().forEach(error -> messages.merge(error.getField(), error.getDefaultMessage(),
                (previous, current) -> "やることを入力してください".equals(current) ? current : previous));
        problem.setProperty("errors", messages.entrySet().stream()
                .map(entry -> Map.of("field", entry.getKey(), "message", entry.getValue()))
                .toList());
        return ResponseEntity.badRequest().body(problem);
    }

    private ResponseEntity<ProblemDetail> notFound(Long id) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND, "指定されたやることが見つかりません。");
        problem.setInstance(URI.create("/api/todos/" + id));
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }
}
