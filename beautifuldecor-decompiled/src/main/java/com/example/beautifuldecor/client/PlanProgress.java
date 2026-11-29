package com.example.beautifuldecor.client;

import com.example.beautifuldecor.plan.PlanClipboard;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class PlanProgress {
   private static final long BUDGET_NANOS = 2000000L;
   public static List<PlanProgress.Entry> entries = List.of();
   private static boolean[] done = new boolean[0];
   @Nullable
   private static PlanClipboard forView;
   @Nullable
   private static BlockPos forOrigin;
   private static PlanProgress.Entry[] entryOfPalette = new PlanProgress.Entry[0];
   private static int[] entryIndex = new int[0];
   private static int[] counting = new int[0];
   private static int cursor;

   private PlanProgress() {
   }

   public static void clear() {
      entries = List.of();
      done = new boolean[0];
      forView = null;
      forOrigin = null;
   }

   public static boolean isDone(PlanClipboard view, int i) {
      return view == forView && i < done.length && done[i];
   }

   public static int totalRemaining() {
      int n = 0;

      for (PlanProgress.Entry e : entries) {
         n += e.remaining;
      }

      return n;
   }

   private static void reset(PlanClipboard v, BlockPos o) {
      forView = v;
      forOrigin = o;
      cursor = 0;
      done = new boolean[v.ids.length];
      int[] perPalette = new int[v.palette.size()];

      for (int id : v.ids) {
         perPalette[id]++;
      }

      Map<Block, Integer> totals = new HashMap<>();

      for (int p = 0; p < perPalette.length; p++) {
         BlockState s = v.palette.get(p);
         if (!s.m_60795_() && perPalette[p] > 0) {
            totals.merge(s.m_60734_(), perPalette[p], Integer::sum);
         }
      }

      List<PlanProgress.Entry> list = new ArrayList<>();

      for (Map.Entry<Block, Integer> e : totals.entrySet()) {
         list.add(new PlanProgress.Entry(e.getKey(), e.getValue()));
      }

      list.sort((x, y) -> y.total != x.total ? Integer.compare(y.total, x.total) : x.block.m_7705_().compareTo(y.block.m_7705_()));
      Map<Block, Integer> index = new HashMap<>();

      for (int k = 0; k < list.size(); k++) {
         index.put(list.get(k).block, k);
      }

      entryOfPalette = new PlanProgress.Entry[perPalette.length];
      entryIndex = new int[perPalette.length];

      for (int px = 0; px < perPalette.length; px++) {
         BlockState s = v.palette.get(px);
         Integer k = s.m_60795_() ? null : index.get(s.m_60734_());
         entryIndex[px] = k == null ? -1 : k;
         entryOfPalette[px] = k == null ? null : list.get(k);
      }

      counting = new int[list.size()];
      entries = list;
   }

   public static void tick(ClientLevel level) {
      PlanClipboard v = PlanClient.view();
      BlockPos o = PlanClient.pasteOrigin();
      if (v != null && o != null) {
         if (v != forView || !o.equals(forOrigin)) {
            reset(v, o);
         }

         long deadline = System.nanoTime() + 2000000L;
         int n = v.ids.length;
         int sx = v.sx;
         int sz = v.sz;
         MutableBlockPos p = new MutableBlockPos();
         int count = 0;

         while (cursor < n) {
            if ((++count & 0xFF) == 0 && System.nanoTime() > deadline) {
               return;
            }

            int i = cursor++;
            PlanProgress.Entry e = entryOfPalette[v.ids[i]];
            if (e != null) {
               int x = i % sx;
               int t = i / sx;
               p.m_122178_(o.m_123341_() + x, o.m_123342_() + t / sz, o.m_123343_() + t % sz);
               boolean ok = level.m_8055_(p).m_60734_() == e.block;
               done[i] = ok;
               if (!ok) {
                  counting[entryIndex[v.ids[i]]]++;
               }
            }
         }

         for (int k = 0; k < counting.length; k++) {
            entries.get(k).remaining = counting[k];
            counting[k] = 0;
         }

         cursor = 0;
      } else {
         clear();
      }
   }

   public static final class Entry {
      public final Block block;
      public final int total;
      public int remaining;
      public final ItemStack icon;
      public final Component name;

      Entry(Block block, int total) {
         this.block = block;
         this.total = total;
         this.remaining = total;
         this.icon = new ItemStack(block.m_5456_());
         this.name = PlanNames.name(block);
      }
   }
}
