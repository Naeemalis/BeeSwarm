package com.naeemsoft.beeswarm.simulation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Deterministic, tick-driven message transport for a centrally coordinated swarm.
 * Packet loss is reproducible because each bus owns a seeded random generator.
 */
public final class CentralCommunicationBus {
    private final int latencyTicks;
    private final double deliveryProbability;
    private final Random random;
    private final List<CommunicationMessage> pending = new ArrayList<>();
    private long tick;
    private long sequence;
    private boolean centralLinkAvailable = true;

    public CentralCommunicationBus(int latencyTicks, double deliveryProbability, long seed) {
        if (latencyTicks < 0 || !Double.isFinite(deliveryProbability)
                || deliveryProbability < 0 || deliveryProbability > 1) {
            throw new IllegalArgumentException("Invalid communication configuration");
        }
        this.latencyTicks = latencyTicks;
        this.deliveryProbability = deliveryProbability;
        this.random = new Random(seed);
    }

    public synchronized CommunicationMessage send(String senderId, String recipientId,
                                                   CommunicationType type, String payload) {
        Objects.requireNonNull(type);
        if (!centralLinkAvailable && (isCentral(senderId) || isCentral(recipientId))) {
            return null;
        }
        if (random.nextDouble() > deliveryProbability) return null;
        CommunicationMessage message = new CommunicationMessage(
                "MSG-" + (++sequence), senderId, recipientId, type,
                tick, tick + latencyTicks, Objects.requireNonNull(payload));
        pending.add(message);
        return message;
    }

    /** Advances network time and returns packets whose delivery tick has arrived. */
    public synchronized List<CommunicationMessage> advanceTick() {
        tick++;
        List<CommunicationMessage> delivered = pending.stream()
                .filter(message -> message.deliverAtTick() <= tick)
                .sorted(Comparator.comparingLong(CommunicationMessage::deliverAtTick)
                        .thenComparing(CommunicationMessage::messageId))
                .toList();
        pending.removeAll(delivered);
        return List.copyOf(delivered);
    }

    public synchronized void setCentralLinkAvailable(boolean available) {
        centralLinkAvailable = available;
    }

    public synchronized boolean centralLinkAvailable() { return centralLinkAvailable; }
    public synchronized long tick() { return tick; }
    public synchronized int pendingCount() { return pending.size(); }

    private static boolean isCentral(String id) { return "CENTRAL".equals(id); }
}
