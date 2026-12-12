package com.lumoren.dglabcraft;

import com.lumoren.dglabcraft.config.ModConfig;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;

@Mod(DGLabCraft.MODID)
public class DGLabCraft {
    public static final String MODID = "dglabcraft";

    public DGLabCraft() {
        ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON, ModConfig.SPEC);
    }
}
