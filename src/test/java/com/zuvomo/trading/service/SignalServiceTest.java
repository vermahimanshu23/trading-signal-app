package com.zuvomo.trading.service;

import com.zuvomo.trading.client.BinanceClient;
import com.zuvomo.trading.dto.request.CreateSignalRequest;
import com.zuvomo.trading.dto.response.SignalResponse;
import com.zuvomo.trading.entity.Signal;
import com.zuvomo.trading.enums.Direction;
import com.zuvomo.trading.enums.SignalStatus;
import com.zuvomo.trading.exception.ResourceNotFoundException;
import com.zuvomo.trading.repository.SignalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SignalServiceTest {

    @Mock private SignalRepository signalRepository;
    @Mock private BinanceClient binanceClient;
    @Mock private SignalEvaluationService evaluationService;

    @InjectMocks private SignalService signalService;

    private Signal openSignal;

    @BeforeEach
    void setUp() {
        openSignal = Signal.builder()
                .id(1L)
                .symbol("BTCUSDT")
                .direction(Direction.BUY)
                .entryPrice(new BigDecimal("50000"))
                .stopLoss(new BigDecimal("48000"))
                .targetPrice(new BigDecimal("55000"))
                .status(SignalStatus.OPEN)
                .entryTime(LocalDateTime.now().minusHours(1))
                .expiryTime(LocalDateTime.now().plusDays(1))
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("createSignal: saves and returns response")
    void createSignal_savesAndReturns() {
        CreateSignalRequest req = new CreateSignalRequest();
        req.setSymbol("BTCUSDT");
        req.setDirection(Direction.BUY);
        req.setEntryPrice(new BigDecimal("50000"));
        req.setStopLoss(new BigDecimal("48000"));
        req.setTargetPrice(new BigDecimal("55000"));
        req.setEntryTime(LocalDateTime.now().minusHours(1));
        req.setExpiryTime(LocalDateTime.now().plusDays(1));

        when(signalRepository.save(any(Signal.class))).thenReturn(openSignal);

        SignalResponse response = signalService.createSignal(req);

        assertThat(response).isNotNull();
        assertThat(response.getSymbol()).isEqualTo("BTCUSDT");
        assertThat(response.getStatus()).isEqualTo(SignalStatus.OPEN);
        verify(signalRepository, times(1)).save(any(Signal.class));
    }

    @Test
    @DisplayName("getAllSignals: returns list of signals")
    void getAllSignals_returnsList() {
        when(signalRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(openSignal));

        List<SignalResponse> responses = signalService.getAllSignals();

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("getSignalById: fetches live price and evaluates status for OPEN signal")
    void getSignalById_evaluatesOpenSignal() {
        when(signalRepository.findById(1L)).thenReturn(Optional.of(openSignal));
        when(binanceClient.getLivePrice("BTCUSDT")).thenReturn(new BigDecimal("55000"));
        when(evaluationService.evaluate(any(), any())).thenReturn(SignalStatus.TARGET_HIT);
        when(evaluationService.calculateRoi(any(), any())).thenReturn(new BigDecimal("10.00"));
        when(signalRepository.save(any())).thenReturn(openSignal);

        SignalResponse response = signalService.getSignalById(1L);

        assertThat(response).isNotNull();
        verify(binanceClient).getLivePrice("BTCUSDT");
        verify(evaluationService).evaluate(any(), any());
        verify(signalRepository).save(any());
    }

    @Test
    @DisplayName("getSignalById: skips Binance call for final signals")
    void getSignalById_skipsBinanceForFinalSignal() {
        openSignal.setStatus(SignalStatus.TARGET_HIT);
        when(signalRepository.findById(1L)).thenReturn(Optional.of(openSignal));

        signalService.getSignalById(1L);

        verifyNoInteractions(binanceClient);
        verifyNoInteractions(evaluationService);
    }

    @Test
    @DisplayName("getSignalById: throws 404 when not found")
    void getSignalById_throws404WhenNotFound() {
        when(signalRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> signalService.getSignalById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("deleteSignal: deletes when found")
    void deleteSignal_deletesWhenFound() {
        when(signalRepository.findById(1L)).thenReturn(Optional.of(openSignal));

        signalService.deleteSignal(1L);

        verify(signalRepository).delete(openSignal);
    }

    @Test
    @DisplayName("deleteSignal: throws 404 when not found")
    void deleteSignal_throws404WhenNotFound() {
        when(signalRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> signalService.deleteSignal(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("evaluateAndPersist: skips final signals silently")
    void evaluateAndPersist_skipsFinalSignal() {
        openSignal.setStatus(SignalStatus.EXPIRED);

        signalService.evaluateAndPersist(openSignal);

        verifyNoInteractions(binanceClient);
        verifyNoInteractions(evaluationService);
    }
}
