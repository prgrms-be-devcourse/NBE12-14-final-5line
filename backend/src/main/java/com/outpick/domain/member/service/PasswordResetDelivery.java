package com.outpick.domain.member.service;

import io.micrometer.core.instrument.MeterRegistry;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class PasswordResetDelivery {
    private static final Logger LOG = LoggerFactory.getLogger(PasswordResetDelivery.class);
    private final ThreadPoolExecutor queue = new ThreadPoolExecutor(2, 2, 0, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(128), Thread.ofPlatform().name("reset-mail-", 0).factory());
    private final PasswordResetService resets;
    private final PasswordResetMailer mailer;
    private final MeterRegistry metrics;

    public PasswordResetDelivery(PasswordResetService resets, PasswordResetMailer mailer, MeterRegistry metrics) {
        this.resets = resets;
        this.mailer = mailer;
        this.metrics = metrics;
    }

    public void enqueue(String email) {
        try {
            queue.execute(() -> deliver(email));
        } catch (RejectedExecutionException full) {
            metrics.counter("outpick.reset.mail", "outcome", "busy").increment();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    private void deliver(String email) {
        try {
            resets.request(email).ifPresent(reset -> {
                mailer.send(reset);
                metrics.counter("outpick.reset.mail", "outcome", "sent").increment();
            });
        } catch (RuntimeException error) {
            metrics.counter("outpick.reset.mail", "outcome", "failed").increment();
            LOG.error("Password reset delivery failed ({})", error.getClass().getSimpleName());
        }
    }

    @PreDestroy
    void stop() throws InterruptedException {
        queue.shutdown();
        if (!queue.awaitTermination(15, TimeUnit.SECONDS)) queue.shutdownNow();
    }
}
