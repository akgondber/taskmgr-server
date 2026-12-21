package com.akgondber.taskmgr.event;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.akgondber.taskmgr.dto.BoardEvent;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BoardEventTxListener {
    private final RedisEventSubscriber redisEventSubscriber;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handleAfterCommit(BoardEvent event) {
        redisEventSubscriber.publish(event);
    }
}
