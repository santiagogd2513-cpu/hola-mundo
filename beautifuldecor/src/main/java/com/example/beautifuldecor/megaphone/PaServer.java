package com.example.beautifuldecor.megaphone;

import com.example.beautifuldecor.block.MicrophoneBlock;
import com.example.beautifuldecor.block.PaSpeakerBlock;
import com.example.beautifuldecor.block.entity.MicrophoneBlockEntity;
import com.example.beautifuldecor.block.entity.PaSpeakerBlockEntity;
import com.example.beautifuldecor.network.MicStatePacket;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.SpeakerAudioPacket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE
)
public final class PaServer {
   public static final double TALK_RANGE = 12.0;
   public static final double KEEP_RANGE = 16.0;
   public static final int LINK_RADIUS = 12;
   private static final int MAX_PACKETS_PER_SECOND = 60;
   private static final long SILENCE_TIMEOUT_TICKS = 100L;
   private static final long WINDOW_TICKS = 20L;
   private static final Map<UUID, PaServer.Talk> TALKS = new HashMap<>();

   private PaServer() {
   }

   public static void handleControl(ServerPlayer player, BlockPos pos, byte action) {
      if (player.level() instanceof ServerLevel level) {
         if (!(level.isLoaded(pos) && level.getBlockEntity(pos) instanceof MicrophoneBlockEntity mic)) {
            sendState(player, pos, null, "message.beautifuldecor.pa.mic_missing", 0);
         } else if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 144.0) {
            sendState(player, pos, mic, "message.beautifuldecor.pa.too_far", 0);
         } else {
            switch (action) {
               case 0:
                  startTalk(player, level, pos, mic);
                  break;
               case 1:
                  stopTalkOf(level.getServer(), player.getUUID(), pos, false);
                  sendState(player, pos, mic, "", 0);
                  break;
               case 2:
                  int added = linkNearby(level, pos, mic);
                  String message = added < 0
                     ? "message.beautifuldecor.pa.mic_full_short"
                     : (added == 0 ? "message.beautifuldecor.pa.none_nearby" : "message.beautifuldecor.pa.linked_n");
                  sendState(player, pos, mic, message, Math.max(added, 0));
                  break;
               case 3:
                  unlinkAll(level, pos, mic);
                  sendState(player, pos, mic, "message.beautifuldecor.pa.unlinked_all", 0);
                  break;
               case 4:
                  sendState(player, pos, mic, "", 0);
            }
         }
      }
   }

   private static void startTalk(ServerPlayer player, ServerLevel level, BlockPos pos, MicrophoneBlockEntity mic) {
      UUID current = mic.getTalker();
      if (current != null && !current.equals(player.getUUID())) {
         ServerPlayer other = level.getServer().getPlayerList().getPlayer(current);
         if (other != null && TALKS.containsKey(current)) {
            sendState(player, pos, mic, "message.beautifuldecor.pa.busy", 0);
            return;
         }
      }

      PaServer.Talk previous = TALKS.get(player.getUUID());
      if (previous != null && !previous.mic.equals(pos)) {
         stopTalkOf(level.getServer(), player.getUUID(), previous.mic, false);
      }

      long now = level.getGameTime();
      TALKS.put(player.getUUID(), new PaServer.Talk(player.getUUID(), level.dimension(), pos.immutable(), now));
      mic.setTalker(player.getUUID());
      setTalkingLight(level, pos, true);
      sendState(player, pos, mic, mic.getSpeakerCount() == 0 ? "message.beautifuldecor.pa.no_speakers" : "", 0);
   }

   private static void stopTalkOf(MinecraftServer server, UUID player, BlockPos expectedMic, boolean notify) {
      PaServer.Talk talk = TALKS.get(player);
      if (talk != null && (expectedMic == null || talk.mic.equals(expectedMic))) {
         TALKS.remove(player);
         ServerLevel level = server.getLevel(talk.dimension);
         if (level != null && level.isLoaded(talk.mic) && level.getBlockEntity(talk.mic) instanceof MicrophoneBlockEntity mic) {
            if (player.equals(mic.getTalker())) {
               mic.setTalker(null);
            }

            setTalkingLight(level, talk.mic, false);
         }

         ServerPlayer p = server.getPlayerList().getPlayer(player);
         if (notify && p != null) {
            ModMessages.sendToPlayer(p, new MicStatePacket(talk.mic, 0, 16, "", false, "message.beautifuldecor.pa.cut", 0));
         }
      }
   }

   private static void setTalkingLight(ServerLevel level, BlockPos pos, boolean talking) {
      BlockState state = level.getBlockState(pos);
      if (state.getBlock() instanceof MicrophoneBlock && (Boolean)state.getValue(MicrophoneBlock.TALKING) != talking) {
         level.setBlock(pos, MicrophoneBlockEntity.withTalking(state, talking), 3);
      }
   }

   private static int linkNearby(ServerLevel level, BlockPos micPos, MicrophoneBlockEntity mic) {
      int added = 0;
      boolean full = false;
      MutableBlockPos cursor = new MutableBlockPos();

      for (int dx = -12; dx <= 12 && !full; dx++) {
         for (int dz = -12; dz <= 12 && !full; dz++) {
            for (int dy = -12; dy <= 12; dy++) {
               cursor.set(micPos.getX() + dx, micPos.getY() + dy, micPos.getZ() + dz);
               if (level.isLoaded(cursor)
                  && level.getBlockState(cursor).getBlock() instanceof PaSpeakerBlock
                  && level.getBlockEntity(cursor) instanceof PaSpeakerBlockEntity speaker) {
                  BlockPos other = speaker.getMicrophone();
                  boolean mine = micPos.equals(other);
                  if ((other == null || mine || !level.isLoaded(other) || !(level.getBlockState(other).getBlock() instanceof MicrophoneBlock))
                     && (!mine || !mic.getSpeakers().contains(cursor))) {
                     if (!mic.addSpeaker(cursor)) {
                        full = true;
                        break;
                     }

                     speaker.setMicrophone(micPos);
                     added++;
                  }
               }
            }
         }
      }

      return added == 0 && full ? -1 : added;
   }

   private static void unlinkAll(ServerLevel level, BlockPos micPos, MicrophoneBlockEntity mic) {
      for (BlockPos pos : new ArrayList<>(mic.getSpeakers())) {
         if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof PaSpeakerBlockEntity speaker && micPos.equals(speaker.getMicrophone())) {
            speaker.setMicrophone(null);
         }
      }

      mic.clearSpeakers();
   }

   private static void sendState(ServerPlayer player, BlockPos pos, MicrophoneBlockEntity mic, String message, int arg) {
      String talker = "";
      boolean you = false;
      if (mic != null && mic.getTalker() != null) {
         you = mic.getTalker().equals(player.getUUID()) && TALKS.containsKey(player.getUUID());
         ServerPlayer p = player.getServer() == null ? null : player.getServer().getPlayerList().getPlayer(mic.getTalker());
         talker = p == null ? "" : p.getGameProfile().getName();
      }

      ModMessages.sendToPlayer(player, new MicStatePacket(pos, mic == null ? 0 : mic.getSpeakerCount(), 16, talker, you, message, arg));
   }

   public static void handleAudio(ServerPlayer player, BlockPos pos, byte[] data) {
      PaServer.Talk talk = TALKS.get(player.getUUID());
      if (talk != null && talk.mic.equals(pos) && player.level() instanceof ServerLevel level && level.dimension().equals(talk.dimension)) {
         if (data.length >= 5 && data.length <= 1024) {
            long now = level.getGameTime();
            if (now - talk.windowStart >= 20L) {
               talk.windowStart = now;
               talk.windowCount = 0;
            }

            if (++talk.windowCount <= 60) {
               if (!(player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 256.0)) {
                  if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof MicrophoneBlockEntity mic) {
                     talk.lastAudio = now;
                     List<BlockPos> speakers = mic.getSpeakers();
                     if (!speakers.isEmpty()) {
                        double range = 2304.0;

                        for (ServerPlayer listener : level.players()) {
                           long[] near = new long[speakers.size()];
                           int count = 0;

                           for (BlockPos speaker : speakers) {
                              if (listener.distanceToSqr(speaker.getX() + 0.5, speaker.getY() + 0.5, speaker.getZ() + 0.5) <= range) {
                                 near[count++] = speaker.asLong();
                              }
                           }

                           if (count > 0) {
                              long[] trimmed = new long[count];
                              System.arraycopy(near, 0, trimmed, 0, count);
                              ModMessages.sendToPlayer(listener, new SpeakerAudioPacket(pos, trimmed, data));
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static void tickMicrophone(Level level, BlockPos pos, BlockState state, MicrophoneBlockEntity mic) {
      if (level instanceof ServerLevel serverLevel) {
         if (serverLevel.getGameTime() % 200L == 0L) {
            mic.dropMissingSpeakers(serverLevel);
         }

         UUID talker = mic.getTalker();
         if (talker == null) {
            if (state.hasProperty(MicrophoneBlock.TALKING) && (Boolean)state.getValue(MicrophoneBlock.TALKING)) {
               setTalkingLight(serverLevel, pos, false);
            }
         } else {
            PaServer.Talk talk = TALKS.get(talker);
            ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(talker);
            boolean ok = talk != null
               && talk.mic.equals(pos)
               && player != null
               && player.isAlive()
               && player.level() == serverLevel
               && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 256.0
               && serverLevel.getGameTime() - talk.lastAudio <= 100L;
            if (!ok) {
               if (talk != null && talk.mic.equals(pos)) {
                  stopTalkOf(serverLevel.getServer(), talker, pos, true);
               } else {
                  mic.setTalker(null);
                  setTalkingLight(serverLevel, pos, false);
               }
            }
         }
      }
   }

   public static void microphoneRemoved(Level level, BlockPos pos, MicrophoneBlockEntity mic) {
      UUID talker = mic.getTalker();
      if (talker != null && level.getServer() != null) {
         stopTalkOf(level.getServer(), talker, pos, true);
      }

      mic.setTalker(null);
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer player && player.getServer() != null) {
         stopTalkOf(player.getServer(), player.getUUID(), null, false);
      }
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      TALKS.clear();
   }

   private static final class Talk {
      final UUID player;
      final ResourceKey<Level> dimension;
      final BlockPos mic;
      long lastAudio;
      long windowStart;
      int windowCount;

      Talk(UUID player, ResourceKey<Level> dimension, BlockPos mic, long now) {
         this.player = player;
         this.dimension = dimension;
         this.mic = mic;
         this.lastAudio = now;
         this.windowStart = now;
      }
   }
}
