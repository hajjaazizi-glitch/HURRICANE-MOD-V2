package com.example.hurricanemod;

import com.example.hurricanemod.network.NetworkHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(HurricaneMod.MODID)
public class HurricaneMod {
    public static final String MODID = "hurricanemod";

    public HurricaneMod() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
        
        MinecraftForge.EVENT_BUS.register(HurricaneServerManager.class);
        MinecraftForge.EVENT_BUS.register(HurricaneCommand.class);
    }

    private void setup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            NetworkHandler.register();
        });
    }
}
