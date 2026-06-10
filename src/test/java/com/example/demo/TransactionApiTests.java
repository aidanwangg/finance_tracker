package com.example.demo;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class TransactionApiTests {

    @Autowired
    private MockMvc mockMvc;

    private String json(String description, String amount, String category) {
        return """
                {"description":"%s","amount":%s,"category":"%s","date":"2026-06-01"}
                """.formatted(description, amount, category);
    }

    @Test
    void createListAndSummarize() throws Exception {
        mockMvc.perform(post("/transactions").contentType(MediaType.APPLICATION_JSON)
                .content(json("Paycheck", "2000.00", "INCOME")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").exists());

        mockMvc.perform(post("/transactions").contentType(MediaType.APPLICATION_JSON)
                .content(json("Grocery run", "-84.50", "FOOD")))
                .andExpect(status().isCreated());

        // Summary: income 2000, expenses 84.50, net 1915.50
        mockMvc.perform(get("/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome", is(2000.00)))
                .andExpect(jsonPath("$.totalExpenses", is(84.50)))
                .andExpect(jsonPath("$.netBalance", is(1915.50)));

        // Category filter returns only the FOOD transaction
        mockMvc.perform(get("/transactions").param("category", "FOOD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(1)))
                .andExpect(jsonPath("$[0].category", is("FOOD")));
    }

    @Test
    void validationRejectsMissingFields() throws Exception {
        mockMvc.perform(post("/transactions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"\",\"category\":\"FOOD\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));
    }

    @Test
    void deleteMissingReturnsNotFound() throws Exception {
        mockMvc.perform(delete("/transactions/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }
}
