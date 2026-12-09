package com.personalfinancemanagement.presentation;

import com.personalfinancemanagement.domain.movement.MovementType;
import com.personalfinancemanagement.infrastructure.persistence.CategoryJpaRepository;
import com.personalfinancemanagement.infrastructure.persistence.FixedExpenseDraftJpaRepository;
import com.personalfinancemanagement.infrastructure.persistence.FixedExpenseTemplateJpaRepository;
import com.personalfinancemanagement.infrastructure.persistence.FinancialMovementJpaRepository;
import com.personalfinancemanagement.infrastructure.persistence.LoanJpaRepository;
import com.personalfinancemanagement.infrastructure.persistence.ShoppingListItemJpaRepository;
import com.personalfinancemanagement.infrastructure.persistence.StoreJpaRepository;
import com.personalfinancemanagement.infrastructure.persistence.UserJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:monthly-planning-migration;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.liquibase.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class MonthlyPlanningWebFlowTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserJpaRepository users;
    @Autowired private CategoryJpaRepository categories;
    @Autowired private ShoppingListItemJpaRepository shoppingItems;
    @Autowired private FixedExpenseDraftJpaRepository expenseDrafts;
    @Autowired private FixedExpenseTemplateJpaRepository expenseTemplates;
    @Autowired private FinancialMovementJpaRepository movements;
    @Autowired private StoreJpaRepository stores;
    @Autowired private LoanJpaRepository loans;

    @Test
    void monthlyShoppingAndExpenseDraftsCanBeSavedAndConfirmedWithoutChangingThePriorMonth() throws Exception {
        String email = "monthly-flow@example.com";
        String password = "secure-test-password";
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mostrar contraseña")));
        mockMvc.perform(post("/register")
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("email", email)
                        .param("password", password)
                        .param("displayName", "Test User"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        MvcResult login = mockMvc.perform(post("/login")
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("username", email)
                        .param("password", password))
                .andExpect(authenticated())
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        long userId = users.findByEmailIgnoreCase(email).orElseThrow().getId();
        long expenseCategory = categories.findByUserIdAndMovementTypeAndActiveTrueOrderByName(userId, MovementType.EXPENSE)
                .get(0).getId();

        mockMvc.perform(get("/loans").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Préstamos")));
        mockMvc.perform(post("/loans").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("direction", "LENT").param("personName", "Ana")
                        .param("description", "Préstamo para viaje").param("amount", "600.00")
                        .param("installments", "6").param("loanDate", "2026-11-15")
                        .param("notes", "Devolver en seis meses"))
                .andExpect(status().is3xxRedirection());
        var loan = loans.findByUserIdOrderByLoanDateDescIdDesc(userId).get(0);
        org.junit.jupiter.api.Assertions.assertEquals(6, loan.getInstallments());
        org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("600.00"), loan.getAmount());
        org.junit.jupiter.api.Assertions.assertEquals("2026-11-15", loan.getLoanDate().toString());
        mockMvc.perform(post("/loans/{id}", loan.getId()).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("direction", "BORROWED").param("personName", "Ana")
                        .param("description", "Préstamo actualizado").param("amount", "500.00")
                        .param("installments", "5").param("loanDate", "2026-11-15").param("notes", "Actualizado"))
                .andExpect(status().is3xxRedirection());
        var updatedLoan = loans.findById(loan.getId()).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals("BORROWED", updatedLoan.getDirection().name());
        org.junit.jupiter.api.Assertions.assertEquals("Préstamo actualizado", updatedLoan.getDescription());
        org.junit.jupiter.api.Assertions.assertEquals(5, updatedLoan.getInstallments());

        mockMvc.perform(post("/stores").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()).param("name", "Mercadona"))
                .andExpect(status().is3xxRedirection());
        var store = stores.findByUserIdAndActiveTrueOrderByName(userId).get(0);
        mockMvc.perform(get("/stores").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mercadona")));
        mockMvc.perform(get("/shopping-list").session(session).param("period", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mercadona")));
        mockMvc.perform(post("/stores/{id}", store.getId()).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()).param("name", "Mercadona"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/stores/{id}", store.getId()).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()).param("name", "Mercadona Centro"))
                .andExpect(status().is3xxRedirection());
        org.junit.jupiter.api.Assertions.assertEquals("Mercadona Centro",
                stores.findById(store.getId()).orElseThrow().getName());

        mockMvc.perform(get("/shopping-list").session(session).param("period", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lista de compras mensual")));
        mockMvc.perform(post("/shopping-list/items").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("period", "2026-12").param("name", "Arroz").param("quantity", "2")
                        .param("unitPrice", "1.98").param("storeName", "Mercadona").param("notes", "Largo"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/shopping-list/import").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("period", "2026-12")
                        .param("pastedItems", "Producto\tCantidad\tPrecio Por Unidad\tTotal\tTienda\tObservaciones\n" +
                                "Coca Cola\t4,00\t1,98 €\t7,90\tMercadona\tMaracuya"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/shopping-list").session(session).param("period", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Coca Cola")))
                .andExpect(content().string(containsString("Arroz")));
        var imported = shoppingItems.findAll().stream()
                .filter(row -> row.getProductName().equals("Coca Cola")).findFirst().orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("7.92"),
                imported.getQuantity().multiply(imported.getUnitPrice()).setScale(2));

        var item = shoppingItems.findAll().stream()
                .filter(row -> row.getProductName().equals("Arroz")).findFirst().orElseThrow();
        mockMvc.perform(post("/shopping-list/items/{id}", item.getId()).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("period", "2026-12").param("name", "Arroz").param("quantity", "2")
                        .param("unitPrice", "1.98").param("storeName", "Mercadona").param("notes", "Largo")
                        .param("purchased", "true"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/shopping-list/register-purchases").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("period", "2026-12").param("categoryId", Long.toString(expenseCategory)))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/fixed-expenses/templates").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("description", "Luz").param("amount", "45.00")
                        .param("expenseType", "VARIABLE").param("categoryId", Long.toString(expenseCategory))
                        .param("paymentMethod", "ABANCA"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/fixed-expenses/templates").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("description", "Seguro coche").param("amount", "30.00")
                        .param("expenseType", "FIXED").param("categoryId", Long.toString(expenseCategory)))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/fixed-expenses/templates").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("description", "Alquiler Piso").param("amount", "1085.00")
                        .param("expenseType", "FIXED").param("categoryId", Long.toString(expenseCategory)))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/fixed-expenses/templates").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("description", "Gasto adicional").param("amount", "12.00")
                        .param("expenseType", "VARIABLE").param("categoryId", Long.toString(expenseCategory)))
                .andExpect(status().is3xxRedirection());
        org.junit.jupiter.api.Assertions.assertTrue(expenseDrafts
                .findByUserIdAndYearAndMonthOrderByDescription(userId, 2026, 12).isEmpty());
        mockMvc.perform(get("/fixed-expenses/templates").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mis plantillas")))
                .andExpect(content().string(containsString("Seguro coche")))
                .andExpect(content().string(containsString("no se añaden automáticamente")));
        mockMvc.perform(post("/fixed-expenses/drafts/generate/FIXED").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()).param("period", "2026-12"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/fixed-expenses/drafts/generate/VARIABLE").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()).param("period", "2026-12"))
                .andExpect(status().is3xxRedirection());
        org.junit.jupiter.api.Assertions.assertEquals(4,
                expenseDrafts.findByUserIdAndYearAndMonthAndActiveTrueOrderByDescription(userId, 2026, 12).size());
        mockMvc.perform(get("/fixed-expenses").session(session).param("period", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Gastos de")))
                .andExpect(content().string(containsString("Seguro coche")))
                .andExpect(content().string(containsString("Confirmar todos los gastos")))
                .andExpect(content().string(containsString("Gestionar plantillas")))
                .andExpect(content().string(containsString("data-expense-filter=\"FIXED\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("¿Eliminar esta plantilla?"))));

        var decemberDrafts = expenseDrafts.findByUserIdAndYearAndMonthOrderByDescription(userId, 2026, 12);
        var draft = decemberDrafts.stream()
                .filter(row -> row.getDescription().equals("Luz")).findFirst().orElseThrow();
        var removableDraft = decemberDrafts.stream()
                .filter(row -> row.getDescription().equals("Seguro coche")).findFirst().orElseThrow();
        mockMvc.perform(post("/fixed-expenses/drafts/{id}/remove", removableDraft.getId()).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()).param("period", "2026-12"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/fixed-expenses").session(session).param("period", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Gastos de")));
        org.junit.jupiter.api.Assertions.assertTrue(expenseDrafts
                .findByUserIdAndYearAndMonthAndActiveTrueOrderByDescription(userId, 2026, 12).stream()
                .noneMatch(row -> row.getDescription().equals("Seguro coche")));
        mockMvc.perform(post("/fixed-expenses/drafts/generate/FIXED").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()).param("period", "2027-01"))
                .andExpect(status().is3xxRedirection());
        org.junit.jupiter.api.Assertions.assertTrue(expenseDrafts
                .findByUserIdAndYearAndMonthAndActiveTrueOrderByDescription(userId, 2027, 1).stream()
                .anyMatch(row -> row.getDescription().equals("Seguro coche")));
        mockMvc.perform(post("/fixed-expenses/drafts/{id}/remove", removableDraft.getId()).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()).param("period", "2026-12"))
                .andExpect(status().is3xxRedirection());
        long movementCountBeforeRemovedDraftRegistration = movements.count();
        mockMvc.perform(post("/fixed-expenses/drafts/{id}/register", removableDraft.getId()).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()).param("period", "2026-12"))
                .andExpect(status().is3xxRedirection());
        org.junit.jupiter.api.Assertions.assertEquals(movementCountBeforeRemovedDraftRegistration, movements.count());
        mockMvc.perform(post("/fixed-expenses/drafts/generate/FIXED").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()).param("period", "2026-12"))
                .andExpect(status().is3xxRedirection());
        org.junit.jupiter.api.Assertions.assertTrue(expenseDrafts
                .findByUserIdAndYearAndMonthAndActiveTrueOrderByDescription(userId, 2026, 12).stream()
                .noneMatch(row -> row.getDescription().equals("Seguro coche")));
        mockMvc.perform(post("/fixed-expenses/drafts/{id}/register", draft.getId()).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("period", "2026-12").param("description", "Luz")
                        .param("amount", "50.00").param("expenseType", "VARIABLE")
                        .param("categoryId", Long.toString(expenseCategory)).param("paymentMethod", "ABANCA"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/fixed-expenses?period=2026-12#monthly-expenses"))
                .andExpect(flash().attribute("successMessage", "Gasto registrado."));
        mockMvc.perform(get("/fixed-expenses").session(session).param("period", "2026-12")
                        .flashAttr("successMessage", "Gasto registrado."))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Gasto registrado.")))
                .andExpect(content().string(containsString("actionToast")));
        mockMvc.perform(post("/fixed-expenses/drafts/generate/VARIABLE").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()).param("period", "2027-01"))
                .andExpect(status().is3xxRedirection());
        var januaryDraft = expenseDrafts.findByUserIdAndYearAndMonthOrderByDescription(userId, 2027, 1).stream()
                .filter(row -> row.getDescription().equals("Luz")).findFirst().orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("50.00"), januaryDraft.getAmount());
        mockMvc.perform(post("/fixed-expenses/drafts/{id}", januaryDraft.getId()).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("period", "2027-01").param("description", "Luz")
                        .param("amount", "55.00").param("expenseType", "VARIABLE")
                        .param("categoryId", Long.toString(expenseCategory)).param("paymentMethod", "ABANCA"))
                .andExpect(status().is3xxRedirection());
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("50.00"),
                expenseDrafts.findByUserIdAndYearAndMonthOrderByDescription(userId, 2026, 12).stream()
                        .filter(row -> row.getDescription().equals("Luz")).findFirst().orElseThrow().getAmount());
        mockMvc.perform(get("/movements").session(session).param("period", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Editar")));

        var movement = movements.findAll().get(0);
        mockMvc.perform(get("/movements/{id}/edit", movement.getId()).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Editar gasto")));
        mockMvc.perform(post("/movements/{id}", movement.getId()).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("type", "EXPENSE").param("description", "Compra editada").param("amount", "4.50")
                        .param("movementDate", "2026-12-31").param("categoryId", Long.toString(expenseCategory))
                        .param("expenseType", "VARIABLE").param("paymentMethod", "BBVA")
                        .param("notes", "Corregido"))
                .andExpect(status().is3xxRedirection());

        org.junit.jupiter.api.Assertions.assertEquals("Compra editada",
                movements.findById(movement.getId()).orElseThrow().getDescription());
        org.junit.jupiter.api.Assertions.assertEquals(2, movements.count());

        mockMvc.perform(post("/fixed-expenses/drafts/register-all").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()).param("period", "2026-12"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/fixed-expenses?period=2026-12#monthly-expenses"))
                .andExpect(flash().attribute("successMessage", "Se confirmaron 2 gastos."));
        var additionalDraft = expenseDrafts.findByUserIdAndYearAndMonthOrderByDescription(userId, 2026, 12).stream()
                .filter(row -> row.getDescription().equals("Gasto adicional")).findFirst().orElseThrow();
        long additionalMovementId = additionalDraft.getMovement().getId();
        mockMvc.perform(post("/fixed-expenses/drafts/{id}", additionalDraft.getId()).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("period", "2026-12").param("description", "Gasto editado")
                        .param("amount", "15.00").param("expenseType", "VARIABLE")
                        .param("categoryId", Long.toString(expenseCategory)).param("paymentMethod", "BBVA")
                        .param("notes", "Editado luego de confirmar"))
                .andExpect(status().is3xxRedirection());
        var updatedMovement = movements.findById(additionalMovementId).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals("Gasto editado", updatedMovement.getDescription());
        org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("15.00"), updatedMovement.getAmount());
        long movementCountBeforeUnlisting = movements.count();
        mockMvc.perform(post("/fixed-expenses/drafts/{id}/remove", additionalDraft.getId()).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()).param("period", "2026-12"))
                .andExpect(status().is3xxRedirection());
        org.junit.jupiter.api.Assertions.assertEquals(movementCountBeforeUnlisting, movements.count());
        org.junit.jupiter.api.Assertions.assertTrue(expenseDrafts.findById(additionalDraft.getId()).orElseThrow().getMovement() != null);

        var insuranceDraft = expenseDrafts.findByUserIdAndYearAndMonthOrderByDescription(userId, 2026, 12).stream()
                .filter(row -> row.getDescription().equals("Seguro coche")).findFirst().orElseThrow();
        long insuranceTemplateId = insuranceDraft.getTemplate().getId();
        mockMvc.perform(post("/fixed-expenses/templates/{id}/delete", insuranceTemplateId).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection());
        var retainedInsuranceDraft = expenseDrafts.findById(insuranceDraft.getId()).orElseThrow();
        org.junit.jupiter.api.Assertions.assertNull(retainedInsuranceDraft.getTemplate());
        org.junit.jupiter.api.Assertions.assertTrue(expenseTemplates.findById(insuranceTemplateId).isEmpty());
        mockMvc.perform(post("/fixed-expenses/drafts/generate/FIXED").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()).param("period", "2027-01"))
                .andExpect(status().is3xxRedirection());
        org.junit.jupiter.api.Assertions.assertTrue(expenseDrafts
                .findByUserIdAndYearAndMonthAndActiveTrueOrderByDescription(userId, 2027, 1).stream()
                .anyMatch(row -> row.getDescription().equals("Seguro coche")));
        org.junit.jupiter.api.Assertions.assertTrue(expenseDrafts
                .findByUserIdAndYearAndMonthAndActiveTrueOrderByDescription(userId, 2027, 1).stream()
                .anyMatch(row -> row.getDescription().equals("Alquiler Piso")
                        && row.getExpenseType() == com.personalfinancemanagement.domain.movement.ExpenseType.FIXED));

        mockMvc.perform(post("/stores/{id}/deactivate", store.getId()).session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/shopping-list").session(session).param("period", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Mercadona Centro"))));
        mockMvc.perform(post("/stores").session(session)
                        .with(SecurityMockMvcRequestPostProcessors.csrf()).param("name", "Mercadona Centro"))
                .andExpect(status().is3xxRedirection());
        org.junit.jupiter.api.Assertions.assertTrue(stores.findById(store.getId()).orElseThrow().isActive());
    }
}
