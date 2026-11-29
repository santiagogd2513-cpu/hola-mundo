package com.example.beautifuldecor;

import com.example.beautifuldecor.config.ModClientConfig;
import com.example.beautifuldecor.config.ModCraneConfig;
import com.example.beautifuldecor.entity.BridgeLoads;
import com.example.beautifuldecor.entity.FuelSystem;
import com.example.beautifuldecor.entity.TrainDerail;
import com.example.beautifuldecor.entity.VehicleCrash;
import com.example.beautifuldecor.init.ModBlockEntities;
import com.example.beautifuldecor.init.ModBlocks;
import com.example.beautifuldecor.init.ModCreativeTabs;
import com.example.beautifuldecor.init.ModEntities;
import com.example.beautifuldecor.init.ModFluids;
import com.example.beautifuldecor.init.ModItems;
import com.example.beautifuldecor.init.ModSounds;
import com.example.beautifuldecor.network.ModMessages;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod("beautifuldecor")
public class BeautifulDecor {
   public static final String MOD_ID = "beautifuldecor";
   private static final Logger LOGGER = LogUtils.getLogger();

   public BeautifulDecor(FMLJavaModLoadingContext context) {
      IEventBus modEventBus = context.getModEventBus();
      ModFluids.register(modEventBus);
      ModBlocks.register(modEventBus);
      ModItems.register(modEventBus);
      ModCreativeTabs.register(modEventBus);
      ModBlockEntities.register(modEventBus);
      ModEntities.register(modEventBus);
      ModSounds.register(modEventBus);
      BridgeLoads.init();
      TrainDerail.init();
      VehicleCrash.init();
      FuelSystem.init();
      context.registerConfig(Type.CLIENT, ModClientConfig.SPEC);
      context.registerConfig(Type.COMMON, ModCraneConfig.SPEC);
      modEventBus.addListener(this::commonSetup);
      modEventBus.addListener((FMLLoadCompleteEvent event) -> event.enqueueWork(TabOrder::moveToEnd));
      MinecraftForge.EVENT_BUS.register(this);
   }

   private void commonSetup(FMLCommonSetupEvent event) {
      ModMessages.register();
      LOGGER.info("Beautiful Decor loaded successfully for Minecraft 1.20.1!");
   }
}
