package com.example.beautifuldecor.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class PlanNames {
   private static Map<String, String> names;

   private PlanNames() {
   }

   private static void load(Map<String, String> into, String path) {
      try {
         Optional<Resource> res = Minecraft.m_91087_().m_91098_().m_213713_(ResourceLocation.fromNamespaceAndPath("beautifuldecor", path));
         if (res.isEmpty()) {
            return;
         }

         try (InputStreamReader in = new InputStreamReader(res.get().m_215507_(), StandardCharsets.UTF_8)) {
            JsonObject o = JsonParser.parseReader(in).getAsJsonObject();

            for (Entry<String, JsonElement> e : o.entrySet()) {
               if (e.getKey().startsWith("block.")) {
                  into.put(e.getKey(), e.getValue().getAsString());
               }
            }
         }
      } catch (Exception var9) {
      }
   }

   public static void reload() {
      names = null;
   }

   public static String text(Block b) {
      if (b == Blocks.f_50016_) {
         return Component.m_237115_("gui.beautifuldecor.plan.air").getString();
      } else {
         if (names == null) {
            Map<String, String> m = new HashMap<>();
            load(m, "lang/mc_blocks_es.json");
            load(m, "lang/es_es.json");
            names = m;
         }

         String s = names.get(b.m_7705_());
         return s != null ? s : b.m_49954_().getString();
      }
   }

   public static Component name(Block b) {
      return Component.m_237113_(text(b));
   }
}
