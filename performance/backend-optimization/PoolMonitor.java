package com.outpick.measurement;

import io.micrometer.core.instrument.MeterRegistry;
import java.io.PrintWriter;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Added to a disposable build only. Reads existing Micrometer timers without exposing an HTTP endpoint. */
@Component
public class PoolMonitor {
    private final MeterRegistry meters;
    public PoolMonitor(MeterRegistry meters) { this.meters = meters; }

    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        Thread.ofPlatform().daemon().name("benchmark-pool-sampler").start(() -> {
            try (var csv = new PrintWriter("pool.csv")) {
                csv.println("epoch_ms,acquisitions,acquire_total_ms,returns,usage_total_ms");
                while (!Thread.currentThread().isInterrupted()) {
                    var acquire = meters.find("hikaricp.connections.acquire").timer();
                    var usage = meters.find("hikaricp.connections.usage").timer();
                    if (acquire != null && usage != null) {
                        csv.printf(java.util.Locale.ROOT, "%d,%d,%.6f,%d,%.6f%n",
                            System.currentTimeMillis(), acquire.count(), acquire.totalTime(TimeUnit.MILLISECONDS),
                            usage.count(), usage.totalTime(TimeUnit.MILLISECONDS));
                        csv.flush();
                    }
                    Thread.sleep(500);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (java.io.IOException e) {
                throw new IllegalStateException("Could not record benchmark metrics", e);
            }
        });
    }
}
