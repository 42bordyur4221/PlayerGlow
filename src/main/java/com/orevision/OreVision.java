package com.orevision;

import net.neoforged.fml.common.Mod;

@Mod(OreVision.MOD_ID)
public class OreVision {
    public static final String MOD_ID = "orevision";

    public OreVision() {
        OreVisionConfig.load();
        System.out.println("[OreVision] Mod loaded!");
    }
}