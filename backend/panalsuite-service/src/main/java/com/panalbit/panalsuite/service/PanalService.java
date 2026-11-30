package com.panalbit.panalsuite.service;

import com.panalbit.panalsuite.model.AppUser;
import com.panalbit.panalsuite.model.ChangeEntryEntity;
import com.panalbit.panalsuite.model.CommentEntity;
import com.panalbit.panalsuite.model.EvidenceEntity;
import com.panalbit.panalsuite.model.TicketEntity;
import com.panalbit.panalsuite.repository.AppUserRepository;
import com.panalbit.panalsuite.repository.TicketRepository;
import com.panalbit.panalsuite.web.ApiException;
import com.panalbit.panalsuite.web.ApiResponses;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Logica de negocio del microservicio.
 *
 * Convierte las entidades JPA al mismo JSON que ya entiende la app Kotlin,
 * de modo que el frente no tenga que cambiar su capa de mapeo.
 */
@Service
@Transactional
public class PanalService {

    public static final String DEMO_PASSWORD = "1234";

    private static final Map<String, String> STATUS_LABELS = Map.of(
            "OPEN", "Abierto",
            "IN_PROGRESS", "En progreso",
            "PENDING", "Pendiente",
            "RESOLVED", "Resuelto",
            "CLOSED", "Cerrado",
            "CANCELLED", "Cancelado"
    );

    private final AppUserRepository userRepository;
    private final TicketRepository ticketRepository;

    public PanalService(AppUserRepository userRepository, TicketRepository ticketRepository) {
        this.userRepository = userRepository;
        this.ticketRepository = ticketRepository;
    }

    public Map<String, Object> login(String username, String password) {
        AppUser user = userRepository.findByUsernameIgnoreCase(username.trim())
                .orElseThrow(() -> new ApiException("No existe un usuario con ese nombre"));

        if (!DEMO_PASSWORD.equals(password)) {
            throw new ApiException("La contraseña no es correcta");
        }
        if (!user.isActive()) {
            throw new ApiException("El usuario está desactivado, contacta al administrador");
        }

        Map<String, Object> data = userJson(user);
        data.put("token", "backend-token-" + user.getId());
        return ApiResponses.success(data);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> fetchTickets() {
        List<Map<String, Object>> data = ticketRepository.findAll().stream()
                .sorted(Comparator.comparingLong(TicketEntity::getUpdatedAt).reversed())
                .map(this::ticketJson)
                .toList();
        return ApiResponses.success(data);
    }

    public Map<String, Object> createTicket(String requesterName, String title, String type, String category,
                                            String priority, String branch, String description) {
        if (title == null || title.isBlank()) {
            throw new ApiException("El título es obligatorio");
        }
        if (requesterName == null || requesterName.isBlank()) {
            throw new ApiException("El solicitante es obligatorio");
        }

        long now = System.currentTimeMillis();
        TicketEntity ticket = new TicketEntity();
        ticket.setId(nextTicketId());
        ticket.setTitle(title.trim());
        ticket.setType(type);
        ticket.setCategory(category);
        ticket.setPriority(priority);
        ticket.setStatus("OPEN");
        ticket.setBranch(branch);
        ticket.setRequesterName(requesterName.trim());
        ticket.setResolverTeam("Mesa de Ayuda");
        ticket.setAssignedTo(null);
        ticket.setDescription(description == null ? "" : description.trim());
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        ticket.addHistory(new ChangeEntryEntity(nextId("H"), "Estado", "-",
                STATUS_LABELS.get("OPEN"), requesterName.trim(), now));

        return ApiResponses.success(ticketJson(ticketRepository.save(ticket)));
    }

    public Map<String, Object> updateTicketStatus(String ticketId, String status, String changedBy) {
        TicketEntity ticket = findTicket(ticketId);
        String oldStatus = ticket.getStatus();

        long now = System.currentTimeMillis();
        ticket.setStatus(status);
        ticket.setUpdatedAt(now);
        ticket.addHistory(new ChangeEntryEntity(nextId("H"), "Estado",
                STATUS_LABELS.getOrDefault(oldStatus, oldStatus),
                STATUS_LABELS.getOrDefault(status, status),
                changedBy, now));

        return ApiResponses.success(ticketJson(ticketRepository.save(ticket)));
    }

    public Map<String, Object> addComment(String ticketId, String authorName, String content) {
        TicketEntity ticket = findTicket(ticketId);
        long now = System.currentTimeMillis();

        CommentEntity comment = new CommentEntity(nextId("K"), authorName,
                content == null ? "" : content.trim(), now);
        ticket.addComment(comment);
        ticket.setUpdatedAt(now);

        ticketRepository.save(ticket);
        return ApiResponses.success(commentJson(comment));
    }

    public Map<String, Object> addEvidence(String ticketId, String description, String location) {
        TicketEntity ticket = findTicket(ticketId);
        long now = System.currentTimeMillis();

        EvidenceEntity evidence = new EvidenceEntity(nextId("E"),
                description == null ? "" : description.trim(), location, now);
        ticket.addEvidence(evidence);
        ticket.setUpdatedAt(now);

        ticketRepository.save(ticket);
        return ApiResponses.success(evidenceJson(evidence));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> fetchUsers() {
        List<Map<String, Object>> data = userRepository.findAll().stream()
                .map(this::userJson)
                .toList();
        return ApiResponses.success(data);
    }

    public Map<String, Object> createUser(String fullName, String username, String email, String role) {
        if (username == null || username.isBlank()) {
            throw new ApiException("El nombre de acceso es obligatorio");
        }
        String normalized = username.trim().toLowerCase();
        if (userRepository.existsByUsernameIgnoreCase(normalized)) {
            throw new ApiException("Ya existe un usuario con ese nombre de acceso");
        }

        AppUser user = new AppUser(nextUserId(), normalized,
                fullName == null ? "" : fullName.trim(),
                email == null ? "" : email.trim().toLowerCase(),
                role, true, DEMO_PASSWORD);

        return ApiResponses.success(userJson(userRepository.save(user)));
    }

    public Map<String, Object> setUserActive(String userId, boolean active) {
        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException("El usuario ya no existe"));
        user.setActive(active);
        return ApiResponses.success(userJson(userRepository.save(user)));
    }

    public Map<String, Object> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("tickets", ticketRepository.count());
        data.put("users", userRepository.count());
        return ApiResponses.success(data);
    }

    private TicketEntity findTicket(String ticketId) {
        return ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ApiException("El ticket " + ticketId + " ya no existe"));
    }

    private String nextTicketId() {
        int highest = ticketRepository.findAll().stream()
                .map(TicketEntity::getId)
                .map(id -> id == null ? "" : id.replace("C-", ""))
                .mapToInt(value -> {
                    try {
                        return Integer.parseInt(value);
                    } catch (NumberFormatException e) {
                        return 1000;
                    }
                })
                .max()
                .orElse(1000);
        return "C-" + (highest + 1);
    }

    private String nextUserId() {
        int highest = userRepository.findAll().stream()
                .map(AppUser::getId)
                .map(id -> id == null ? "" : id.replace("U-", ""))
                .mapToInt(value -> {
                    try {
                        return Integer.parseInt(value);
                    } catch (NumberFormatException e) {
                        return 10;
                    }
                })
                .max()
                .orElse(10);
        return "U-" + (highest + 1);
    }

    private String nextId(String prefix) {
        return prefix + "-" + Math.abs(UUID.randomUUID().hashCode());
    }

    private Map<String, Object> userJson(AppUser user) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", user.getId());
        json.put("username", user.getUsername());
        json.put("fullName", user.getFullName());
        json.put("email", user.getEmail());
        json.put("role", user.getRole());
        json.put("isActive", user.isActive());
        return json;
    }

    private Map<String, Object> ticketJson(TicketEntity ticket) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", ticket.getId());
        json.put("title", ticket.getTitle());
        json.put("type", ticket.getType());
        json.put("category", ticket.getCategory());
        json.put("priority", ticket.getPriority());
        json.put("status", ticket.getStatus());
        json.put("branch", ticket.getBranch());
        json.put("requesterName", ticket.getRequesterName());
        json.put("resolverTeam", ticket.getResolverTeam());
        json.put("assignedTo", ticket.getAssignedTo());
        json.put("description", ticket.getDescription());
        json.put("createdAt", ticket.getCreatedAt());
        json.put("updatedAt", ticket.getUpdatedAt());

        List<Map<String, Object>> comments = new ArrayList<>();
        for (CommentEntity item : ticket.getComments()) {
            comments.add(commentJson(item));
        }
        json.put("comments", comments);

        List<Map<String, Object>> evidences = new ArrayList<>();
        for (EvidenceEntity item : ticket.getEvidences()) {
            evidences.add(evidenceJson(item));
        }
        json.put("evidences", evidences);

        List<Map<String, Object>> history = new ArrayList<>();
        for (ChangeEntryEntity item : ticket.getHistory()) {
            history.add(changeJson(item));
        }
        json.put("history", history);

        return json;
    }

    private Map<String, Object> commentJson(CommentEntity comment) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", comment.getId());
        json.put("authorName", comment.getAuthorName());
        json.put("content", comment.getContent());
        json.put("createdAt", comment.getCreatedAt());
        return json;
    }

    private Map<String, Object> evidenceJson(EvidenceEntity evidence) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", evidence.getId());
        json.put("description", evidence.getDescription());
        json.put("location", evidence.getLocation());
        json.put("createdAt", evidence.getCreatedAt());
        return json;
    }

    private Map<String, Object> changeJson(ChangeEntryEntity entry) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", entry.getId());
        json.put("field", entry.getField());
        json.put("oldValue", entry.getOldValue());
        json.put("newValue", entry.getNewValue());
        json.put("changedBy", entry.getChangedBy());
        json.put("changedAt", entry.getChangedAt());
        return json;
    }
}
