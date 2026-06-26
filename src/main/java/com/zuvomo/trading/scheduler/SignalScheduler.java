package com.zuvomo.trading.scheduler;

import com.zuvomo.trading.entity.Signal;
import com.zuvomo.trading.service.SignalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class SignalScheduler {

    private final SignalService signalService;

    /**
     * Runs every 5 minutes.
     * Fetches all OPEN signals and evaluates each against the live Binance price.
     * Final state (TARGET_HIT / STOPLOSS_HIT / EXPIRED) is persisted immediately.
     *
     * Cron: "0 *{slash}5 * * * *"  → every 5 minutes on the minute
     */
    @Scheduled(cron = "${scheduler.signal-evaluation.cron}")
    public void evaluateOpenSignals() {
        List<Signal> openSignals = signalService.getAllOpenSignals();

        if (openSignals.isEmpty()) {
            log.debug("Scheduler: no OPEN signals to evaluate");
            return;
        }

        log.info("Scheduler: evaluating {} OPEN signal(s)", openSignals.size());

        int processed = 0;
        for (Signal signal : openSignals) {
            try {
                signalService.evaluateAndPersist(signal);
                processed++;
            } catch (Exception e) {
                log.error("Scheduler: failed on signal {}: {}", signal.getId(), e.getMessage());
            }
        }

        log.info("Scheduler: done — {}/{} processed", processed, openSignals.size());
    }
}
