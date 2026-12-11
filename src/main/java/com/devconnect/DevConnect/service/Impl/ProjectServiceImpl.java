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
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            SkillRepository skillRepository) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll().stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProjectResponseDTO> getProjectById(Long id) {
        return projectRepository.findById(id)
                .map(ProjectResponseDTO::from);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        return projectRepository.findBySkillName(skill.trim()).stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Developer not found with id: " + developerId
            );
        }
        return projectRepository.findByDeveloperId(developerId).stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO dto) {
        Developer owner = resolveOwner(dto.getOwnerId());

        if (projectRepository.existsByProjectTitleIgnoreCaseAndOwnerDeveloperId(
                dto.getProjectTitle(), owner.getDeveloperId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A project with this title already exists for the specified owner"
            );
        }

        Project project = new Project();
        project.setProjectTitle(dto.getProjectTitle());
        project.setDescription(dto.getDescription());
        project.setOwner(owner);
        project.setGithubUrl(dto.getGithubUrl());
        project.setTechStack(resolveSkills(dto.getTechStackSkillIds()));

        Project saved = projectRepository.save(project);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public Optional<ProjectResponseDTO> replaceProject(Long id, UpdateProjectRequestDTO dto) {
        Optional<Project> existingOpt = projectRepository.findById(id);
        if (existingOpt.isEmpty()) {
            return Optional.empty();
        }

        Developer owner = resolveOwner(dto.getOwnerId());

        if (projectRepository.existsByProjectTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(
                dto.getProjectTitle(), owner.getDeveloperId(), id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another project with this title already exists for the specified owner"
            );
        }

        Project existing = existingOpt.get();
        existing.setProjectTitle(dto.getProjectTitle());
        existing.setDescription(dto.getDescription());
        existing.setOwner(owner);
        existing.setGithubUrl(dto.getGithubUrl());
        existing.setTechStack(resolveSkills(dto.getTechStackSkillIds()));

        Project saved = projectRepository.save(existing);
        return Optional.of(ProjectResponseDTO.from(saved));
    }

    @Override
    @Transactional
    public Optional<ProjectResponseDTO> updateProject(Long id, PatchProjectRequestDTO dto) {
        Optional<Project> existingOpt = projectRepository.findById(id);
        if (existingOpt.isEmpty()) {
            return Optional.empty();
        }

        Project existing = existingOpt.get();

        Developer targetOwner = dto.getOwnerId() != null
                ? resolveOwner(dto.getOwnerId())
                : existing.getOwner();
        String targetTitle = dto.getProjectTitle() != null
                ? dto.getProjectTitle()
                : existing.getProjectTitle();

        if ((dto.getProjectTitle() != null || dto.getOwnerId() != null)
                && projectRepository.existsByProjectTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(
                        targetTitle, targetOwner.getDeveloperId(), id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another project with this title already exists for the specified owner"
            );
        }

        if (dto.getProjectTitle() != null) {
            existing.setProjectTitle(dto.getProjectTitle());
        }
        if (dto.getDescription() != null) {
            existing.setDescription(dto.getDescription());
        }
        if (dto.getOwnerId() != null) {
            existing.setOwner(targetOwner);
        }
        if (dto.getGithubUrl() != null) {
            existing.setGithubUrl(dto.getGithubUrl());
        }
        if (dto.getTechStackSkillIds() != null) {
            existing.setTechStack(resolveSkills(dto.getTechStackSkillIds()));
        }

        Project saved = projectRepository.save(existing);
        return Optional.of(ProjectResponseDTO.from(saved));
    }

    private Developer resolveOwner(Long ownerId) {
        return developerRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Owner developer not found with id: " + ownerId
                ));
    }

    private List<Skill> resolveSkills(List<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return new ArrayList<>();
        }
        if (skillIds.stream().anyMatch(Objects::isNull)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Skill IDs must not contain null values"
            );
        }
        Set<Long> uniqueIds = new LinkedHashSet<>(skillIds);
        List<Skill> skills = skillRepository.findByIdIn(uniqueIds);
        if (skills.size() != uniqueIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "One or more requested skill IDs were not found"
            );
        }
        return skills;
    }
}
