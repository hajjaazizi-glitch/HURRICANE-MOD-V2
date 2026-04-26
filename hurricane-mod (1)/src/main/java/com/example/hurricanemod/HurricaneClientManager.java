package com.example.hurricanemod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

@Mod.EventBusSubscriber(modid = HurricaneMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class HurricaneClientManager {
    private static boolean active = false;
    private static Vec3 center = Vec3.ZERO;
    private static int phase = 1;
    private static double dx = 0, dz = 0;
    private static int tickCounter = 0;
    private static final Random random = new Random();

    public static void sync(boolean a, Vec3 c, int p, double dx, double dz) {
        boolean wasActive = active;
        active = a;
        center = c;
        phase = p;
        HurricaneClientManager.dx = dx;
        HurricaneClientManager.dz = dz;
        if (a && !wasActive) tickCounter = 0;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !active) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.isPaused()) return;

        tickCounter++;
        center = center.add(dx, 0, dz);

        if (tickCounter % 30 == 0 && mc.player != null) {
            double dist = mc.player.position().distanceTo(center);
            if (dist < 150) {
                float vol = (float)Math.max(0, 1.0 - (dist / 150.0)) * (phase * 0.5f);
                level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(), 
                    SoundEvents.WEATHER_RAIN, SoundSource.WEATHER, vol, 0.5f + (phase * 0.1f), false);
                level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(), 
                    SoundEvents.ITEM_ELYTRA_FLYING, SoundSource.WEATHER, vol, 0.8f, false);
            }
        }

        int particlesPerTick = phase * 40; 
        int numArms = 3 + phase;
        double maxRadius = 15.0 + phase * 5.0;
        double eyeRadius = 6.0;

        for (int i = 0; i < particlesPerTick; i++) {
            int armIndex = random.nextInt(numArms);
            double armAngleOffset = (Math.PI * 2.0 / numArms) * armIndex;
            
            double r = eyeRadius + random.nextDouble() * (maxRadius - eyeRadius);
            
            double rotationSpeed = -0.1 * phase;
            double angle = armAngleOffset + (r * 0.3) + (tickCounter * rotationSpeed);
            
            double scatterR = (random.nextDouble() - 0.5) * 4.0;
            double scatterA = (random.nextDouble() - 0.5) * 0.2;
            
            double px = center.x + Math.cos(angle + scatterA) * (r + scatterR);
            double pz = center.z + Math.sin(angle + scatterA) * (r + scatterR);
            
            double heightRatio = (r - eyeRadius) / (maxRadius - eyeRadius);
            double py = center.y + (heightRatio * 30.0 * (phase / 2.0)) + random.nextDouble() * 5.0;

            ParticleOptions p = ParticleTypes.CLOUD;
            if (py - center.y > 15) {
                 p = ParticleTypes.CAMPFIRE_COSY_SMOKE; 
                 if (random.nextDouble() < 0.2) p = ParticleTypes.LARGE_SMOKE;
            } 
            if (random.nextDouble() < 0.1) {
                p = ParticleTypes.RAIN;
            } else if (random.nextDouble() < 0.05) {
                p = ParticleTypes.SNOWFLAKE;
            } else if (phase >= 4 && random.nextDouble() < 0.02) {
                p = ParticleTypes.EXPLOSION;
            }

            double vx = -Math.sin(angle) * (r * 0.05) * phase;
            double vz = Math.cos(angle) * (r * 0.05) * phase;
            double vy = 0.2 * phase + random.nextDouble();

            level.addParticle(p, px, py, pz, vx, vy, vz);
        }
    }
}
