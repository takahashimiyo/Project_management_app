package com.kumitate.security;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** In-memory revisions for this application instance; changed only after commit. */
@Component
public class AccountRevisions {
    private final ConcurrentHashMap<Long, AtomicLong> revisions = new ConcurrentHashMap<>();
    public long current(Long id) { return revisions.computeIfAbsent(id, key -> new AtomicLong()).get(); }
    public void revokeAfterCommit(Long id) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { revisions.computeIfAbsent(id, key -> new AtomicLong()).incrementAndGet(); }
        });
    }
}
