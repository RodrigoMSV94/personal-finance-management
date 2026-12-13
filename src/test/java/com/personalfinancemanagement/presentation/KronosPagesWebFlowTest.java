package com.personalfinancemanagement.presentation;

import com.personalfinancemanagement.infrastructure.persistence.UserJpaRepository;
import com.personalfinancemanagement.infrastructure.persistence.CategoryJpaRepository;
import com.personalfinancemanagement.infrastructure.persistence.FinancialMovementJpaRepository;
import com.personalfinancemanagement.infrastructure.persistence.FixedExpenseDraftJpaRepository;
import com.personalfinancemanagement.infrastructure.persistence.FuturePurchaseJpaRepository;
import com.personalfinancemanagement.infrastructure.persistence.ShoppingListJpaRepository;
import com.personalfinancemanagement.infrastructure.persistence.LoanJpaRepository;
import com.personalfinancemanagement.infrastructure.persistence.FixedExpenseTemplateJpaRepository;
import com.personalfinancemanagement.domain.movement.MovementType;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

import java.time.LocalDate;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:kronos-pages;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.liquibase.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class KronosPagesWebFlowTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserJpaRepository users;
    @Autowired private CategoryJpaRepository categories;
    @Autowired private ShoppingListJpaRepository shoppingLists;
    @Autowired private FinancialMovementJpaRepository movements;
    @Autowired private FuturePurchaseJpaRepository futurePurchases;
    @Autowired private FixedExpenseDraftJpaRepository drafts;
    @Autowired private FixedExpenseTemplateJpaRepository templates;
    @Autowired private LoanJpaRepository loans;

    @Test
    void loginPageUsesBundledKronosStylesWithoutRuntimeTailwindCdn() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/favicon.svg")))
                .andExpect(content().string(containsString("/css/kronos.css")))
                .andExpect(content().string(not(containsString("cdn.tailwindcss.com"))));
        mockMvc.perform(get("/login").secure(true))
                .andExpect(status().isOk())
                .andExpect(header().string("Strict-Transport-Security", containsString("max-age=31536000")))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
                .andExpect(header().string("Permissions-Policy",
                        "camera=(), microphone=(), geolocation=(), payment=()"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"));
        mockMvc.perform(get("/favicon.svg"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("image/svg+xml"))
                .andExpect(content().string(containsString("#F97316")));
        mockMvc.perform(get("/css/kronos.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(".bg-surface")))
                .andExpect(content().string(containsString("[hidden]{display:none!important}")));
    }

    @Test
    void registrationShowsTheActualInvalidFieldInsteadOfAlwaysBlamingPassword() throws Exception {
        String email = "duplicate-registration@example.com";
        mockMvc.perform(post("/register").with(csrf())
                        .param("email", email).param("password", "valid-pass-123")
                        .param("displayName", "Registration Tester"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/register").with(csrf())
                        .param("email", email).param("password", "another-valid-pass-123")
                        .param("displayName", "Registration Tester"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ya existe una cuenta con ese correo electrónico.")))
                .andExpect(content().string(containsString("name=\"password\" value=\"\"")))
                .andExpect(content().string(not(containsString("la contraseña debe tener entre 10 y 72 caracteres"))));
    }

    @Test
    void authenticatedUserCanRenderEveryKronosScreen() throws Exception {
        String email = "kronos-pages@example.com";
        String password = "secure-test-password";
        mockMvc.perform(post("/register").with(csrf())
                        .param("email", email).param("password", password).param("displayName", "Kronos Tester"))
                .andExpect(status().is3xxRedirection());
        MvcResult login = mockMvc.perform(post("/login").with(csrf())
                        .param("username", email).param("password", password))
                .andExpect(status().is3xxRedirection()).andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        for (String path : new String[]{"/dashboard", "/lienzo", "/gastos-fijos", "/lista-mensual",
                "/compras-futuras", "/prestamos"}) {
            mockMvc.perform(get(path).session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("/favicon.svg")))
                    .andExpect(content().string(containsString("data-kronos-menu-button")))
                    .andExpect(content().string(containsString("aria-label=\"Menú compacto\"")))
                    .andExpect(content().string(containsString("Cerrar sesión")));
        }
        mockMvc.perform(get("/movements").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/favicon.svg")))
                .andExpect(content().string(containsString("/css/kronos.css")))
                .andExpect(content().string(not(containsString("bootstrap"))));
        mockMvc.perform(get("/movements/new").session(session).param("type", "EXPENSE"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/favicon.svg")))
                .andExpect(content().string(containsString("KRONOS")))
                .andExpect(content().string(not(containsString("app.css"))));
        org.junit.jupiter.api.Assertions.assertTrue(users.findByEmailIgnoreCase(email).isPresent());
    }

    @Test
    void monthlyShoppingCanSyncWithoutDoubleCountingAndFuturePurchaseTransfersToCanvas() throws Exception {
        String email = "kronos-features@example.com";
        String password = "secure-test-password";
        mockMvc.perform(post("/register").with(csrf())
                        .param("email", email).param("password", password).param("displayName", "Kronos Features"))
                .andExpect(status().is3xxRedirection());
        MvcResult login = mockMvc.perform(post("/login").with(csrf())
                        .param("username", email).param("password", password))
                .andExpect(status().is3xxRedirection()).andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        long userId = users.findByEmailIgnoreCase(email).orElseThrow().getId();
        long categoryId = categories.findByUserIdAndMovementTypeAndActiveTrueOrderByName(userId, MovementType.EXPENSE)
                .get(0).getId();

        mockMvc.perform(post("/lista-mensual/items").session(session).with(csrf())
                        .param("period", "2026-12").param("name", "Arroz").param("quantity", "2")
                        .param("unitPrice", "3.25").param("purchased", "true"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/lista-mensual/include-purchased").session(session).with(csrf())
                        .param("period", "2026-12").param("categoryId", Long.toString(categoryId))
                        .param("include", "true"))
                .andExpect(status().is3xxRedirection());
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("6.50"),
                movements.sumOwned(userId, MovementType.EXPENSE, LocalDate.of(2026, 12, 1),
                        LocalDate.of(2027, 1, 1)));
        org.junit.jupiter.api.Assertions.assertTrue(shoppingLists.findByUserIdAndYearAndMonth(userId, 2026, 12)
                .orElseThrow().isIncludePurchasedAsVariable());
        mockMvc.perform(post("/lista-mensual/register-purchases").session(session).with(csrf())
                        .param("period", "2026-12").param("categoryId", Long.toString(categoryId)))
                .andExpect(status().is3xxRedirection());
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("6.50"),
                movements.sumOwned(userId, MovementType.EXPENSE, LocalDate.of(2026, 12, 1),
                        LocalDate.of(2027, 1, 1)));
        mockMvc.perform(get("/lista-mensual").session(session).param("period", "2026-12"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/dashboard").session(session).param("mode", "year").param("year", "2026"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/compras-futuras").session(session).with(csrf())
                        .param("name", "Auriculares").param("estimatedPrice", "49.99")
                        .param("priority", "HIGH").param("notes", "Cancelación de ruido"))
                .andExpect(status().is3xxRedirection());
        var purchase = futurePurchases.findByUserIdAndActiveTrueOrderByPriorityDescCreatedAtDesc(userId)
                .get(0);
        mockMvc.perform(get("/compras-futuras").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Editar compra")))
                .andExpect(content().string(containsString("Guardar cambios")));
        mockMvc.perform(post("/compras-futuras/{id}/edit", purchase.getId()).session(session).with(csrf())
                        .param("name", "Auriculares inalámbricos").param("estimatedPrice", "59.99")
                        .param("priority", "MEDIUM").param("notes", "Cancelación de ruido mejorada"))
                .andExpect(status().is3xxRedirection());
        purchase = futurePurchases.findByIdAndUserIdAndActiveTrue(purchase.getId(), userId).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals("Auriculares inalámbricos", purchase.getName());
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("59.99"), purchase.getEstimatedPrice());
        org.junit.jupiter.api.Assertions.assertEquals("MEDIUM", purchase.getPriority().name());
        org.junit.jupiter.api.Assertions.assertEquals("Cancelación de ruido mejorada", purchase.getNotes());
        mockMvc.perform(post("/compras-futuras/{id}/add-to-canvas", purchase.getId()).session(session).with(csrf())
                        .param("period", "2027-01").param("categoryId", Long.toString(categoryId)))
                .andExpect(status().is3xxRedirection());
        org.junit.jupiter.api.Assertions.assertTrue(futurePurchases
                .findByIdAndUserIdAndActiveTrue(purchase.getId(), userId).orElseThrow().isAddedToCanvas());
        org.junit.jupiter.api.Assertions.assertTrue(drafts
                .findByUserIdAndYearAndMonthAndActiveTrueOrderByDescription(userId, 2027, 1)
                .stream().anyMatch(draft -> draft.getDescription().equals("Auriculares inalámbricos")
                        && draft.getMovementType() == MovementType.EXPENSE
                        && draft.getExpenseType() == ExpenseType.VARIABLE));
        mockMvc.perform(get("/lienzo").session(session).param("period", "2027-01"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/compras-futuras").session(session))
                .andExpect(status().isOk());

        mockMvc.perform(post("/prestamos").session(session).with(csrf())
                        .param("direction", "LENT").param("personName", "Ana").param("description", "Préstamo personal")
                        .param("amount", "120").param("installments", "3").param("loanDate", "2026-12-01")
                        .param("notes", "Devolución acordada"))
                .andExpect(status().is3xxRedirection());
        var loan = loans.findByUserIdOrderByLoanDateDescIdDesc(userId).get(0);
        mockMvc.perform(get("/prestamos").session(session)).andExpect(status().isOk());
        mockMvc.perform(post("/prestamos/{id}/settle", loan.getId()).session(session).with(csrf()))
                .andExpect(status().is3xxRedirection());
        org.junit.jupiter.api.Assertions.assertTrue(loans.findByIdAndUserId(loan.getId(), userId)
                .orElseThrow().isSettled());
    }

    @Test
    void fixedDataCanBeAppliedWithMonthlyAmountWithoutChangingEarlierSnapshots() throws Exception {
        String email = "kronos-fixed-data@example.com";
        String password = "secure-test-password";
        mockMvc.perform(post("/register").with(csrf())
                        .param("email", email).param("password", password).param("displayName", "Fixed Data Tester"))
                .andExpect(status().is3xxRedirection());
        MvcResult login = mockMvc.perform(post("/login").with(csrf())
                        .param("username", email).param("password", password))
                .andExpect(status().is3xxRedirection()).andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        long userId = users.findByEmailIgnoreCase(email).orElseThrow().getId();
        long categoryId = categories.findByUserIdAndMovementTypeAndActiveTrueOrderByName(userId, MovementType.EXPENSE)
                .get(0).getId();

        mockMvc.perform(post("/fixed-expenses/templates").session(session).with(csrf())
                        .param("description", "Alquiler").param("amount", "800")
                        .param("categoryId", Long.toString(categoryId)).param("movementType", "EXPENSE")
                        .param("expenseType", "FIXED").param("paymentMethod", "CASH"))
                .andExpect(status().is3xxRedirection());
        var template = templates.findByUserIdAndActiveTrueOrderByDescription(userId).get(0);
        mockMvc.perform(get("/gastos-fijos").session(session).param("period", "2027-01"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Alquiler")));

        mockMvc.perform(post("/gastos-fijos/apply").session(session).with(csrf())
                        .param("period", "2027-01").param("templateIds", Long.toString(template.getId()))
                        .param("selectedTemplateIds", Long.toString(template.getId())).param("amounts", "750"))
                .andExpect(status().is3xxRedirection());
        var januaryDraft = drafts.findByUserIdAndYearAndMonthAndActiveTrueOrderByDescription(userId, 2027, 1)
                .get(0);
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("750.00"), januaryDraft.getAmount());

        mockMvc.perform(post("/fixed-expenses/templates/{id}", template.getId()).session(session).with(csrf())
                        .param("description", "Alquiler").param("amount", "825")
                        .param("categoryId", Long.toString(categoryId)).param("movementType", "EXPENSE")
                        .param("expenseType", "FIXED").param("paymentMethod", "CASH"))
                .andExpect(status().is3xxRedirection());
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("750.00"),
                drafts.findByIdAndUserId(januaryDraft.getId(), userId).orElseThrow().getAmount());
    }
}
