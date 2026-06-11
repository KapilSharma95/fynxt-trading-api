package com.fynxt.trading.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fynxt.trading.analysis.SectorOverlapAnalyzer;
import com.fynxt.trading.domain.Position;
import com.fynxt.trading.dto.AddPositionRequest;
import com.fynxt.trading.dto.PortfolioResponse;
import com.fynxt.trading.dto.SectorOverlapResponse;
import com.fynxt.trading.repository.PositionRepository;

@ExtendWith(MockitoExtension.class)
class PortfolioServiceTest {

    @Mock private PositionRepository   positionRepository;
    @Mock private SectorOverlapAnalyzer overlapAnalyzer;

    @InjectMocks private PortfolioService portfolioService;

    private static final String TRADER = "T001";

    // ─── getPortfolio ────────────────────────────────────────────────────────

    @Test
    @DisplayName("getPortfolio maps positions and builds sector breakdown")
    void getPortfolio_buildsCorrectResponse() {
        when(positionRepository.findByTraderId(TRADER)).thenReturn(List.of(
                position("AAPL", "TECH",    150),
                position("MSFT", "TECH",     80),
                position("JPM",  "FINANCE",  60)
        ));

        PortfolioResponse resp = portfolioService.getPortfolio(TRADER);

        assertThat(resp.traderId()).isEqualTo(TRADER);
        assertThat(resp.positions()).containsEntry("AAPL", 150)
                                   .containsEntry("MSFT",  80)
                                   .containsEntry("JPM",   60);
        assertThat(resp.sectorBreakdown()).containsEntry("TECH", 230)
                                         .containsEntry("FINANCE", 60);
    }

    @Test
    @DisplayName("getPortfolio returns empty maps for a trader with no positions")
    void getPortfolio_emptyForNewTrader() {
        when(positionRepository.findByTraderId(TRADER)).thenReturn(List.of());

        PortfolioResponse resp = portfolioService.getPortfolio(TRADER);

        assertThat(resp.positions()).isEmpty();
        assertThat(resp.sectorBreakdown()).isEmpty();
    }

    // ─── addPosition ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("addPosition creates a new position when none exists")
    void addPosition_createsNewPosition() {
        when(positionRepository.findByTraderIdAndStockForUpdate(TRADER, "NVDA"))
                .thenReturn(Optional.empty());
        when(positionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(positionRepository.findByTraderId(TRADER))
                .thenReturn(List.of(position("NVDA", "TECH", 100)));

        PortfolioResponse resp = portfolioService.addPosition(
                TRADER, new AddPositionRequest("NVDA", "TECH", 100));

        assertThat(resp.positions()).containsEntry("NVDA", 100);
    }

    @Test
    @DisplayName("addPosition accumulates quantity for an existing position")
    void addPosition_accumulatesExistingPosition() {
        when(positionRepository.findByTraderIdAndStockForUpdate(TRADER, "AAPL"))
                .thenReturn(Optional.of(position("AAPL", "TECH", 50)));
        when(positionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(positionRepository.findByTraderId(TRADER))
                .thenReturn(List.of(position("AAPL", "TECH", 150)));

        portfolioService.addPosition(TRADER, new AddPositionRequest("AAPL", "TECH", 100));

        verify(positionRepository).save(argThat(p -> p.getQuantity() == 150));
    }

    @Test
    @DisplayName("addPosition normalises stock and sector to uppercase")
    void addPosition_normalisesCase() {
        when(positionRepository.findByTraderIdAndStockForUpdate(TRADER, "TSLA"))
                .thenReturn(Optional.empty());
        when(positionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(positionRepository.findByTraderId(TRADER)).thenReturn(List.of());

        portfolioService.addPosition(TRADER, new AddPositionRequest("tsla", "tech", 20));

        verify(positionRepository).findByTraderIdAndStockForUpdate(TRADER, "TSLA");
    }

    // ─── getSectorOverlap ────────────────────────────────────────────────────

    @Test
    @DisplayName("getSectorOverlap passes only stocks with quantity > 0 to the analyzer")
    void getSectorOverlap_filtersZeroQuantityPositions() {
        when(positionRepository.findByTraderId(TRADER)).thenReturn(List.of(
                position("AAPL", "TECH",  100),
                position("TSLA", "TECH",    0)   // zero holding — should be excluded
        ));

        SectorOverlapResponse mockResult = new SectorOverlapResponse(List.of(), "TECH_HEAVY", "HIGH");
        when(overlapAnalyzer.analyse(Set.of("AAPL"))).thenReturn(mockResult);

        SectorOverlapResponse resp = portfolioService.getSectorOverlap(TRADER);

        verify(overlapAnalyzer).analyse(Set.of("AAPL"));
        assertThat(resp).isEqualTo(mockResult);
    }

    // ─── helpers ─────────────────────────────────────────────────────────────

    private Position position(String stock, String sector, int qty) {
        return Position.builder()
                .id(1L).traderId(TRADER).stock(stock).sector(sector).quantity(qty)
                .build();
    }
}
