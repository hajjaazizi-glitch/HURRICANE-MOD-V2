package com.example.hurricanemod;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HurricaneMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class HurricaneCommand {
    
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(
            Commands.literal("hurricane")
            .requires(s -> s.hasPermission(2))
            .then(Commands.literal("start")
                .executes(c -> startPhase(c.getSource(), 1))
                .then(Commands.literal("phase1").executes(c -> startPhase(c.getSource(), 1)))
                .then(Commands.literal("phase2").executes(c -> startPhase(c.getSource(), 2)))
                .then(Commands.literal("phase3").executes(c -> startPhase(c.getSource(), 3)))
                .then(Commands.literal("phase4").executes(c -> startPhase(c.getSource(), 4)))
                .then(Commands.literal("phase5").executes(c -> startPhase(c.getSource(), 5)))
            )
            .then(Commands.literal("stop").executes(c -> {
                HurricaneServerManager.stop();
                c.getSource().sendSuccess(() -> Component.literal("Hurricane stopped cleanly."), true);
                return 1;
            }))
            .then(Commands.literal("status").executes(c -> {
                if (HurricaneServerManager.isActive()) {
                    int p = HurricaneServerManager.getPhase();
                    int t = HurricaneServerManager.getTicksInPhase();
                    int rem = (6000 - t) / 20;
                    c.getSource().sendSuccess(() -> Component.literal("Hurricane Phase " + p + ". Time remaining in phase: " + rem + "s"), false);
                } else {
                    c.getSource().sendSuccess(() -> Component.literal("No active hurricane."), false);
                }
                return 1;
            }))
        );
    }

    private static int startPhase(CommandSourceStack source, int phase) {
        if (source.getPlayer() != null) {
            HurricaneServerManager.start(source.getPlayer().serverLevel(), source.getPlayer().position(), phase);
            source.sendSuccess(() -> Component.literal("Started hurricane at phase " + phase), true);
        } else {
            source.sendFailure(Component.literal("Must be executed by a player."));
        }
        return 1;
    }
}
