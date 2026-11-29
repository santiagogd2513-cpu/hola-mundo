package com.example.beautifuldecor.weather;

import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "beautifuldecor"
)
public final class WeatherFrontTicker {
   private WeatherFrontTicker() {
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END && !event.side.isClient() && event.level instanceof ServerLevel level && level.getGameTime() % 10L == 0L) {
         Map<ResourceKey<Level>, WeatherState> states = WeatherState.serverStates();
         WeatherState state = states.get(level.dimension());
         if (state != null && state.frontDue(level)) {
            WeatherCommands.resolveFront(level);
         }

         WeatherCommands.maybeStartNaturalHail(level);
      }
   }
}
