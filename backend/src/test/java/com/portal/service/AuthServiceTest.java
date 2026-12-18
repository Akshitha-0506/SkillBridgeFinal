package com.portal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.portal.entity.*;
import com.portal.repository.*;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {
    @Test
    void loginAccountListIncludesOnlyDemoAccountsForEachRole() {
        College demoCollege = new College();
        demoCollege.user = user("demo-college@example.invalid");
        demoCollege.collegeName = "Demo College";
        demoCollege.demoData = true;
        College registeredCollege = new College();
        registeredCollege.user = user("registered-college@example.invalid");
        registeredCollege.collegeName = "Registered College";

        Student demoStudent = new Student();
        demoStudent.user = user("demo-student@example.invalid");
        demoStudent.fullName = "Demo Student";
        demoStudent.demoData = true;
        Student registeredStudent = new Student();
        registeredStudent.user = user("registered-student@example.invalid");
        registeredStudent.fullName = "Registered Student";

        Company demoCompany = new Company();
        demoCompany.user = user("demo-company@example.invalid");
        demoCompany.companyName = "Demo Company";
        demoCompany.demoData = true;
        Company registeredCompany = new Company();
        registeredCompany.user = user("registered-company@example.invalid");
        registeredCompany.companyName = "Registered Company";

        CollegeRepository colleges = mock(CollegeRepository.class);
        StudentRepository students = mock(StudentRepository.class);
        CompanyRepository companies = mock(CompanyRepository.class);
        when(colleges.findAll()).thenReturn(List.of(demoCollege, registeredCollege));
        when(students.findAll()).thenReturn(List.of(demoStudent, registeredStudent));
        when(companies.findAll()).thenReturn(List.of(demoCompany, registeredCompany));

        AuthService service = new AuthService(mock(UserRepository.class), colleges, students, companies,
                mock(PasswordEncoder.class), mock(JwtService.class));

        Map<String, Object> accounts = service.listLoginAccounts();

        assertEquals(List.of("demo-college@example.invalid"), emails(accounts, "colleges"));
        assertEquals(List.of("demo-student@example.invalid"), emails(accounts, "students"));
        assertEquals(List.of("demo-company@example.invalid"), emails(accounts, "companies"));
    }

    private static User user(String email) {
        User user = new User();
        user.email = email;
        return user;
    }

    private static List<String> emails(Map<String, Object> accounts, String role) {
        return ((List<?>) accounts.get(role)).stream()
                .map(item -> (String) ((Map<?, ?>) item).get("email"))
                .toList();
    }
}
