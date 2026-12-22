package com.miningportal;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Lights a portal frame with flint and steel. */
public final class PortalIgnition {
    private PortalIgnition() {}

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        var stack = event.getItemStack();
        if (!stack.is(Items.FLINT_AND_STEEL) || event.getFace() == null) {
            return;
        }
        Level level = event.getLevel();
        BlockPos target = event.getPos().relative(event.getFace());
        if (event.getEntity().isSpectator() || !event.getEntity().mayUseItemAt(target, event.getFace(), stack)) {
            return;
        }
        var shape = findFrame(level, target);
        if (shape == null) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (!level.isClientSide) {
            PortalBuilder.fill(level, shape);
            level.playSound(null, target, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F,
                    level.getRandom().nextFloat() * 0.4F + 0.8F);
            stack.hurtAndBreak(1, event.getEntity(), net.minecraft.world.entity.LivingEntity.getSlotForHand(event.getHand()));
        }
    }

    public static PortalShape findFrame(Level level, BlockPos pos) {
        return PortalShape.find(pos,
                p -> MiningPortalMod.isFrameBlock(level.getBlockState(p)),
                p -> isEmpty(level.getBlockState(p))).orElse(null);
    }

    public static boolean isEmpty(BlockState state) {
        return state.isAir() || state.is(BlockTags.FIRE);
    }
}
