package com.zuvomo.trading.service;

import com.zuvomo.trading.client.BinanceClient;
import com.zuvomo.trading.dto.request.CreateSignalRequest;
import com.zuvomo.trading.dto.response.SignalResponse;
import com.zuvomo.trading.entity.Signal;
import com.zuvomo.trading.enums.SignalStatus;
import com.zuvomo.trading.exception.ResourceNotFoundException;
import com.zuvomo.trading.repository.SignalRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SignalService {

    private final SignalRepository signalRepository;
    private final BinanceClient binanceClient;
    private final SignalEvaluationService evaluationService;

    /**
     * Creates a new signal with OPEN status.
     */
    @Transactional
    public SignalResponse createSignal(CreateSignalRequest request) {
        Signal signal = Signal.builder()
                .symbol(request.getSymbol().toUpperCase())
                .direction(request.getDirection())
                .entryPrice(request.getEntryPrice())
                .stopLoss(request.getStopLoss())
                .targetPrice(request.getTargetPrice())
                .entryTime(request.getEntryTime())
                .expiryTime(request.getExpiryTime())
                .status(SignalStatus.OPEN)
                .build();

        Signal saved = signalRepository.save(signal);
        log.info("Signal created: id={}, symbol={}, direction={}",
                saved.getId(), saved.getSymbol(), saved.getDirection());

        return toResponse(saved, null);
    }

    /**
     * Returns all signals (no live price evaluation — just persisted state).
     */
    @Transactional(readOnly = true)
    public List<SignalResponse> getAllSignals() {
        return signalRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(s -> toResponse(s, null))
                .toList();
    }

    /**
     * Gets a single signal by ID.
     * If the signal is still OPEN: fetches live Binance price,
     * evaluates status, persists any state change, and returns with currentPrice.
     */
    @Transactional
    public SignalResponse getSignalById(Long id) {
        Signal signal = signalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Signal not found with id: " + id));

        BigDecimal currentPrice = null;

        if (!signal.getStatus().isFinal()) {
            currentPrice = binanceClient.getLivePrice(signal.getSymbol());
            SignalStatus newStatus = evaluationService.evaluate(signal, currentPrice);

            if (newStatus != signal.getStatus()) {
                signal.setStatus(newStatus);
                // Persist ROI only for TARGET_HIT and STOPLOSS_HIT, not EXPIRED
                if (newStatus == SignalStatus.TARGET_HIT || newStatus == SignalStatus.STOPLOSS_HIT) {
                    signal.setRealizedRoi(evaluationService.calculateRoi(signal, currentPrice));
                }
                signalRepository.save(signal);
                log.info("Signal {} status updated to {}", id, newStatus);
            }
        }

        return toResponse(signal, currentPrice);
    }

    /**
     * Deletes a signal by ID. Throws 404 if not found.
     */
    @Transactional
    public void deleteSignal(Long id) {
        Signal signal = signalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Signal not found with id: " + id));
        signalRepository.delete(signal);
        log.info("Signal {} deleted", id);
    }

    /**
     * Used by the scheduler to evaluate OPEN signals in bulk.
     */
    @Transactional
    public void evaluateAndPersist(Signal signal) {
        if (signal.getStatus().isFinal()) return;

        try {
            BigDecimal currentPrice = binanceClient.getLivePrice(signal.getSymbol());
            SignalStatus newStatus = evaluationService.evaluate(signal, currentPrice);

            if (newStatus != signal.getStatus()) {
                signal.setStatus(newStatus);
                if (newStatus == SignalStatus.TARGET_HIT || newStatus == SignalStatus.STOPLOSS_HIT) {
                    signal.setRealizedRoi(evaluationService.calculateRoi(signal, currentPrice));
                }
                signalRepository.save(signal);
                log.info("Scheduler: Signal {} → {}", signal.getId(), newStatus);
            }
        } catch (BinanceClient.BinancePriceException e) {
            log.warn("Scheduler: Could not fetch price for signal {}: {}", signal.getId(), e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public List<Signal> getAllOpenSignals() {
        return signalRepository.findByStatus(SignalStatus.OPEN);
    }

    // ── Mapper ─────────────────────────────────────────────────────────────

    private SignalResponse toResponse(Signal signal, BigDecimal currentPrice) {
        return SignalResponse.builder()
                .id(signal.getId())
                .symbol(signal.getSymbol())
                .direction(signal.getDirection())
                .entryPrice(signal.getEntryPrice())
                .stopLoss(signal.getStopLoss())
                .targetPrice(signal.getTargetPrice())
                .entryTime(signal.getEntryTime())
                .expiryTime(signal.getExpiryTime())
                .createdAt(signal.getCreatedAt())
                .status(signal.getStatus())
                .realizedRoi(signal.getRealizedRoi())
                .currentPrice(currentPrice)
                .build();
    }
}
