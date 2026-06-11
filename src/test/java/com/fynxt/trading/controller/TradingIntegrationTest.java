package com.fynxt.trading.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Full-stack integration tests using H2 in-memory DB.
 * Each test method is isolated via @Transactional (rolled back after).
 *
 * The @Order annotations define a logical narrative for readability, but since
 * each test is transactionally isolated, order does not affect correctness.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class TradingIntegrationTest {

    @Autowired MockMvc       mvc;
    @Autowired ObjectMapper  mapper;

    private static final String T001 = "T001";

    // ─── 1 · Place Order ─────────────────────────────────────────────────────

    @Test
    @Order(1)
    @DisplayName("POST /api/orders — places BUY order and returns 201")
    void placeOrder_buy_returns201() throws Exception {
        mvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(buyOrder(T001, "AAPL", "TECH", 50)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.side").value("BUY"))
                .andExpect(jsonPath("$.stock").value("AAPL"));
    }

	@Test
	@Order(2)
	@DisplayName("POST /api/orders - rejects 4th pending order with 422")
	void placeOrder_rejects_whenPendingLimitReached() throws Exception {

		String requestBody = buyOrder(T001, "AAPL", "TECH", 10);

		for (int i = 1; i <= 3; i++) {

			MvcResult result = mvc
					.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(requestBody))
					.andReturn();

			System.out.println("Request " + i);
			System.out.println("Status : " + result.getResponse().getStatus());
			System.out.println("Body   : " + result.getResponse().getContentAsString());

			assertEquals(201, result.getResponse().getStatus());
		}

		mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(requestBody))
				.andExpect(status().isUnprocessableEntity());
	}

    @Test
    @Order(3)
    @DisplayName("POST /api/orders — SELL rejected when no holdings")
    void placeOrder_sell_rejected_whenNoHoldings() throws Exception {
        mvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(sellOrder(T001, "AAPL", "TECH", 10)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Insufficient")));
    }

    // ─── 2 · Fill Order ──────────────────────────────────────────────────────

    @Test
    @Order(4)
    @DisplayName("PUT /api/orders/{id}/fill — fills PENDING order and updates portfolio")
    void fillOrder_updatesPortfolio() throws Exception {
        Long id = placeAndGetId(buyOrder(T001, "TSLA", "TECH", 80));

        mvc.perform(put("/api/orders/{id}/fill", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FILLED"));

        mvc.perform(get("/api/portfolio/{traderId}", T001))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.positions.TSLA").value(80));
    }

    @Test
    @Order(5)
    @DisplayName("PUT /api/orders/{id}/fill — returns 409 when order is CANCELLED")
    void fillOrder_returns409_whenAlreadyCancelled() throws Exception {
        Long id = placeAndGetId(buyOrder(T001, "AAPL", "TECH", 10));
        mvc.perform(put("/api/orders/{id}/cancel", id));

        mvc.perform(put("/api/orders/{id}/fill", id))
                .andExpect(status().isConflict());
    }

    // ─── 3 · Cancel Order ────────────────────────────────────────────────────

    @Test
    @Order(6)
    @DisplayName("PUT /api/orders/{id}/cancel — cancels PENDING order")
    void cancelOrder_success() throws Exception {
        Long id = placeAndGetId(buyOrder(T001, "MSFT", "TECH", 10));

        mvc.perform(put("/api/orders/{id}/cancel", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    @Order(7)
    @DisplayName("PUT /api/orders/{id}/cancel — returns 409 when order is already FILLED")
    void cancelOrder_returns409_whenFilled() throws Exception {
        Long id = placeAndGetId(buyOrder(T001, "AAPL", "TECH", 10));
        mvc.perform(put("/api/orders/{id}/fill", id));

        mvc.perform(put("/api/orders/{id}/cancel", id))
                .andExpect(status().isConflict());
    }

    // ─── 4 · Get Portfolio ───────────────────────────────────────────────────

    @Test
    @Order(8)
    @DisplayName("GET /api/portfolio/{traderId} — groups holdings by sector")
    void getPortfolio_sectorBreakdown() throws Exception {
        // Seed holdings directly
        addPosition(T001, "AAPL", "TECH",    150);
        addPosition(T001, "TSLA", "TECH",     80);
        addPosition(T001, "JPM",  "FINANCE",  40);

        mvc.perform(get("/api/portfolio/{traderId}", T001))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.positions.AAPL").value(150))
                .andExpect(jsonPath("$.positions.TSLA").value(80))
                .andExpect(jsonPath("$.sectorBreakdown.TECH").value(230))
                .andExpect(jsonPath("$.sectorBreakdown.FINANCE").value(40));
    }

    // ─── 5 · Sector Overlap ──────────────────────────────────────────────────

    @Test
    @Order(9)
    @DisplayName("GET /api/portfolio/{traderId}/sector-overlap — spec worked example → HIGH")
    void sectorOverlap_workedExample() throws Exception {
        addPosition(T001, "AAPL", "TECH", 100);
        addPosition(T001, "TSLA", "TECH", 100);
        addPosition(T001, "NVDA", "TECH", 100);

        mvc.perform(get("/api/portfolio/{traderId}/sector-overlap", T001))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riskFlag").value("HIGH"))
                .andExpect(jsonPath("$.dominantBasket").value("TECH_HEAVY"))
                .andExpect(jsonPath("$.overlaps[0].basket").value("TECH_HEAVY"))
                .andExpect(jsonPath("$.overlaps[0].overlap").value("75.00%"));
    }

    // ─── 6 · Add Position ────────────────────────────────────────────────────

    @Test
    @Order(10)
    @DisplayName("POST /api/portfolio/{traderId}/positions — adds new position")
    void addPosition_createsHolding() throws Exception {
        mvc.perform(post("/api/portfolio/{traderId}/positions", T001)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"stock\":\"NVDA\",\"sector\":\"TECH\",\"quantity\":100}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.positions.NVDA").value(100));
    }

    @Test
    @Order(11)
    @DisplayName("POST /api/portfolio/{traderId}/positions — accumulates existing position")
    void addPosition_accumulatesHolding() throws Exception {
        addPosition(T001, "AAPL", "TECH", 50);

        mvc.perform(post("/api/portfolio/{traderId}/positions", T001)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"stock\":\"AAPL\",\"sector\":\"TECH\",\"quantity\":100}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.positions.AAPL").value(150));
    }

    // ─── helpers ─────────────────────────────────────────────────────────────

    private String buyOrder(String trader, String stock, String sector, int qty) {
        return String.format(
                "{\"traderId\":\"%s\",\"stock\":\"%s\",\"sector\":\"%s\",\"quantity\":%d,\"side\":\"BUY\"}",
                trader, stock, sector, qty);
    }

    private String sellOrder(String trader, String stock, String sector, int qty) {
        return String.format(
                "{\"traderId\":\"%s\",\"stock\":\"%s\",\"sector\":\"%s\",\"quantity\":%d,\"side\":\"SELL\"}",
                trader, stock, sector, qty);
    }

    private Long placeAndGetId(String body) throws Exception {
        MvcResult result = mvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn();
        JsonNode node = mapper.readTree(result.getResponse().getContentAsString());
        return node.get("id").asLong();
    }

    private void addPosition(String trader, String stock, String sector, int qty) throws Exception {
        mvc.perform(post("/api/portfolio/{traderId}/positions", trader)
                .contentType(MediaType.APPLICATION_JSON)
                .content(String.format("{\"stock\":\"%s\",\"sector\":\"%s\",\"quantity\":%d}",
                        stock, sector, qty)));
    }
}
