package com.lumoren.dglabcraft.feedback;

import org.junit.Test;
import static org.junit.Assert.*;

public class DamageTypesTest {
    @Test public void normalizedSourcesKeepTheirConfiguredWaveform() {
        assertEquals("compress", DamageTypes.waveform(DamageTypes.normalize("falling_block")));
        assertEquals("tide", DamageTypes.waveform(DamageTypes.normalize("dragon_breath")));
    }

    @Test
    public void normalize_nullOrEmpty_returnsMob() {
        assertEquals("mob", DamageTypes.normalize(null));
        assertEquals("mob", DamageTypes.normalize(""));
    }

    @Test
    public void normalize_underscoreToCamelCase() {
        assertEquals("sweetberrybush", DamageTypes.normalize("sweet_berry_bush"));
        assertEquals("hotFloor", DamageTypes.normalize("hot_floor"));
        assertEquals("inWall", DamageTypes.normalize("in_wall"));
        assertEquals("fallingBlock", DamageTypes.normalize("falling_block"));
        assertEquals("dragonBreath", DamageTypes.normalize("dragon_breath"));
        assertEquals("flyIntoWall", DamageTypes.normalize("fly_into_wall"));
    }

    @Test
    public void normalize_mobAttackAliases() {
        assertEquals("mob", DamageTypes.normalize("mob_attack"));
        assertEquals("mob", DamageTypes.normalize("mobattack"));
        assertEquals("mob", DamageTypes.normalize("mobAttack"));
    }

    @Test
    public void normalize_playerAttackAliases() {
        assertEquals("player", DamageTypes.normalize("player_attack"));
        assertEquals("player", DamageTypes.normalize("playerattack"));
    }

    @Test
    public void normalize_compoundSource_stripsDotSuffix() {
        // 带 . 的复合来源取第一部分
        assertEquals("explosion", DamageTypes.normalize("explosion.player"));
        assertEquals("mob", DamageTypes.normalize("mob.something"));
        assertEquals("player", DamageTypes.normalize("player.extra"));
    }

    @Test
    public void normalize_cardinalDirectionSuffix() {
        // "mob.north" → strip dot → "mob"
        assertEquals("mob", DamageTypes.normalize("mob.north"));
        assertEquals("player", DamageTypes.normalize("player.south"));
    }

    @Test
    public void normalize_indirectMagic() {
        assertEquals("magic", DamageTypes.normalize("indirect_magic"));
        assertEquals("magic", DamageTypes.normalize("indirectMagic"));
    }

    @Test
    public void normalize_fireSources() {
        assertEquals("onFire", DamageTypes.normalize("onfire"));
        assertEquals("onFire", DamageTypes.normalize("onFire"));
        assertEquals("inFire", DamageTypes.normalize("infire"));
        assertEquals("inFire", DamageTypes.normalize("inFire"));
    }

    @Test
    public void normalize_lowercaseIn() {
        assertEquals("inWall", DamageTypes.normalize("inwall"));
        assertEquals("inFire", DamageTypes.normalize("infire"));
        assertEquals("onFire", DamageTypes.normalize("onfire"));
    }

    @Test
    public void normalize_crammingPreserved() {
        assertEquals("cramming", DamageTypes.normalize("cramming"));
    }

    @Test
    public void normalize_defaultPassthrough() {
        assertEquals("cactus", DamageTypes.normalize("cactus"));
        assertEquals("fall", DamageTypes.normalize("fall"));
        assertEquals("arrow", DamageTypes.normalize("arrow"));
        assertEquals("lava", DamageTypes.normalize("lava"));
        assertEquals("magic", DamageTypes.normalize("magic"));
        assertEquals("wither", DamageTypes.normalize("wither"));
        assertEquals("starve", DamageTypes.normalize("starve"));
        assertEquals("anvil", DamageTypes.normalize("anvil"));
        assertEquals("freeze", DamageTypes.normalize("freeze"));
        assertEquals("trident", DamageTypes.normalize("trident"));
    }

    @Test
    public void normalize_trimsWhitespace() {
        assertEquals("cactus", DamageTypes.normalize(" cactus "));
    }

    @Test
    public void normalize_upperCase_passedThroughAfterUnderscoreMap() {
        assertEquals("cactus", DamageTypes.normalize("CACTUS"));
        assertEquals("cactus", DamageTypes.normalize("Cactus"));
    }

    // ===== edge cases =====

    @Test
    public void normalize_dotThenUnderscore_compoundFirst() {
        // "hot_floor.player" → strip dot → "hot_floor" → camelCase → "hotFloor"
        assertEquals("hotFloor", DamageTypes.normalize("hot_floor.player"));
    }

    @Test
    public void normalize_dragonBreath_dotSuffix() {
        assertEquals("dragonBreath", DamageTypes.normalize("dragon_breath.player"));
    }

    @Test
    public void normalize_dotOnly_noPrefix_emptyAfterSplit() {
        // ".player" → split → [ "", "player" ] → first part "" → default passthrough → ""
        assertEquals("", DamageTypes.normalize(".player"));
    }
}
