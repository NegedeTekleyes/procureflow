
package com.procureflow.service;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginRateLimiter {

    private static final int MAX_ATTEMPTS = 5;
    private static final long WINDOW_SECONDS = 60;

    private final Map<String, AttemptWindow> attempts =
            new ConcurrentHashMap<>();

    public boolean isAllowed(String clientIp) {

        Instant now = Instant.now();

        AttemptWindow window = attempts.compute(
                clientIp,
                (ip, current) -> {

                    if (current == null ||
                            current.startedAt()
                                    .plusSeconds(WINDOW_SECONDS)
                                    .isBefore(now)) {

                        return new AttemptWindow(now, 1);
                    }

                    return new AttemptWindow(
                            current.startedAt(),
                            current.count() + 1
                    );
                }
        );

        return window.count() <= MAX_ATTEMPTS;
    }

    private record AttemptWindow(
            Instant startedAt,
            int count
    ) {}
}
