package com.panalbit.panalsuite.web;

import com.panalbit.panalsuite.service.PanalService;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Endpoints REST del microservicio.
 *
 * Base URL: http://localhost:8080/api
 * Todas las respuestas usan el sobre {success, data|message}.
 */
@RestController
@CrossOrigin(origins = "*")
public class ApiController {

    private final PanalService service;

    public ApiController(PanalService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return service.health();
    }

    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestParam String username,
                                     @RequestParam String password) {
        return service.login(username, password);
    }

    @GetMapping("/tickets")
    public Map<String, Object> fetchTickets() {
        return service.fetchTickets();
    }

    @PostMapping("/tickets")
    public Map<String, Object> createTicket(@RequestParam String requesterName,
                                            @RequestParam String title,
                                            @RequestParam String type,
                                            @RequestParam String category,
                                            @RequestParam String priority,
                                            @RequestParam String branch,
                                            @RequestParam String description) {
        return service.createTicket(requesterName, title, type, category, priority, branch, description);
    }

    @PostMapping("/tickets/{ticketId}/status")
    public Map<String, Object> updateStatus(@PathVariable String ticketId,
                                            @RequestParam String status,
                                            @RequestParam String changedBy) {
        return service.updateTicketStatus(ticketId, status, changedBy);
    }

    @PostMapping("/tickets/{ticketId}/comments")
    public Map<String, Object> addComment(@PathVariable String ticketId,
                                          @RequestParam String authorName,
                                          @RequestParam String content) {
        return service.addComment(ticketId, authorName, content);
    }

    @PostMapping("/tickets/{ticketId}/evidences")
    public Map<String, Object> addEvidence(@PathVariable String ticketId,
                                           @RequestParam String description,
                                           @RequestParam(required = false) String location) {
        return service.addEvidence(ticketId, description, location);
    }

    @GetMapping("/users")
    public Map<String, Object> fetchUsers() {
        return service.fetchUsers();
    }

    @PostMapping("/users")
    public Map<String, Object> createUser(@RequestParam String fullName,
                                          @RequestParam String username,
                                          @RequestParam String email,
                                          @RequestParam String role) {
        return service.createUser(fullName, username, email, role);
    }

    @PostMapping("/users/{userId}/active")
    public Map<String, Object> setUserActive(@PathVariable String userId,
                                             @RequestParam boolean isActive) {
        return service.setUserActive(userId, isActive);
    }

    @ExceptionHandler(ApiException.class)
    public Map<String, Object> handleApiException(ApiException exception) {
        return ApiResponses.failure(exception.getMessage());
    }
}
