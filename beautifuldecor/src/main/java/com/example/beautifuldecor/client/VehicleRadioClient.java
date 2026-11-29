package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.VehicleEntity;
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
import net.minecraft.world.entity.Entity;

public final class VehicleRadioClient {
   private static final long RETRY_MS = 15000L;
   private static final Map<Integer, VehicleRadioClient.Playing> PLAYING = new HashMap<>();

   private VehicleRadioClient() {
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
         Entity ridden = me.getVehicle();
         List<RadioPicker.Candidate> candidates = new ArrayList<>();
         Map<Integer, VehicleEntity> byId = new HashMap<>();

         for (VehicleEntity v : level.getEntitiesOfClass(VehicleEntity.class, me.getBoundingBox().inflate(40.0))) {
            if (v.radioShouldPlay()) {
               candidates.add(new RadioPicker.Candidate(v.getId(), v.distanceTo(me), v == ridden));
               byId.put(v.getId(), v);
            }
         }

         List<Integer> chosen = RadioPicker.pick(candidates, 3);
         Iterator<Entry<Integer, VehicleRadioClient.Playing>> it = PLAYING.entrySet().iterator();

         while (it.hasNext()) {
            Entry<Integer, VehicleRadioClient.Playing> e = it.next();
            if (!chosen.contains(e.getKey())) {
               e.getValue().player.stop();
               it.remove();
            }
         }

         long now = System.currentTimeMillis();

         for (int id : chosen) {
            VehicleEntity vx = byId.get(id);
            VehicleRadioClient.Playing p = PLAYING.computeIfAbsent(id, k -> new VehicleRadioClient.Playing());
            String url = vx.getRadioUrl();
            int state = p.player.state();
            boolean changed = !url.equals(p.url);
            boolean failedRetry = state == 4 && now >= p.retryAt;
            boolean stopped = state == 0 && !changed;
            if (changed || failedRetry || stopped) {
               p.url = url;
               p.retryAt = now + 15000L;
               p.player.playFollowing(url, vx.getRadioName(), () -> vx.isRemoved() ? null : vx.position(), vx::radioShouldPlay, level.dimension());
            }

            p.player.setVolume(vx.getRadioVolume() / 100.0F);
         }

         for (VehicleRadioClient.Playing p : PLAYING.values()) {
            p.player.tick(minecraft);
         }
      } else {
         reset();
      }
   }

   public static HsAudioPlayer playerFor(Entity vehicle) {
      VehicleRadioClient.Playing p = PLAYING.get(vehicle.getId());
      return p == null ? null : p.player;
   }

   public static void reset() {
      for (VehicleRadioClient.Playing p : PLAYING.values()) {
         try {
            p.player.stop();
         } catch (Throwable ignored) {
         }
      }

      PLAYING.clear();
   }

   private static final class Playing {
      final HsAudioPlayer player = HsAudioPlayer.create();
      String url;
      long retryAt;

      private Playing() {
         this.player.setRange(8.0, 36.0);
         this.url = "";
      }
   }
}
