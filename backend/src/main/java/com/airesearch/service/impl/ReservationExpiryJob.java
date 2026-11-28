package com.airesearch.service.impl;

import com.airesearch.service.CreditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReservationExpiryJob {

    private final CreditService credits;

    @Scheduled(fixedDelayString = "${app.credits.expiry-interval}")
    public void releaseOverdue() {
        int released = credits.releaseOverdueReservations();
        if (released > 0) {
            log.info("Released {} overdue credit reservations", released);
        }
    }
}
