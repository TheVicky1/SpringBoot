package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;

import java.time.LocalDateTime;

/**
 * Bounded summary DTO for a project member entry.
 */
public class ProjectMemberSummaryDTO {

    private Long developerId;
    private String name;
    private ProjectMemberRole role;
    private LocalDateTime joinedAt;

    public ProjectMemberSummaryDTO() {}

    public static ProjectMemberSummaryDTO from(ProjectMember member) {
        if (member == null) {
            return null;
        }
        ProjectMemberSummaryDTO dto = new ProjectMemberSummaryDTO();
        if (member.getDeveloper() != null) {
            dto.developerId = member.getDeveloper().getDeveloperId();
            dto.name = member.getDeveloper().getName();
        }
        dto.role = member.getRole();
        dto.joinedAt = member.getJoinedAt();
        return dto;
    }

    public Long getDeveloperId() {
        return developerId;
    }

    public void setDeveloperId(Long developerId) {
        this.developerId = developerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ProjectMemberRole getRole() {
        return role;
    }

    public void setRole(ProjectMemberRole role) {
        this.role = role;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(LocalDateTime joinedAt) {
        this.joinedAt = joinedAt;
    }
}
