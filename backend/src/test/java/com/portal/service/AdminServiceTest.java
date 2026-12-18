package com.portal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.portal.dto.PortalDtos.BroadcastNotificationRequest;
import com.portal.dto.PortalDtos.VerificationRequest;
import com.portal.entity.*;
import com.portal.repository.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AdminServiceTest {
    @Test
    void overviewUsersVerificationAndBroadcastWork() {
        User admin = user(1L, "admin@demo.nxtgen.invalid", "ADMIN", true);
        User stuUser = user(2L, "stu@demo.invalid", "STUDENT", false);
        Student student = new Student();
        student.id = 10L;
        student.user = stuUser;
        student.fullName = "Riya Rao";
        student.rollNumber = "22CS01";
        student.collegeName = "Northstar Institute";
        student.branch = "CSE";
        student.yearOfStudy = 3;
        student.cgpa = new BigDecimal("8.90");
        student.placementStatus = "PLACED";
        student.verificationStatus = "PENDING";

        UserRepository users = mock(UserRepository.class);
        CollegeRepository colleges = mock(CollegeRepository.class);
        StudentRepository students = mock(StudentRepository.class);
        CompanyRepository companies = mock(CompanyRepository.class);
        PlacementRepository placements = mock(PlacementRepository.class);
        InternshipRepository internships = mock(InternshipRepository.class);
        ApplicationRepository applications = mock(ApplicationRepository.class);
        SkillClassRepository skillClasses = mock(SkillClassRepository.class);
        SkillClassEnrollmentRepository enrollments = mock(SkillClassEnrollmentRepository.class);
        DataImportLogRepository importLogs = mock(DataImportLogRepository.class);
        FacultyRepository faculty = mock(FacultyRepository.class);
        PortalService portalService = mock(PortalService.class);

        when(users.findAll()).thenReturn(List.of(admin, stuUser));
        when(colleges.findAll()).thenReturn(List.of());
        when(students.findAll()).thenReturn(List.of(student));
        when(students.findById(10L)).thenReturn(Optional.of(student));
        when(companies.findAll()).thenReturn(List.of());
        when(placements.findAll()).thenReturn(List.of());
        when(internships.findAll()).thenReturn(List.of());
        when(applications.findAll()).thenReturn(List.of());
        when(skillClasses.findAllByOrderByScheduleDateAsc()).thenReturn(List.of());
        when(importLogs.findAll()).thenReturn(List.of());

        AdminService service = new AdminService(users, colleges, students, companies, placements,
                internships, applications, skillClasses, enrollments, importLogs, faculty, portalService);

        Map<String, Object> overview = service.overview();
        Map<?, ?> stats = (Map<?, ?>) overview.get("stats");
        assertEquals(2, stats.get("totalUsers"));
        assertEquals(1, stats.get("totalStudents"));
        assertEquals(1L, stats.get("placedStudents"));

        List<Map<String, Object>> userRows = service.listUsers("ADMIN", "");
        assertEquals(1, userRows.size());
        assertEquals("Platform Administrator", userRows.get(0).get("displayName"));

        Map<String, Object> verified = service.updateStudentVerification(10L, new VerificationRequest("VERIFIED", "Checked"));
        assertEquals("VERIFIED", verified.get("verificationStatus"));
        assertNotNull(student.verificationNotes);

        Map<String, Object> broadcast = service.broadcastNotification(new BroadcastNotificationRequest("STUDENT", "Drive tomorrow"));
        assertEquals(1, broadcast.get("recipientCount"));
        verify(portalService).pushNotification(stuUser, "[Admin Announcement] Drive tomorrow");
    }

    private static User user(Long id, String email, String role, boolean demo) {
        User u = new User();
        u.id = id;
        u.email = email;
        u.role = role;
        u.demoData = demo;
        return u;
    }
}
