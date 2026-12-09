package com.personalfinancemanagement.infrastructure.persistence;

import com.personalfinancemanagement.application.port.FinancialMovementPort;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import com.personalfinancemanagement.domain.movement.FinancialMovement;
import com.personalfinancemanagement.domain.movement.MovementType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
class PostgresPersistenceIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.liquibase.url", POSTGRES::getJdbcUrl);
        registry.add("spring.liquibase.user", POSTGRES::getUsername);
        registry.add("spring.liquibase.password", POSTGRES::getPassword);
    }

    @Autowired
    private FinancialMovementPort movementPort;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private MockMvc mockMvc;

    @Test
    void liquibaseCreatesFinancialSchema() {
        Integer tableCount = jdbcTemplate.queryForObject("""
                select count(*) from information_schema.tables
                where table_schema = 'public' and table_name in ('users', 'categories', 'financial_movements', 'loans')
                """, Integer.class);
        assertEquals(4, tableCount);
    }

    @Test
    void aggregatesAndSearchesNeverCrossUserBoundaries() {
        long firstUser = createUser("first@example.test");
        long secondUser = createUser("second@example.test");
        long firstCategory = createCategory(firstUser, "Supermercado");
        long secondCategory = createCategory(secondUser, "Supermercado");
        LocalDate date = LocalDate.of(2026, 12, 9);

        movementPort.save(new FinancialMovement(null, firstUser, firstCategory, "Compra semanal",
                new BigDecimal("25.40"), MovementType.EXPENSE, date, null, ExpenseType.VARIABLE, false, null));
        movementPort.save(new FinancialMovement(null, secondUser, secondCategory, "Compra privada",
                new BigDecimal("91.00"), MovementType.EXPENSE, date, null, ExpenseType.VARIABLE, false, null));

        assertEquals(new BigDecimal("25.40"), movementPort.totalForUser(firstUser, MovementType.EXPENSE,
                date.withDayOfMonth(1), date.withDayOfMonth(1).plusMonths(1)));
        assertEquals(1, movementPort.findForUser(firstUser, date.withDayOfMonth(1),
                date.withDayOfMonth(1).plusMonths(1), null, 0, 20).totalElements());
    }

    @Test
    void redirectsUnauthenticatedVisitorsToLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    private long createUser(String email) {
        return jdbcTemplate.queryForObject("""
                insert into users(email, password_hash, display_name) values (?, ?, ?) returning id
                """, Long.class, email, "{bcrypt}unused-hash", "Test User");
    }

    private long createCategory(long userId, String name) {
        return jdbcTemplate.queryForObject("""
                insert into categories(user_id, name, movement_type) values (?, ?, 'EXPENSE') returning id
                """, Long.class, userId, name);
    }
}
