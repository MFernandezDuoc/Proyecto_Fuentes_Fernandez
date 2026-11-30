package com.panalbit.panalsuite.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/** Ticket persistido en MySQL. Lleva anidados sus comentarios, evidencias e historial. */
@Entity
@Table(name = "tickets")
public class TicketEntity {

    @Id
    private String id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private String priority;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private String branch;

    @Column(nullable = false)
    private String requesterName;

    @Column(nullable = false)
    private String resolverTeam;

    private String assignedTo;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private long createdAt;

    @Column(nullable = false)
    private long updatedAt;

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("createdAt ASC")
    private List<CommentEntity> comments = new ArrayList<>();

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("createdAt ASC")
    private List<EvidenceEntity> evidences = new ArrayList<>();

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("changedAt ASC")
    private List<ChangeEntryEntity> history = new ArrayList<>();

    public TicketEntity() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getBranch() { return branch; }
    public void setBranch(String branch) { this.branch = branch; }
    public String getRequesterName() { return requesterName; }
    public void setRequesterName(String requesterName) { this.requesterName = requesterName; }
    public String getResolverTeam() { return resolverTeam; }
    public void setResolverTeam(String resolverTeam) { this.resolverTeam = resolverTeam; }
    public String getAssignedTo() { return assignedTo; }
    public void setAssignedTo(String assignedTo) { this.assignedTo = assignedTo; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
    public List<CommentEntity> getComments() { return comments; }
    public void setComments(List<CommentEntity> comments) { this.comments = comments; }
    public List<EvidenceEntity> getEvidences() { return evidences; }
    public void setEvidences(List<EvidenceEntity> evidences) { this.evidences = evidences; }
    public List<ChangeEntryEntity> getHistory() { return history; }
    public void setHistory(List<ChangeEntryEntity> history) { this.history = history; }

    public void addComment(CommentEntity comment) {
        comment.setTicket(this);
        comments.add(comment);
    }

    public void addEvidence(EvidenceEntity evidence) {
        evidence.setTicket(this);
        evidences.add(evidence);
    }

    public void addHistory(ChangeEntryEntity entry) {
        entry.setTicket(this);
        history.add(entry);
    }
}
