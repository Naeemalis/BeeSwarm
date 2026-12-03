package com.naeemsoft.beeswarm.simulation;

import java.util.Objects;

/** Immutable communication packet with deterministic simulation timestamps. */
public record CommunicationMessage(String messageId, String senderId, String recipientId,
                                   CommunicationType type, long createdAtTick,
                                   long deliverAtTick, String payload) {
    public CommunicationMessage {
        Objects.requireNonNull(messageId);
        Objects.requireNonNull(senderId);
        Objects.requireNonNull(recipientId);
        Objects.requireNonNull(type);
        Objects.requireNonNull(payload);
        if (messageId.isBlank() || senderId.isBlank() || recipientId.isBlank()
                || createdAtTick < 0 || deliverAtTick < createdAtTick) {
            throw new IllegalArgumentException("Invalid communication message");
        }
    }
}
