package com.clevertap.todo.collaboration;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.clevertap.todo.collaboration.controller.CollaborationController;
import com.clevertap.todo.collaboration.dto.CollaborationResponse;
import com.clevertap.todo.collaboration.dto.CreateCollaborationRequest;
import com.clevertap.todo.collaboration.service.CollaborationService;
import com.clevertap.todo.exception.GlobalExceptionHandler;
import com.clevertap.todo.exception.ResourceNotFoundException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = CollaborationController.class)
@Import(GlobalExceptionHandler.class)
class CollaborationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CollaborationService collaborationService;

    @Test
    @DisplayName("POST /api/v1/collaborations creates a room")
    void create() throws Exception {
        when(collaborationService.create(any(CreateCollaborationRequest.class)))
                .thenReturn(CollaborationResponse.builder()
                        .collaborationId("room-1")
                        .sharePath("/collab/room-1")
                        .createdAt(Instant.parse("2026-07-14T10:00:00Z"))
                        .seededTodoCount(2)
                        .onlineCount(0)
                        .onlineCollaborators(Set.of())
                        .build());

        mockMvc.perform(post("/api/v1/collaborations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seedFromPersonal\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.collaborationId", is("room-1")))
                .andExpect(jsonPath("$.data.sharePath", is("/collab/room-1")));
    }

    @Test
    @DisplayName("GET /api/v1/collaborations/{id} returns 404 when missing")
    void get_notFound() throws Exception {
        when(collaborationService.get("missing"))
                .thenThrow(new ResourceNotFoundException("Collaboration", "collaborationId", "missing"));

        mockMvc.perform(get("/api/v1/collaborations/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("COLLABORATION_NOT_FOUND")));
    }

    @Test
    @DisplayName("GET /api/v1/collaborations?ownerId= lists rooms")
    void listByOwner() throws Exception {
        when(collaborationService.listByOwner("ankit"))
                .thenReturn(List.of(CollaborationResponse.builder()
                        .collaborationId("room-1")
                        .sharePath("/collab/room-1")
                        .ownerId("ankit")
                        .todoCount(3)
                        .onlineCount(0)
                        .onlineCollaborators(Set.of())
                        .build()));

        mockMvc.perform(get("/api/v1/collaborations").param("ownerId", "ankit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data[0].collaborationId", is("room-1")))
                .andExpect(jsonPath("$.data[0].todoCount", is(3)));
    }

    @Test
    @DisplayName("DELETE /api/v1/collaborations/{id} returns 204")
    void delete_ok() throws Exception {
        doNothing().when(collaborationService).delete("room-1");

        mockMvc.perform(delete("/api/v1/collaborations/room-1")).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("DELETE /api/v1/collaborations/{id} returns 404 when missing")
    void delete_notFound() throws Exception {
        doThrow(new ResourceNotFoundException("Collaboration", "collaborationId", "missing"))
                .when(collaborationService)
                .delete("missing");

        mockMvc.perform(delete("/api/v1/collaborations/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("COLLABORATION_NOT_FOUND")));
    }
}
