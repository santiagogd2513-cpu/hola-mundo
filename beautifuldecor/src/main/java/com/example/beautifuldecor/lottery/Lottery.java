package com.example.beautifuldecor.lottery;

import com.example.beautifuldecor.network.LotteryPacket;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.news.NewsEvents;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE
)
public final class Lottery {
   public static final int CLASSES = 8;
   public static final int PRICE_IRON = 4;
   private static final Random RANDOM = new Random();
   private static int tick;

   private Lottery() {
   }

   public static int tier(int number, int cls, int winNumber, int winClass) {
      if (number == winNumber) {
         return cls == winClass ? 1 : 2;
      } else {
         return number % 100 == winNumber % 100 ? 3 : 0;
      }
   }

   public static LotteryData.Ticket sell(ServerPlayer player) {
      LotteryData d = LotteryData.get(player.server);
      if (d.countFor(player.getUUID()) >= 20) {
         return null;
      } else {
         LotteryData.Ticket t = new LotteryData.Ticket(player.getUUID(), RANDOM.nextInt(1000), RANDOM.nextInt(8), d.draw);
         d.tickets.add(t);
         d.setDirty();
         return t;
      }
   }

   public static int ticksLeft(MinecraftServer server) {
      LotteryData d = LotteryData.get(server);
      return (int)Math.max(0L, d.nextDraw - server.overworld().getGameTime());
   }

   public static void broadcast(MinecraftServer server) {
      ModMessages.CHANNEL.send(PacketDistributor.ALL.noArg(), packet(server));
   }

   private static LotteryPacket packet(MinecraftServer server) {
      LotteryData d = LotteryData.get(server);
      return new LotteryPacket(d.draw, ticksLeft(server), d.lastNumber, d.lastClass);
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         tick++;
         if (tick % 20 == 0) {
            MinecraftServer server = event.getServer();
            LotteryData d = LotteryData.get(server);
            long now = server.overworld().getGameTime();
            if (d.nextDraw < 0L) {
               d.nextDraw = now + 24000L;
               d.setDirty();
            }

            if (now >= d.nextDraw) {
               runDraw(server, d, now);
            }

            if (tick % 600 == 0) {
               broadcast(server);
            }
         }
      }
   }

   private static void runDraw(MinecraftServer server, LotteryData d, long now) {
      int number = RANDOM.nextInt(1000);
      int cls = RANDOM.nextInt(8);
      d.lastNumber = number;
      d.lastClass = cls;
      List<LotteryData.Prize> won = new ArrayList<>();
      int best = 0;
      Iterator<LotteryData.Ticket> it = d.tickets.iterator();

      while (it.hasNext()) {
         LotteryData.Ticket t = it.next();
         if (t.draw() == d.draw) {
            int tier = tier(t.number(), t.cls(), number, cls);
            if (tier > 0) {
               won.add(new LotteryData.Prize(t.owner(), tier));
               best = best == 0 ? tier : Math.min(best, tier);
            }
         }

         if (t.draw() <= d.draw) {
            it.remove();
         }
      }

      NewsEvents.announce(
         server,
         Component.translatable(
            "news.lottery_result",
            new Object[]{
               d.draw,
               String.format("%03d", number),
               String.valueOf((char)(65 + cls)),
               best == 0 ? Component.translatable("news.lottery_nobody") : Component.translatable("news.lottery_tier." + best)
            }
         )
      );
      d.draw++;
      d.nextDraw = now + 24000L;

      for (LotteryData.Prize p : won) {
         ServerPlayer player = server.getPlayerList().getPlayer(p.owner());
         if (player != null && PrizeTruckDriver.dispatch(player, p.tier())) {
            player.sendSystemMessage(Component.translatable("message.beautifuldecor.lottery_won." + p.tier()));
         } else {
            d.pending.add(p);
         }
      }

      d.setDirty();
      broadcast(server);
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         MinecraftServer server = player.server;
         LotteryData d = LotteryData.get(server);
         ModMessages.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet(server));
         Iterator it = d.pending.iterator();

         while (it.hasNext()) {
            LotteryData.Prize p = (LotteryData.Prize)it.next();
            if (p.owner().equals(player.getUUID())) {
               it.remove();
               d.setDirty();
               if (!PrizeTruckDriver.dispatch(player, p.tier())) {
                  d.pending.add(p);
                  break;
               }

               player.sendSystemMessage(Component.translatable("message.beautifuldecor.lottery_won." + p.tier()));
            }
         }
      }
   }
}
