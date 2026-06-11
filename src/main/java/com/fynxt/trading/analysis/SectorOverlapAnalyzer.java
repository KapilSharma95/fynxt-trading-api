package com.fynxt.trading.analysis;

import com.fynxt.trading.dto.SectorOverlapResponse;
import com.fynxt.trading.dto.SectorOverlapResponse.OverlapEntry;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Calculates Sørensen–Dice coefficient style overlap between a trader's
 * portfolio and predefined benchmark baskets.
 *
 * Formula: Overlap = [ 2 × |common| / (|portfolio| + |basket|) ] × 100
 *
 * This class is intentionally free of any persistence or Spring Data calls —
 * it operates purely on in-memory collections as required by the spec.
 */
@Component
public class SectorOverlapAnalyzer {

    // ─── Benchmark definitions ────────────────────────────────────────────────

    private static final Map<String, Set<String>> BASKETS = Map.of(
            "TECH_HEAVY",    Set.of("AAPL", "MSFT", "GOOGL", "TSLA", "NVDA"),
            "FINANCE_HEAVY", Set.of("JPM",  "GS",   "BAC",   "MS",   "WFC"),
            "BALANCED",      Set.of("AAPL", "JPM",  "XOM",   "JNJ",  "TSLA")
    );

    // Deterministic output order
    private static final List<String> BASKET_ORDER =
            List.of("TECH_HEAVY", "FINANCE_HEAVY", "BALANCED");

    // ─── Risk thresholds ─────────────────────────────────────────────────────

    private static final double HIGH_THRESHOLD   = 60.0;
    private static final double MEDIUM_THRESHOLD = 40.0;

    // ─── Public API ──────────────────────────────────────────────────────────

    /**
     * @param portfolioStocks set of stock tickers the trader currently holds
     * @return a fully populated {@link SectorOverlapResponse}
     */
    public SectorOverlapResponse analyse(Set<String> portfolioStocks) {
        List<OverlapEntry> entries  = new ArrayList<>();
        double             maxScore = 0.0;
        String             dominant = null;

        for (String basketName : BASKET_ORDER) {
            Set<String> basket   = BASKETS.get(basketName);
            double      score    = computeOverlap(portfolioStocks, basket);

            entries.add(new OverlapEntry(basketName, formatPercent(score)));

            if (score > maxScore) {
                maxScore = score;
                dominant = basketName;
            }
        }

        String riskFlag = deriveRiskFlag(maxScore);

        return new SectorOverlapResponse(entries, dominant, riskFlag);
    }

    // ─── Private helpers ─────────────────────────────────────────────────────

    /**
     * Dice coefficient: 2|A∩B| / (|A|+|B|) × 100
     * Returns 0 if either set is empty.
     */
    double computeOverlap(Set<String> portfolio, Set<String> basket) {
        if (portfolio.isEmpty() || basket.isEmpty()) return 0.0;

        long common = portfolio.stream().filter(basket::contains).count();
        return (2.0 * common / (portfolio.size() + basket.size())) * 100.0;
    }

    private String deriveRiskFlag(double maxOverlap) {
        if (maxOverlap >= HIGH_THRESHOLD)   return "HIGH";
        if (maxOverlap >= MEDIUM_THRESHOLD) return "MEDIUM";
        return "LOW";
    }

    private String formatPercent(double value) {
        return String.format("%.2f%%", value);
    }
}
