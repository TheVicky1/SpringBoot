package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillRepository skillRepository) {
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll().stream()
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DeveloperResponseDTO> getDeveloperById(Long developerId) {
        return developerRepository.findById(developerId)
                .map(DeveloperResponseDTO::from);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        return developerRepository.getDeveloperBySkill(skill.trim()).stream()
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DeveloperResponseDTO createDeveloper(CreateDeveloperRequestDTO dto) {
        if (developerRepository.existsByEmailOrPhoneNumber(dto.getEmail(), dto.getPhoneNumber())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Developer with the given email or phone number already exists"
            );
        }

        Developer newDeveloper = new Developer();
        newDeveloper.setName(dto.getName());
        newDeveloper.setEmail(dto.getEmail());
        newDeveloper.setPhoneNumber(dto.getPhoneNumber());
        newDeveloper.setBio(dto.getBio());
        newDeveloper.setLinkedInURL(dto.getLinkedInUrl());
        newDeveloper.setGitHubURL(dto.getGithubUrl());
        newDeveloper.setYearsOfExperience(dto.getYearsOfExperience());
        newDeveloper.setSkills(resolveSkills(dto.getSkillIds()));

        Developer savedDeveloper = developerRepository.save(newDeveloper);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public Optional<DeveloperResponseDTO> replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO dto) {
        Optional<Developer> existingOpt = developerRepository.findById(developerId);
        if (existingOpt.isEmpty()) {
            return Optional.empty();
        }

        if (developerRepository.existsByEmailAndDeveloperIdNot(dto.getEmail(), developerId)
                || developerRepository.existsByPhoneNumberAndDeveloperIdNot(dto.getPhoneNumber(), developerId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another developer already uses the given email or phone number"
            );
        }

        Developer existing = existingOpt.get();
        existing.setName(dto.getName());
        existing.setEmail(dto.getEmail());
        existing.setPhoneNumber(dto.getPhoneNumber());
        existing.setBio(dto.getBio());
        existing.setLinkedInURL(dto.getLinkedInUrl());
        existing.setGitHubURL(dto.getGithubUrl());
        existing.setYearsOfExperience(dto.getYearsOfExperience());
        existing.setSkills(resolveSkills(dto.getSkillIds()));
        existing.setUpdatedAt(LocalDateTime.now());

        Developer saved = developerRepository.save(existing);
        return Optional.of(DeveloperResponseDTO.from(saved));
    }

    @Override
    @Transactional
    public Optional<DeveloperResponseDTO> updateDeveloper(Long developerId, PatchDeveloperRequestDTO dto) {
        Optional<Developer> existingOpt = developerRepository.findById(developerId);
        if (existingOpt.isEmpty()) {
            return Optional.empty();
        }

        Developer existing = existingOpt.get();

        if (dto.getEmail() != null
                && developerRepository.existsByEmailAndDeveloperIdNot(dto.getEmail(), developerId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another developer already uses the given email"
            );
        }
        if (dto.getPhoneNumber() != null
                && developerRepository.existsByPhoneNumberAndDeveloperIdNot(dto.getPhoneNumber(), developerId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another developer already uses the given phone number"
            );
        }

        if (dto.getName() != null) {
            existing.setName(dto.getName());
        }
        if (dto.getEmail() != null) {
            existing.setEmail(dto.getEmail());
        }
        if (dto.getPhoneNumber() != null) {
            existing.setPhoneNumber(dto.getPhoneNumber());
        }
        if (dto.getBio() != null) {
            existing.setBio(dto.getBio());
        }
        if (dto.getLinkedInUrl() != null) {
            existing.setLinkedInURL(dto.getLinkedInUrl());
        }
        if (dto.getGithubUrl() != null) {
            existing.setGitHubURL(dto.getGithubUrl());
        }
        if (dto.getYearsOfExperience() != null) {
            existing.setYearsOfExperience(dto.getYearsOfExperience());
        }
        if (dto.getSkillIds() != null) {
            existing.setSkills(resolveSkills(dto.getSkillIds()));
        }
        existing.setUpdatedAt(LocalDateTime.now());

        Developer saved = developerRepository.save(existing);
        return Optional.of(DeveloperResponseDTO.from(saved));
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
