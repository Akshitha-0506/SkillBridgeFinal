package com.portal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import com.portal.dto.PortalDtos.ProfileUpdate;
import com.portal.entity.*;
import com.portal.repository.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class PortalServiceTest {
    @Test
    void skillMatchUsesMatchedSkillsOverUniqueRequiredSkills() {
        User user = new User(); user.id = 10L;
        Student student = new Student(); student.id = 7L; student.user = user;
        when(studentRepository.findByUser_Id(10L)).thenReturn(Optional.of(student));

        Skill javaSkill = skill("Java");
        Skill mysql = skill("MySQL");
        Skill spring = skill("Spring Boot");
        Skill rest = skill("REST API");
        StudentSkill javaEntry = studentSkill(student, javaSkill);
        StudentSkill mysqlEntry = studentSkill(student, mysql);
        when(studentSkillRepository.findByStudent_Id(7L)).thenReturn(List.of(javaEntry, mysqlEntry));
        when(companyRequiredSkillRepository.findAll()).thenReturn(List.of(
                requiredSkill(javaSkill), requiredSkill(mysql), requiredSkill(spring), requiredSkill(rest)));

        Map<String, Object> match = service().skillMatch(10L, null);

        assertEquals(50, match.get("matchingPercentage"));
        assertEquals(List.of("Java", "MySQL"), List.copyOf((Set<?>) match.get("matchingSkills")));
        assertEquals(List.of("Spring Boot", "REST API"), List.copyOf((Set<?>) match.get("missingSkills")));
    }

    @Test
    void studentCanUpdateTheirOwnProfileFields() {
        User user = new User(); user.id = 10L; user.role = "STUDENT";
        Student student = new Student(); student.id = 7L; student.user = user;
        student.fullName = "Old name"; student.rollNumber = "S-7"; student.collegeName = "North College";
        student.branch = "Computing"; student.yearOfStudy = 2; student.phoneNumber = "1111111111";
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(studentRepository.findByUser_Id(10L)).thenReturn(Optional.of(student));
        when(studentSkillRepository.findByStudent_Id(7L)).thenReturn(List.of());

        Map<String, Object> updated = service().updateProfile(10L, new ProfileUpdate(
                "Updated Student", "2222222222", "Software Engineering", "BSc Computing", 3,
                new BigDecimal("8.75"), "https://images.example/student.png",
                null, null, null, null, null, null, null, null, null));

        assertEquals("Updated Student", updated.get("fullName"));
        assertEquals("Software Engineering", updated.get("department"));
        assertEquals("Software Engineering", updated.get("branch"));
        assertEquals("BSc Computing", updated.get("course"));
        assertEquals(new BigDecimal("8.75"), updated.get("cgpa"));
        assertEquals("https://images.example/student.png", updated.get("profilePhotoUrl"));
        verify(companyRepository, never()).save(any());
    }

    @Test
    void studentProfileRejectsNonHttpsPhotoUrls() {
        User user = new User(); user.id = 10L; user.role = "STUDENT";
        Student student = new Student(); student.id = 7L; student.user = user;
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(studentRepository.findByUser_Id(10L)).thenReturn(Optional.of(student));

        assertThrows(ResponseStatusException.class, () -> service().updateProfile(10L, new ProfileUpdate(
                null, null, null, null, null, null, "javascript:alert(1)",
                null, null, null, null, null, null, null, null, null)));

        verify(studentRepository, never()).save(any());
    }

    @Test
    void studentProfileAcceptsBuiltInAiAvatarPath() {
        User user = new User(); user.id = 10L; user.role = "STUDENT";
        Student student = new Student(); student.id = 7L; student.user = user;
        student.fullName = "Aarav"; student.rollNumber = "S-7"; student.collegeName = "North College";
        student.branch = "CS"; student.yearOfStudy = 3; student.phoneNumber = "1111111111";
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(studentRepository.findByUser_Id(10L)).thenReturn(Optional.of(student));
        when(studentSkillRepository.findByStudent_Id(7L)).thenReturn(List.of());

        Map<String, Object> updated = service().updateProfile(10L, new ProfileUpdate(
                null, null, null, null, null, null, "assets/avatars/student-2.jpg",
                null, null, null, null, null, null, null, null, null));

        assertEquals("assets/avatars/student-2.jpg", updated.get("profilePhotoUrl"));
    }

    @Test
    void companyCanUpdateOnlyItsOwnProfileDetails() {
        User user = new User(); user.id = 20L; user.role = "COMPANY";
        Company company = new Company(); company.id = 4L; company.user = user;
        company.companyName = "Old Company"; company.industryType = "Technology";
        company.location = "Hyderabad"; company.contactNumber = "1111111111";
        when(userRepository.findById(20L)).thenReturn(Optional.of(user));
        when(companyRepository.findByUser_Id(20L)).thenReturn(Optional.of(company));

        Map<String, Object> updated = service().updateProfile(20L, new ProfileUpdate(
                null, null, null, null, null, null, null,
                "Next Company", "Software", "https://company.example", "Hyderabad",
                "2222222222", "Building software products.", "https://images.example/logo.png",
                null, null));

        assertEquals("Next Company", updated.get("companyName"));
        assertEquals("Software", updated.get("industryType"));
        assertEquals("Building software products.", updated.get("description"));
        assertEquals("https://images.example/logo.png", updated.get("logoUrl"));
        verify(companyRepository).save(company);
        verify(studentRepository, never()).save(any());
    }

    @Test
    void collegeCanUpdateItsOwnProfileDetails() {
        User user = new User(); user.id = 30L; user.role = "COLLEGE";
        College college = new College(); college.id = 5L; college.user = user;
        college.collegeName = "North College"; college.collegeId = "NC-1";
        college.universityName = "Old University"; college.address = "Old address";
        college.contactNumber = "1111111111";
        when(userRepository.findById(30L)).thenReturn(Optional.of(user));
        when(collegeRepository.findByUser_Id(30L)).thenReturn(Optional.of(college));

        Map<String, Object> updated = service().updateProfile(30L, new ProfileUpdate(
                null, null, null, null, null, null, null, null, null,
                "https://college.example", null, "2222222222",
                "A campus focused on student outcomes.", "https://images.example/college.png",
                "New address", "New University"));

        assertEquals("New University", updated.get("universityName"));
        assertEquals("New address", updated.get("address"));
        assertEquals("https://college.example", updated.get("website"));
        assertEquals("A campus focused on student outcomes.", updated.get("description"));
        assertEquals("https://images.example/college.png", updated.get("logoUrl"));
        verify(collegeRepository).save(college);
        verify(companyRepository, never()).save(any());
    }

    private final UserRepository userRepository = mock(UserRepository.class);
    private final CollegeRepository collegeRepository = mock(CollegeRepository.class);
    private final CompanyRepository companyRepository = mock(CompanyRepository.class);
    private final DepartmentRepository departmentRepository = mock(DepartmentRepository.class);
    private final StudentRepository studentRepository = mock(StudentRepository.class);
    private final StudentSkillRepository studentSkillRepository = mock(StudentSkillRepository.class);
    private final CompanyRequiredSkillRepository companyRequiredSkillRepository = mock(CompanyRequiredSkillRepository.class);

    private PortalService service() {
        return new PortalService(userRepository, collegeRepository, studentRepository,
                companyRepository, departmentRepository, mock(SkillRepository.class),
                studentSkillRepository, companyRequiredSkillRepository, mock(InternshipRepository.class),
                mock(PlacementRepository.class), mock(ApplicationRepository.class), mock(NotificationRepository.class));
    }

    private static Skill skill(String name) {
        Skill skill = new Skill(); skill.name = name; skill.category = "TECHNICAL"; return skill;
    }
    private static StudentSkill studentSkill(Student student, Skill skill) {
        StudentSkill result = new StudentSkill(); result.student = student; result.skill = skill; return result;
    }
    private static CompanyRequiredSkill requiredSkill(Skill skill) {
        CompanyRequiredSkill result = new CompanyRequiredSkill(); result.skill = skill; return result;
    }
}
