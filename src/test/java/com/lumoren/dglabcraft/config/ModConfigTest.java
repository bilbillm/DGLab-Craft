package com.lumoren.dglabcraft.config;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ModConfigTest {
    @org.junit.jupiter.api.BeforeEach void setup() {
        ModConfig.SPEC.setConfig(com.electronwill.nightconfig.core.CommentedConfig.inMemory());
    }
    @org.junit.jupiter.api.AfterEach void cleanup() { ModConfig.SPEC.setConfig(null); }
    private int computeEffectiveMax(int appMaxStrength, int percentage) {
        ModConfig.MAX_INTENSITY_PERCENTAGE.set((double) percentage);
        return ModConfig.getEffectiveMaxIntensity(appMaxStrength);
    }

    @Test
    void effectiveMaxIntensity_fullPercentage() {
        assertEquals(100, computeEffectiveMax(100, 100));
        assertEquals(50, computeEffectiveMax(50, 100));
        assertEquals(200, computeEffectiveMax(200, 100));
    }

    @Test
    void effectiveMaxIntensity_halfPercentage() {
        assertEquals(50, computeEffectiveMax(100, 50));
        assertEquals(25, computeEffectiveMax(50, 50));
        assertEquals(100, computeEffectiveMax(200, 50));
    }

    @Test
    void effectiveMaxIntensity_zeroPercentage() {
        assertEquals(0, computeEffectiveMax(100, 0));
        assertEquals(0, computeEffectiveMax(200, 0));
        assertEquals(0, computeEffectiveMax(0, 0));
    }

    @Test
    void effectiveMaxIntensity_edgeCases() {
        assertEquals(1, computeEffectiveMax(100, 1));
        assertEquals(99, computeEffectiveMax(100, 99));
        assertEquals(10, computeEffectiveMax(100, 10));
    }

    @Test
    void effectiveMaxIntensity_integerDivision() {
        // appMaxStrength=30, percentage=33 → 30*33/100 = 9 (integer division)
        assertEquals(9, computeEffectiveMax(30, 33));
        // appMaxStrength=5, percentage=20 → 5*20/100 = 1
        assertEquals(1, computeEffectiveMax(5, 20));
    }

    @Test void allDamageControlsUseTheirOwnConfigAndResetWithoutTouchingConnection() {
        ModConfig.WS_RELAY_ENABLED.set(false);
        ModConfig.WS_PORT.set(9922);
        int count = 0;
        for (var group : FeedbackSettings.GROUPS) {
            if (group.percent()) continue;
            for (var setting : group.entries()) {
                String source = com.lumoren.dglabcraft.feedback.DamageTypes.normalize(
                        setting.value().getPath().get(1));
                assertNotEquals("default", com.lumoren.dglabcraft.feedback.DamageTypes.waveform(source), source);
                setting.value().set(0.0);
                assertEquals(0, FeedbackSettings.damageMultiplier(source), source);
                setting.value().set(1.5);
                count++;
            }
        }
        assertEquals(25, count);
        FeedbackSettings.reset();
        assertEquals(1.0, FeedbackSettings.damageMultiplier("dragonBreath"));
        assertFalse(ModConfig.WS_RELAY_ENABLED.get());
        assertEquals(9922, ModConfig.WS_PORT.get());
    }
}
