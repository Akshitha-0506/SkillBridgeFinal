package com.portal.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.portal.dto.PortalDtos.SkillClassRequest;
import com.portal.entity.*;
import com.portal.repository.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SkillClassServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final CompanyRepository companies = mock(CompanyRepository.class);
    private final CollegeRepository colleges = mock(CollegeRepository.class);
    private final StudentRepository students = mock(StudentRepository.class);
    private final SkillRepository skills = mock(SkillRepository.class);
    private final StudentSkillRepository studentSkills = mock(StudentSkillRepository.class);
    private final SkillClassRepository skillClasses = mock(SkillClassRepository.class);
    private final SkillClassEnrollmentRepository enrollments = mock(SkillClassEnrollmentRepository.class);
    private final PortalService portalService = mock(PortalService.class);

    private SkillClassService service() {
        return new SkillClassService(users, companies, colleges, students, skills, studentSkills,
                skillClasses, enrollments, portalService);
    }

    @Test
    void companyAndCollegeCreateUpdateAndStudentRegistersJoinsCompletes() {
        User cu = new User(); cu.id = 20L; cu.role = "COMPANY";
        Company comp = new Company(); comp.id = 3L; comp.user = cu; comp.companyName = "Microsoft";
        User colUser = new User(); colUser.id = 30L; colUser.role = "COLLEGE";
        College col = new College(); col.id = 4L; col.user = colUser; col.collegeName = "Vaagdevi College";
        User su = new User(); su.id = 10L; su.role = "STUDENT";
        Student stu = new Student(); stu.id = 5L; stu.user = su; stu.fullName = "Aarav";

        when(users.findById(20L)).thenReturn(Optional.of(cu));
        when(users.findById(30L)).thenReturn(Optional.of(colUser));
        when(companies.findByUser_Id(20L)).thenReturn(Optional.of(comp));
        when(colleges.findByUser_Id(30L)).thenReturn(Optional.of(col));
        when(students.findByUser_Id(10L)).thenReturn(Optional.of(stu));
        when(students.findAll()).thenReturn(List.of(stu));
        when(skillClasses.save(any())).thenAnswer(inv -> {
            SkillClass sc = inv.getArgument(0);
            if (sc.id == null) sc.id = 77L;
            return sc;
        });

        SkillClassService svc = service();
        Map<String, Object> created = svc.createSkillClass(20L, new SkillClassRequest(
                "Azure Cloud Workshop", "Cloud Computing", "TECHNICAL", "Anita",
                LocalDateTime.now().plusDays(3), "90 mins", "ONLINE", "Microsoft Teams",
                "https://teams.microsoft.com/l/meetup-join/demo", "https://docs.example/azure",
                null, "UPCOMING", "Hands-on Azure lab", 50));
        assertEquals("Microsoft", created.get("organizationName"));
        assertEquals("UPCOMING", created.get("classStatus"));

        Map<String, Object> collegeCreated = svc.createSkillClass(30L, new SkillClassRequest(
                "Python AI Bootcamp", "Python", "TECHNICAL", "Dr. Rao",
                LocalDateTime.now().plusDays(1), "2 hours", "ONLINE", "Google Meet",
                "https://meet.google.com/abc-defg-hij", null, null, "ONGOING", "Live Python session", 100));
        assertEquals("Vaagdevi College", collegeCreated.get("organizationName"));

        SkillClass sc = new SkillClass();
        sc.id = 77L; sc.company = comp; sc.hostRole = "COMPANY"; sc.organizationName = "Microsoft";
        sc.title = "Azure Cloud Workshop"; sc.skillName = "Cloud Computing"; sc.category = "TECHNICAL";
        sc.platform = "Microsoft Teams"; sc.meetingLinkOrVenue = "https://teams.microsoft.com/l/meetup-join/demo";
        sc.maxSeats = 50;
        when(skillClasses.findById(77L)).thenReturn(Optional.of(sc));
        when(enrollments.findBySkillClass_IdAndStudent_Id(77L, 5L)).thenReturn(Optional.empty());
        when(enrollments.countBySkillClass_Id(77L)).thenReturn(0L);
        when(enrollments.findBySkillClass_Id(77L)).thenReturn(List.of());
        when(enrollments.save(any())).thenAnswer(inv -> {
            SkillClassEnrollment e = inv.getArgument(0);
            if (e.id == null) e.id = 12L;
            return e;
        });

        Map<String, Object> updated = svc.updateSkillClass(20L, 77L, new SkillClassRequest(
                "Azure Cloud Workshop v2", "Cloud Computing", "TECHNICAL", "Anita",
                LocalDateTime.now(), "90 mins", "ONLINE", "Microsoft Teams",
                "https://teams.microsoft.com/l/meetup-join/demo", "https://docs.example/azure",
                "https://video.example/rec", "ONGOING", "Updated live lab", 50));
        assertEquals("ONGOING", updated.get("classStatus"));

        Map<String, Object> enrolled = svc.enrollInClass(10L, 77L);
        assertEquals("ENROLLED", enrolled.get("status"));

        SkillClassEnrollment savedEnrollment = new SkillClassEnrollment();
        savedEnrollment.id = 12L; savedEnrollment.skillClass = sc; savedEnrollment.student = stu;
        when(enrollments.findBySkillClass_IdAndStudent_Id(77L, 5L)).thenReturn(Optional.of(savedEnrollment));

        Map<String, Object> joined = svc.joinClass(10L, 77L);
        assertEquals(true, joined.get("attended"));
        assertEquals("https://teams.microsoft.com/l/meetup-join/demo", joined.get("meetingLinkOrVenue"));

        Skill skill = new Skill(); skill.id = 9L; skill.name = "Cloud Computing"; skill.category = "TECHNICAL";
        when(skills.findByNameIgnoreCaseAndCategoryIgnoreCase("Cloud Computing", "TECHNICAL")).thenReturn(Optional.of(skill));
        when(studentSkills.existsByStudent_IdAndSkill_Id(5L, 9L)).thenReturn(false);

        Map<String, Object> completed = svc.completeClass(10L, 77L);
        assertEquals("COMPLETED", completed.get("status"));
        assertEquals("Cloud Computing", completed.get("addedSkill"));
        verify(studentSkills).save(any());
    }
}
