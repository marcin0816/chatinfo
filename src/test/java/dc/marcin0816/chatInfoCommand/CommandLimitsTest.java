package dc.marcin0816.chatInfoCommand;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CommandLimitsTest {
    private long clock;
    private final CommandLimits limits = new CommandLimits(() -> clock);
    private final UUID first = UUID.randomUUID();
    private final UUID second = UUID.randomUUID();

    @Test
    void oneSecondCooldownBlocksUntilItsExactDeadline() {
        assertEquals(0, limits.takeCooldown(first, "news", 1));
        clock = 1;
        assertEquals(1, limits.takeCooldown(first, "news", 1));
        clock = 999_999_999L;
        assertEquals(1, limits.takeCooldown(first, "news", 1));
        clock++;
        assertEquals(0, limits.takeCooldown(first, "news", 1));
    }

    @Test
    void attemptsDoNotExtendCooldownOrBlockOtherCommandsAndPlayers() {
        assertEquals(0, limits.takeCooldown(first, "rules", 5));
        clock = 1_500_000_000L;
        limits.prune();
        assertEquals(4, limits.takeCooldown(first, "rules", 5));
        assertEquals(0, limits.takeCooldown(first, "news", 5));
        assertEquals(0, limits.takeCooldown(second, "rules", 5));
        clock = 5_000_000_000L;
        limits.prune();
        assertEquals(0, limits.takeCooldown(first, "rules", 5));
        assertEquals(2, limits.takeCooldown(second, "rules", 5));
    }

    @Test
    void burstBudgetIsPerPlayerAndRecoversAfterOneSecond() {
        int accepted = 0;
        for (int i = 0; i < 10_000; i++) {
            if (limits.allow(first, 10)) accepted++;
        }
        assertEquals(10, accepted);
        assertTrue(limits.allow(second, 10));
        clock = 999_999_999L;
        assertFalse(limits.allow(first, 10));
        clock++;
        assertTrue(limits.allow(first, 10));
    }

    @Test
    void optionalLimitsCanBeDisabled() {
        for (int i = 0; i < 20; i++) {
            assertTrue(limits.allow(first, 0));
            assertEquals(0, limits.takeCooldown(first, "guide", 0));
        }
    }
}
