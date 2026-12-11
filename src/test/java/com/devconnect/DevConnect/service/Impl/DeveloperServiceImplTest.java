package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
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
class DeveloperServiceImplTest {

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private SkillRepository skillRepository;

    @InjectMocks
    private DeveloperServiceImpl developerService;

    private Developer existingDeveloper;
    private Skill javaSkill;

    @BeforeEach
    void setUp() {
        javaSkill = new Skill("Java", "Backend");
        javaSkill.setId(1L);

        existingDeveloper = new Developer("Vicky Patel", "vicky@devconnect.io", "+919876543210");
        existingDeveloper.setDeveloperId(1L);
        existingDeveloper.setBio("Original bio");
        existingDeveloper.setYearsOfExperience(2.0);
        existingDeveloper.setGitHubURL("https://github.com/TheVicky1");
        existingDeveloper.setLinkedInURL("https://linkedin.com/in/vickypatel");
        existingDeveloper.setSkills(List.of(javaSkill));
    }

    @Test
    void createDeveloper_mapsAllFieldsIncludingYearsOfExperienceAndSkills() {
        CreateDeveloperRequestDTO dto = new CreateDeveloperRequestDTO();
        dto.setName("Vicky Patel");
        dto.setEmail("vicky@devconnect.io");
        dto.setPhoneNumber("+919876543210");
        dto.setBio("Backend dev");
        dto.setYearsOfExperience(3.5);
        dto.setGithubUrl("https://github.com/TheVicky1");
        dto.setSkillIds(List.of(1L));

        when(developerRepository.existsByEmailOrPhoneNumber(dto.getEmail(), dto.getPhoneNumber())).thenReturn(false);
        when(skillRepository.findByIdIn(any())).thenReturn(List.of(javaSkill));
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> {
            Developer d = inv.getArgument(0);
            d.setDeveloperId(10L);
            return d;
        });

        DeveloperResponseDTO response = developerService.createDeveloper(dto);

        assertEquals(10L, response.getId());
        assertEquals(3.5, response.getYearsOfExperience());
        assertEquals(List.of("Java"), response.getSkills());
        assertEquals(0, response.getActiveProjectCount());
    }

    @Test
    void createDeveloper_duplicateThrowsConflict() {
        CreateDeveloperRequestDTO dto = new CreateDeveloperRequestDTO();
        dto.setEmail("vicky@devconnect.io");
        dto.setPhoneNumber("+919876543210");

        when(developerRepository.existsByEmailOrPhoneNumber(dto.getEmail(), dto.getPhoneNumber())).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> developerService.createDeveloper(dto));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void patchDeveloper_keepsOmittedFieldsUnchanged() {
        PatchDeveloperRequestDTO patch = new PatchDeveloperRequestDTO();
        patch.setBio("Updated bio only");

        when(developerRepository.findById(1L)).thenReturn(Optional.of(existingDeveloper));
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<DeveloperResponseDTO> result = developerService.updateDeveloper(1L, patch);

        assertTrue(result.isPresent());
        assertEquals("Updated bio only", result.get().getBio());
        assertEquals("Vicky Patel", result.get().getName());
        assertEquals(2.0, result.get().getYearsOfExperience());
        assertEquals(List.of("Java"), result.get().getSkills());
    }

    @Test
    void replaceDeveloper_clearsOmittedOptionalFields() {
        UpdateDeveloperRequestDTO put = new UpdateDeveloperRequestDTO();
        put.setName("Vicky Updated");
        put.setEmail("vicky@devconnect.io");
        put.setPhoneNumber("+919876543210");
        put.setBio("Replaced bio");
        put.setYearsOfExperience(4.0);

        when(developerRepository.findById(1L)).thenReturn(Optional.of(existingDeveloper));
        when(developerRepository.existsByEmailAndDeveloperIdNot(put.getEmail(), 1L)).thenReturn(false);
        when(developerRepository.existsByPhoneNumberAndDeveloperIdNot(put.getPhoneNumber(), 1L)).thenReturn(false);
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<DeveloperResponseDTO> result = developerService.replaceDeveloper(1L, put);

        assertTrue(result.isPresent());
        assertEquals("Vicky Updated", result.get().getName());
        assertNull(result.get().getGithubUrl());
        assertNull(result.get().getLinkedinUrl());
        assertTrue(result.get().getSkills().isEmpty());
    }
}
