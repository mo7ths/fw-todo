package com.example.todoapp.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.modelcontextprotocol.server.McpSyncServer;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class TodoMcpRegistrationTest {
    @Autowired
    private McpSyncServer server;

    @Test
    void summaryIsRegisteredWithBothArgumentsOptional() {
        var tools = server.listTools();
        assertEquals(8, tools.size());
        var summary = tools.stream().filter(tool -> tool.name().equals("summarize_week"))
                .findFirst().orElseThrow();
        assertTrue(summary.description().contains("要約"));
        @SuppressWarnings("unchecked")
        var properties = (Map<String, Object>) summary.inputSchema().get("properties");
        assertTrue(properties.containsKey("from") && properties.containsKey("to"));
        Object required = summary.inputSchema().get("required");
        if (required instanceof List<?> names) {
            assertFalse(names.contains("from"));
            assertFalse(names.contains("to"));
        }
    }
}
