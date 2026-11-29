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
      return (LotteryData)server.m_129783_().m_8895_().m_164861_(LotteryData::load, LotteryData::new, "beautifuldecor_lottery");
   }

   public static LotteryData load(CompoundTag tag) {
      LotteryData d = new LotteryData();
      d.draw = Math.max(1, tag.m_128451_("draw"));
      d.nextDraw = tag.m_128441_("next") ? tag.m_128454_("next") : -1L;
      d.lastNumber = tag.m_128441_("lastNumber") ? tag.m_128451_("lastNumber") : -1;
      d.lastClass = tag.m_128441_("lastClass") ? tag.m_128451_("lastClass") : -1;
      ListTag t = tag.m_128437_("tickets", 10);

      for (int i = 0; i < t.size(); i++) {
         CompoundTag c = t.m_128728_(i);
         if (c.m_128403_("o")) {
            d.tickets.add(new LotteryData.Ticket(c.m_128342_("o"), c.m_128451_("n"), c.m_128451_("c"), c.m_128451_("d")));
         }
      }

      ListTag p = tag.m_128437_("pending", 10);

      for (int ix = 0; ix < p.size(); ix++) {
         CompoundTag c = p.m_128728_(ix);
         if (c.m_128403_("o")) {
            d.pending.add(new LotteryData.Prize(c.m_128342_("o"), c.m_128451_("t")));
         }
      }

      return d;
   }

   public CompoundTag m_7176_(CompoundTag tag) {
      tag.m_128405_("draw", this.draw);
      tag.m_128356_("next", this.nextDraw);
      tag.m_128405_("lastNumber", this.lastNumber);
      tag.m_128405_("lastClass", this.lastClass);
      ListTag t = new ListTag();

      for (LotteryData.Ticket k : this.tickets) {
         CompoundTag c = new CompoundTag();
         c.m_128362_("o", k.owner());
         c.m_128405_("n", k.number());
         c.m_128405_("c", k.cls());
         c.m_128405_("d", k.draw());
         t.add(c);
      }

      tag.m_128365_("tickets", t);
      ListTag p = new ListTag();

      for (LotteryData.Prize k : this.pending) {
         CompoundTag c = new CompoundTag();
         c.m_128362_("o", k.owner());
         c.m_128405_("t", k.tier());
         p.add(c);
      }

      tag.m_128365_("pending", p);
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
