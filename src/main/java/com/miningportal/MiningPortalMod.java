package com.miningportal;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(MiningPortalMod.MOD_ID)
public class MiningPortalMod {
    public static final String MOD_ID = "miningportal";

    /** Dimension added by the Mining World mod (miningworld:digging_dimension). */
    public static final ResourceKey<Level> MINING_DIMENSION =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("miningworld", "digging_dimension"));

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);

    public static final DeferredBlock<MiningPortalBlock> MINING_PORTAL = BLOCKS.register("mining_portal",
            () -> new MiningPortalBlock(MiningPortalBlock.portalProperties()));

    /** Default material for automatically built portal frames. */
    public static final Block FRAME_BLOCK = Blocks.DIRT;

    public static boolean isFrameBlock(BlockState state) {
        return state.is(FRAME_BLOCK) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.PODZOL)
                || state.is(Blocks.MYCELIUM) || state.is(Blocks.MOSS_BLOCK);
    }

    public MiningPortalMod(IEventBus modBus) {
        BLOCKS.register(modBus);
        NeoForge.EVENT_BUS.register(PortalIgnition.class);
    }
}
