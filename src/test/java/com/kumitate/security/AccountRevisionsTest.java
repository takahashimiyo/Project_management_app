package com.kumitate.security;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static org.junit.jupiter.api.Assertions.*;

class AccountRevisionsTest {
    @Test void onlyCommittedChangesRevokeAndOnlyForTarget() {
        var revisions = new AccountRevisions();
        TransactionSynchronizationManager.initSynchronization();
        try {
            revisions.revokeAfterCommit(1L);
            assertEquals(0, revisions.current(1L));
            for (var sync : TransactionSynchronizationManager.getSynchronizations()) sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            assertEquals(0, revisions.current(1L));
        } finally { TransactionSynchronizationManager.clearSynchronization(); }
        TransactionSynchronizationManager.initSynchronization();
        try {
            revisions.revokeAfterCommit(1L);
            for (var sync : TransactionSynchronizationManager.getSynchronizations()) sync.afterCommit();
            assertEquals(1, revisions.current(1L)); assertEquals(0, revisions.current(2L));
        } finally { TransactionSynchronizationManager.clearSynchronization(); }
    }
}
