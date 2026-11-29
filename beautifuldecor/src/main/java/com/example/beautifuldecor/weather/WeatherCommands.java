package com.example.beautifuldecor.weather;

import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.WeatherPacket;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import java.util.Random;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "beautifuldecor"
)
public final class WeatherCommands {
   private static final List<String> TIPOS = List.of("despejado", "lluvia", "tormenta", "nublado", "granizo1", "granizo2", "granizo3");
   private static final Random RANDOM = new Random();

   private WeatherCommands() {
   }

   @SubscribeEvent
   public static void onRegister(RegisterCommandsEvent event) {
      CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("bdclima").requires(src -> src.hasPermission(2)))
            .then(
               Commands.argument("tipo", StringArgumentType.word())
                  .suggests((ctx, b) -> SharedSuggestionProvider.suggest(TIPOS, b))
                  .executes(ctx -> set((CommandSourceStack)ctx.getSource(), StringArgumentType.getString(ctx, "tipo")))
            )
      );
   }

   private static int set(CommandSourceStack src, String tipo) {
      ServerLevel level = src.getLevel();
      WeatherState state = WeatherState.server(level);
      switch (tipo) {
         case "despejado":
            state.clearFront();
            level.setWeatherParameters(6000, 0, false, false);
            WeatherState.setServer(level, false, 0);
            broadcast(level, false, 0);
            HailTicker.clearHailSnow(level);
            break;
         case "nublado":
            state.clearFront();
            level.setWeatherParameters(6000, 0, false, false);
            WeatherState.setServer(level, true, 0);
            broadcast(level, true, 0);
            HailTicker.clearHailSnow(level);
            break;
         case "lluvia":
            startFront(level, state, false, 0);
            break;
         case "tormenta":
            startFront(level, state, true, 0);
            break;
         case "granizo1":
            startFront(level, state, false, 1);
            break;
         case "granizo2":
            startFront(level, state, false, 2);
            break;
         case "granizo3":
            startFront(level, state, true, 3);
            break;
         default:
            src.sendFailure(Component.translatable("bd.weather.unknown"));
            return 0;
      }

      return 1;
   }

   private static void startFront(ServerLevel level, WeatherState state, boolean thunder, int hail) {
      float windDeg = RANDOM.nextFloat() * 360.0F;
      long duration = hail != 3 && !thunder ? 340L : 500L;
      state.setPending(thunder, hail);
      state.startFront(level, windDeg, duration);
      broadcastFront(level, windDeg, duration);
   }

   public static void broadcast(ServerLevel level, boolean cloudy, int hail) {
      WeatherState state = WeatherState.server(level);
      float windDeg = state.windDeg();
      long remaining = state.frontActive(level) ? state.frontEndsAtTick() - level.getGameTime() : -1L;
      WeatherPacket packet = new WeatherPacket(cloudy, hail, windDeg, remaining, state.frontTotalTicks());

      for (ServerPlayer p : level.players()) {
         ModMessages.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), packet);
      }
   }

   private static void broadcastFront(ServerLevel level, float windDeg, long duration) {
      WeatherState state = WeatherState.server(level);
      WeatherPacket packet = new WeatherPacket(state.cloudy(), state.hailLevel(), windDeg, duration, duration);

      for (ServerPlayer p : level.players()) {
         ModMessages.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), packet);
      }
   }

   public static void resolveFront(ServerLevel level) {
      WeatherState state = WeatherState.server(level);
      level.setWeatherParameters(0, 12000, true, state.pendingThunder());
      state.clearFront();
      WeatherState.setServer(level, false, state.pendingHail());
      broadcast(level, false, state.pendingHail());
   }

   public static void maybeStartNaturalHail(ServerLevel level) {
      WeatherState state = WeatherState.server(level);
      if (!level.isRaining()) {
         state.setNaturalHailRolled(false);
         if (state.hailLevel() != 0) {
            WeatherState.setServer(level, state.cloudy(), 0);
            broadcast(level, state.cloudy(), 0);
            HailTicker.clearHailSnow(level);
         }
      } else if (!state.naturalHailRolled() && !state.frontActive(level) && state.hailLevel() == 0 && state.pendingHail() == 0) {
         state.setNaturalHailRolled(true);
         if (!(RANDOM.nextFloat() >= 0.4F)) {
            int hail = rollNaturalHailType();
            boolean thunder = level.isThundering() || hail == 3;
            startFront(level, state, thunder, hail);
         }
      }
   }

   private static int rollNaturalHailType() {
      float r = RANDOM.nextFloat();
      if (r < 0.5F) {
         return 1;
      } else {
         return r < 0.85F ? 2 : 3;
      }
   }

   public static void syncTo(ServerPlayer player) {
      ServerLevel level = (ServerLevel)player.level();
      WeatherState s = WeatherState.server(level);
      long remaining = s.frontActive(level) ? s.frontEndsAtTick() - level.getGameTime() : -1L;
      ModMessages.CHANNEL
         .send(PacketDistributor.PLAYER.with(() -> player), new WeatherPacket(s.cloudy(), s.hailLevel(), s.windDeg(), remaining, s.frontTotalTicks()));
   }
}
