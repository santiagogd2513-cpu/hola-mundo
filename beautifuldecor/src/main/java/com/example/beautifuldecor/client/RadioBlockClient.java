package com.example.beautifuldecor.client;

import com.example.beautifuldecor.block.RadioTableBlock;
import com.example.beautifuldecor.block.entity.RadioSpeakerBlockEntity;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.RadioBlockPacket;
import com.example.beautifuldecor.network.RadioStatePacket;
import com.example.beautifuldecor.radio.RadioEntry;
import com.example.beautifuldecor.radio.RadioPicker;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public final class RadioBlockClient {
   private static final long RETRY_MS = 15000L;
   private static final double HEAR = 34.0;
   private static final Map<Long, RadioEntry> STATES = new HashMap<>();
   private static final Map<Long, RadioBlockClient.Playing> PLAYING = new HashMap<>();

   private RadioBlockClient() {
   }

   public static void onState(RadioStatePacket packet) {
      if (packet.full) {
         STATES.clear();
      }

      for (RadioStatePacket.Item it : packet.sets) {
         STATES.put(it.pos(), new RadioEntry(it.url(), it.name(), it.on(), it.volume()));
      }

      for (long r : packet.removes) {
         STATES.remove(r);
      }
   }

   public static RadioEntry stateOf(BlockPos pos) {
      RadioEntry e = STATES.get(pos.asLong());
      return e == null ? new RadioEntry() : e;
   }

   public static HsAudioPlayer playerFor(BlockPos pos) {
      RadioBlockClient.Playing p = PLAYING.get(pos.asLong());
      return p == null ? null : p.player;
   }

   public static void tick(Minecraft minecraft) {
      try {
         tickInner(minecraft);
      } catch (Throwable ignored) {
         reset();
      }
   }

   private static void tickInner(Minecraft minecraft) {
      LocalPlayer me = minecraft.player;
      ClientLevel level = minecraft.level;
      if (me != null && level != null) {
         Map<Long, List<Vec3>> groups = new HashMap<>();

         for (Entry<Long, RadioEntry> e : STATES.entrySet()) {
            if (e.getValue().playing()) {
               BlockPos p = BlockPos.of(e.getKey());
               if (level.isLoaded(p) && level.getBlockState(p).getBlock() instanceof RadioTableBlock) {
                  groups.computeIfAbsent(e.getKey(), k -> new ArrayList<>()).add(Vec3.atCenterOf(p));
               }
            }
         }

         for (RadioSpeakerBlockEntity be : RadioSpeakerBlockEntity.CLIENT) {
            BlockPos radio = be.getRadio();
            if (radio != null && !be.isRemoved()) {
               RadioEntry st = STATES.get(radio.asLong());
               if (st != null && st.playing()) {
                  groups.computeIfAbsent(radio.asLong(), k -> new ArrayList<>()).add(Vec3.atCenterOf(be.getBlockPos()));
               }
            }
         }

         List<Long> keys = new ArrayList<>();
         Map<Long, Vec3> nearest = new HashMap<>();
         List<RadioPicker.Candidate> candidates = new ArrayList<>();
         Vec3 eye = me.position();

         for (Entry<Long, List<Vec3>> g : groups.entrySet()) {
            Vec3 best = null;
            double bestD = 1.7976931348623157E308;

            for (Vec3 v : g.getValue()) {
               double d = v.distanceTo(eye);
               if (d < bestD) {
                  bestD = d;
                  best = v;
               }
            }

            if (best != null && bestD <= 34.0) {
               candidates.add(new RadioPicker.Candidate(keys.size(), bestD, false));
               keys.add(g.getKey());
               nearest.put(g.getKey(), best);
            }
         }

         List<Long> chosen = new ArrayList<>();

         for (int idx : RadioPicker.pick(candidates, 3)) {
            chosen.add(keys.get(idx));
         }

         Iterator<Entry<Long, RadioBlockClient.Playing>> it = PLAYING.entrySet().iterator();

         while (it.hasNext()) {
            Entry<Long, RadioBlockClient.Playing> ex = it.next();
            if (!chosen.contains(ex.getKey())) {
               ex.getValue().player.stop();
               it.remove();
            }
         }

         long now = System.currentTimeMillis();

         for (long key : chosen) {
            RadioEntry st = STATES.get(key);
            RadioBlockClient.Playing p = PLAYING.computeIfAbsent(key, k -> new RadioBlockClient.Playing());
            p.where = nearest.get(key);
            int state = p.player.state();
            boolean changed = !st.url().equals(p.url);
            boolean failedRetry = state == 4 && now >= p.retryAt;
            boolean stopped = state == 0 && !changed;
            if (changed || failedRetry || stopped) {
               p.url = st.url();
               p.retryAt = now + 15000L;
               p.player.playFollowing(st.url(), st.name(), () -> p.where, () -> {
                  RadioEntry cur = STATES.get(key);
                  return cur != null && cur.playing();
               }, level.dimension());
            }

            p.player.setVolume(st.volume() / 100.0F);
         }

         for (RadioBlockClient.Playing p : PLAYING.values()) {
            p.player.tick(minecraft);
         }
      } else {
         reset();
      }
   }

   public static void reset() {
      for (RadioBlockClient.Playing p : PLAYING.values()) {
         try {
            p.player.stop();
         } catch (Throwable ignored) {
         }
      }

      PLAYING.clear();
      STATES.clear();
   }

   private static final class Playing {
      final HsAudioPlayer player = HsAudioPlayer.create();
      String url;
      long retryAt;
      volatile Vec3 where;

      private Playing() {
         this.player.setRange(6.0, 30.0);
         this.url = "";
      }
   }

   public static final class TableSource implements RadioSource {
      private final BlockPos pos;

      public TableSource(BlockPos pos) {
         this.pos = pos.immutable();
      }

      @Override
      public Component label() {
         return Component.translatable("block.beautifuldecor.radio_table");
      }

      @Override
      public boolean valid(LocalPlayer player) {
         return player.level().getBlockState(this.pos).getBlock() instanceof RadioTableBlock && player.distanceToSqr(Vec3.atCenterOf(this.pos)) <= 64.0;
      }

      @Override
      public boolean isOn() {
         return RadioBlockClient.stateOf(this.pos).on();
      }

      @Override
      public String url() {
         return RadioBlockClient.stateOf(this.pos).url();
      }

      @Override
      public String stationName() {
         return RadioBlockClient.stateOf(this.pos).name();
      }

      @Override
      public int volume() {
         return RadioBlockClient.stateOf(this.pos).volume();
      }

      @Override
      public boolean shouldPlay() {
         return RadioBlockClient.stateOf(this.pos).playing();
      }

      @Override
      public HsAudioPlayer player() {
         return RadioBlockClient.playerFor(this.pos);
      }

      @Override
      public void select(String url, String name) {
         ModMessages.sendToServer(RadioBlockPacket.select(this.pos, url, name));
      }

      @Override
      public void power(boolean on) {
         ModMessages.sendToServer(RadioBlockPacket.power(this.pos, on));
      }

      @Override
      public void setVolume(int volume) {
         ModMessages.sendToServer(RadioBlockPacket.volume(this.pos, volume));
      }
   }
}
