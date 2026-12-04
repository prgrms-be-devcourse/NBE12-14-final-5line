package com.outpick.measurement;

import java.io.PrintWriter;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionExecution;
import org.springframework.transaction.TransactionExecutionListener;

/** Diagnostic observers for an isolated build. Nothing is added to the service artifact. */
@Component
public final class TransactionTimer implements TransactionExecutionListener {
    private final ConcurrentHashMap<TransactionExecution, Long> starts = new ConcurrentHashMap<>();
    private final LongAdder count = new LongAdder();
    private final LongAdder nanos = new LongAdder();

    @Override public void beforeBegin(TransactionExecution transaction) { starts.put(transaction, System.nanoTime()); }
    @Override public void afterBegin(TransactionExecution transaction, Throwable failure) {
        if (failure != null) starts.remove(transaction);
    }
    @Override public void afterCommit(TransactionExecution transaction, Throwable failure) { finish(transaction); }
    @Override public void afterRollback(TransactionExecution transaction, Throwable failure) { finish(transaction); }
    private void finish(TransactionExecution transaction) {
        Long start = starts.remove(transaction);
        if (start != null) {
            nanos.add(System.nanoTime() - start);
            count.increment();
        }
    }
    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        Thread.ofPlatform().daemon().name("benchmark-driver-sampler").start(() -> {
            try (var csv = new PrintWriter("driver.csv")) {
                csv.println("epoch_ms,commands,driver_total_ms,transactions,transaction_total_ms");
                while (!Thread.currentThread().isInterrupted()) {
                    csv.printf(Locale.ROOT, "%d,%d,%.6f,%d,%.6f%n", System.currentTimeMillis(),
                            DriverTimer.count.sum(), DriverTimer.nanos.sum() / 1e6, count.sum(), nanos.sum() / 1e6);
                    csv.flush();
                    Thread.sleep(250);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (java.io.IOException e) {
                throw new IllegalStateException("Could not record benchmark timing", e);
            }
        });
    }
}
