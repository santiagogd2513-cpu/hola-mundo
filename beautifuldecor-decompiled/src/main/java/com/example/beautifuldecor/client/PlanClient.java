package com.example.beautifuldecor.client;

import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.PlanActionPacket;
import com.example.beautifuldecor.plan.PlanClipboard;
import com.example.beautifuldecor.plan.PlanServer;
import com.example.beautifuldecor.plan.PlanStorage;
import it.unimi.dsi.fastutil.bytes.ByteArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.io.IOException;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class PlanClient {
   private static final int LIST_CAP = 3000;
   private static final long TICK_BUDGET_NANOS = 3000000L;
   private static final int REFRESH_TICKS = 40;
   @Nullable
   public static BlockPos a;
   @Nullable
   public static BlockPos b;
   @Nullable
   public static PlanClipboard clip;
   public static boolean preview;
   public static BlockPos anchor = BlockPos.f_121853_;
   public static int nx;
   public static int ny;
   public static int nz;
   public static int step = 1;
   public static boolean ignoreAir;
   public static int rot;
   public static boolean mirror;
   public static List<PlanStorage.Entry> list = List.of();
   @Nullable
   private static PlanClipboard viewSource;
   @Nullable
   private static PlanClipboard viewResult;
   private static int viewRot;
   private static boolean viewMirror;
   @Nullable
   public static PlanClient.Diff shown;
   @Nullable
   private static PlanClient.Diff building;
   private static int sinceRefresh;
   @Nullable
   private static PlanClipboard shapeFor;
   public static int[] shapeCells = new int[0];
   public static byte[] shapeMasks = new byte[0];
   private static final int SHAPE_CAP = 40000;
   private static int asmToken = -1;
   private static byte[][] asmParts;
   private static int asmCount;

   private PlanClient() {
   }

   public static void onSync(@Nullable BlockPos newA, @Nullable BlockPos newB) {
      a = newA;
      b = newB;
   }

   public static void onClipboardChunk(int token, int index, int total, byte[] data) {
      if (token != asmToken) {
         asmToken = token;
         asmParts = new byte[Math.max(1, total)][];
         asmCount = 0;
      }

      if (index >= 0 && index < asmParts.length && asmParts[index] == null) {
         asmParts[index] = data;
         if (++asmCount >= asmParts.length) {
            int len = 0;

            for (byte[] part : asmParts) {
               len += part.length;
            }

            byte[] all = new byte[len];
            int pos = 0;

            for (byte[] part : asmParts) {
               System.arraycopy(part, 0, all, pos, part.length);
               pos += part.length;
            }

            asmParts = null;
            asmToken = -1;

            try {
               clip = PlanClipboard.fromBytes(all);
            } catch (RuntimeException | IOException var11) {
               clip = null;
            }

            cancelPreview();
            shapeFor = null;
         }
      }
   }

   public static void send(PlanServer.Action action) {
      ModMessages.CHANNEL.sendToServer(new PlanActionPacket(action));
   }

   public static void sendText(PlanServer.Action action, String text, String text2) {
      ModMessages.CHANNEL.sendToServer(PlanActionPacket.text(action, text, text2));
   }

   public static void onList(List<PlanStorage.Entry> entries) {
      list = entries;
   }

   @Nullable
   public static PlanClipboard view() {
      PlanClipboard c = clip;
      if (c == null) {
         return null;
      } else {
         if (viewResult == null || viewSource != c || viewRot != rot || viewMirror != mirror) {
            viewSource = c;
            viewRot = rot;
            viewMirror = mirror;
            viewResult = c.transformed(rot, mirror);
         }

         return viewResult;
      }
   }

   public static void ensureShape() {
      PlanClipboard v = view();
      if (v != null && shapeFor != v) {
         shapeFor = v;
         PlanHolo.prepare(v);
         boolean[] solid = new boolean[v.palette.size()];

         for (int i = 0; i < solid.length; i++) {
            solid[i] = PlanHolo.opaque[i];
         }

         int sx = v.sx;
         int sy = v.sy;
         int sz = v.sz;
         IntArrayList cells = new IntArrayList();
         ByteArrayList masks = new ByteArrayList();

         for (int y = 0; y < sy; y++) {
            for (int z = 0; z < sz; z++) {
               for (int x = 0; x < sx; x++) {
                  int i = (y * sz + z) * sx + x;
                  BlockState here = v.palette.get(v.ids[i]);
                  if (!here.m_60795_()) {
                     int m = 0;
                     if (y == 0 || !solid[v.ids[i - sx * sz]]) {
                        m |= 1;
                     }

                     if (y == sy - 1 || !solid[v.ids[i + sx * sz]]) {
                        m |= 2;
                     }

                     if (z == 0 || !solid[v.ids[i - sx]]) {
                        m |= 4;
                     }

                     if (z == sz - 1 || !solid[v.ids[i + sx]]) {
                        m |= 8;
                     }

                     if (x == 0 || !solid[v.ids[i - 1]]) {
                        m |= 16;
                     }

                     if (x == sx - 1 || !solid[v.ids[i + 1]]) {
                        m |= 32;
                     }

                     if (m != 0 || PlanHolo.hasNull[v.ids[i]]) {
                        cells.add(i);
                        masks.add((byte)m);
                     }
                  }
               }
            }
         }

         int stride = Math.max(1, (cells.size() + 40000 - 1) / 40000);
         int n = (cells.size() + stride - 1) / stride;
         shapeCells = new int[n];
         shapeMasks = new byte[n];
         int k = 0;

         for (int j = 0; k < cells.size(); j++) {
            shapeCells[j] = cells.getInt(k);
            shapeMasks[j] = masks.getByte(k);
            k += stride;
         }
      }
   }

   public static void rotate() {
      rot = (rot + 1) % 4;
      restartDiff();
   }

   public static void flip() {
      mirror = !mirror;
      restartDiff();
   }

   public static boolean hasSelection() {
      return a != null && b != null;
   }

   public static BlockPos pasteAnchor() {
      return anchor.m_7918_(nx, ny, nz);
   }

   @Nullable
   public static BlockPos pasteOrigin() {
      return clip == null ? null : pasteAnchor().m_121955_(clip.offset);
   }

   public static void startPreview() {
      Minecraft mc = Minecraft.m_91087_();
      if (clip != null && mc.f_91074_ != null) {
         anchor = mc.f_91074_.m_20183_();
         nx = 0;
         ny = 0;
         nz = 0;
         rot = 0;
         mirror = false;
         preview = true;
         restartDiff();
      }
   }

   public static void cancelPreview() {
      preview = false;
      shown = null;
      building = null;
      PlanProgress.clear();
   }

   public static void confirm() {
      if (preview && clip != null) {
         ModMessages.CHANNEL.sendToServer(new PlanActionPacket(PlanServer.Action.PASTE, pasteAnchor(), ignoreAir, rot, mirror, "", ""));
         cancelPreview();
      }
   }

   public static void nudge(int dx, int dy, int dz) {
      nx = nx + dx * step;
      ny = ny + dy * step;
      nz = nz + dz * step;
      restartDiff();
   }

   public static void moveHere() {
      Minecraft mc = Minecraft.m_91087_();
      if (mc.f_91074_ != null) {
         anchor = mc.f_91074_.m_20183_();
         nx = 0;
         ny = 0;
         nz = 0;
         restartDiff();
      }
   }

   public static void cycleStep() {
      step = step == 1 ? 5 : (step == 5 ? 10 : 1);
   }

   public static void toggleAir() {
      ignoreAir = !ignoreAir;
      restartDiff();
   }

   private static void restartDiff() {
      BlockPos origin = pasteOrigin();
      building = origin == null ? null : new PlanClient.Diff(origin, ignoreAir);
      sinceRefresh = 0;
   }

   private static void advance(PlanClient.Diff d, ClientLevel level) {
      PlanClipboard c = view();
      if (c != null) {
         long deadline = System.nanoTime() + 3000000L;
         int n = c.ids.length;
         int sx = c.sx;
         int sz = c.sz;
         MutableBlockPos p = new MutableBlockPos();
         int count = 0;

         while (d.cursor < n) {
            if ((++count & 0xFF) == 0 && System.nanoTime() > deadline) {
               return;
            }

            int i = d.cursor++;
            BlockState ns = c.palette.get(c.ids[i]);
            boolean air = ns.m_60795_();
            if (!air || !d.ignoreAir) {
               int x = i % sx;
               int t = i / sx;
               int z = t % sz;
               int y = t / sz;
               p.m_122178_(d.origin.m_123341_() + x, d.origin.m_123342_() + y, d.origin.m_123343_() + z);
               BlockState old = level.m_8055_(p);
               if (air) {
                  if (!old.m_60795_()) {
                     d.removed++;
                     if (d.removedList.size() < 3000) {
                        d.removedList.add(p.m_121878_());
                     }
                  }
               } else if (old.m_60795_()) {
                  d.added++;
               } else if (old != ns) {
                  d.replaced++;
                  if (d.replacedList.size() < 3000) {
                     d.replacedList.add(p.m_121878_());
                  }
               } else {
                  d.same++;
               }
            }
         }

         d.done = true;
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.m_91087_();
         if (mc.f_91073_ != null && mc.f_91074_ != null) {
            while (PlanKeys.MENU.m_90859_()) {
               if (mc.f_91080_ == null && (preview || PlanRenderer.holdingTool(mc))) {
                  mc.m_91152_(new PlanScreen());
               }
            }

            if (!preview) {
               while (PlanKeys.CONFIRM.m_90859_()) {
               }

               while (PlanKeys.CANCEL.m_90859_()) {
               }
            } else {
               while (PlanKeys.CONFIRM.m_90859_()) {
                  if (preview) {
                     confirm();
                  }
               }

               while (PlanKeys.CANCEL.m_90859_()) {
                  cancelPreview();
               }
            }

            if (preview) {
               PlanProgress.tick(mc.f_91073_);
               if (building == null && shown != null && ++sinceRefresh >= 40) {
                  restartDiff();
               }

               if (building != null) {
                  advance(building, mc.f_91073_);
                  if (building.done) {
                     shown = building;
                     building = null;
                     sinceRefresh = 0;
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut event) {
      a = null;
      b = null;
      clip = null;
      preview = false;
      shown = null;
      building = null;
      PlanProgress.clear();
      asmParts = null;
      asmToken = -1;
   }

   public static final class Diff {
      final BlockPos origin;
      final boolean ignoreAir;
      int cursor;
      public int added;
      public int replaced;
      public int removed;
      public int same;
      public final LongArrayList replacedList = new LongArrayList();
      public final LongArrayList removedList = new LongArrayList();
      public boolean done;

      Diff(BlockPos origin, boolean ignoreAir) {
         this.origin = origin;
         this.ignoreAir = ignoreAir;
      }

      public float progress(PlanClipboard c) {
         return c.ids.length == 0 ? 1.0F : (float)this.cursor / c.ids.length;
      }
   }
}
