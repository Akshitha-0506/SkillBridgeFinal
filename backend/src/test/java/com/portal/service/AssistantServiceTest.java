package com.portal.service;

import static org.junit.jupiter.api.Assertions.*;

import com.portal.dto.PortalDtos.AssistantResponse;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

class AssistantServiceTest {
    @Test
    void assistantInstructionsAreScopedToTheAuthenticatedRole() {
        String student = AssistantService.instructionsFor("STUDENT");
        String company = AssistantService.instructionsFor("COMPANY");
        String college = AssistantService.instructionsFor("COLLEGE");

        assertNotEquals(student, company);
        assertNotEquals(company, college);
        assertTrue(company.contains("cannot access the portal's candidate database"));
        assertTrue(college.contains("aggregate performance"));
    }

    @Test
    void assistantRejectsUnsupportedRoles() {
        assertThrows(ResponseStatusException.class, () -> AssistantService.instructionsFor("ADMIN"));
    }

    @Test
    void assistantProvidesBuiltInGuidanceWhenAzureIsNotConfigured() {
        AssistantService service = new AssistantService("", "", "", "2024-10-21", RestClient.builder());

        AssistantResponse response = service.answer("STUDENT", "Help with interview prep");

        assertNotNull(response);
        assertFalse(response.answer().isBlank());
    }
}
