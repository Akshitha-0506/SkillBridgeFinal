package com.portal.service;

import com.portal.entity.*;
import com.portal.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DemoDataInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);
    private static final Random RANDOM = new Random();
    private static final String[] FIRST_NAMES = {
        "Aarav", "Anaya", "Ishaan", "Diya", "Kabir", "Mira", "Arjun", "Sara", "Vihaan", "Tara",
        "Rohan", "Nisha", "Aditya", "Meera", "Kiran", "Ira", "Dev", "Sana", "Neil", "Riya"
    };
    private static final String[] LAST_NAMES = {
        "Sharma", "Das", "Bose", "Saxena", "Fernandes", "Menon", "Verma", "Bhat", "Naidu", "Khan",
        "Pillai", "Chowdhury", "Dutta", "Iyer", "Mehta", "Reddy", "Shetty", "Rao", "Singh", "Thomas"
    };
    private static final String[] DEPARTMENTS = {
        "Computer Science Engineering", "Information Technology", "Electronics and Communication Engineering",
        "Electrical Engineering", "Mechanical Engineering", "Civil Engineering"
    };
    private static final String[] SKILL_NAMES = {
        "Java", "Spring Boot", "Python", "SQL", "React", "JavaScript", "Cloud Computing", "Data Analysis",
        "Communication", "Problem Solving", "Teamwork", "Git"
    };
    private static final String[] COLLEGE_NAMES = {
        "Northstar Institute of Technology", "Riverbend College of Engineering", "Summit Valley University",
        "Pioneer School of Technology", "Cedar Grove Institute of Science"
    };
    private static final String[] COMPANY_NAMES = {
        "BluePeak Digital", "OrbitWorks Systems", "Cedarline Analytics", "BrightPath Software", "NovaGrid Labs",
        "SilverOak Technologies", "Eastwind Cloud", "VertexForge", "Maplewave Digital", "Keystone Data"
    };
    private static final String[] INDUSTRIES = {
        "Software & Cloud", "Data & Analytics", "Financial Technology", "Healthcare Technology", "Industrial Automation"
    };
    private static final String[] CITIES = {
        "Hyderabad", "Bengaluru", "Pune", "Chennai", "Warangal", "Visakhapatnam"
    };
    private static final String[] APPLICATION_STATUSES = {
        "APPLIED", "UNDER_REVIEW", "SHORTLISTED", "INTERVIEW", "SELECTED", "REJECTED"
    };
    private static final String[] PROJECTS = {
        "Campus Career Tracker", "Smart Attendance Portal", "Student Results Dashboard", "Cloud Notes Service",
        "Retail Insights Dashboard", "Smart Irrigation Monitor", "Accessible Campus Map", "Placement Trends Explorer",
        "Library Lending Platform", "Energy Use Monitor", "Community Helpdesk API"
    };
    private static final String[] CERTIFICATIONS = {
        "Java Foundations", "SQL Essentials", "Python for Data Analysis", "Cloud Practitioner Essentials",
        "Responsive Web Design", "Git and GitHub", "Data Visualization Fundamentals", "Spring Framework Basics"
    };
    private static final String[] MENTOR_NOTES = {
        "Reviewed semester goals and identified a weekly study plan.",
        "Discussed project milestones and portfolio presentation.",
        "Practiced interview introductions and communication.",
        "Reviewed placement readiness and next-step skill goals."
    };
    private static final String[] ROLES = {
        "Graduate Software Engineer", "Data Analyst", "Cloud Support Associate", "Junior QA Engineer",
        "Application Developer", "Business Intelligence Associate"
    };
    private static final String[] INTERNSHIP_TITLES = {
        "Software Engineering Intern", "Data Analytics Intern", "Cloud Operations Intern",
        "Quality Engineering Intern", "Frontend Developer Intern"
    };

    private final UserRepository users;
    private final CollegeRepository colleges;
    private final CompanyRepository companies;
    private final StudentRepository students;
    private final DepartmentRepository departments;
    private final SkillRepository skills;
    private final StudentSkillRepository studentSkills;
    private final CompanyRequiredSkillRepository requiredSkills;
    private final InternshipRepository internships;
    private final PlacementRepository placements;
    private final ApplicationRepository applications;
    private final AcademicRecordRepository academicRecords;
    private final AttendanceRecordRepository attendanceRecords;
    private final ProjectRepository projects;
    private final CertificationRepository certifications;
    private final MentoringRecordRepository mentoringRecords;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;

    public DemoDataInitializer(UserRepository users, CollegeRepository colleges, CompanyRepository companies,
            StudentRepository students, DepartmentRepository departments, SkillRepository skills,
            StudentSkillRepository studentSkills, CompanyRequiredSkillRepository requiredSkills,
            InternshipRepository internships, PlacementRepository placements, ApplicationRepository applications,
            AcademicRecordRepository academicRecords, AttendanceRecordRepository attendanceRecords,
            ProjectRepository projects, CertificationRepository certifications,
            MentoringRecordRepository mentoringRecords, PasswordEncoder passwordEncoder,
            @Value("${app.demo.seed-password:Demo@Portal2026}") String demoPassword) {
        this.users = users;
        this.colleges = colleges;
        this.companies = companies;
        this.students = students;
        this.departments = departments;
        this.skills = skills;
        this.studentSkills = studentSkills;
        this.requiredSkills = requiredSkills;
        this.internships = internships;
        this.placements = placements;
        this.applications = applications;
        this.academicRecords = academicRecords;
        this.attendanceRecords = attendanceRecords;
        this.projects = projects;
        this.certifications = certifications;
        this.mentoringRecords = mentoringRecords;
        this.passwordEncoder = passwordEncoder;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            ensureDemoLoginAccounts();
            log.info("Database already contains portal accounts; demo data initialization skipped.");
            return;
        }
        if (demoPassword == null || demoPassword.length() < 12) {
            throw new IllegalStateException("DEMO_SEED_PASSWORD must contain at least 12 characters.");
        }

        List<College> demoColleges = seedColleges();
        List<Company> demoCompanies = seedCompanies();
        List<Student> demoStudents = seedStudents(demoColleges);
        List<Skill> demoSkills = seedSkills();
        seedStudentSkills(demoStudents, demoSkills);
        seedCompanySkills(demoCompanies, demoSkills);
        seedOpportunities(demoCompanies, demoSkills);
        seedApplications(demoStudents);
        seedStudentRecords(demoStudents);
        ensureDemoAdmin();
        log.info("Initialized fictional demo dataset: {} students, {} companies, {} colleges, 30 jobs, 20 internships, 50 applications.",
                demoStudents.size(), demoCompanies.size(), demoColleges.size());
    }

    private void ensureDemoLoginAccounts() {
        ensureDemoAdmin();
        ensureDemoStudent();
        ensureDemoCollege();
        ensureDemoCompany();
    }

    private void ensureDemoAdmin() {
        ensureDemoUser("admin@demo.nxtgen.invalid", "ADMIN");
    }

    private void ensureDemoStudent() {
        User user = ensureDemoUser("student001@demo.nxtgen.invalid", "STUDENT");
        if (user == null || students.findByUser_Id(user.id).isPresent()) return;

        Student student = new Student();
        student.user = user;
        student.fullName = "Aarav Sharma";
        student.rollNumber = availableDemoRollNumber();
        student.collegeName = "Northstar Institute of Technology";
        student.branch = "Computer Science Engineering";
        student.department = student.branch;
        student.course = "B.Tech";
        student.yearOfStudy = 3;
        student.phoneNumber = "9200000001";
        student.demoData = true;
        students.save(student);
    }

    private void ensureDemoCollege() {
        User user = ensureDemoUser("college01@demo.nxtgen.invalid", "COLLEGE");
        if (user == null || colleges.findByUser_Id(user.id).isPresent()) return;

        College college = new College();
        college.user = user;
        college.collegeName = COLLEGE_NAMES[0];
        college.collegeId = availableDemoCollegeId();
        college.universityName = "NXTGEN Demo University";
        college.address = "Hyderabad, India";
        college.contactNumber = "9000000001";
        college.description = "Fictional sample institution for portal demonstrations.";
        college.demoData = true;
        colleges.save(college);
    }

    private void ensureDemoCompany() {
        User user = ensureDemoUser("company01@demo.nxtgen.invalid", "COMPANY");
        if (user == null || companies.findByUser_Id(user.id).isPresent()) return;

        Company company = new Company();
        company.user = user;
        company.companyName = COMPANY_NAMES[0];
        company.industryType = INDUSTRIES[0];
        company.location = CITIES[0];
        company.contactNumber = "9100000001";
        company.website = "https://company01.demo.nxtgen.invalid";
        company.description = "Fictional employer profile with sample early-career opportunities.";
        company.demoData = true;
        companies.save(company);
    }

    private User ensureDemoUser(String email, String role) {
        User existing = users.findByEmailIgnoreCase(email).orElse(null);
        if (existing != null) {
            if (!existing.demoData || !role.equals(existing.role)) {
                log.warn("Cannot provision demo login {} because the email belongs to a non-demo or different-role account.", email);
                return null;
            }
            validateDemoPassword();
            if (!passwordEncoder.matches(demoPassword, existing.passwordHash)) {
                existing.passwordHash = passwordEncoder.encode(demoPassword);
                users.save(existing);
                log.info("Refreshed credentials for demo account {}.", email);
            }
            return existing;
        }

        validateDemoPassword();
        User user = new User();
        user.email = email;
        user.passwordHash = passwordEncoder.encode(demoPassword);
        user.role = role;
        user.demoData = true;
        return users.save(user);
    }

    private String availableDemoRollNumber() {
        for (int i = 1; i <= 1000; i++) {
            String rollNumber = "DEMO-LOGIN-STU-%03d".formatted(i);
            if (!students.existsByRollNumberIgnoreCase(rollNumber)) return rollNumber;
        }
        throw new IllegalStateException("Could not allocate a unique roll number for the demo student.");
    }

    private String availableDemoCollegeId() {
        for (int i = 1; i <= 1000; i++) {
            String collegeId = "DEMO-LOGIN-COL-%03d".formatted(i);
            if (!colleges.existsByCollegeIdIgnoreCase(collegeId)) return collegeId;
        }
        throw new IllegalStateException("Could not allocate a unique college ID for the demo college.");
    }

    private void validateDemoPassword() {
        if (demoPassword == null || demoPassword.length() < 12) {
            throw new IllegalStateException("DEMO_SEED_PASSWORD must contain at least 12 characters.");
        }
    }

    private List<College> seedColleges() {
        List<College> result = new ArrayList<>();
        for (int i = 0; i < COLLEGE_NAMES.length; i++) {
            User user = demoUser("college%02d@demo.nxtgen.invalid".formatted(i + 1), "COLLEGE");
            College college = new College();
            college.user = user;
            college.collegeName = COLLEGE_NAMES[i];
            college.collegeId = "DEMO-COL-%03d".formatted(i + 1);
            college.universityName = "NXTGEN Demo University";
            college.address = CITIES[i % CITIES.length] + ", India";
            college.contactNumber = "900000%04d".formatted(i + 1);
            college.facultyCount = 45 + RANDOM.nextInt(76);
            college.description = "Fictional sample institution for portal demonstrations.";
            college.demoData = true;
            result.add(colleges.save(college));

            for (int departmentIndex = 0; departmentIndex < 4; departmentIndex++) {
                Department department = new Department();
                department.college = college;
                department.name = DEPARTMENTS[departmentIndex];
                department.description = "Sample academic department.";
                departments.save(department);
            }
        }
        return result;
    }

    private List<Company> seedCompanies() {
        List<Company> result = new ArrayList<>();
        for (int i = 0; i < COMPANY_NAMES.length; i++) {
            User user = demoUser("company%02d@demo.nxtgen.invalid".formatted(i + 1), "COMPANY");
            Company company = new Company();
            company.user = user;
            company.companyName = COMPANY_NAMES[i];
            company.industryType = INDUSTRIES[i % INDUSTRIES.length];
            company.location = CITIES[(i + 1) % CITIES.length];
            company.contactNumber = "910000%04d".formatted(i + 1);
            company.website = "https://company%02d.demo.nxtgen.invalid".formatted(i + 1);
            company.hrName = FIRST_NAMES[(i * 3) % FIRST_NAMES.length] + " " + LAST_NAMES[(i * 7) % LAST_NAMES.length];
            company.description = "Fictional employer profile with sample early-career opportunities.";
            company.demoData = true;
            result.add(companies.save(company));
        }
        return result;
    }

    private List<Student> seedStudents(List<College> demoColleges) {
        List<Student> result = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            String fullName = FIRST_NAMES[i % FIRST_NAMES.length] + " "
                    + LAST_NAMES[(i * 7 + (i / FIRST_NAMES.length) * 11) % LAST_NAMES.length];
            College college = demoColleges.get(i % demoColleges.size());
            String department = DEPARTMENTS[i % 4];
            User user = demoUser("student%03d@demo.nxtgen.invalid".formatted(i + 1), "STUDENT");
            Student student = new Student();
            student.user = user;
            student.fullName = fullName;
            student.rollNumber = "DEMO-%s-%03d".formatted(college.collegeId.substring(college.collegeId.length() - 3), i + 1);
            student.collegeName = college.collegeName;
            student.branch = department;
            student.department = department;
            student.course = "B.Tech";
            student.yearOfStudy = 2 + RANDOM.nextInt(3);
            student.batch = 2027 + RANDOM.nextInt(3);
            student.semester = Math.min(8, student.yearOfStudy * 2 - RANDOM.nextInt(2));
            student.cgpa = decimal(6.10, 9.85);
            student.attendancePercentage = decimal(68.00, 99.00);
            student.activeBacklogs = RANDOM.nextInt(3);
            student.placementStatus = new String[]{"AVAILABLE", "IN_REVIEW", "SHORTLISTED", "PLACED"}[i % 4];
            student.phoneNumber = "920000%04d".formatted(i + 1);
            student.demoData = true;
            result.add(students.save(student));
        }
        return result;
    }

    private List<Skill> seedSkills() {
        List<Skill> result = new ArrayList<>();
        for (String name : SKILL_NAMES) {
            Skill skill = new Skill();
            skill.name = name;
            skill.category = List.of("Communication", "Problem Solving", "Teamwork").contains(name) ? "SOFT" : "TECHNICAL";
            result.add(skills.save(skill));
        }
        return result;
    }

    private void seedStudentSkills(List<Student> demoStudents, List<Skill> demoSkills) {
        for (int i = 0; i < demoStudents.size(); i++) {
            Student student = demoStudents.get(i);
            for (int offset = 0; offset < 4; offset++) {
                Skill skill = demoSkills.get((i + offset * 3) % demoSkills.size());
                StudentSkill link = new StudentSkill();
                link.student = student;
                link.skill = skill;
                link.proficiency = new String[]{"BEGINNER", "INTERMEDIATE", "ADVANCED"}[(i + offset) % 3];
                studentSkills.save(link);
            }
        }
    }

    private void seedCompanySkills(List<Company> demoCompanies, List<Skill> demoSkills) {
        for (int i = 0; i < demoCompanies.size(); i++) {
            for (int offset = 0; offset < 3; offset++) {
                CompanyRequiredSkill link = new CompanyRequiredSkill();
                link.company = demoCompanies.get(i);
                link.skill = demoSkills.get((i + offset * 2) % demoSkills.size());
                requiredSkills.save(link);
            }
        }
    }

    private void seedOpportunities(List<Company> demoCompanies, List<Skill> demoSkills) {
        LocalDate today = LocalDate.now();
        for (int i = 0; i < 30; i++) {
            Company company = demoCompanies.get(i % demoCompanies.size());
            Placement job = new Placement();
            job.company = company;
            job.title = ROLES[i % ROLES.length];
            job.requiredSkills = skillsForJob(demoSkills, i);
            job.qualification = "B.Tech or equivalent; graduating batches 2027-2029";
            job.eligibleBranches = "Computer Science, Information Technology, Electronics";
            job.salaryPackage = (4 + RANDOM.nextInt(15)) + " LPA";
            job.location = company.location;
            job.deadline = today.plusDays(30 + RANDOM.nextInt(90));
            job.description = "Fictional sample placement opportunity. Applications are for demonstration only.";
            job.demoData = true;
            placements.save(job);
        }
        for (int i = 0; i < 20; i++) {
            Company company = demoCompanies.get(i % demoCompanies.size());
            Internship internship = new Internship();
            internship.company = company;
            internship.title = INTERNSHIP_TITLES[i % INTERNSHIP_TITLES.length];
            internship.requiredSkills = skillsForJob(demoSkills, i + 2);
            internship.duration = (8 + RANDOM.nextInt(17)) + " weeks";
            internship.eligibility = "Students in years 2-4 with a relevant project or coursework.";
            internship.description = "Fictional sample internship with mentor-led project work.";
            internship.deadline = today.plusDays(15 + RANDOM.nextInt(75));
            internship.demoData = true;
            internships.save(internship);
        }
    }

    private void seedApplications(List<Student> demoStudents) {
        List<Placement> jobs = placements.findAll();
        List<Internship> internshipsList = internships.findAll();
        for (int i = 0; i < 50; i++) {
            Application application = new Application();
            application.student = demoStudents.get(i);
            application.opportunityType = i % 2 == 0 ? "PLACEMENT" : "INTERNSHIP";
            application.opportunityId = i % 2 == 0
                    ? jobs.get((i * 3) % jobs.size()).id
                    : internshipsList.get((i * 2) % internshipsList.size()).id;
            application.status = APPLICATION_STATUSES[i % APPLICATION_STATUSES.length];
            application.demoData = true;
            applications.save(application);
        }
    }

    private void seedStudentRecords(List<Student> demoStudents) {
        LocalDate today = LocalDate.now();
        for (int i = 0; i < demoStudents.size(); i++) {
            Student student = demoStudents.get(i);
            BigDecimal semesterGpa = decimal(6.00, 9.80);
            for (int semester = 1; semester <= 6; semester++) {
                semesterGpa = semesterGpa.add(decimal(-0.45, 0.45)).max(new BigDecimal("5.00")).min(new BigDecimal("10.00"));
                AcademicRecord record = new AcademicRecord();
                record.student = student;
                record.semester = semester;
                record.cgpa = semesterGpa.setScale(2, java.math.RoundingMode.HALF_UP);
                record.attendancePercentage = decimal(70.00, 99.00);
                record.backlogs = RANDOM.nextInt(3);
                record.demoData = true;
                academicRecords.save(record);
            }

            for (int month = 0; month < 3; month++) {
                AttendanceRecord record = new AttendanceRecord();
                record.student = student;
                record.recordedOn = today.minusMonths(month);
                record.attendancePercentage = decimal(72.00, 99.00);
                record.demoData = true;
                attendanceRecords.save(record);
            }

            if (i < 36) {
                Project project = new Project();
                project.student = student;
                project.title = PROJECTS[i % PROJECTS.length];
                project.summary = "Sample student project demonstrating practical problem-solving and delivery.";
                project.technologies = SKILL_NAMES[i % SKILL_NAMES.length] + ", " + SKILL_NAMES[(i + 3) % SKILL_NAMES.length];
                project.completedOn = today.minusDays(30 + RANDOM.nextInt(600));
                project.demoData = true;
                projects.save(project);
            }
            if (i < 45) {
                Certification certification = new Certification();
                certification.student = student;
                certification.title = CERTIFICATIONS[i % CERTIFICATIONS.length];
                certification.issuer = new String[]{"NXTGEN Learning", "Open Skills Academy", "Campus Tech Guild"}[i % 3];
                certification.issuedOn = today.minusDays(15 + RANDOM.nextInt(700));
                certification.demoData = true;
                certifications.save(certification);
            }
            if (i < 40) {
                MentoringRecord mentoring = new MentoringRecord();
                mentoring.student = student;
                mentoring.sessionDate = today.minusDays(RANDOM.nextInt(180));
                mentoring.mentorName = FIRST_NAMES[(i + 5) % FIRST_NAMES.length] + " " + LAST_NAMES[(i + 9) % LAST_NAMES.length];
                mentoring.notes = MENTOR_NOTES[i % MENTOR_NOTES.length];
                mentoring.demoData = true;
                mentoringRecords.save(mentoring);
            }
        }
    }

    private User demoUser(String email, String role) {
        User user = new User();
        user.email = email.toLowerCase(Locale.ROOT);
        user.passwordHash = passwordEncoder.encode(demoPassword);
        user.role = role;
        user.demoData = true;
        return users.save(user);
    }

    private static String skillsForJob(List<Skill> demoSkills, int offset) {
        return demoSkills.get(offset % demoSkills.size()).name + ", "
                + demoSkills.get((offset + 3) % demoSkills.size()).name + ", "
                + demoSkills.get((offset + 6) % demoSkills.size()).name;
    }

    private static BigDecimal decimal(double min, double max) {
        double value = min + RANDOM.nextDouble() * (max - min);
        return BigDecimal.valueOf(value).setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
