package com.example.snowsim;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Random;

public final class FestiveWorldManager {
    private FestiveWorldManager() {}

    public static void buildMountainAndBase(ServerWorld world, BlockPos origin, Direction forward, int loopCount) {
        Direction back = forward.getOpposite();
        Direction right = forward.rotateYClockwise();
        Random rnd = new Random(origin.asLong() ^ (loopCount * 0x9E3779B97F4A7C15L));

        int halfWidth = 24;
        int startF = 4;
        int endF = 44;
        int len = endF - startF;

        for (int b = 4; b <= 22; b++) {
            for (int s = -halfWidth; s <= halfWidth; s++) {
                BlockPos p = origin.offset(back, b).offset(right, s);
                world.setBlockState(p, Blocks.SNOW_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }

        BlockPos sellCenter = origin.offset(back, 10).offset(right, -12);
        buildFestiveSellZone5x5(world, sellCenter);

        double densityBoost = 1.0 + loopCount * 0.25;
        for (int f = startF; f <= endF; f++) {
            double t = (f - startF) / (double) len;
            double profile = Math.sin(t * Math.PI);

            for (int s = -halfWidth; s <= halfWidth; s++) {
                double edge = 1.0 - Math.min(1.0, Math.abs(s) / (double) halfWidth);
                int hMax = Math.max(2, (int) Math.round((4 + profile * 22) * (0.45 + 0.55 * edge) * Math.min(1.5, densityBoost)));
                BlockPos ground = origin.offset(forward, f).offset(right, s);
                world.setBlockState(ground, Blocks.PACKED_ICE.getDefaultState(), Block.NOTIFY_LISTENERS);

                for (int h = 1; h <= hMax; h++) {
                    BlockPos p = ground.up(h);
                    BlockState block;
                    if (h == hMax) {
                        block = Blocks.SNOW_BLOCK.getDefaultState();
                    } else if (rnd.nextFloat() < 0.012f) {
                        block = Blocks.RED_GLAZED_TERRACOTTA.getDefaultState();
                    } else if (rnd.nextFloat() < 0.018f) {
                        block = Blocks.BLUE_ICE.getDefaultState();
                    } else {
                        block = Blocks.SNOW_BLOCK.getDefaultState();
                    }
                    world.setBlockState(p, block, Block.NOTIFY_LISTENERS);
                }
                world.setBlockState(ground.up(hMax + 1), Blocks.SNOW.getDefaultState(), Block.NOTIFY_LISTENERS);
            }

            if (f == startF + len / 4 || f == startF + len / 2 || f == startF + (len * 3) / 4) {
                buildGarlandArch(world, origin.offset(forward, f), right, halfWidth);
            }
        }

        BlockPos homePos = origin.offset(forward, endF + 6);
        buildSantaHome(world, homePos);
    }

    public static void buildFestiveSellZone5x5(ServerWorld world, BlockPos center) {
        int r = 2;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                BlockPos p = center.add(dx, 0, dz);
                boolean corner = Math.abs(dx) == r && Math.abs(dz) == r;
                boolean border = Math.abs(dx) == r || Math.abs(dz) == r;
                BlockState st = corner ? Blocks.GOLD_BLOCK.getDefaultState()
                        : border ? Blocks.RED_CONCRETE.getDefaultState()
                        : Blocks.SNOW_BLOCK.getDefaultState();
                world.setBlockState(p, st, Block.NOTIFY_LISTENERS);
            }
        }
        for (int dx : new int[]{-r, r}) {
            for (int dz : new int[]{-r, r}) {
                BlockPos post = center.add(dx, 1, dz);
                world.setBlockState(post, Blocks.SPRUCE_FENCE.getDefaultState(), Block.NOTIFY_LISTENERS);
                world.setBlockState(post.up(), Blocks.LANTERN.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }
    }

    private static void buildGarlandArch(ServerWorld world, BlockPos center, Direction right, int halfWidth) {
        for (int s = -halfWidth; s <= halfWidth; s += 3) {
            BlockPos lamp = center.offset(right, s).up(14);
            world.setBlockState(lamp, (s % 6 == 0 ? Blocks.REDSTONE_LAMP : Blocks.GOLD_BLOCK).getDefaultState(), Block.NOTIFY_LISTENERS);
        }
    }

    private static void buildSantaHome(ServerWorld world, BlockPos center) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                BlockPos floor = center.add(dx, 0, dz);
                world.setBlockState(floor, Blocks.SPRUCE_PLANKS.getDefaultState(), Block.NOTIFY_LISTENERS);
                boolean wall = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                boolean door = dz == -4 && Math.abs(dx) <= 1;
                if (wall && !door) {
                    world.setBlockState(floor.up(), Blocks.RED_CONCRETE.getDefaultState(), Block.NOTIFY_LISTENERS);
                    world.setBlockState(floor.up(2), Blocks.WHITE_CONCRETE.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
            }
        }
        world.setBlockState(center.up(5), Blocks.GOLD_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
    }

    public static void triggerOutro(ServerPlayerEntity player, BlockPos homePos) {
        ServerWorld world = player.getServerWorld();
        world.spawnParticles(ParticleTypes.FIREWORK, homePos.getX() + 0.5, homePos.getY() + 4.0,
                homePos.getZ() + 0.5, 45, 2.5, 2.0, 2.5, 0.08);
        world.playSound(null, player.getBlockPos(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundCategory.PLAYERS, 1.0f, 1.0f);
        String[] outroLines = {
                "Ты пробился сквозь снежную гору и вернулся к семье.",
                "У камина снова тепло, стол накрыт, и буря осталась позади.",
                "Теперь всё хорошо."
        };
        ServerPlayNetworking.send(player,
                new SnowFestPackets.TriggerCutscenePayload(
                        SnowFestPackets.CutsceneKind.OUTRO,
                        "Спасибо за прохождение",
                        outroLines,
                        260
                ));
    }

    public static void grantMilestoneDynamite(ServerPlayerEntity player, long milestone) {
        player.giveItemStack(new ItemStack(SnowSimMod.SNOW_DYNAMITE, 16));
        player.sendMessage(Text.literal(String.format("Веха %,d достигнута! Бонус: ×16 динамита.", milestone))
                .formatted(Formatting.GOLD, Formatting.BOLD), false);
    }
}
