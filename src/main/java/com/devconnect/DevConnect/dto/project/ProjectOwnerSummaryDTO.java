package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.Developer;

/**
 * Bounded summary DTO for a project's owner, preventing nested entity graph recursion.
 */
public class ProjectOwnerSummaryDTO {

    private Long developerId;
    private String name;
    private String email;

    public ProjectOwnerSummaryDTO() {}

    public static ProjectOwnerSummaryDTO from(Developer owner) {
        if (owner == null) {
            return null;
        }
        ProjectOwnerSummaryDTO dto = new ProjectOwnerSummaryDTO();
        dto.developerId = owner.getDeveloperId();
        dto.name = owner.getName();
        dto.email = owner.getEmail();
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

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
