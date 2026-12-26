package com.lumoren.dglabcraft;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DGLabCraftConstructorTest {
    @Test
    void legacyForgeCanFindPublicNoArgumentEntryPoint() throws NoSuchMethodException {
        // Old FMLModContainer looks up this exact constructor before any event can fire.
        assertTrue(Modifier.isPublic(DGLabCraft.class.getDeclaredConstructor().getModifiers()));
    }
}
