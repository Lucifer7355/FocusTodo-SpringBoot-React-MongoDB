package com.clevertap.todo.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.clevertap.todo.document.Priority;
import com.clevertap.todo.dto.request.CreateTodoRequest;
import com.clevertap.todo.dto.request.TodoQueryParams;
import com.clevertap.todo.dto.request.UpdateTodoRequest;
import com.clevertap.todo.dto.response.PageResponse;
import com.clevertap.todo.dto.response.TodoResponse;
import com.clevertap.todo.exception.GlobalExceptionHandler;
import com.clevertap.todo.exception.ResourceNotFoundException;
import com.clevertap.todo.service.TodoService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = TodoController.class)
@Import(GlobalExceptionHandler.class)
class TodoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TodoService todoService;

    @Test
    @DisplayName("POST /api/v1/todos creates todo")
    void create() throws Exception {
        CreateTodoRequest request = CreateTodoRequest.builder()
                .title("New Todo")
                .description("desc")
                .priority(Priority.HIGH)
                .build();

        when(todoService.create(any(CreateTodoRequest.class))).thenReturn(sampleResponse());

        mockMvc.perform(post("/api/v1/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.title", is("New Todo")))
                .andExpect(jsonPath("$.data.priority", is("HIGH")));
    }

    @Test
    @DisplayName("POST validates missing title")
    void create_validationError() throws Exception {
        String body = """
                {"description":"x","priority":"LOW"}
                """;

        mockMvc.perform(post("/api/v1/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("VALIDATION_ERROR")))
                .andExpect(jsonPath("$.fieldErrors", hasSize(org.hamcrest.Matchers.greaterThanOrEqualTo(1))));
    }

    @Test
    @DisplayName("GET /api/v1/todos returns paginated list")
    void list() throws Exception {
        when(todoService.list(any(TodoQueryParams.class)))
                .thenReturn(PageResponse.of(List.of(sampleResponse()), 1, 0, 10));

        mockMvc.perform(get("/api/v1/todos").param("completed", "false").param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total", is(1)))
                .andExpect(jsonPath("$.data.items", hasSize(1)))
                .andExpect(jsonPath("$.data.hasMore", is(false)));
    }

    @Test
    @DisplayName("GET /api/v1/todos/{id} returns 404 envelope")
    void getById_notFound() throws Exception {
        when(todoService.getById("missing"))
                .thenThrow(new ResourceNotFoundException("Todo", "id", "missing"));

        mockMvc.perform(get("/api/v1/todos/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.code", is("TODO_NOT_FOUND")));
    }

    @Test
    @DisplayName("PUT /api/v1/todos/{id} updates todo")
    void update() throws Exception {
        when(todoService.update(eq("id-1"), any(UpdateTodoRequest.class)))
                .thenReturn(sampleResponse());

        mockMvc.perform(put("/api/v1/todos/id-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id", is("id-1")));
    }

    @Test
    @DisplayName("DELETE /api/v1/todos/{id} returns 204")
    void deleteTodo() throws Exception {
        doNothing().when(todoService).delete("id-1");

        mockMvc.perform(delete("/api/v1/todos/id-1")).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("DELETE missing todo returns 404")
    void delete_notFound() throws Exception {
        doThrow(new ResourceNotFoundException("Todo", "id", "x")).when(todoService).delete("x");

        mockMvc.perform(delete("/api/v1/todos/x"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("TODO_NOT_FOUND")));
    }

    private TodoResponse sampleResponse() {
        Instant now = Instant.parse("2026-07-14T10:00:00Z");
        return TodoResponse.builder()
                .id("id-1")
                .title("New Todo")
                .description("desc")
                .completed(false)
                .priority(Priority.HIGH)
                .createdAt(now)
                .updatedAt(now)
                .version(0L)
                .build();
    }
}
