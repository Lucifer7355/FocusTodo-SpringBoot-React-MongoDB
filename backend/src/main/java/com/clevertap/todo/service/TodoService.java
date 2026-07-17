package com.clevertap.todo.service;

import com.clevertap.todo.dto.request.CreateTodoRequest;
import com.clevertap.todo.dto.request.TodoQueryParams;
import com.clevertap.todo.dto.request.UpdateTodoRequest;
import com.clevertap.todo.dto.response.PageResponse;
import com.clevertap.todo.dto.response.TodoResponse;

public interface TodoService {

    TodoResponse create(CreateTodoRequest request);

    TodoResponse getById(String id);

    PageResponse<TodoResponse> list(TodoQueryParams params);

    TodoResponse update(String id, UpdateTodoRequest request);

    void delete(String id);
}
