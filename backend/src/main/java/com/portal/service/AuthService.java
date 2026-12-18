package com.portal.service;

import com.portal.dto.AuthDtos.*;
import com.portal.entity.*;
import com.portal.repository.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private final UserRepository users;
    private final CollegeRepository colleges;
    private final StudentRepository students;
    private final CompanyRepository companies;
    private final PasswordEncoder passwords;
    private final JwtService jwt;

    public AuthService(UserRepository users, CollegeRepository colleges, StudentRepository students,
            CompanyRepository companies, PasswordEncoder passwords, JwtService jwt) {
        this.users = users; this.colleges = colleges; this.students = students;
        this.companies = companies; this.passwords = passwords; this.jwt = jwt;
    }

    @Transactional
    public AuthResponse register(CollegeRegistration request) {
        ensureEmailAvailable(request.email());
        if (colleges.existsByCollegeIdIgnoreCase(request.collegeId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "College ID is already registered");
        User user = createUser(request.email(), request.password(), "COLLEGE");
        College college = new College(); college.user = user; college.collegeName = request.collegeName();
        college.collegeId = request.collegeId(); college.universityName = request.universityName();
        college.address = request.address(); college.contactNumber = request.contactNumber(); colleges.save(college);
        return response(user, college.collegeName);
    }

    @Transactional
    public AuthResponse register(StudentRegistration request) {
        ensureEmailAvailable(request.email());
        if (students.existsByRollNumberIgnoreCase(request.rollNumber()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Roll number is already registered");
        User user = createUser(request.email(), request.password(), "STUDENT");
        Student student = new Student(); student.user = user; student.fullName = request.fullName();
        student.rollNumber = request.rollNumber(); student.collegeName = request.collegeName();
        student.branch = request.branch(); student.yearOfStudy = request.yearOfStudy();
        student.phoneNumber = request.phoneNumber(); students.save(student);
        return response(user, student.fullName);
    }

    @Transactional
    public AuthResponse register(CompanyRegistration request) {
        ensureEmailAvailable(request.email());
        User user = createUser(request.email(), request.password(), "COMPANY");
        Company company = new Company(); company.user = user; company.companyName = request.companyName();
        company.industryType = request.industryType(); company.website = request.website();
        company.location = request.location(); company.contactNumber = request.contactNumber(); companies.save(company);
        return response(user, company.companyName);
    }

    public AuthResponse login(LoginRequest request) {
        String role = request.role().toUpperCase(Locale.ROOT);
        User user = users.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!user.role.equals(role) || !passwords.matches(request.password(), user.passwordHash))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email, password or account type");
        String display = switch (role) {
            case "ADMIN" -> "Platform Administrator";
            case "COLLEGE" -> colleges.findByUser_Id(user.id).map(c -> c.collegeName).orElse("College");
            case "STUDENT" -> students.findByUser_Id(user.id).map(s -> s.fullName).orElse("Student");
            case "COMPANY" -> companies.findByUser_Id(user.id).map(c -> c.companyName).orElse("Company");
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported account type");
        };
        return response(user, display);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> listLoginAccounts() {
        List<Map<String, Object>> collegeList = colleges.findAll().stream()
                .filter(c -> c.demoData)
                .map(c -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", c.id);
                    item.put("role", "COLLEGE");
                    item.put("name", c.collegeName);
                    item.put("email", c.user.email);
                    item.put("meta", c.universityName + " · " + c.address);
                    item.put("demoData", true);
                    return item;
                }).toList();
        List<Map<String, Object>> studentList = students.findAll().stream()
                .filter(s -> s.demoData)
                .map(s -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", s.id);
                    item.put("role", "STUDENT");
                    item.put("name", s.fullName);
                    item.put("email", s.user.email);
                    item.put("meta", s.branch + " · " + s.collegeName);
                    item.put("demoData", true);
                    return item;
                }).toList();
        List<Map<String, Object>> companyList = companies.findAll().stream()
                .filter(c -> c.demoData)
                .map(c -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", c.id);
                    item.put("role", "COMPANY");
                    item.put("name", c.companyName);
                    item.put("email", c.user.email);
                    item.put("meta", c.industryType + " · " + c.location);
                    item.put("demoData", true);
                    return item;
                }).toList();
        List<Map<String, Object>> adminList = users.findAll().stream()
                .filter(u -> u.demoData && "ADMIN".equalsIgnoreCase(u.role))
                .map(u -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", u.id);
                    item.put("role", "ADMIN");
                    item.put("name", "Platform Administrator");
                    item.put("email", u.email);
                    item.put("meta", "Central Portal Governance & System Oversight");
                    item.put("demoData", true);
                    return item;
                }).toList();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("admins", adminList);
        result.put("colleges", collegeList);
        result.put("students", studentList);
        result.put("companies", companyList);
        return result;
    }

    private User createUser(String email, String password, String role) {
        User user = new User(); user.email = email.trim().toLowerCase(Locale.ROOT);
        user.passwordHash = passwords.encode(password); user.role = role; return users.save(user);
    }

    private void ensureEmailAvailable(String email) {
        if (users.existsByEmailIgnoreCase(email))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
    }

    private AuthResponse response(User user, String displayName) {
        return new AuthResponse(jwt.issue(user.id, user.email, user.role), user.id, user.email, user.role, displayName);
    }
}
