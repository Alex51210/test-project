package com.example.test_task.service;

import com.example.test_task.model.Employee;
import com.example.test_task.model.RequestStatus;
import com.example.test_task.repository.EmployeeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class TestDataGenerationService {

    private static final Logger log = LoggerFactory.getLogger(TestDataGenerationService.class);

    private static final String[] DEPARTMENTS = {
            "IT", "HR", "Finance", "Marketing", "Sales",
            "Legal", "Support", "Engineering", "Design", "Operations",
            "Logistics", "Security", "QA", "DevOps", "Analytics"
    };

    private static final String[] POSITIONS = {
            "Developer", "Manager", "Analyst", "Engineer", "Director",
            "Consultant", "Lead", "Specialist", "Architect", "Coordinator"
    };

    private static final String[] FIRST_NAMES = {
            "Alexander", "Sergey", "Dmitry", "Andrey", "Nikolay",
            "Ivan", "Mikhail", "Alexey", "Kirill", "Maxim",
            "Anna", "Maria", "Elena", "Olga", "Tatiana",
            "Natalia", "Irina", "Ekaterina", "Svetlana", "Julia"
    };

    private static final String[] LAST_NAMES = {
            "Ivanov", "Petrov", "Sidorov", "Smirnov", "Kuznetsov",
            "Popov", "Vasiliev", "Sokolov", "Mikhailov", "Novikov",
            "Morozov", "Volkov", "Alekseev", "Lebedev", "Semenov",
            "Yakovlev", "Grigoriev", "Stepanov", "Nikolaev", "Orlov"
    };

    private static final String[] PATRONYMIC = {
            "A.", "B.", "V.", "G.", "D.", "E.", "Z.", "I.", "K.", "L."
    };

    private static final String[] DESCRIPTIONS = {
            "Fix production bug", "Update documentation", "Implement new feature",
            "Code review", "Database migration", "Performance optimization",
            "Security audit", "Deploy to staging", "Configure monitoring",
            "Write unit tests", "Refactor module", "Setup CI/CD pipeline",
            "Investigate incident", "Update dependencies", "Design API endpoint",
            "Create dashboard", "Automate backup", "Optimize queries",
            "Prepare report", "Conduct training"
    };

    private final EmployeeRepository employeeRepository;
    private final JdbcTemplate jdbcTemplate;

    public TestDataGenerationService(EmployeeRepository employeeRepository, JdbcTemplate jdbcTemplate) {
        this.employeeRepository = employeeRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public String generate(int employeeCount, int requestCount) {
        long start = System.currentTimeMillis();

        List<Employee> employees = generateEmployees(employeeCount);
        long employeeTime = System.currentTimeMillis() - start;
        log.info("Generated {} employees in {} ms", employeeCount, employeeTime);

        long reqStart = System.currentTimeMillis();
        generateRequests(employees, requestCount);
        long reqTime = System.currentTimeMillis() - reqStart;
        log.info("Generated {} requests in {} ms", requestCount, reqTime);

        long totalTime = System.currentTimeMillis() - start;
        return String.format(
                "Generated %d employees (%d ms) and %d requests (%d ms). Total: %d ms.",
                employeeCount, employeeTime, requestCount, reqTime, totalTime);
    }

    private List<Employee> generateEmployees(int count) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        List<Employee> employees = new ArrayList<>(count);

        for (int i = 0; i < count; i++) {
            String first = FIRST_NAMES[rnd.nextInt(FIRST_NAMES.length)];
            String last = LAST_NAMES[rnd.nextInt(LAST_NAMES.length)];
            String patronymic = PATRONYMIC[rnd.nextInt(PATRONYMIC.length)];
            String fullName = last + " " + first + " " + patronymic;

            String dept = DEPARTMENTS[rnd.nextInt(DEPARTMENTS.length)];
            String pos = POSITIONS[rnd.nextInt(POSITIONS.length)];

            employees.add(new Employee(fullName, dept, pos));
        }
        return employeeRepository.saveAll(employees);
    }

    private void generateRequests(List<Employee> employees, int count) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        String sql = "INSERT INTO requests (number, created_at, author_id, performer_id, description, deadline, status) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";

        List<Object[]> batch = new ArrayList<>(1000);
        LocalDate now = LocalDate.now();

        for (int i = 0; i < count; i++) {
            Employee author = employees.get(rnd.nextInt(employees.size()));
            Employee performer = employees.get(rnd.nextInt(employees.size()));

            String number = String.format("REQ-%07d", i + 1);
            long createdAtEpoch = System.currentTimeMillis() - rnd.nextLong(365L * 24 * 60 * 60 * 1000);
            Timestamp createdAt = new Timestamp(createdAtEpoch);

            LocalDate deadline = now.minusDays(rnd.nextInt(365))
                    .plusDays(rnd.nextInt(60));

            int statusRoll = rnd.nextInt(100);
            RequestStatus status;
            if (statusRoll < 20) {
                status = RequestStatus.NEW;
            } else if (statusRoll < 50) {
                status = RequestStatus.IN_PROGRESS;
            } else {
                status = RequestStatus.COMPLETED;
            }

            String desc = DESCRIPTIONS[rnd.nextInt(DESCRIPTIONS.length)];

            batch.add(new Object[]{number, createdAt, author.getId(), performer.getId(),
                    desc, Date.valueOf(deadline), status.name()});

            if (batch.size() >= 1000) {
                jdbcTemplate.batchUpdate(sql, batch);
                batch.clear();
                if ((i + 1) % 100_000 == 0) {
                    log.info("Progress: {}/{} requests", i + 1, count);
                }
            }
        }

        if (!batch.isEmpty()) {
            jdbcTemplate.batchUpdate(sql, batch);
        }
    }
}
