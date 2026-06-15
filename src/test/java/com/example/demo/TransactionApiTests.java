package com.example.demo;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.example.demo.model.Category;
import com.example.demo.model.Transaction;
import com.example.demo.repository.TransactionRepository;

@SpringBootTest
@AutoConfigureMockMvc
class TransactionApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TransactionRepository repository;

    /** Each test starts from an empty table so assertions are deterministic. */
    @BeforeEach
    void clearDatabase() {
        repository.deleteAll();
    }

    private String json(String description, String amount, String category, String date) {
        return """
                {"description":"%s","amount":%s,"category":"%s","date":"%s"}
                """.formatted(description, amount, category, date);
    }

    private Transaction seed(String description, String amount, Category category) {
        return repository.save(new Transaction(
                description, new BigDecimal(amount), category, LocalDate.of(2026, 6, 1)));
    }

    // --- POST /transactions -------------------------------------------------

    @Test
    void createReturns201WithLocationAndBody() throws Exception {
        mockMvc.perform(post("/transactions").contentType(MediaType.APPLICATION_JSON)
                .content(json("Paycheck", "2000.00", "INCOME", "2026-06-01")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/transactions/")))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.description", is("Paycheck")))
                .andExpect(jsonPath("$.amount", is(2000.00)))
                .andExpect(jsonPath("$.category", is("INCOME")))
                .andExpect(jsonPath("$.date", is("2026-06-01")));
    }

    @Test
    void createPersistsTheTransaction() throws Exception {
        mockMvc.perform(post("/transactions").contentType(MediaType.APPLICATION_JSON)
                .content(json("Coffee", "-4.25", "FOOD", "2026-06-02")))
                .andExpect(status().isCreated());

        assertOneRow("Coffee", new BigDecimal("-4.25"), Category.FOOD);
    }

    @Test
    void createWithoutDateDefaultsToToday() throws Exception {
        mockMvc.perform(post("/transactions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"No date\",\"amount\":10.00,\"category\":\"OTHER\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.date", is(LocalDate.now().toString())));
    }

    // --- Validation ---------------------------------------------------------

    @Test
    void blankDescriptionIsRejected() throws Exception {
        mockMvc.perform(post("/transactions").contentType(MediaType.APPLICATION_JSON)
                .content(json("", "10.00", "FOOD", "2026-06-01")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", containsString("description")));
    }

    @Test
    void missingAmountIsRejected() throws Exception {
        mockMvc.perform(post("/transactions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"No amount\",\"category\":\"FOOD\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("amount")));
    }

    @Test
    void missingCategoryIsRejected() throws Exception {
        mockMvc.perform(post("/transactions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"No category\",\"amount\":10.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("category")));
    }

    @Test
    void unknownCategoryValueIsRejected() throws Exception {
        mockMvc.perform(post("/transactions").contentType(MediaType.APPLICATION_JSON)
                .content(json("Bad category", "10.00", "NOT_A_CATEGORY", "2026-06-01")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", containsString("category")))
                .andExpect(jsonPath("$.message", containsString("NOT_A_CATEGORY")));
    }

    @Test
    void malformedJsonBodyIsRejected() throws Exception {
        mockMvc.perform(post("/transactions").contentType(MediaType.APPLICATION_JSON)
                .content("{not valid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void unknownCategoryQueryParamIsRejected() throws Exception {
        mockMvc.perform(get("/transactions").param("category", "BOGUS"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", containsString("BOGUS")));
    }

    // --- GET /transactions --------------------------------------------------

    @Test
    void listIsEmptyWhenNoTransactions() throws Exception {
        mockMvc.perform(get("/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(0)));
    }

    @Test
    void listReturnsAllTransactions() throws Exception {
        seed("Paycheck", "2000.00", Category.INCOME);
        seed("Grocery run", "-84.50", Category.FOOD);
        seed("Bus pass", "-50.00", Category.TRANSPORT);

        mockMvc.perform(get("/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(3)));
    }

    @Test
    void categoryFilterReturnsOnlyMatching() throws Exception {
        seed("Paycheck", "2000.00", Category.INCOME);
        seed("Grocery run", "-84.50", Category.FOOD);
        seed("Restaurant", "-32.00", Category.FOOD);

        mockMvc.perform(get("/transactions").param("category", "FOOD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(2)))
                .andExpect(jsonPath("$[0].category", is("FOOD")))
                .andExpect(jsonPath("$[1].category", is("FOOD")));
    }

    @Test
    void categoryFilterWithNoMatchesReturnsEmpty() throws Exception {
        seed("Paycheck", "2000.00", Category.INCOME);

        mockMvc.perform(get("/transactions").param("category", "HEALTH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(0)));
    }

    // --- GET /summary -------------------------------------------------------

    @Test
    void summaryOfEmptyDatabaseIsAllZero() throws Exception {
        mockMvc.perform(get("/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome", is(0)))
                .andExpect(jsonPath("$.totalExpenses", is(0)))
                .andExpect(jsonPath("$.netBalance", is(0)));
    }

    @Test
    void summaryAggregatesIncomeExpensesAndNet() throws Exception {
        seed("Paycheck", "2000.00", Category.INCOME);
        seed("Side gig", "500.00", Category.INCOME);
        seed("Grocery run", "-84.50", Category.FOOD);
        seed("Rent", "-1200.00", Category.HOUSING);

        // income 2500.00, expenses 1284.50, net 1215.50
        mockMvc.perform(get("/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome", is(2500.00)))
                .andExpect(jsonPath("$.totalExpenses", is(1284.50)))
                .andExpect(jsonPath("$.netBalance", is(1215.50)));
    }

    @Test
    void summaryTreatsZeroAmountAsIncome() throws Exception {
        seed("Refund adjustment", "0.00", Category.OTHER);

        // A zero amount lands in the income branch (signum >= 0), so income is
        // 0.00 (scale 2 -> JSON 0.0) while untouched expenses stay 0 (scale 0).
        mockMvc.perform(get("/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome", is(0.0)))
                .andExpect(jsonPath("$.totalExpenses", is(0)))
                .andExpect(jsonPath("$.netBalance", is(0.0)));
    }

    // --- GET /transactions/{id} ---------------------------------------------

    @Test
    void getByIdReturnsTransaction() throws Exception {
        Transaction saved = seed("Paycheck", "2000.00", Category.INCOME);

        mockMvc.perform(get("/transactions/{id}", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(saved.getId().intValue())))
                .andExpect(jsonPath("$.description", is("Paycheck")))
                .andExpect(jsonPath("$.amount", is(2000.00)))
                .andExpect(jsonPath("$.category", is("INCOME")));
    }

    @Test
    void getByIdMissingReturnsNotFound() throws Exception {
        mockMvc.perform(get("/transactions/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", containsString("9999")));
    }

    // --- PUT /transactions/{id} ---------------------------------------------

    @Test
    void updateReplacesTransaction() throws Exception {
        Transaction saved = seed("Grocery run", "-84.50", Category.FOOD);

        mockMvc.perform(put("/transactions/{id}", saved.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json("Weekly groceries", "-92.00", "FOOD", "2026-06-05")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(saved.getId().intValue())))
                .andExpect(jsonPath("$.description", is("Weekly groceries")))
                .andExpect(jsonPath("$.amount", is(-92.00)))
                .andExpect(jsonPath("$.date", is("2026-06-05")));

        assertOneRow("Weekly groceries", new BigDecimal("-92.00"), Category.FOOD);
    }

    @Test
    void updateMissingReturnsNotFound() throws Exception {
        mockMvc.perform(put("/transactions/9999")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json("Nothing", "10.00", "OTHER", "2026-06-05")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", containsString("9999")));
    }

    @Test
    void updateWithInvalidBodyIsRejected() throws Exception {
        Transaction saved = seed("Grocery run", "-84.50", Category.FOOD);

        mockMvc.perform(put("/transactions/{id}", saved.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json("", "10.00", "FOOD", "2026-06-05")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("description")));
    }

    // --- DELETE /transactions/{id} ------------------------------------------

    @Test
    void deleteRemovesTransaction() throws Exception {
        Transaction saved = seed("Grocery run", "-84.50", Category.FOOD);

        mockMvc.perform(delete("/transactions/{id}", saved.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/transactions"))
                .andExpect(jsonPath("$.length()", is(0)));
    }

    @Test
    void deleteMissingReturnsNotFound() throws Exception {
        mockMvc.perform(delete("/transactions/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", containsString("9999")));
    }

    private void assertOneRow(String description, BigDecimal amount, Category category) {
        var all = repository.findAll();
        org.junit.jupiter.api.Assertions.assertEquals(1, all.size());
        Transaction stored = all.get(0);
        org.junit.jupiter.api.Assertions.assertEquals(description, stored.getDescription());
        org.junit.jupiter.api.Assertions.assertEquals(0, amount.compareTo(stored.getAmount()));
        org.junit.jupiter.api.Assertions.assertEquals(category, stored.getCategory());
    }
}
