package com.portal.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.portal.dto.PortalDtos.*;
import com.portal.entity.*;
import com.portal.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestClient;

class DataManagementServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final CollegeRepository colleges = mock(CollegeRepository.class);
    private final StudentRepository students = mock(StudentRepository.class);
    private final CompanyRepository companies = mock(CompanyRepository.class);
    private final FacultyRepository facultyRepo = mock(FacultyRepository.class);
    private final DepartmentRepository departments = mock(DepartmentRepository.class);
    private final AcademicRecordRepository academicRecords = mock(AcademicRecordRepository.class);
    private final AttendanceRecordRepository attendanceRecords = mock(AttendanceRecordRepository.class);
    private final StudentSkillRepository studentSkills = mock(StudentSkillRepository.class);
    private final CompanyRequiredSkillRepository requiredSkills = mock(CompanyRequiredSkillRepository.class);
    private final ProjectRepository projects = mock(ProjectRepository.class);
    private final CertificationRepository certifications = mock(CertificationRepository.class);
    private final AchievementRepository achievements = mock(AchievementRepository.class);
    private final MentoringRecordRepository mentoringRecords = mock(MentoringRecordRepository.class);
    private final LeaveRequestRepository leaveRequests = mock(LeaveRequestRepository.class);
    private final PlacementRepository placements = mock(PlacementRepository.class);
    private final InternshipRepository internships = mock(InternshipRepository.class);
    private final ApplicationRepository applications = mock(ApplicationRepository.class);
    private final InterviewRepository interviews = mock(InterviewRepository.class);
    private final DataImportLogRepository importLogs = mock(DataImportLogRepository.class);
    private final ErpIntegrationRepository erpIntegrations = mock(ErpIntegrationRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final PortalService portalService = mock(PortalService.class);

    private DataManagementService service() {
        return new DataManagementService(users, colleges, students, companies, facultyRepo, departments,
                academicRecords, attendanceRecords, studentSkills, requiredSkills, projects, certifications,
                achievements, mentoringRecords, leaveRequests, placements, internships, applications,
                interviews, importLogs, erpIntegrations, passwordEncoder, portalService, RestClient.builder());
    }

    @Test
    void bulkCsvImportValidatesDuplicatesAndSavesValidRows() {
        User admin = new User(); admin.id = 1L; admin.role = "COLLEGE";
        College col = new College(); col.id = 2L; col.user = admin; col.collegeName = "Northstar";
        when(users.findById(1L)).thenReturn(Optional.of(admin));
        when(colleges.findByUser_Id(1L)).thenReturn(Optional.of(col));
        when(passwordEncoder.encode(any())).thenReturn("hashed");
        when(users.existsByEmailIgnoreCase("dup@example.com")).thenReturn(true);
        when(users.existsByEmailIgnoreCase("new@example.com")).thenReturn(false);
        when(students.existsByRollNumberIgnoreCase("R-001")).thenReturn(false);
        when(importLogs.save(any())).thenAnswer(inv -> inv.getArgument(0));

        String csv = "fullName,email,rollNumber,branch,year,phone,cgpa,attendance,backlogs,batch\n"
                + "Aarav,new@example.com,R-001,CSE,3,9876543210,8.7,92,0,2027\n"
                + "DupUser,dup@example.com,R-002,CSE,3,9876543211,8.1,88,0,2027\n"
                + "BadRow,notanemail,R-003,IT,3,9876543212,8.0,80,0,2027\n";

        Map<String, Object> result = service().importStudents(1L, new BulkImportRequest("students.csv", csv, null, null));
        @SuppressWarnings("unchecked")
        Map<String, Object> log = (Map<String, Object>) result.get("log");
        assertEquals(3, log.get("totalRows"));
        assertEquals(1, log.get("importedCount"));
        assertEquals(1, log.get("duplicateCount"));
        assertEquals(1, log.get("errorCount"));
        verify(students, times(1)).save(any());
    }

    @Test
    void academicRecordUpsertRecalculatesStudentCgpaAndBacklogs() {
        User u = new User(); u.id = 10L; u.role = "STUDENT";
        Student s = new Student(); s.id = 5L; s.user = u;
        when(students.findByUser_Id(10L)).thenReturn(Optional.of(s));
        when(academicRecords.findByStudent_IdAndSemester(5L, 2)).thenReturn(Optional.empty());
        AcademicRecord sem1 = new AcademicRecord(); sem1.semester = 1; sem1.cgpa = new BigDecimal("8.00");
        sem1.attendancePercentage = new BigDecimal("85.00"); sem1.backlogs = 1;
        AcademicRecord sem2 = new AcademicRecord(); sem2.semester = 2; sem2.cgpa = new BigDecimal("9.00");
        sem2.attendancePercentage = new BigDecimal("95.00"); sem2.backlogs = 0;
        when(academicRecords.findByStudent_IdOrderBySemesterAsc(5L)).thenReturn(List.of(sem1, sem2));

        Map<String, Object> res = service().upsertAcademicRecord(10L,
                new AcademicRecordRequest(2, new BigDecimal("9.00"), new BigDecimal("95.00"), 0));

        assertEquals(new BigDecimal("8.50"), res.get("overallCgpa"));
        assertEquals(0, res.get("activeBacklogs"));
        verify(students).save(s);
    }

    @Test
    void companyEligibilityFiltersByCgpaBacklogsAndBranches() {
        User cu = new User(); cu.id = 20L; cu.role = "COMPANY";
        Company comp = new Company(); comp.id = 3L; comp.user = cu; comp.companyName = "TechCorp";
        Placement job = new Placement(); job.id = 9L; job.company = comp; job.title = "SDE";
        job.minCgpa = new BigDecimal("8.00"); job.maxBacklogs = 0;
        job.eligibleBranches = "Computer Science"; job.requiredSkills = "Java, SQL";

        User su1 = new User(); su1.email = "s1@ex.com";
        Student s1 = new Student(); s1.id = 100L; s1.user = su1; s1.fullName = "Eligible";
        s1.branch = "Computer Science Engineering"; s1.cgpa = new BigDecimal("8.80"); s1.activeBacklogs = 0;

        User su2 = new User(); su2.email = "s2@ex.com";
        Student s2 = new Student(); s2.id = 101L; s2.user = su2; s2.fullName = "LowCgpa";
        s2.branch = "Computer Science Engineering"; s2.cgpa = new BigDecimal("7.20"); s2.activeBacklogs = 0;

        when(companies.findByUser_Id(20L)).thenReturn(Optional.of(comp));
        when(placements.findById(9L)).thenReturn(Optional.of(job));
        when(students.findAll()).thenReturn(List.of(s1, s2));
        Skill java = new Skill(); java.name = "Java";
        StudentSkill ss = new StudentSkill(); ss.skill = java; ss.student = s1;
        when(studentSkills.findByStudent_Id(100L)).thenReturn(List.of(ss));
        when(certifications.findByStudent_IdOrderByIssuedOnDesc(100L)).thenReturn(List.of());

        Map<String, Object> out = service().eligibleStudentsForOpportunity(20L, "PLACEMENT", 9L);
        assertEquals(1, out.get("eligibleCount"));
    }

    @Test
    void schedulingInterviewUpdatesApplicationStatusAndNotifiesStudent() {
        User cu = new User(); cu.id = 20L; cu.role = "COMPANY";
        Company comp = new Company(); comp.id = 3L; comp.user = cu; comp.companyName = "TechCorp";
        User su = new User(); su.id = 10L;
        Student st = new Student(); st.id = 5L; st.user = su; st.fullName = "Aarav";
        Placement job = new Placement(); job.id = 9L; job.company = comp;
        Application app = new Application(); app.id = 55L; app.student = st; app.opportunityType = "PLACEMENT"; app.opportunityId = 9L;

        when(companies.findByUser_Id(20L)).thenReturn(Optional.of(comp));
        when(applications.findById(55L)).thenReturn(Optional.of(app));
        when(placements.findById(9L)).thenReturn(Optional.of(job));
        when(interviews.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Map<String, Object> res = service().scheduleInterview(20L,
                new InterviewRequest(55L, "Technical Round 1", LocalDateTime.now().plusDays(2), "ONLINE", "https://meet.example"));

        assertEquals("INTERVIEW", app.status);
        assertEquals("SCHEDULED", res.get("status"));
        verify(portalService).pushNotification(eq(su), contains("Interview scheduled"));
    }
}
