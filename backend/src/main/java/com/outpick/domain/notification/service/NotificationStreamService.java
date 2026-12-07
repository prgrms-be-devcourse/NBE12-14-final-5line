package com.outpick.domain.notification.service;

import com.outpick.domain.member.repository.MemberRepository;
import com.outpick.domain.member.security.MemberAuthenticationRevoked;
import com.outpick.domain.member.security.MemberPrincipal;
import com.outpick.domain.notification.repository.AdminNotificationStore;
import com.outpick.domain.notification.repository.NotificationStore;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationStreamService {
    private static final long STREAM_TIMEOUT_MILLIS = Duration.ofMinutes(30).toMillis();
    private static final int MAX_PENDING_EVENTS = 64;
    private static final int REPLAY_BATCH_SIZE = 100;

    private final NotificationStore notificationStore;
    private final AdminNotificationStore adminNotificationStore;
    private final MemberRepository members;
    private final Clock clock;
    private final ConcurrentHashMap<StreamKey, Set<Connection>> connectionsByRecipient = new ConcurrentHashMap<>();
    private final ScheduledThreadPoolExecutor expiryScheduler = createExpiryScheduler();

    public enum Channel {
        MEMBER, ADMIN
    }

    private record StreamKey(Channel channel, long memberId) {
    }

    public SseEmitter open(Channel channel, MemberPrincipal principal, Long lastNotificationId) {
        if (!clock.instant().isBefore(principal.accessExpiresAt())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        long memberId = principal.memberId();
        var emitter = new SseEmitter(STREAM_TIMEOUT_MILLIS);
        var connection = new Connection(new StreamKey(channel, memberId), principal, emitter);

        emitter.onCompletion(() -> remove(connection));
        emitter.onTimeout(() -> remove(connection));
        emitter.onError(error -> remove(connection));

        synchronized (connection) {
            connection.recovering = lastNotificationId != null;
            connectionsByRecipient.compute(connection.key, (key, connections) -> {
                Set<Connection> memberConnections = connections == null ? ConcurrentHashMap.newKeySet() : connections;
                memberConnections.add(connection);
                return memberConnections;
            });

            try {
                long cursor = lastNotificationId != null ? lastNotificationId : latestNotificationId(channel, memberId);
                // 인증 필터를 통과한 뒤 로그아웃이 확정됐을 수 있으므로 연결 등록 후 버전을 다시 확인한다.
                boolean current = members.existsByIdAndAuthVersionAndStatus(memberId, principal.authVersion(), "ACTIVE");
                var remaining = Duration.between(clock.instant(), principal.accessExpiresAt());
                if (!current || remaining.isNegative() || remaining.isZero()) {
                    throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
                }
                connection.expiry = expiryScheduler.schedule(() -> closeAsync(connection),
                        remaining.toNanos(), TimeUnit.NANOSECONDS);
                connection.lastQueuedNotificationId = cursor;
                if (connection.recovering) {
                    Thread.startVirtualThread(() -> replay(connection, cursor));
                } else {
                    send(connection, ready(cursor));
                }
            } catch (RuntimeException exception) {
                closeAsync(connection);
                throw exception;
            }
        }
        return emitter;
    }

    private long latestNotificationId(Channel channel, long memberId) {
        return channel == Channel.ADMIN ? adminNotificationStore.findLatestNotificationId(memberId)
                : notificationStore.findLatestNotificationId(memberId);
    }

    private void replay(Connection connection, long cursor) {
        try {
            while (true) {
                synchronized (connection) {
                    if (connection.closed) {
                        return;
                    }
                    connection.replayRequested = false;
                }

                long memberId = connection.key.memberId();
                var ids = connection.key.channel() == Channel.ADMIN
                        ? adminNotificationStore.findNotificationIdsAfter(memberId, cursor, REPLAY_BATCH_SIZE)
                        : notificationStore.findNotificationIdsAfter(memberId, cursor, REPLAY_BATCH_SIZE);
                synchronized (connection) {
                    if (connection.closed) {
                        return;
                    }
                    if (ids.isEmpty()) {
                        // 마지막 조회 중 도착한 알림을 확인한 뒤 ready와 실시간 전환을 함께 처리한다.
                        if (connection.replayRequested) {
                            continue;
                        }
                        connection.lastQueuedNotificationId = cursor;
                        connection.pending.addLast(ready(cursor));
                        connection.draining = true;
                        connection.recovering = false;
                    }
                }
                if (ids.isEmpty()) {
                    drain(connection);
                    return;
                }

                cursor = ids.getLast();
                var event = SseEmitter.event().name("notification-replay").id(Long.toString(cursor))
                        .data(Map.of("notificationIds", ids.stream().map(String::valueOf).toList()),
                                MediaType.APPLICATION_JSON);
                if (!send(connection, event)) {
                    return;
                }
            }
        } catch (RuntimeException exception) {
            log.warn("재연결 알림 복구 실패. memberId={}", connection.principal.memberId(), exception);
            closeAsync(connection);
        }
    }

    private SseEmitter.SseEventBuilder ready(long cursor) {
        return SseEmitter.event().name("ready").id(Long.toString(cursor)).data("{}");
    }

    void sendNotification(Channel channel, long memberId, long notificationId) {
        var connections = connectionsByRecipient.get(new StreamKey(channel, memberId));
        if (connections == null) {
            return;
        }
        var id = Long.toString(notificationId);
        connections.forEach(connection -> enqueue(connection, notificationId,
                SseEmitter.event().name("notification").id(id)
                        .data(Map.of("notificationId", id), MediaType.APPLICATION_JSON)));
    }

    public boolean hasAdminConnection(long adminId) {
        var connections = connectionsByRecipient.get(new StreamKey(Channel.ADMIN, adminId));
        var now = clock.instant();
        return connections != null && connections.stream()
                .anyMatch(connection -> connection.expiry != null && !connection.closed
                        && now.isBefore(connection.principal.accessExpiresAt()));
    }

    void sendAdminWorkChanged(AdminWorkChanged event) {
        connectionsByRecipient.forEach((key, connections) -> {
            if (key.channel() == Channel.ADMIN) {
                connections.forEach(connection -> enqueue(connection, 0,
                        SseEmitter.event().name("work-changed")
                                .data(Map.of("type", event.type().name()), MediaType.APPLICATION_JSON)));
            }
        });
    }

    void reconnectAfterDispatchFailure(Channel channel) {
        // 영향을 받은 스트림을 재연결시켜 마지막 수신 위치부터 복구한다.
        connectionsByRecipient.entrySet().stream().filter(entry -> entry.getKey().channel() == channel)
                .flatMap(entry -> entry.getValue().stream()).toList().forEach(this::closeAsync);
    }

    @Scheduled(fixedDelayString = "${outpick.notifications.heartbeat-delay:15s}")
    public void sendHeartbeat() {
        connectionsByRecipient.values().forEach(connections -> connections.forEach(connection ->
                enqueue(connection, 0, SseEmitter.event().comment("heartbeat"))));
    }

    @TransactionalEventListener
    void closeRevokedConnections(MemberAuthenticationRevoked event) {
        for (var channel : Channel.values()) {
            var connections = connectionsByRecipient.get(new StreamKey(channel, event.memberId()));
            if (connections != null) {
                connections.stream()
                        .filter(connection -> connection.principal.authVersion() <= event.authVersion())
                        .toList().forEach(this::closeAsync);
            }
        }
    }

    private static ScheduledThreadPoolExecutor createExpiryScheduler() {
        var scheduler = new ScheduledThreadPoolExecutor(1, Thread.ofPlatform().daemon().name("sse-token-expiry").factory());
        scheduler.setRemoveOnCancelPolicy(true);
        return scheduler;
    }

    @PreDestroy
    void stopExpiryScheduler() {
        expiryScheduler.shutdownNow();
    }

    private boolean send(Connection connection, SseEmitter.SseEventBuilder event) {
        if (connection.closed) {
            return false;
        }
        if (!clock.instant().isBefore(connection.principal.accessExpiresAt())) {
            closeAsync(connection);
            return false;
        }
        try {
            connection.emitter.send(event);
            return true;
        } catch (IOException | IllegalStateException exception) {
            remove(connection);
            return false;
        }
    }

    private void enqueue(Connection connection, long notificationId, SseEmitter.SseEventBuilder event) {
        synchronized (connection) {
            if (connection.closed || (notificationId > 0 && notificationId <= connection.lastQueuedNotificationId)) {
                return;
            }
            if (connection.recovering) {
                // 복구 중 새 알림은 DB 재조회로, 업무 상태는 ready 수신 후의 재조회로 복구한다.
                if (notificationId > 0) {
                    connection.replayRequested = true;
                }
                return;
            }
            if (connection.pending.size() < MAX_PENDING_EVENTS) {
                connection.pending.addLast(event);
                if (notificationId > 0) {
                    connection.lastQueuedNotificationId = notificationId;
                }
                if (!connection.draining) {
                    connection.draining = true;
                    Thread.startVirtualThread(() -> drain(connection));
                }
                return;
            }
        }
        // 처리 속도를 따라오지 못하는 연결을 분리하고, 종료 처리도 다른 연결의 전송과 분리한다.
        closeAsync(connection);
    }

    private void closeAsync(Connection connection) {
        if (remove(connection)) {
            Thread.startVirtualThread(connection.emitter::complete);
        }
    }

    private void drain(Connection connection) {
        while (true) {
            SseEmitter.SseEventBuilder event;
            synchronized (connection) {
                event = connection.pending.pollFirst();
                if (event == null) {
                    connection.draining = false;
                    return;
                }
            }
            send(connection, event);
        }
    }

    private boolean remove(Connection connection) {
        synchronized (connection) {
            if (connection.closed) {
                return false;
            }
            connection.closed = true;
            connection.pending.clear();
            if (connection.expiry != null) {
                connection.expiry.cancel(false);
            }
        }
        connectionsByRecipient.computeIfPresent(connection.key, (key, connections) -> {
            connections.remove(connection);
            return connections.isEmpty() ? null : connections;
        });
        return true;
    }

    @RequiredArgsConstructor
    private static class Connection {
        private final StreamKey key;
        private final MemberPrincipal principal;
        private final SseEmitter emitter;
        private final ArrayDeque<SseEmitter.SseEventBuilder> pending = new ArrayDeque<>();
        private long lastQueuedNotificationId;
        private boolean recovering;
        private boolean replayRequested;
        private boolean draining;
        private volatile boolean closed;
        private volatile ScheduledFuture<?> expiry;
    }
}
