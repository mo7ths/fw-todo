package com.example.todoapp.mcp;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.todoapp.TodoService;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TodoMcpCallTest {
    @LocalServerPort
    private int port;

    @MockitoBean
    private TodoService todoService;

    @Test
    void clientCanCallSummaryWithoutArguments() {
        var transport = HttpClientStreamableHttpTransport.builder("http://localhost:" + port)
                .endpoint("/mcp").build();
        try (var client = McpClient.sync(transport).build()) {
            client.initialize();
            assertTrue(client.listTools().tools().stream().anyMatch(tool -> tool.name().equals("summarize_week")));
            var result = client.callTool(new CallToolRequest("summarize_week", Map.of()));
            assertFalse(Boolean.TRUE.equals(result.isError()));
            assertTrue(result.toString().contains("total"));
        }
    }
}
