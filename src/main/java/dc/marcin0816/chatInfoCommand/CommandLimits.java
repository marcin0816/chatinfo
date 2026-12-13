package dc.marcin0816.chatInfoCommand;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;

/** Accessed only from the server thread. Aliases share the canonical command's deadline. */
final class CommandLimits {
    private static final long SECOND = 1_000_000_000L;
    private final Map<UUID, Usage> players = new HashMap<>();
    private final LongSupplier clock;

    CommandLimits(LongSupplier clock) {
        this.clock = clock;
    }

    boolean allow(UUID player, int maximum) {
        if (maximum <= 0) return true;
        long now = clock.getAsLong();
        Usage usage = players.computeIfAbsent(player, id -> new Usage(now));
        if (now - usage.start >= SECOND) {
            usage.start = now;
            usage.requests = 0;
        }
        if (usage.requests >= maximum) return false;
        usage.requests++;
        return true;
    }

    int takeCooldown(UUID player, String name, int seconds) {
        if (seconds <= 0) return 0;
        long now = clock.getAsLong();
        Usage usage = players.computeIfAbsent(player, id -> new Usage(now));
        long remaining = usage.deadlines.getOrDefault(name, now) - now;
        if (remaining > 0) return (int) Math.ceilDiv(remaining, SECOND);
        usage.deadlines.put(name, now + seconds * SECOND);
        return 0;
    }

    void prune() {
        long now = clock.getAsLong();
        players.values().removeIf(usage -> {
            usage.deadlines.values().removeIf(deadline -> now - deadline >= 0);
            return usage.deadlines.isEmpty() && now - usage.start >= SECOND;
        });
    }

    private static final class Usage {
        final Map<String, Long> deadlines = new HashMap<>();
        long start;
        int requests;

        Usage(long start) {
            this.start = start;
        }
    }
}
