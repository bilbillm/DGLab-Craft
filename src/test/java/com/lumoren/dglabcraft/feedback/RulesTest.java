package com.lumoren.dglabcraft.feedback;

import org.junit.Test;
import static org.junit.Assert.*;

public class RulesTest {
    private Limits limits = Limits.UNKNOWN;

    // ===== priorityOf =====

    @Test
    public void priorityOf_damage_highest() {
        assertEquals(3, Effect.Source.DAMAGE.priority);
    }

    @Test
    public void priorityOf_heartbeat_medium() {
        assertEquals(2, Effect.Source.HEARTBEAT.priority);
    }

    @Test
    public void priorityOf_environment_lowest() {
        assertEquals(1, Effect.Source.ENVIRONMENT.priority);
    }

    @Test
    public void priorityOf_none_lowest() {
        assertEquals(0, Effect.Source.NONE.priority);
    }

    @Test
    public void priorityOf_order_maintained() {
        assertTrue(Effect.Source.DAMAGE.priority
                > Effect.Source.HEARTBEAT.priority);
        assertTrue(Effect.Source.HEARTBEAT.priority
                > Effect.Source.ENVIRONMENT.priority);
        assertTrue(Effect.Source.ENVIRONMENT.priority
                > Effect.Source.NONE.priority);
    }

    // ===== getLeaseTicks =====

    @Test
    public void getLeaseTicks_heartbeat() {
        assertEquals(55, Effect.Source.HEARTBEAT.leaseTicks("low_health"));
    }

    @Test
    public void getLeaseTicks_heartbeat_nullDetail() {
        assertEquals(55, Effect.Source.HEARTBEAT.leaseTicks(null));
    }

    @Test
    public void getLeaseTicks_environment_nether() {
        assertEquals(55, Effect.Source.ENVIRONMENT.leaseTicks("nether"));
    }

    @Test
    public void getLeaseTicks_environment_end() {
        assertEquals(55, Effect.Source.ENVIRONMENT.leaseTicks("end"));
    }

    @Test
    public void getLeaseTicks_environment_portal() {
        assertEquals(40, Effect.Source.ENVIRONMENT.leaseTicks("portal"));
    }

    @Test
    public void getLeaseTicks_environment_powderSnow() {
        assertEquals(40, Effect.Source.ENVIRONMENT.leaseTicks("powder_snow"));
    }

    @Test
    public void getLeaseTicks_environment_default() {
        assertEquals(45, Effect.Source.ENVIRONMENT.leaseTicks("unknown_env"));
    }

    @Test
    public void getLeaseTicks_damage_onFire() {
        assertEquals(30, Effect.Source.DAMAGE.leaseTicks("onfire"));
        assertEquals(30, Effect.Source.DAMAGE.leaseTicks("onFire"));
    }

    @Test
    public void getLeaseTicks_damage_inFire() {
        assertEquals(30, Effect.Source.DAMAGE.leaseTicks("infire"));
    }

    @Test
    public void getLeaseTicks_damage_lava() {
        assertEquals(30, Effect.Source.DAMAGE.leaseTicks("lava"));
    }

    @Test
    public void getLeaseTicks_damage_hotFloor() {
        assertEquals(30, Effect.Source.DAMAGE.leaseTicks("hotfloor"));
    }

    @Test
    public void getLeaseTicks_damage_drown() {
        assertEquals(30, Effect.Source.DAMAGE.leaseTicks("drown"));
    }

    @Test
    public void getLeaseTicks_damage_freeze() {
        assertEquals(30, Effect.Source.DAMAGE.leaseTicks("freeze"));
    }

    @Test
    public void getLeaseTicks_damage_default() {
        assertEquals(12, Effect.Source.DAMAGE.leaseTicks("mob"));
        assertEquals(12, Effect.Source.DAMAGE.leaseTicks("arrow"));
        assertEquals(12, Effect.Source.DAMAGE.leaseTicks("unknown_damage"));
        assertEquals(12, Effect.Source.DAMAGE.leaseTicks(null));
    }

    @Test
    public void getLeaseTicks_none() {
        assertEquals(0, Effect.Source.NONE.leaseTicks("any"));
        assertEquals(0, Effect.Source.NONE.leaseTicks(null));
    }

    // ===== parseStrengthMessage =====

    @Test
    public void parseStrengthMessage_newDualFormat() {
        limits = limits.report("strength-0+0+30+10");
        assertEquals(30, limits.a);
        assertEquals(10, limits.b);
    }

    @Test
    public void parseStrengthMessage_newDualFormat_maxValues() {
        limits = limits.report("strength-0+0+100+200");
        assertEquals(100, limits.a);
        assertEquals(200, limits.b);
    }

    @Test
    public void parseStrengthMessage_oldFormat_channel1() {
        limits = limits.report("strength-1+2+50");
        assertEquals(50, limits.a);
    }

    @Test
    public void parseStrengthMessage_oldFormat_channel2() {
        limits = limits.report("strength-2+2+75");
        assertEquals(75, limits.b);
    }

    @Test
    public void parseStrengthMessage_oldFormat_modeIgnoredForStrength() {
        limits = limits.report("strength-1+0+60");
        assertEquals(60, limits.a);
    }

    @Test
    public void parseStrengthMessage_garbageInput_noCrash() {
        assertDoesNotThrow(() -> limits = limits.report("garbage"));
        assertDoesNotThrow(() -> limits = limits.report("strength-xyz"));
        assertDoesNotThrow(() -> limits = limits.report("strength-1+2"));
        assertDoesNotThrow(() -> limits = limits.report(""));
    }

    @Test
    public void parseStrengthMessage_nonStrength_noop() {
        int aBefore = limits.a;
        int bBefore = limits.b;
        limits = limits.report("pulse-A:[\"0A0A0A0A0A0A0A0A\"]");
        assertEquals(aBefore, limits.a);
        assertEquals(bBefore, limits.b);
    }

    @Test public void malformedReportsCannotRaiseEitherLimit() {
        Limits pair = limits.report("strength-5+10+20+40");
        for (String input : new String[]{"strength-0+0+30+400", "strength-1+9+99", "strength-2+2+-1",
                "strength-0+0+60+70+", "strength-1+2+99999999999", "strength-0+0++2", null}) {
            assertSame(pair, pair.report(input));
        }
        assertEquals(20, pair.a);
        assertEquals(40, pair.b);
        assertEquals(0, pair.report("strength-0+0+0+0").a);
    }
}
