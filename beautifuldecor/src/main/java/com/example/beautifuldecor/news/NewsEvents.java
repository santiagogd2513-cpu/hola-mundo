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
      ModMessages.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), build(player.server));
   }

   private static NewsPacket build(MinecraftServer server) {
      ServerLevel overworld = server.overworld();
      int rainTime = overworld.getLevelData() instanceof ServerLevelData data ? data.getRainTime() : -1;
      return new NewsPacket(overworld.isRaining(), overworld.isThundering(), rainTime, NewsData.get(server).latest(8));
   }

   @SubscribeEvent
   public static void onPlace(EntityPlaceEvent event) {
      if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof ServerPlayer player) {
         long var9 = level.getGameTime();
         long key = ChunkPos.asLong(event.getPos());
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
               level.getServer(),
               Component.translatable("news.construction", new Object[]{player.getDisplayName(), event.getPos().getX(), event.getPos().getZ()})
            );
         }

         if (BUILD.size() > 4096) {
            BUILD.clear();
         }
      }
   }

   @SubscribeEvent
   public static void onInteract(RightClickBlock event) {
      if (!event.getLevel().isClientSide() && event.getLevel() instanceof ServerLevel level) {
         if ((event.getItemStack().is(Items.FLINT_AND_STEEL) || event.getItemStack().is(Items.FIRE_CHARGE)) && PENDING.size() < 64) {
            PENDING.add(new NewsEvents.Pending(level.dimension(), event.getPos(), level.getGameTime() + 100L));
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         CompoundTag persisted = player.getPersistentData().getCompound("PlayerPersisted");
         boolean first = !persisted.getBoolean("beautifuldecor_news_seen");
         persisted.putBoolean("beautifuldecor_news_seen", true);
         player.getPersistentData().put("PlayerPersisted", persisted);
         announce(player.server, Component.translatable(first ? "news.new_player" : "news.back", new Object[]{player.getDisplayName()}));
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
               ServerLevel level = server.getLevel(p.dim());
               if (level == null) {
                  it.remove();
               } else if (level.getGameTime() >= p.due()) {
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

      for (BlockPos p : BlockPos.betweenClosed(center.offset(-10, -5, -10), center.offset(10, 12, 10))) {
         BlockState s = level.getBlockState(p);
         if (s.getBlock() instanceof BaseFireBlock) {
            fire++;
         } else if (s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS)) {
            wood++;
         }
      }

      if (fire >= 5 && wood >= 12) {
         long key = ChunkPos.asLong(center);
         long now = level.getGameTime();
         Long last = FIRE_ANNOUNCED.get(key);
         if (last == null || now - last >= 6000L) {
            FIRE_ANNOUNCED.put(key, now);
            announce(server, Component.translatable("news.wildfire", new Object[]{center.getX(), center.getZ()}));
         }
      }
   }

   private record Pending(ResourceKey<Level> dim, BlockPos pos, long due) {
   }
}
