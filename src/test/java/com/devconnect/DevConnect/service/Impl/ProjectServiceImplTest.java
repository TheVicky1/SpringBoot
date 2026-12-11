package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceImplTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private SkillRepository skillRepository;

    @InjectMocks
    private ProjectServiceImpl projectService;

    private Developer owner;
    private Skill springSkill;
    private Project existingProject;

    @BeforeEach
    void setUp() {
        owner = new Developer("Vicky Patel", "vicky@devconnect.io", "+919876543210");
        owner.setDeveloperId(1L);

        springSkill = new Skill("Spring Boot", "Backend");
        springSkill.setId(2L);

        existingProject = new Project();
        existingProject.setProjectId(100L);
        existingProject.setProjectTitle("DevConnect");
        existingProject.setDescription("Initial description");
        existingProject.setOwner(owner);
        existingProject.setGithubUrl("https://github.com/TheVicky1/SpringBoot");
        existingProject.setTechStack(List.of(springSkill));
    }

    @Test
    void createProject_resolvesOwnerAndTechStack() {
        CreateProjectRequestDTO dto = new CreateProjectRequestDTO();
        dto.setProjectTitle("DevConnect");
        dto.setDescription("API Platform");
        dto.setOwnerId(1L);
        dto.setTechStackSkillIds(List.of(2L));

        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(projectRepository.existsByProjectTitleIgnoreCaseAndOwnerDeveloperId("DevConnect", 1L)).thenReturn(false);
        when(skillRepository.findByIdIn(any())).thenReturn(List.of(springSkill));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> {
            Project p = inv.getArgument(0);
            p.setProjectId(100L);
            return p;
        });

        ProjectResponseDTO response = projectService.createProject(dto);

        assertEquals(100L, response.getProjectId());
        assertEquals("Vicky Patel", response.getOwner().getName());
        assertEquals(List.of("Spring Boot"), response.getTechStack());
    }

    @Test
    void getProjectsByDeveloperId_unknownDeveloperThrowsNotFound() {
        when(developerRepository.existsById(999L)).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> projectService.getProjectsByDeveloperId(999L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void patchProject_keepsOmittedFieldsUnchanged() {
        PatchProjectRequestDTO patch = new PatchProjectRequestDTO();
        patch.setDescription("Patched description");

        when(projectRepository.findById(100L)).thenReturn(Optional.of(existingProject));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<ProjectResponseDTO> result = projectService.updateProject(100L, patch);

        assertTrue(result.isPresent());
        assertEquals("DevConnect", result.get().getProjectTitle());
        assertEquals("Patched description", result.get().getDescription());
        assertEquals(List.of("Spring Boot"), result.get().getTechStack());
    }

    @Test
    void replaceProject_replacesTechStackInsteadOfAppending() {
        Skill reactSkill = new Skill("React", "Frontend");
        reactSkill.setId(3L);

        UpdateProjectRequestDTO put = new UpdateProjectRequestDTO();
        put.setProjectTitle("DevConnect v2");
        put.setDescription("Replaced description");
        put.setOwnerId(1L);
        put.setTechStackSkillIds(List.of(3L));

        when(projectRepository.findById(100L)).thenReturn(Optional.of(existingProject));
        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(projectRepository.existsByProjectTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot("DevConnect v2", 1L, 100L))
                .thenReturn(false);
        when(skillRepository.findByIdIn(any())).thenReturn(List.of(reactSkill));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<ProjectResponseDTO> result = projectService.replaceProject(100L, put);

        assertTrue(result.isPresent());
        assertEquals("DevConnect v2", result.get().getProjectTitle());
        assertEquals(List.of("React"), result.get().getTechStack());
    }
}
