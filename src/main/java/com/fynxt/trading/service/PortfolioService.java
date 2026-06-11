package com.fynxt.trading.service;

import com.fynxt.trading.analysis.SectorOverlapAnalyzer;
import com.fynxt.trading.domain.Position;
import com.fynxt.trading.dto.AddPositionRequest;
import com.fynxt.trading.dto.PortfolioResponse;
import com.fynxt.trading.dto.SectorOverlapResponse;
import com.fynxt.trading.repository.PositionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Manages trader portfolio state and delegates overlap analysis to the
 * pure-Java {@link SectorOverlapAnalyzer}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PortfolioService {

    private final PositionRepository  positionRepository;
    private final SectorOverlapAnalyzer overlapAnalyzer;

    // ─── Get Portfolio ───────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public PortfolioResponse getPortfolio(String traderId) {
        log.info("Fetching portfolio for trader {}", traderId);
        List<Position> positions = positionRepository.findByTraderId(traderId);
        return buildPortfolioResponse(traderId, positions);
    }

    // ─── Add to Portfolio ────────────────────────────────────────────────────

    @Transactional
    public PortfolioResponse addPosition(String traderId, AddPositionRequest request) {
        log.info("Adding {} x {} to portfolio of trader {}", request.quantity(), request.stock(), traderId);

        String stock  = request.stock().toUpperCase();
        String sector = request.sector().toUpperCase();

        Position position = positionRepository
                .findByTraderIdAndStockForUpdate(traderId, stock)
                .orElseGet(() -> Position.builder()
                        .traderId(traderId)
                        .stock(stock)
                        .sector(sector)
                        .quantity(0)
                        .build());

        position.setQuantity(position.getQuantity() + request.quantity());
        positionRepository.save(position);

        List<Position> all = positionRepository.findByTraderId(traderId);
        return buildPortfolioResponse(traderId, all);
    }

    // ─── Sector Overlap Analysis ─────────────────────────────────────────────

    @Transactional(readOnly = true)
    public SectorOverlapResponse getSectorOverlap(String traderId) {
        log.info("Computing sector overlap for trader {}", traderId);

        Set<String> stocks = positionRepository.findByTraderId(traderId)
                .stream()
                .filter(p -> p.getQuantity() > 0)   // only stocks actually held
                .map(Position::getStock)
                .collect(Collectors.toSet());

        return overlapAnalyzer.analyse(stocks);
    }

    // ─── Private helpers ─────────────────────────────────────────────────────

    private PortfolioResponse buildPortfolioResponse(String traderId, List<Position> positions) {
        Map<String, Integer> posMap = positions.stream()
                .collect(Collectors.toMap(Position::getStock, Position::getQuantity));

        Map<String, Integer> sectorMap = positions.stream()
                .collect(Collectors.groupingBy(
                        Position::getSector,
                        Collectors.summingInt(Position::getQuantity)
                ));

        return new PortfolioResponse(traderId, posMap, sectorMap);
    }
}
