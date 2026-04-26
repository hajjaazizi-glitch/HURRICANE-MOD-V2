package com.example.hurricanemod;

import com.example.hurricanemod.network.NetworkHandler;
import com.example.hurricanemod.network.SyncHurricanePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.Random;

public class HurricaneServerManager {
    private static boolean active = false;
    private static int phase = 1;
    private static int ticksInPhase = 0;
    private static Vec3 center = Vec3.ZERO;
    private static Vec3 driftVelocity = Vec3.ZERO;
    private static int naturalTriggerTimer = 24000;
    private static ServerLevel currentLevel;
    private static final Random random = new Random();

    public static boolean isActive() { return active; }
    public static int getPhase() { return phase; }
    public static int getTicksInPhase() { return ticksInPhase; }

    public static void start(ServerLevel level, Vec3 pos, int startPhase) {
        active = true;
        currentLevel = level;
        center = pos;
        phase = startPhase;
        ticksInPhase = 0;
        driftVelocity = new Vec3((random.nextDouble() - 0.5) * 0.2, 0, (random.nextDouble() - 0.5) * 0.2);
        sync();
    }

    public static void stop() {
        active = false;
        sync();
    }

    public static void sync() {
        NetworkHandler.CHANNEL.send(PacketDistributor.ALL.noArg(), 
            new SyncHurricanePacket(active, center.x, center.y, center.z, phase, driftVelocity.x, driftVelocity.z));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        if (!active) {
            naturalTriggerTimer--;
            if (naturalTriggerTimer <= 0) {
                MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
                if (server != null) {
                    ServerLevel overworld = server.getLevel(Level.OVERWORLD);
                    if (overworld != null && !overworld.players().isEmpty()) {
                        ServerPlayer p = overworld.players().get(random.nextInt(overworld.players().size()));
                        if (!p.isSpectator() && !p.isCreative()) {
                            Vec3 off = new Vec3((random.nextDouble()-0.5)*100, 0, (random.nextDouble()-0.5)*100);
                            start(overworld, p.position().add(off), 1);
                        }
                    }
                }
                naturalTriggerTimer = 12000 + random.nextInt(24000); 
            }
            return;
        }

        ticksInPhase++;
        if (ticksInPhase >= 6000) { 
            if (phase < 5) {
                phase++;
                ticksInPhase = 0;
                sync();
            }
        }

        center = center.add(driftVelocity);

        if (ticksInPhase % 100 == 0) {
            driftVelocity = driftVelocity.add((random.nextDouble() - 0.5) * 0.05, 0, (random.nextDouble() - 0.5) * 0.05);
            if (driftVelocity.length() > 0.5) driftVelocity = driftVelocity.normalize().scale(0.5);
            sync(); 
        }

        if (currentLevel != null && ticksInPhase % 10 == 0) {
            performBlockBreaking();
            performPlayerPull();
        }
    }

    private static void performPlayerPull() {
        for (ServerPlayer p : currentLevel.players()) {
            double dist = p.position().distanceTo(center);
            if (dist < phase * 30 && dist > 5) { 
                if (phase >= 4) {
                    Vec3 toCenter = center.subtract(p.position()).normalize();
                    double strength = phase == 5 ? 0.08 : 0.04;
                    p.setDeltaMovement(p.getDeltaMovement().add(toCenter.scale(strength)));
                    p.connection.send(new ClientboundSetEntityMotionPacket(p));
                    p.hurtMarked = true;
                }
            }
        }
    }

    private static void performBlockBreaking() {
        int radius = phase * 10;
        int operations = phase * 5;
        for (int i = 0; i < operations; i++) {
            int x = (int)center.x + random.nextInt(radius * 2) - radius;
            int z = (int)center.z + random.nextInt(radius * 2) - radius;
            int y = currentLevel.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, new BlockPos(x, 0, z)).getY() - 1;
            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = currentLevel.getBlockState(pos);

            if (state.isAir() || state.getBlock() == net.minecraft.world.level.block.Blocks.BEDROCK) continue;

            if (phase >= 3) {
                boolean weak = state.is(BlockTags.LEAVES) || state.is(BlockTags.FLOWERS) || state.is(BlockTags.TALL_FLOWERS) || state.is(BlockTags.CROPS) || state.is(BlockTags.SAPLINGS);
                boolean destroy = phase >= 4 && (weak || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(BlockTags.LOGS));

                if (destroy || weak) {
                    FallingBlockEntity fb = FallingBlockEntity.fall(currentLevel, pos, state);
                    fb.time = 50; 
                    double dx = x - center.x;
                    double dz = z - center.z;
                    Vec3 fling = new Vec3(-dz, 1.5, dx).normalize().scale(1.0 + random.nextDouble() * phase * 0.5);
                    fb.setDeltaMovement(fling);
                }
            }
        }
    }
}
