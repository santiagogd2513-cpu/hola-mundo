package com.example.beautifuldecor.lottery;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public class LotteryData extends SavedData {
   public static final long DRAW_TICKS = 24000L;
   public static final int MAX_TICKETS = 20;
   private static final String NAME = "beautifuldecor_lottery";
   public int draw = 1;
   public long nextDraw = -1L;
   public int lastNumber = -1;
   public int lastClass = -1;
   public final List<LotteryData.Ticket> tickets = new ArrayList<>();
   public final List<LotteryData.Prize> pending = new ArrayList<>();

   public static LotteryData get(MinecraftServer server) {
      return (LotteryData)server.overworld().getDataStorage().computeIfAbsent(LotteryData::load, LotteryData::new, "beautifuldecor_lottery");
   }

   public static LotteryData load(CompoundTag tag) {
      LotteryData d = new LotteryData();
      d.draw = Math.max(1, tag.getInt("draw"));
      d.nextDraw = tag.contains("next") ? tag.getLong("next") : -1L;
      d.lastNumber = tag.contains("lastNumber") ? tag.getInt("lastNumber") : -1;
      d.lastClass = tag.contains("lastClass") ? tag.getInt("lastClass") : -1;
      ListTag t = tag.getList("tickets", 10);

      for (int i = 0; i < t.size(); i++) {
         CompoundTag c = t.getCompound(i);
         if (c.hasUUID("o")) {
            d.tickets.add(new LotteryData.Ticket(c.getUUID("o"), c.getInt("n"), c.getInt("c"), c.getInt("d")));
         }
      }

      ListTag p = tag.getList("pending", 10);

      for (int ix = 0; ix < p.size(); ix++) {
         CompoundTag c = p.getCompound(ix);
         if (c.hasUUID("o")) {
            d.pending.add(new LotteryData.Prize(c.getUUID("o"), c.getInt("t")));
         }
      }

      return d;
   }

   public CompoundTag save(CompoundTag tag) {
      tag.putInt("draw", this.draw);
      tag.putLong("next", this.nextDraw);
      tag.putInt("lastNumber", this.lastNumber);
      tag.putInt("lastClass", this.lastClass);
      ListTag t = new ListTag();

      for (LotteryData.Ticket k : this.tickets) {
         CompoundTag c = new CompoundTag();
         c.putUUID("o", k.owner());
         c.putInt("n", k.number());
         c.putInt("c", k.cls());
         c.putInt("d", k.draw());
         t.add(c);
      }

      tag.put("tickets", t);
      ListTag p = new ListTag();

      for (LotteryData.Prize k : this.pending) {
         CompoundTag c = new CompoundTag();
         c.putUUID("o", k.owner());
         c.putInt("t", k.tier());
         p.add(c);
      }

      tag.put("pending", p);
      return tag;
   }

   public int countFor(UUID owner) {
      int n = 0;

      for (LotteryData.Ticket k : this.tickets) {
         if (k.owner().equals(owner) && k.draw() == this.draw) {
            n++;
         }
      }

      return n;
   }

   public record Prize(UUID owner, int tier) {
   }

   public record Ticket(UUID owner, int number, int cls, int draw) {
   }
}
