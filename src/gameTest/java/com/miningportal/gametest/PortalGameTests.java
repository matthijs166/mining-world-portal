package com.miningportal.gametest;

import com.miningportal.MiningPortalMod;
import com.miningportal.PortalBuilder;
import com.miningportal.PortalIgnition;
import com.miningportal.PortalTeleporter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("miningportaltest")
@PrefixGameTestTemplate(false)
public class PortalGameTests {
    private static final BlockPos BASE = new BlockPos(4, 2, 4);

    private static void frame(GameTestHelper helper) {
        for (int x = 0; x < 2; x++) {
            helper.setBlock(BASE.offset(x, -1, 0), Blocks.DIRT);
            helper.setBlock(BASE.offset(x, 3, 0), Blocks.DIRT);
        }
        for (int y = 0; y < 3; y++) {
            helper.setBlock(BASE.offset(-1, y, 0), Blocks.DIRT);
            helper.setBlock(BASE.offset(2, y, 0), Blocks.DIRT);
        }
    }

    private static void ignite(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        BlockPos frame = helper.absolutePos(BASE.below());
        var hit = new BlockHitResult(Vec3.atCenterOf(frame), Direction.UP, frame, false);
        var event = new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, frame, hit);
        PortalIgnition.onRightClickBlock(event);
        if (!event.isCanceled()) {
            helper.fail("Flint and steel did not light the portal");
        }
    }

    @GameTest(template = "empty")
    public static void ignitionAndFrameBreak(GameTestHelper helper) {
        frame(helper);
        ignite(helper);
        helper.assertBlockPresent(MiningPortalMod.MINING_PORTAL.get(), BASE);
        helper.setBlock(BASE.below(), Blocks.STONE);
        for (int x = 0; x < 2; x++) {
            for (int y = 0; y < 3; y++) {
                helper.assertBlockPresent(Blocks.AIR, BASE.offset(x, y, 0));
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void grassLikeFramesSurviveChanges(GameTestHelper helper) {
        frame(helper);
        helper.setBlock(BASE.below(), Blocks.GRASS_BLOCK);
        helper.setBlock(BASE.offset(1, -1, 0), Blocks.PODZOL);
        helper.setBlock(BASE.offset(-1, 0, 0), Blocks.MYCELIUM);
        helper.setBlock(BASE.offset(2, 0, 0), Blocks.MOSS_BLOCK);
        ignite(helper);

        helper.setBlock(BASE.offset(-1, 1, 0), Blocks.GRASS_BLOCK);
        helper.setBlock(BASE.offset(2, 1, 0), Blocks.PODZOL);
        helper.setBlock(BASE.offset(0, 3, 0), Blocks.MYCELIUM);
        helper.setBlock(BASE.offset(1, 3, 0), Blocks.MOSS_BLOCK);
        helper.getLevel().setBlock(helper.absolutePos(BASE.offset(-1, 2, 0)),
                Blocks.GRASS_BLOCK.defaultBlockState().setValue(BlockStateProperties.SNOWY, true), 3);

        for (int x = 0; x < 2; x++) {
            for (int y = 0; y < 3; y++) {
                helper.assertBlockPresent(MiningPortalMod.MINING_PORTAL.get(), BASE.offset(x, y, 0));
            }
        }
        helper.setBlock(BASE.offset(1, 3, 0), Blocks.STONE);
        helper.assertBlockPresent(Blocks.AIR, BASE);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void interiorReplacementCollapsesPortal(GameTestHelper helper) {
        frame(helper);
        ignite(helper);
        helper.setBlock(BASE.above(), Blocks.DIRT);
        helper.assertBlockPresent(Blocks.AIR, BASE);
        helper.assertBlockPresent(Blocks.AIR, BASE.offset(1, 2, 0));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void spectatorCannotIgnite(GameTestHelper helper) {
        frame(helper);
        var player = helper.makeMockPlayer(GameType.SPECTATOR);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        BlockPos frame = helper.absolutePos(BASE.below());
        var hit = new BlockHitResult(Vec3.atCenterOf(frame), Direction.UP, frame, false);
        var event = new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, frame, hit);
        PortalIgnition.onRightClickBlock(event);
        if (event.isCanceled()) {
            helper.fail("A spectator must not ignite a portal");
        }
        helper.assertBlockPresent(Blocks.AIR, BASE);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void adventurePlayerCannotIgniteWithoutPermission(GameTestHelper helper) {
        frame(helper);
        var player = helper.makeMockPlayer(GameType.ADVENTURE);
        player.getAbilities().mayBuild = false;
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        BlockPos frame = helper.absolutePos(BASE.below());
        var hit = new BlockHitResult(Vec3.atCenterOf(frame), Direction.UP, frame, false);
        var event = new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, frame, hit);
        PortalIgnition.onRightClickBlock(event);
        if (event.isCanceled()) {
            helper.fail("A player without build permission must not ignite a portal");
        }
        helper.assertBlockPresent(Blocks.AIR, BASE);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void constructionDoesNotOverwriteChest(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BASE);
        ServerLevel level = helper.getLevel();
        helper.setBlock(BASE, Blocks.CHEST);
        if (PortalBuilder.build(level, origin).isEmpty()) {
            helper.fail("No safe alternative was found for the obstructed location");
        }
        helper.assertBlockPresent(Blocks.CHEST, BASE);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void constructionPreservesGrassLikeFloor(GameTestHelper helper) {
        BlockPos base = BASE.above(20);
        for (int x = -1; x <= 2; x++) {
            for (int z = -1; z <= 1; z++) {
                helper.setBlock(base.offset(x, -1, z), Blocks.STONE);
                for (int y = 0; y <= 3; y++) {
                    helper.setBlock(base.offset(x, y, z), Blocks.AIR);
                }
            }
        }
        helper.setBlock(base.below(), Blocks.PODZOL);
        helper.setBlock(base.offset(1, -1, 0), Blocks.MOSS_BLOCK);
        BlockPos origin = helper.absolutePos(base);
        var built = PortalBuilder.build(helper.getLevel(), origin);
        if (!built.filter(origin::equals).isPresent()) {
            helper.fail("Portal was not constructed at " + origin + "; built at " + built);
        }
        helper.assertBlockPresent(Blocks.PODZOL, base.below());
        helper.assertBlockPresent(Blocks.MOSS_BLOCK, base.offset(1, -1, 0));
        helper.assertBlockPresent(MiningPortalMod.MINING_PORTAL.get(), base);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void teleportCreatesAndReusesPortals(GameTestHelper helper) {
        frame(helper);
        ignite(helper);
        ServerLevel overworld = helper.getLevel();
        BlockPos source = helper.absolutePos(BASE);
        Entity entity = helper.spawn(EntityType.PIG, BASE);
        DimensionTransition toMining = PortalTeleporter.getTransition(overworld, entity, source);
        if (toMining == null || !toMining.newLevel().dimension().equals(MiningPortalMod.MINING_DIMENSION)) {
            helper.fail("No transition to Mining World");
        }
        BlockPos miningPortal = BlockPos.containing(toMining.pos());
        if (!toMining.newLevel().getBlockState(miningPortal).is(MiningPortalMod.MINING_PORTAL.get())) {
            helper.fail("Mining World portal was not created");
        }
        Entity moved = entity.changeDimension(toMining);
        if (moved == null || moved.level() != toMining.newLevel()) {
            helper.fail("Entity did not reach Mining World");
        }
        DimensionTransition back = PortalTeleporter.getTransition(toMining.newLevel(), moved, miningPortal);
        if (back == null || back.newLevel() != overworld || !BlockPos.containing(back.pos()).equals(source)) {
            helper.fail("Return trip did not find the original portal");
        }
        Entity returned = moved.changeDimension(back);
        if (returned == null || returned.level() != overworld) {
            helper.fail("Entity did not return to the Overworld");
        }
        helper.succeed();
    }
}
