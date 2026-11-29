package com.example.beautifuldecor.news;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Component.Serializer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public class NewsData extends SavedData {
   public static final int MAX = 20;
   private static final String NAME = "beautifuldecor_news";
   private final List<Component> items = new ArrayList<>();

   public static NewsData get(MinecraftServer server) {
      return (NewsData)server.overworld().getDataStorage().computeIfAbsent(NewsData::load, NewsData::new, "beautifuldecor_news");
   }

   public static NewsData load(CompoundTag tag) {
      NewsData d = new NewsData();
      ListTag list = tag.getList("items", 8);

      for (int i = 0; i < list.size(); i++) {
         try {
            Component c = Serializer.fromJson(list.getString(i));
            if (c != null) {
               d.items.add(c);
            }
         } catch (RuntimeException ignored) {
         }
      }

      return d;
   }

   public CompoundTag save(CompoundTag tag) {
      ListTag list = new ListTag();

      for (Component c : this.items) {
         list.add(StringTag.valueOf(Serializer.toJson(c)));
      }

      tag.put("items", list);
      return tag;
   }

   public void add(Component text) {
      this.items.add(text);

      while (this.items.size() > 20) {
         this.items.remove(0);
      }

      this.setDirty();
   }

   public List<Component> latest(int n) {
      int from = Math.max(0, this.items.size() - n);
      return new ArrayList<>(this.items.subList(from, this.items.size()));
   }
}
