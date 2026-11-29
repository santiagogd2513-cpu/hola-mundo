package com.example.beautifuldecor.client;

import com.example.beautifuldecor.network.CameraListPacket;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CameraClientRegistry {
   private static final Map<Long, CameraClientRegistry.Entry> CAMERAS = new HashMap<>();

   private CameraClientRegistry() {
   }

   public static void onList(CameraListPacket packet) {
      if (packet.reset) {
         CAMERAS.clear();
      }

      for (CameraListPacket.Item it : packet.sets) {
         CAMERAS.put(it.pos(), new CameraClientRegistry.Entry(it.pos(), it.id(), it.name()));
      }

      for (long r : packet.removes) {
         CAMERAS.remove(r);
      }
   }

   public static CameraClientRegistry.Entry get(long pos) {
      return CAMERAS.get(pos);
   }

   public static int count() {
      return CAMERAS.size();
   }

   public static List<CameraClientRegistry.Entry> sorted() {
      List<CameraClientRegistry.Entry> list = new ArrayList<>(CAMERAS.values());
      list.sort(Comparator.comparingInt(CameraClientRegistry.Entry::id).thenComparingLong(CameraClientRegistry.Entry::pos));
      return list;
   }

   public static void reset() {
      CAMERAS.clear();
   }

   public record Entry(long pos, int id, String name) {
   }
}
