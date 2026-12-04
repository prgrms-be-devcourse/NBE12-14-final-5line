package com.outpick.domain.presence;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import java.util.*;

@Component
@RequiredArgsConstructor
@ConditionalOnWebApplication(type=ConditionalOnWebApplication.Type.SERVLET)
class PresencePublisher {
    private final PresenceRegistry registry;
    private final ViewLedger ledger;
    private final SimpMessagingTemplate messages;
    private int previousGlobal=-1;
    private final Map<Long,Object> previous=new HashMap<>();
    private int tick;
    record GlobalCount(int active) {}
    record PlaceCount(int active,long today,long total,long favorites) {}

    @Scheduled(fixedDelayString="1s",scheduler="presencePulse")
    public void publish() {
        for (var socket:registry.expired()) {
            try { socket.close(CloseStatus.GOING_AWAY); } catch(java.io.IOException ignored) { /* Already disconnected. */ }
        }
        var state=registry.snapshot(true);
        if (state.forceGlobal() || previousGlobal!=state.browsers()) {
            messages.convertAndSend(PresenceSocket.GLOBAL,new GlobalCount(state.browsers()));
            previousGlobal=state.browsers();
        }
        previous.keySet().retainAll(state.places().keySet());
        Set<Long> changed=new HashSet<>(state.refresh());
        state.places().forEach((id,n)-> {
            if (!previous.containsKey(id) || (previous.get(id) instanceof PlaceCount p && p.active()!=n)) changed.add(id);
        });
        if (++tick%10==0) changed.addAll(state.places().keySet());
        changed.retainAll(state.places().keySet());
        var data=ledger.stats(changed);
        for (long id:changed) {
            var p=data.get(id);
            Object next=p==null ? Map.of("available",false) : new PlaceCount(state.places().get(id),p.today(),p.total(),p.favorites());
            if (state.refresh().contains(id) || !next.equals(previous.get(id))) {
                messages.convertAndSend(PresenceSocket.PLACES+id,next);
                previous.put(id,next);
            }
        }
    }
}
