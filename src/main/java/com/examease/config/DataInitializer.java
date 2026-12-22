package com.examease.config;

import com.examease.entity.*;
import com.examease.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * Ensures required roles and platform metadata exist on startup.
 * Bootstraps an Admin account ONLY when ADMIN_EMAIL and ADMIN_PASSWORD env vars are supplied.
 * Seeds sample demo exams/users ONLY when app.seed.demo=true (dev profile).
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PlatformInfoRepository platformInfoRepository;
    private final ExamRepository examRepository;
    private final QuestionRepository questionRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    public DataInitializer(RoleRepository roleRepository,
                           UserRepository userRepository,
                           PlatformInfoRepository platformInfoRepository,
                           ExamRepository examRepository,
                           QuestionRepository questionRepository,
                           PasswordEncoder passwordEncoder,
                           AppProperties appProperties) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.platformInfoRepository = platformInfoRepository;
        this.examRepository = examRepository;
        this.questionRepository = questionRepository;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Role adminRole = ensureRole(RoleName.ROLE_ADMIN);
        Role teacherRole = ensureRole(RoleName.ROLE_TEACHER);
        Role studentRole = ensureRole(RoleName.ROLE_STUDENT);

        if (platformInfoRepository.findById(1L).isEmpty()) {
            PlatformInfo info = new PlatformInfo();
            info.setId(1L);
            info.setPlatformName(appProperties.getPlatform().getName());
            info.setTagline(appProperties.getPlatform().getTagline());
            info.setSupportEmail(appProperties.getPlatform().getSupportEmail());
            info.setAnnouncement(appProperties.getPlatform().getAnnouncement());
            platformInfoRepository.save(info);
        }

        // Safe environment-driven Admin bootstrap (no insecure hardcoded prod credentials)
        String adminEmail = appProperties.getBootstrap().getAdminEmail();
        String adminPassword = appProperties.getBootstrap().getAdminPassword();
        if (adminEmail != null && !adminEmail.isBlank() && adminPassword != null && !adminPassword.isBlank()) {
            if (!userRepository.existsByEmailIgnoreCase(adminEmail)) {
                User admin = new User();
                admin.setFullName(appProperties.getBootstrap().getAdminName());
                admin.setEmail(adminEmail.trim().toLowerCase());
                admin.setPasswordHash(passwordEncoder.encode(adminPassword));
                admin.setActive(true);
                admin.setRoles(Set.of(adminRole));
                userRepository.save(admin);
                log.info("Bootstrapped admin account for {}", adminEmail);
            }
        } else {
            log.info("ADMIN_EMAIL / ADMIN_PASSWORD not provided; skipping automatic admin bootstrap.");
        }

        if (appProperties.getSeed().isDemo() && examRepository.count() == 0) {
            seedDemoData(teacherRole, studentRole);
        }
    }

    private Role ensureRole(RoleName roleName) {
        return roleRepository.findByName(roleName)
            .orElseGet(() -> roleRepository.save(new Role(roleName)));
    }

    private void seedDemoData(Role teacherRole, Role studentRole) {
        User teacher = userRepository.findByEmailIgnoreCase("teacher.demo@examease.local")
            .orElseGet(() -> {
                User t = new User();
                t.setFullName("Prof. Ananya Sharma");
                t.setEmail("teacher.demo@examease.local");
                t.setPasswordHash(passwordEncoder.encode("DemoTeacher@123"));
                t.setActive(true);
                t.setRoles(Set.of(teacherRole));
                return userRepository.save(t);
            });

        userRepository.findByEmailIgnoreCase("student.demo@examease.local")
            .orElseGet(() -> {
                User s = new User();
                s.setFullName("Rohan Verma");
                s.setEmail("student.demo@examease.local");
                s.setPasswordHash(passwordEncoder.encode("DemoStudent@123"));
                s.setActive(true);
                s.setRoles(Set.of(studentRole));
                return userRepository.save(s);
            });

        Exam exam = new Exam();
        exam.setTitle("Foundations of DevOps – Unit Quiz 1");
        exam.setDescription("Covers Git branching, CI/CD pipelines with GitHub Actions, and Docker fundamentals.");
        exam.setInstructions("1. You have 15 minutes to complete 5 MCQs.\n2. Do not refresh unnecessarily; your timer is enforced on the server.\n3. Each question carries 2 marks. No negative marking.\n4. Once submitted, attempts cannot be retaken.");
        exam.setDurationMinutes(15);
        exam.setStartTime(LocalDateTime.now().minusHours(2));
        exam.setEndTime(LocalDateTime.now().plusDays(14));
        exam.setPublished(true);
        exam.setTeacher(teacher);
        exam = examRepository.save(exam);

        addQuestion(exam, "Which Git command merges a remote branch's changes after fetching them into your current branch?", 1,
            List.of("git pull", "git clone", "git init", "git status"), 0);
        addQuestion(exam, "Which file defines a GitHub Actions CI/CD workflow inside a repository?", 2,
            List.of("Jenkinsfile", ".gitlab-ci.yml", ".github/workflows/ci.yml", "docker-compose.yml"), 2);
        addQuestion(exam, "What ensures MySQL data persists even when the database container is recreated?", 3,
            List.of("Bridge network", "Docker named volume", "Container hostname", "Layer cache"), 1);
        addQuestion(exam, "How should a Spring Boot container reach a MySQL container on the same Docker Compose network?", 4,
            List.of("Using localhost:3306", "Using the MySQL service hostname (e.g., mysql:3306)", "Using host's Downloads path", "Using SSH tunnel only"), 1);
        addQuestion(exam, "Which Spring Boot Actuator endpoint is commonly used for container health checks?", 5,
            List.of("/api/admin/users", "/actuator/health", "/static/health.js", "/db/ping"), 1);

        exam.setTotalMarks(new BigDecimal("10.00"));
        examRepository.save(exam);
        log.info("Seeded development-only demo exam and accounts (app.seed.demo=true).");
    }

    private void addQuestion(Exam exam, String text, int order, List<String> opts, int correctIdx) {
        Question q = new Question();
        q.setExam(exam);
        q.setQuestionText(text);
        q.setMarks(new BigDecimal("2.00"));
        q.setDisplayOrder(order);
        for (int i = 0; i < opts.size(); i++) {
            Option o = new Option();
            o.setQuestion(q);
            o.setOptionText(opts.get(i));
            o.setCorrect(i == correctIdx);
            q.getOptions().add(o);
        }
        questionRepository.save(q);
    }
}
