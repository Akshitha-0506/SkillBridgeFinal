package com.portal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import com.portal.entity.*;
import com.portal.repository.*;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

class DemoDataInitializerTest {
    @Test
    void refreshesExistingDemoPasswordWithoutTouchingOtherAccounts() {
        User demoUser = new User();
        demoUser.id = 1L;
        demoUser.email = "student001@demo.nxtgen.invalid";
        demoUser.role = "STUDENT";
        demoUser.passwordHash = "outdated-hash";
        demoUser.demoData = true;

        UserRepository users = mock(UserRepository.class);
        CollegeRepository colleges = mock(CollegeRepository.class);
        CompanyRepository companies = mock(CompanyRepository.class);
        StudentRepository students = mock(StudentRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(users.count()).thenReturn(1L);
        when(users.findByEmailIgnoreCase(demoUser.email)).thenReturn(Optional.of(demoUser));
        when(users.findByEmailIgnoreCase("college01@demo.nxtgen.invalid")).thenReturn(Optional.empty());
        when(users.findByEmailIgnoreCase("company01@demo.nxtgen.invalid")).thenReturn(Optional.empty());
        when(students.findByUser_Id(1L)).thenReturn(Optional.of(new Student()));
        when(passwordEncoder.matches("Demo@Portal2026", "outdated-hash")).thenReturn(false);
        when(passwordEncoder.encode("Demo@Portal2026")).thenReturn("current-hash");
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        initializer(users, colleges, companies, students, passwordEncoder).run(mock(ApplicationArguments.class));

        assertEquals("current-hash", demoUser.passwordHash);
        verify(users).save(demoUser);
        verify(users, never()).findAll();
    }

    @Test
    void createsMissingDemoLoginsAndTheirProfilesWhenRegularAccountsExist() {
        UserRepository users = mock(UserRepository.class);
        CollegeRepository colleges = mock(CollegeRepository.class);
        CompanyRepository companies = mock(CompanyRepository.class);
        StudentRepository students = mock(StudentRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(users.count()).thenReturn(1L);
        when(users.findByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(passwordEncoder.encode("Demo@Portal2026")).thenReturn("encoded-demo-password");

        initializer(users, colleges, companies, students, passwordEncoder).run(mock(ApplicationArguments.class));

        verify(users, times(3)).save(argThat(user -> user.demoData
                && user.passwordHash.equals("encoded-demo-password")));
        verify(students).save(argThat(student -> student.demoData
                && student.user.email.equals("student001@demo.nxtgen.invalid")));
        verify(colleges).save(argThat(college -> college.demoData
                && college.user.email.equals("college01@demo.nxtgen.invalid")));
        verify(companies).save(argThat(company -> company.demoData
                && company.user.email.equals("company01@demo.nxtgen.invalid")));
    }

    private static DemoDataInitializer initializer(UserRepository users, CollegeRepository colleges,
            CompanyRepository companies, StudentRepository students, PasswordEncoder passwordEncoder) {
        return new DemoDataInitializer(users, colleges, companies, students, null, null, null, null,
                null, null, null, null, null, null, null, null, passwordEncoder, "Demo@Portal2026");
    }
}
