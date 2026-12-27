// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import java.util.ArrayList;
import java.util.List;

/** Remembers which escape portals were singles and which were clusters, in the order they spawned. */
public final class PortalTracker {
    private static final String SINGLE_MESSAGE = "An escape portal has spawned!";
    private static final String CLUSTER_MESSAGE = "A cluster of escape portals have spawned!";

    public enum Type { SINGLE, CLUSTER }

    public record Portal(Type type, long spawnedAt) {
    }

    private static final List<Portal> PORTALS = new ArrayList<>();

    private PortalTracker() {
    }

    /** The portal type a chat message announces, or null if it is some other message. */
    public static Type parse(String message) {
        // Exact match, so a player typing the sentence in chat doesn't count
        return switch (message.replaceAll("§.", "").strip()) {
            case SINGLE_MESSAGE -> Type.SINGLE;
            case CLUSTER_MESSAGE -> Type.CLUSTER;
            default -> null;
        };
    }

    public static void add(Type type, long now) {
        PORTALS.add(new Portal(type, now));
    }

    public static void clear() {
        PORTALS.clear();
    }

    public static List<Portal> portals() {
        return PORTALS;
    }
}
