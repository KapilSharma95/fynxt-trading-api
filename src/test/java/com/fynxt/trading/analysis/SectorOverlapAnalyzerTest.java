package com.fynxt.trading.analysis;

import com.fynxt.trading.dto.SectorOverlapResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class SectorOverlapAnalyzerTest {

    private SectorOverlapAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        analyzer = new SectorOverlapAnalyzer();
    }

    // ─── Worked example from the spec ────────────────────────────────────────

    @Test
    @DisplayName("Spec worked example: [AAPL,TSLA,NVDA] → HIGH / TECH_HEAVY 75%")
    void workedExample_fromSpec() {
        Set<String> portfolio = Set.of("AAPL", "TSLA", "NVDA");
        SectorOverlapResponse result = analyzer.analyse(portfolio);

        assertThat(result.dominantBasket()).isEqualTo("TECH_HEAVY");
        assertThat(result.riskFlag()).isEqualTo("HIGH");

        assertOverlap(result, "TECH_HEAVY",    "75.00%");
        assertOverlap(result, "FINANCE_HEAVY",  "0.00%");
        assertOverlap(result, "BALANCED",      "50.00%");
    }

    // ─── Risk flag thresholds ─────────────────────────────────────────────────

    @Test
    @DisplayName("HIGH risk: any overlap ≥ 60%")
    void riskFlag_high_whenAnyOverlapAtLeast60() {
        // AAPL, MSFT, GOOGL all in TECH_HEAVY (5) — portfolio size 3
        // overlap = 2*3/(3+5)*100 = 75%
        Set<String> portfolio = Set.of("AAPL", "MSFT", "GOOGL");
        assertThat(analyzer.analyse(portfolio).riskFlag()).isEqualTo("HIGH");
    }

    @Test
    @DisplayName("MEDIUM risk: highest overlap is 40–59%")
    void riskFlag_medium_whenOverlapBetween40And59() {
        // AAPL + JPM in BALANCED (5), portfolio size 4 (two non-basket stocks)
        // overlap = 2*2/(4+5)*100 ≈ 44.44%
        Set<String> portfolio = Set.of("AAPL", "JPM", "XYZ", "ABC");
        String flag = analyzer.analyse(portfolio).riskFlag();
        assertThat(flag).isEqualTo("MEDIUM");
    }

    @Test
    @DisplayName("LOW risk: all overlaps < 40%")
    void riskFlag_low_whenAllOverlapsBelow40() {
        Set<String> portfolio = Set.of("FAKE1", "FAKE2", "FAKE3");
        SectorOverlapResponse result = analyzer.analyse(portfolio);
        assertThat(result.riskFlag()).isEqualTo("LOW");
        assertThat(result.overlaps()).allMatch(e -> e.overlap().equals("0.00%"));
    }

    // ─── Edge cases ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("Empty portfolio returns 0% overlaps and LOW risk")
    void emptyPortfolio_returnsZeroOverlapAndLow() {
        SectorOverlapResponse result = analyzer.analyse(Set.of());
        assertThat(result.riskFlag()).isEqualTo("LOW");
        assertThat(result.overlaps()).allMatch(e -> e.overlap().equals("0.00%"));
    }

    @Test
    @DisplayName("100% overlap: portfolio equals a basket exactly")
    void fullOverlap_whenPortfolioMatchesBasketExactly() {
        // Portfolio = TECH_HEAVY exactly → overlap = 2*5/(5+5)*100 = 100%
        Set<String> portfolio = Set.of("AAPL", "MSFT", "GOOGL", "TSLA", "NVDA");
        SectorOverlapResponse result = analyzer.analyse(portfolio);
        assertOverlap(result, "TECH_HEAVY", "100.00%");
        assertThat(result.dominantBasket()).isEqualTo("TECH_HEAVY");
        assertThat(result.riskFlag()).isEqualTo("HIGH");
    }

    @Test
    @DisplayName("Response always contains all three basket entries")
    void responseAlwaysContainsThreeBaskets() {
        SectorOverlapResponse result = analyzer.analyse(Set.of("AAPL"));
        assertThat(result.overlaps()).hasSize(3);
        assertThat(result.overlaps())
                .extracting(SectorOverlapResponse.OverlapEntry::basket)
                .containsExactly("TECH_HEAVY", "FINANCE_HEAVY", "BALANCED");
    }

    // ─── computeOverlap unit tests ────────────────────────────────────────────

    @ParameterizedTest(name = "portfolio={0}, basket={1} → {2}%")
    @MethodSource("overlapCases")
    void computeOverlap_calculatesCorrectly(
            Set<String> portfolio, Set<String> basket, double expected) {

        double actual = analyzer.computeOverlap(portfolio, basket);
        assertThat(actual).isEqualTo(expected);
    }

    static Stream<Arguments> overlapCases() {
        return Stream.of(
                Arguments.of(Set.of("A", "B", "C"), Set.of("A", "B", "D", "E"), 2.0 * 2 / (3 + 4) * 100),
                Arguments.of(Set.of(),              Set.of("A"),                 0.0),
                Arguments.of(Set.of("A"),           Set.of(),                    0.0),
                Arguments.of(Set.of("X"),           Set.of("Y"),                 0.0),
                Arguments.of(Set.of("A"),           Set.of("A"),                 100.0)
        );
    }

    // ─── helper ──────────────────────────────────────────────────────────────

    private void assertOverlap(SectorOverlapResponse result, String basket, String expected) {
        assertThat(result.overlaps())
                .filteredOn(e -> e.basket().equals(basket))
                .singleElement()
                .extracting(SectorOverlapResponse.OverlapEntry::overlap)
                .isEqualTo(expected);
    }
}
