package com.clevertap.todo.controller;

import com.clevertap.todo.document.Priority;
import com.clevertap.todo.dto.request.CreateTodoRequest;
import com.clevertap.todo.dto.request.TodoQueryParams;
import com.clevertap.todo.dto.request.UpdateTodoRequest;
import com.clevertap.todo.dto.response.ApiResponse;
import com.clevertap.todo.dto.response.ErrorResponse;
import com.clevertap.todo.dto.response.PageResponse;
import com.clevertap.todo.dto.response.TodoResponse;
import com.clevertap.todo.service.TodoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/todos")
@RequiredArgsConstructor
@Validated
@Tag(name = "Todos", description = "Todo CRUD with search, filter, and offset pagination")
public class TodoController {

    private final TodoService todoService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a todo")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "201",
                    description = "Todo created"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Validation error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ApiResponse<TodoResponse>> create(
            @Valid @RequestBody CreateTodoRequest request) {
        TodoResponse created = todoService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Todo created successfully"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a todo by id")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ApiResponse<TodoResponse> getById(
            @Parameter(description = "Todo id") @PathVariable String id) {
        return ApiResponse.ok(todoService.getById(id));
    }

    @GetMapping
    @Operation(summary = "List todos with optional search, filter, sort, and offset pagination")
    public ApiResponse<PageResponse<TodoResponse>> list(
            @Parameter(description = "Title search (substring, case-insensitive)")
                    @RequestParam(required = false)
                    String search,
            @Parameter(description = "Filter by completed") @RequestParam(required = false) Boolean completed,
            @Parameter(description = "Filter by priority") @RequestParam(required = false) Priority priority,
            @Parameter(description = "Collaboration room id (omit for personal list)")
                    @RequestParam(required = false)
                    String collaborationId,
            @Parameter(description = "Records to skip")
                    @RequestParam(defaultValue = "0")
                    @Min(0)
                    int offset,
            @Parameter(description = "Page size (1-100)")
                    @RequestParam(defaultValue = "10")
                    @Min(1)
                    @Max(100)
                    int limit,
            @Parameter(description = "Sort field: createdAt | updatedAt")
                    @RequestParam(defaultValue = "createdAt")
                    String sortBy,
            @Parameter(description = "Sort direction: asc | desc")
                    @RequestParam(defaultValue = "desc")
                    String sortDir) {
        TodoQueryParams params = TodoQueryParams.builder()
                .search(search)
                .completed(completed)
                .priority(priority)
                .collaborationId(collaborationId)
                .offset(offset)
                .limit(limit)
                .sortBy(sortBy)
                .sortDir(sortDir)
                .build();
        return ApiResponse.ok(todoService.list(params), "Todos fetched successfully");
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a todo (partial fields allowed; nulls ignored). Idempotent for identical payloads.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Concurrent update conflict")
    })
    public ApiResponse<TodoResponse> update(
            @PathVariable String id, @Valid @RequestBody UpdateTodoRequest request) {
        return ApiResponse.ok(todoService.update(id, request), "Todo updated successfully");
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a todo")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "204", description = "Deleted"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not found")
    })
    public ResponseEntity<Void> delete(@PathVariable String id) {
        todoService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
