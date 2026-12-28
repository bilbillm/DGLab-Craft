package com.lumoren.dglabcraft.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.junit.jupiter.api.Test;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class LivingEntityMixinTest {
    @Test
    void damageHookTargetsAnExistingMinecraftMethod() throws ReflectiveOperationException {
        var hook = LivingEntityMixin.class.getDeclaredMethod("dglabcraft$cacheDamageSource",
                ServerLevel.class, DamageSource.class, float.class, CallbackInfoReturnable.class);
        Inject injection = hook.getAnnotation(Inject.class);
        assertNotNull(injection);
        assertEquals(1, injection.method().length);

        // Resolve the annotation against the actual game jar without starting a client.
        var args = Arrays.copyOf(hook.getParameterTypes(), hook.getParameterCount() - 1);
        var target = LivingEntity.class.getDeclaredMethod(injection.method()[0], args);
        assertEquals(boolean.class, target.getReturnType());
    }
}
