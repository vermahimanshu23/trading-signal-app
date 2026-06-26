package com.zuvomo.trading.controller;

import com.zuvomo.trading.dto.request.CreateSignalRequest;
import com.zuvomo.trading.dto.response.ApiResponse;
import com.zuvomo.trading.dto.response.SignalResponse;
import com.zuvomo.trading.service.SignalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/signals")
@RequiredArgsConstructor
@Tag(name = "Signals", description = "Trading Signal management")
public class SignalController {

    private final SignalService signalService;

    @PostMapping
    @Operation(summary = "Create a new trading signal")
    public ResponseEntity<ApiResponse<SignalResponse>> createSignal(
            @Valid @RequestBody CreateSignalRequest request) {

        SignalResponse response = signalService.createSignal(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Signal created successfully", response));
    }

    @GetMapping
    @Operation(summary = "Get all signals")
    public ResponseEntity<ApiResponse<List<SignalResponse>>> getAllSignals() {

        List<SignalResponse> signals = signalService.getAllSignals();
        return ResponseEntity.ok(ApiResponse.success(signals));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get signal by ID — evaluates live status from Binance")
    public ResponseEntity<ApiResponse<SignalResponse>> getSignalById(@PathVariable Long id) {

        SignalResponse response = signalService.getSignalById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a signal")
    public ResponseEntity<ApiResponse<Void>> deleteSignal(@PathVariable Long id) {

        signalService.deleteSignal(id);
        return ResponseEntity.ok(ApiResponse.success("Signal deleted", null));
    }

    @GetMapping("/{id}/status")
    @Operation(summary = "Get live evaluated status of a signal")
    public ResponseEntity<ApiResponse<SignalResponse>> getSignalStatus(@PathVariable Long id) {

        SignalResponse response = signalService.getSignalById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
