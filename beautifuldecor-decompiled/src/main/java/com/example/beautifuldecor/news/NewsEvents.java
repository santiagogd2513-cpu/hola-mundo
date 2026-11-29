package com.example.beautifuldecor.news;

import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.NewsPacket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE
)
public final class NewsEvents {
   private static final int BUILD_BLOCKS = 100;
   private static final long BUILD_WINDOW = 12000L;
   private static final long BUILD_COOLDOWN = 36000L;
   private static final long FIRE_COOLDOWN = 6000L;
   private static final String SEEN = "beautifuldecor_news_seen";
   private static final Map<Long, long[]> BUILD = new HashMap<>();
   private static final Map<Long, Long> FIRE_ANNOUNCED = new HashMap<>();
   private static final List<NewsEvents.Pending> PENDING = new ArrayList<>();
   private static int tick;

   private NewsEvents() {
   }

   public static void announce(MinecraftServer server, Component text) {
      NewsData.get(server).add(text);
      broadcast(server);
   }

   public static void broadcast(MinecraftServer server) {
      NewsPacket packet = build(server);
      ModMessages.CHANNEL.send(PacketDistributor.ALL.noArg(), packet);
   }

   public static void sendTo(ServerPlayer player) {
      ModMessages.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), build(player.f_8924_));
   }

   private static NewsPacket build(MinecraftServer server) {
      ServerLevel overworld = server.m_129783_();
      int rainTime = overworld.m_6106_() instanceof ServerLevelData data ? data.m_6531_() : -1;
      return new NewsPacket(overworld.m_46471_(), overworld.m_46470_(), rainTime, NewsData.get(server).latest(8));
   }

   @SubscribeEvent
   public static void onPlace(EntityPlaceEvent event) {
      if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof ServerPlayer player) {
         long var9 = level.m_46467_();
         long key = ChunkPos.m_151388_(event.getPos());
         long[] state = BUILD.computeIfAbsent(key, k -> new long[]{0L, var9, -36000L});
         if (var9 - state[1] > 12000L) {
            state[0] = 0L;
            state[1] = var9;
         }

         state[0]++;
         if (state[0] >= 100L && var9 - state[2] > 36000L) {
            state[0] = 0L;
            state[2] = var9;
            announce(
               level.m_7654_(),
               Component.m_237110_("news.construction", new Object[]{player.m_5446_(), event.getPos().m_123341_(), event.getPos().m_123343_()})
            );
         }

         if (BUILD.size() > 4096) {
            BUILD.clear();
         }
      }
   }

   @SubscribeEvent
   public static void onInteract(RightClickBlock event) {
      if (!event.getLevel().m_5776_() && event.getLevel() instanceof ServerLevel level) {
         if ((event.getItemStack().m_150930_(Items.f_42409_) || event.getItemStack().m_150930_(Items.f_42613_)) && PENDING.size() < 64) {
            PENDING.add(new NewsEvents.Pending(level.m_46472_(), event.getPos(), level.m_46467_() + 100L));
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         CompoundTag persisted = player.getPersistentData().m_128469_("PlayerPersisted");
         boolean first = !persisted.m_128471_("beautifuldecor_news_seen");
         persisted.m_128379_("beautifuldecor_news_seen", true);
         player.getPersistentData().m_128365_("PlayerPersisted", persisted);
         announce(player.f_8924_, Component.m_237110_(first ? "news.new_player" : "news.back", new Object[]{player.m_5446_()}));
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         tick++;
         MinecraftServer server = event.getServer();
         if (tick % 20 == 0 && !PENDING.isEmpty()) {
            Iterator<NewsEvents.Pending> it = PENDING.iterator();

            while (it.hasNext()) {
               NewsEvents.Pending p = it.next();
               ServerLevel level = server.m_129880_(p.dim());
               if (level == null) {
                  it.remove();
               } else if (level.m_46467_() >= p.due()) {
                  it.remove();
                  checkWildfire(server, level, p.pos());
               }
            }
         }

         if (tick % 1200 == 0) {
            broadcast(server);
         }
      }
   }

   private static void checkWildfire(MinecraftServer server, ServerLevel level, BlockPos center) {
      int fire = 0;
      int wood = 0;

      for (BlockPos p : BlockPos.m_121940_(center.m_7918_(-10, -5, -10), center.m_7918_(10, 12, 10))) {
         BlockState s = level.m_8055_(p);
         if (s.m_60734_() instanceof BaseFireBlock) {
            fire++;
         } else if (s.m_204336_(BlockTags.f_13035_) || s.m_204336_(BlockTags.f_13106_)) {
            wood++;
         }
      }

      if (fire >= 5 && wood >= 12) {
         long key = ChunkPos.m_151388_(center);
         long now = level.m_46467_();
         Long last = FIRE_ANNOUNCED.get(key);
         if (last == null || now - last >= 6000L) {
            FIRE_ANNOUNCED.put(key, now);
            announce(server, Component.m_237110_("news.wildfire", new Object[]{center.m_123341_(), center.m_123343_()}));
         }
      }
   }

   private record Pending(ResourceKey<Level> dim, BlockPos pos, long due) {
   }
}
