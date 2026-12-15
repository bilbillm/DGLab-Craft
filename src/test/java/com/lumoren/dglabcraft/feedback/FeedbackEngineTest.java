package com.lumoren.dglabcraft.feedback;

import org.junit.Test;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import static org.junit.Assert.*;
import static com.lumoren.dglabcraft.feedback.Effect.*;

public class FeedbackEngineTest {
    private static final String HEX = "0A0A0A0A64646464";
    private static final String A = "pulse-A:[\"" + HEX + "\"]";
    private static final String B = "pulse-B:[\"" + HEX + "\"]";
    private static final List<String> STOP = java.util.Arrays.asList("strength-1+2+0", "strength-2+2+0", "clear-1", "clear-2");
    private final List<List<String>> batches = new ArrayList<>();
    private final Limits limits = Limits.UNKNOWN.report("strength-0+0+40+60");
    private long now;
    private boolean writable = true;
    private final FeedbackEngine engine = new FeedbackEngine(() -> now, plan -> {
        batches.add(Commands.encode(plan, wave -> java.util.Arrays.asList(HEX.toLowerCase())));
        return writable;
    });

    @Test public void syncedPlaybackRefreshAndPreemptionUseExactWireOrder() {
        engine.advance(limits, 50, true);
        engine.request(environment("nether", 50));
        assertEquals(java.util.Arrays.asList("clear-1", "clear-2", A, B, "strength-1+2+10", "strength-2+2+15"), batches.get(0));
        engine.request(environment("nether", 50));
        assertEquals(java.util.Arrays.asList(A, B, "strength-1+2+10", "strength-2+2+15"), batches.get(1));
        engine.request(heartbeat(1, 5, 1));
        engine.request(damage("mob", 20, 20, 2));
        engine.request(heartbeat(1, 5, 1));
        assertEquals(4, batches.size());
        assertEquals(20, engine.snapshot().a.intensity);
        assertEquals(30, engine.snapshot().b.intensity);
        assertTrue(engine.snapshot().synced);
        now = 600;
        engine.advance(limits, 50, true);
        assertEquals(STOP, batches.get(4));
        engine.request(heartbeat(1, 5, 1));
        assertEquals(Source.HEARTBEAT, engine.snapshot().a.source);
    }

    @Test public void continuingHeartbeatCannotKeepExpiredDamageAlive() {
        engine.advance(limits, 100, false);
        engine.request(damage("fall", 5, 20, 1));
        engine.request(heartbeat(3, 6, 1));
        now = 599;
        engine.advance(limits, 100, false);
        assertEquals(2, batches.size());
        now++;
        engine.advance(limits, 100, false);
        assertEquals(java.util.Arrays.asList("strength-1+2+0", "clear-1"), batches.get(2));
        assertFalse(engine.snapshot().a.active());
        assertTrue(engine.snapshot().b.active());
        engine.cancel(Source.ENVIRONMENT, "nether");
        assertEquals(3, batches.size());
        now = 2750;
        engine.advance(limits, 100, false);
        assertEquals(java.util.Arrays.asList("strength-2+2+0", "clear-2"), batches.get(3));
        engine.advance(limits, 100, false);
        assertEquals(4, batches.size());
    }

    @Test public void disabledInvalidAndUnreportedSourcesNeverClaimAChannel() {
        engine.request(damage("fall", 1, 20, 1));
        engine.advance(limits, 0, true);
        engine.request(damage("fall", 1, 20, 1));
        engine.advance(limits, 100, true);
        for (double m : new double[]{0, -1, Double.POSITIVE_INFINITY, Double.NaN}) {
            engine.request(damage("fall", 1, 20, m));
            engine.request(heartbeat(1, 5, m));
            engine.request(environment("nether", m));
        }
        assertTrue(batches.isEmpty());
        assertFalse(engine.snapshot().active());
        engine.advance(limits.report("strength-0+0+0+60"), 50, true);
        engine.request(damage("mob", 1000, 20, 9));
        assertEquals(java.util.Arrays.asList("clear-2", B, "strength-2+2+30"), batches.get(0));
        assertFalse(engine.snapshot().a.active());
        assertFalse(engine.snapshot().synced);
    }

    @Test public void reducingLimitsOnlyLowersOutputAndDoesNotRenewLease() {
        engine.advance(limits, 100, true);
        engine.request(damage("lava", 10, 20, 1));
        now = 700;
        engine.advance(limits.report("strength-0+0+0+40"), 50, true);
        assertEquals(java.util.Arrays.asList("strength-1+2+0", "clear-1", "strength-2+2+20"), batches.get(1));
        assertEquals(800, engine.snapshot().b.remaining(now));
        engine.advance(limits, 100, true);
        assertEquals(20, engine.snapshot().b.intensity);
        engine.advance(limits, 0, true);
        assertFalse(engine.snapshot().active());
    }

    @Test public void failedOutputOnlyRetriesStopUntilItSucceeds() {
        engine.advance(limits, 100, false);
        writable = false;
        engine.request(damage("fall", 1, 20, 1));
        assertFalse(engine.snapshot().active());
        assertEquals(STOP, batches.get(1));
        engine.request(damage("fall", 1, 20, 1));
        assertEquals(2, batches.size());
        writable = true;
        engine.advance(limits, 100, false);
        assertEquals(STOP, batches.get(2));
        engine.disconnect();
        engine.request(damage("fall", 1, 20, 1));
        assertEquals(3, batches.size());
    }

    @Test public void modeChangeDropsBothOldOwnersBeforeNewRequest() {
        engine.advance(limits, 100, true);
        engine.request(damage("fall", 2, 20, 1));
        engine.advance(limits, 100, false);
        assertEquals(STOP, batches.get(1));
        engine.request(environment("nether", 20));
        assertFalse(engine.snapshot().a.active());
        assertEquals(Source.ENVIRONMENT, engine.snapshot().b.source);
    }

    @Test public void sessionChangePrimesHealthAndClearsDebounce() {
        GameSession game = new GameSession();
        Object player = new Object(), level = new Object();
        assertTrue(game.enter(level, player, 20));
        assertEquals(5, game.observe(15), 0.0f);
        assertEquals(0, game.observe(14), 0.0f);
        assertFalse(game.enter(level, player, 14));
        assertTrue(game.enter(new Object(), player, 3));
        assertEquals(0, game.observe(3), 0.0f);
        assertEquals(1, game.observe(2), 0.0f);
        assertTrue(game.enter(level, new Object(), 1));
        assertEquals(0, game.observe(1), 0.0f);
    }

    @Test public void snowAtFeetAndBodySchedulesOnceAndCancelsOnExit() {
        GameSession game = new GameSession();
        game.enter(this, this, 20);
        engine.advance(limits, 100, false);
        for (int i = 1; i <= 30; i++) {
            game.observe(20);
            if (i % 10 == 0) game.environment(engine, "end", false, true, true, 20, 1, 20);
        }
        assertEquals(java.util.Arrays.asList(java.util.Arrays.asList("clear-2", B, "strength-2+2+10")), batches);
        game.environment(engine, null, false, false, false, 20, 1, 20);
        assertFalse(engine.snapshot().active());
    }

    @Test public void heartbeatRecoversWithoutInterruptingDamage() {
        GameSession game = new GameSession();
        game.enter(this, this, 5);
        engine.advance(limits, 100, false);
        assertEquals(7, threshold(21, 30));
        for (int i = 1; i <= 40; i++) {
            game.observe(5);
            game.ambient(engine, 5, 20, 30, 1);
        }
        assertEquals(1, batches.size());
        engine.request(damage("mob", 5, 20, 1));
        game.ambient(engine, 15, 20, 30, 1);
        assertTrue(engine.snapshot().a.active());
        assertFalse(engine.snapshot().b.active());
        assertNull(heartbeat(0, 5, 1));
    }

    @Test public void chunksAndValidatesEntireWaveBeforeDelivery() {
        FeedbackEngine subject = new FeedbackEngine(() -> 0, plan -> {
            List<String> commands = Commands.encode(plan, id -> Collections.nCopies(101, HEX));
            assertEquals(4, commands.size());
            assertEquals(100, commands.get(1).split(",").length);
            assertEquals(A, commands.get(2));
            assertThrows(IllegalArgumentException.class, () -> Commands.encode(plan, id -> java.util.Arrays.asList("broken")));
            return true;
        });
        subject.advance(limits, 100, false);
        subject.request(damage("fall", 2, 20, 1));
    }

    @Test public void everySessionTransitionReprimesAndSilencesWithoutReplaying() {
        GameSession game = new GameSession();
        Object level = new Object(), player = new Object();
        game.enter(level, player, 20);
        engine.advance(limits, 100, true);
        engine.request(damage("mob", game.observe(12), 20, 1));
        assertTrue(engine.snapshot().active());
        if (game.enter(level, new Object(), 2)) engine.stop();
        assertEquals(STOP, batches.get(1));
        assertEquals(0, game.observe(2), 0.0f);
        engine.disconnect();
        engine.advance(Limits.UNKNOWN, 100, true);
        engine.request(damage("fall", 2, 20, 1));
        engine.advance(limits, 100, true);
        assertFalse(engine.snapshot().active());
        assertEquals(2, batches.size());
    }

    @Test public void localEnvironmentTakesPrecedenceAndRestoresDimensionAfterExit() {
        GameSession game = new GameSession();
        game.enter(this, this, 20);
        engine.advance(limits, 100, false);
        for (int i = 1; i <= 120; i++) {
            game.observe(20);
            if (i % 10 == 0) game.environment(engine, "nether", i <= 60, false, false, 25, 1, 20);
            if (i == 40) assertEquals("portal", engine.snapshot().b.detail);
            if (i == 70) assertFalse(engine.snapshot().active());
        }
        assertEquals("nether", engine.snapshot().b.detail);
        assertEquals(12, engine.snapshot().b.intensity);
    }
}
