package com.example.beautifuldecor.plan;

import com.example.beautifuldecor.item.PlanToolItem;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.PlanActionPacket;
import com.example.beautifuldecor.network.PlanClipboardChunkPacket;
import com.example.beautifuldecor.network.PlanListPacket;
import com.example.beautifuldecor.network.PlanSyncPacket;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;
import org.slf4j.Logger;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE
)
public final class PlanServer {
   public static final long MAX_VOLUME = 2000000000L;
   private static final int MAX_PASTE_DISTANCE = 512;
   private static final int MAX_UNDO = 3;
   private static final int MAX_ENTITIES = 3000;
   private static final int CHUNK_BYTES = 28000;
   private static final long BUDGET_NANOS = 9000000L;
   private static final Map<UUID, PlanServer.Data> DATA = new HashMap<>();
   private static int tokenCounter = 1;
   private static final Logger LOGGER = LogUtils.getLogger();

   private PlanServer() {
   }

   private static PlanServer.Data data(ServerPlayer player) {
      return DATA.computeIfAbsent(player.m_20148_(), id -> new PlanServer.Data());
   }

   public static boolean canUse(ServerPlayer player) {
      return player.m_7500_() || player.m_20310_(2);
   }

   private static void say(ServerPlayer player, String key, Object... args) {
      player.m_5661_(Component.m_237110_(key, args), true);
   }

   public static void clickCorner(ServerPlayer player, BlockPos pos) {
      if (!canUse(player)) {
         say(player, "message.beautifuldecor.plan.no_permission");
      } else {
         setCorner(player, data(player), false, pos);
      }
   }

   private static void setCorner(ServerPlayer player, PlanServer.Data d, boolean second, BlockPos pos) {
      ResourceKey<Level> dim = player.m_9236_().m_46472_();
      if (d.dimension != null && !d.dimension.equals(dim)) {
         d.a = null;
         d.b = null;
      }

      d.dimension = dim;
      if (second) {
         d.b = pos.m_7949_();
      } else {
         d.a = pos.m_7949_();
      }

      sync(player, d);
      if (d.a != null && d.b != null) {
         say(player, "message.beautifuldecor.plan.selected", sizeX(d), sizeY(d), sizeZ(d), volume(d));
      } else {
         say(
            player, second ? "message.beautifuldecor.plan.corner_b" : "message.beautifuldecor.plan.corner_a", pos.m_123341_(), pos.m_123342_(), pos.m_123343_()
         );
      }
   }

   private static int sizeX(PlanServer.Data d) {
      return Math.abs(d.a.m_123341_() - d.b.m_123341_()) + 1;
   }

   private static int sizeY(PlanServer.Data d) {
      return Math.abs(d.a.m_123342_() - d.b.m_123342_()) + 1;
   }

   private static int sizeZ(PlanServer.Data d) {
      return Math.abs(d.a.m_123343_() - d.b.m_123343_()) + 1;
   }

   private static long volume(PlanServer.Data d) {
      return (long)sizeX(d) * sizeY(d) * sizeZ(d);
   }

   private static void sync(ServerPlayer player, PlanServer.Data d) {
      ModMessages.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new PlanSyncPacket(d.a, d.b));
   }

   public static void handle(ServerPlayer player, PlanActionPacket p) {
      PlanServer.Action action = p.action;
      if (!canUse(player)) {
         say(player, "message.beautifuldecor.plan.no_permission");
      } else {
         PlanServer.Data d = data(player);
         switch (action) {
            case SET_A_HERE:
               setCorner(player, d, false, player.m_20183_());
               d.nextIsB = true;
               break;
            case SET_B_HERE:
               setCorner(player, d, true, player.m_20183_());
               d.nextIsB = false;
               break;
            case CLEAR:
               d.a = null;
               d.b = null;
               d.nextIsB = false;
               sync(player, d);
               say(player, "message.beautifuldecor.plan.cleared");
               break;
            case COPY:
               copy(player, d);
               break;
            case PASTE:
               paste(player, d, p.pos, p.flag, p.rot, p.mirror);
               break;
            case SAVE:
               save(player, d, p.text, p.text2);
               break;
            case LIST:
               sendList(player);
               break;
            case LOAD:
               load(player, d, p.text);
               break;
            case SET_B_AT:
               if (p.pos.m_123333_(player.m_20183_()) <= 200) {
                  setCorner(player, d, true, p.pos);
               }
               break;
            case FILL:
               fill(player, d, false, p.text, p.text2);
               break;
            case REPLACE:
               fill(player, d, true, p.text, p.text2);
               break;
            case DELETE:
               say(player, PlanStorage.delete(p.text) ? "message.beautifuldecor.plan.deleted" : "message.beautifuldecor.plan.error");
               sendList(player);
               break;
            case UNDO:
               undo(player, d);
               break;
            case CANCEL_JOB:
               if (d.job != null) {
                  d.job = null;
                  d.pendingUndo = null;
                  say(player, "message.beautifuldecor.plan.job_cancelled");
               }
         }
      }
   }

   private static boolean sizeOk(ServerPlayer player, long vol, long bytesPerBlock) {
      if (vol > 2000000000L) {
         say(player, "message.beautifuldecor.plan.too_big", vol, 2000000000L);
         return false;
      } else {
         Runtime rt = Runtime.getRuntime();
         long avail = rt.maxMemory() - (rt.totalMemory() - rt.freeMemory());
         long need = vol * bytesPerBlock;
         if (need > avail * 8L / 10L) {
            say(player, "message.beautifuldecor.plan.no_memory", vol, need / 1048576L, avail / 1048576L);
            return false;
         } else {
            return true;
         }
      }
   }

   private static Component bar(float progress) {
      int total = 20;
      int on = Math.max(0, Math.min(total, Math.round(progress * total)));
      return Component.m_237113_("█".repeat(on))
         .m_130940_(ChatFormatting.GREEN)
         .m_7220_(Component.m_237113_("░".repeat(total - on)).m_130940_(ChatFormatting.DARK_GRAY));
   }

   private static void startCopy(ServerPlayer player, PlanServer.Data d, Consumer<PlanClipboard> after) {
      if (d.job != null) {
         say(player, "message.beautifuldecor.plan.busy");
      } else if (d.a != null && d.b != null && d.dimension != null) {
         if (!d.dimension.equals(player.m_9236_().m_46472_())) {
            say(player, "message.beautifuldecor.plan.other_dimension");
         } else if (sizeOk(player, volume(d), 12L)) {
            int minX = Math.min(d.a.m_123341_(), d.b.m_123341_());
            int minY = Math.min(d.a.m_123342_(), d.b.m_123342_());
            int minZ = Math.min(d.a.m_123343_(), d.b.m_123343_());
            BlockPos feet = player.m_20183_();
            PlanJob.Copy job = new PlanJob.Copy(
               player.m_284548_(),
               minX,
               minY,
               minZ,
               sizeX(d),
               sizeY(d),
               sizeZ(d),
               new BlockPos(minX - feet.m_123341_(), minY - feet.m_123342_(), minZ - feet.m_123343_()),
               after
            );
            d.job = job;
            d.pendingUndo = null;
            d.tick = 0;
         }
      } else {
         say(player, "message.beautifuldecor.plan.need_selection");
      }
   }

   private static void copy(ServerPlayer player, PlanServer.Data d) {
      startCopy(player, d, clip -> {
         d.clipboard = clip;
         sendClipboard(player, clip);
         say(player, "message.beautifuldecor.plan.copied", clip.sx, clip.sy, clip.sz, clip.solidCount());
      });
   }

   private static void sendClipboard(ServerPlayer player, PlanClipboard clip) {
      MinecraftServer server = player.m_20194_();
      if (server != null) {
         CompletableFuture.<byte[]>supplyAsync(() -> {
            try {
               return clip.toBytes();
            } catch (IOException var2x) {
               return null;
            }
         }).thenAccept(bytes -> server.execute(() -> {
            if (bytes == null) {
               say(player, "message.beautifuldecor.plan.error");
            } else {
               int token = tokenCounter++;
               int total = Math.max(1, (bytes.length + 28000 - 1) / 28000);

               for (int c = 0; c < total; c++) {
                  byte[] part = Arrays.copyOfRange(bytes, c * 28000, Math.min(bytes.length, (c + 1) * 28000));
                  ModMessages.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new PlanClipboardChunkPacket(token, c, total, part));
               }
            }
         }));
      }
   }

   private static void paste(ServerPlayer player, PlanServer.Data d, BlockPos anchor, boolean ignoreAir, int rot, boolean mirror) {
      if (d.job != null) {
         say(player, "message.beautifuldecor.plan.busy");
      } else if (d.clipboard == null) {
         say(player, "message.beautifuldecor.plan.empty_clipboard");
      } else if (anchor.m_123333_(player.m_20183_()) > 512) {
         say(player, "message.beautifuldecor.plan.too_far");
      } else {
         BlockPos origin = anchor.m_121955_(d.clipboard.offset);
         PlanJob.Paste job = new PlanJob.Paste(player.m_284548_(), d.clipboard.transformed(rot, mirror), origin, ignoreAir);
         d.job = job;
         d.pendingUndo = job.undo;
         d.tick = 0;
      }
   }

   private static void undo(ServerPlayer player, PlanServer.Data d) {
      if (d.job != null) {
         say(player, "message.beautifuldecor.plan.busy");
      } else {
         PlanUndo last = d.undos.pollLast();
         if (last == null) {
            say(player, "message.beautifuldecor.plan.nothing_to_undo");
         } else {
            ServerLevel level = player.m_20194_() == null ? null : player.m_20194_().m_129880_(last.dimension);
            if (level == null) {
               say(player, "message.beautifuldecor.plan.error");
            } else {
               d.job = new PlanJob.Revert(level, last);
               d.pendingUndo = null;
               d.tick = 0;
            }
         }
      }
   }

   @Nullable
   private static Block blockById(String id) {
      ResourceLocation rl = ResourceLocation.m_135820_(id);
      return rl != null && BuiltInRegistries.f_256975_.m_7804_(rl) ? (Block)BuiltInRegistries.f_256975_.m_7745_(rl) : null;
   }

   private static void fill(ServerPlayer player, PlanServer.Data d, boolean replace, String fromId, String toId) {
      if (d.job != null) {
         say(player, "message.beautifuldecor.plan.busy");
      } else if (d.a != null && d.b != null && d.dimension != null) {
         if (!d.dimension.equals(player.m_9236_().m_46472_())) {
            say(player, "message.beautifuldecor.plan.other_dimension");
         } else if (sizeOk(player, volume(d), 24L)) {
            Block to = blockById(replace ? toId : fromId);
            Block from = replace && !"*".equals(fromId) ? blockById(fromId) : null;
            if (to != null && (!replace || "*".equals(fromId) || from != null)) {
               BlockPos min = new BlockPos(
                  Math.min(d.a.m_123341_(), d.b.m_123341_()), Math.min(d.a.m_123342_(), d.b.m_123342_()), Math.min(d.a.m_123343_(), d.b.m_123343_())
               );
               PlanJob.Fill job = new PlanJob.Fill(player.m_284548_(), min, sizeX(d), sizeY(d), sizeZ(d), to.m_49966_(), replace, from);
               d.job = job;
               d.pendingUndo = job.undo;
               d.tick = 0;
            } else {
               say(player, "message.beautifuldecor.plan.error");
            }
         }
      } else {
         say(player, "message.beautifuldecor.plan.need_selection");
      }
   }

   private static void save(ServerPlayer player, PlanServer.Data d, String name, String description) {
      if (d.a != null && d.b != null && d.dimension != null && d.dimension.equals(player.m_9236_().m_46472_()) && d.job == null) {
         startCopy(player, d, clip -> {
            d.clipboard = clip;
            sendClipboard(player, clip);
            finishSave(player, clip, name, description);
         });
      } else if (d.clipboard == null) {
         say(player, "message.beautifuldecor.plan.empty_clipboard");
      } else {
         finishSave(player, d.clipboard, name, description);
      }
   }

   private static void finishSave(ServerPlayer player, PlanClipboard clip, String name, String description) {
      MinecraftServer server = player.m_20194_();
      if (server != null) {
         say(player, "message.beautifuldecor.plan.saving");
         String user = player.m_36316_().getName();
         CompletableFuture.runAsync(() -> {
            try {
               String file = PlanStorage.save(name, description, user, clip);
               server.execute(() -> {
                  say(player, "message.beautifuldecor.plan.saved", file);
                  sendList(player);
               });
            } catch (RuntimeException | IOException var7) {
               LOGGER.error("No se pudo guardar el plano", var7);
               server.execute(() -> say(player, "message.beautifuldecor.plan.error"));
            }
         });
      }
   }

   private static void sendList(ServerPlayer player) {
      ModMessages.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new PlanListPacket(PlanStorage.list()));
   }

   private static void load(ServerPlayer player, PlanServer.Data d, String id) {
      if (d.job != null) {
         say(player, "message.beautifuldecor.plan.busy");
      } else {
         try {
            PlanClipboard clip = PlanStorage.load(id);
            d.clipboard = clip;
            sendClipboard(player, clip);
            say(player, "message.beautifuldecor.plan.loaded", clip.sx, clip.sy, clip.sz, clip.solidCount());
         } catch (RuntimeException | IOException var4) {
            LOGGER.error("No se pudo cargar el plano {}", id, var4);
            say(player, "message.beautifuldecor.plan.error");
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END && !DATA.isEmpty()) {
         MinecraftServer server = event.getServer();

         for (Entry<UUID, PlanServer.Data> entry : DATA.entrySet()) {
            PlanServer.Data d = entry.getValue();
            if (d.job != null) {
               ServerPlayer player = server.m_6846_().m_11259_(entry.getKey());
               if (player == null) {
                  d.job = null;
                  d.pendingUndo = null;
               } else {
                  boolean done;
                  try {
                     done = d.job.step(System.nanoTime() + 9000000L);
                  } catch (RuntimeException var9) {
                     LOGGER.error("Fallo en un trabajo de planos", var9);
                     d.job = null;
                     d.pendingUndo = null;
                     say(player, "message.beautifuldecor.plan.error");
                     continue;
                  }

                  if (done) {
                     PlanJob job = d.job;
                     d.job = null;
                     if (job instanceof PlanJob.Copy copyJob) {
                        d.pendingUndo = null;
                        if (copyJob.result != null) {
                           copyJob.after.accept(copyJob.result);
                        }
                     } else {
                        if (d.pendingUndo != null) {
                           d.undos.addLast(d.pendingUndo);

                           while (d.undos.size() > 3) {
                              d.undos.pollFirst();
                           }

                           say(player, job.doneKey(), job.changed());
                        } else {
                           say(player, "message.beautifuldecor.plan.undone", job.changed());
                        }

                        d.pendingUndo = null;
                     }
                  } else if (++d.tick % 2 == 0) {
                     float pr = d.job.progress();
                     say(player, d.job.progressKey(), bar(pr), Math.round(pr * 100.0F));
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLeftClick(LeftClickBlock event) {
      if (event.getItemStack().m_41720_() instanceof PlanToolItem) {
         event.setCanceled(true);
         if (event.getLevel().m_5776_() && event.getAction() == net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action.START) {
            ModMessages.CHANNEL.sendToServer(new PlanActionPacket(PlanServer.Action.SET_B_AT, event.getPos(), false, 0, false, "", ""));
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      DATA.remove(event.getEntity().m_20148_());
   }

   public static enum Action {
      SET_A_HERE,
      SET_B_HERE,
      CLEAR,
      COPY,
      PASTE,
      UNDO,
      CANCEL_JOB,
      SAVE,
      LIST,
      LOAD,
      DELETE,
      FILL,
      REPLACE,
      SET_B_AT;
   }

   private static final class Data {
      @Nullable
      BlockPos a;
      @Nullable
      BlockPos b;
      @Nullable
      ResourceKey<Level> dimension;
      boolean nextIsB;
      @Nullable
      PlanClipboard clipboard;
      final Deque<PlanUndo> undos = new ArrayDeque<>();
      @Nullable
      PlanJob job;
      @Nullable
      PlanUndo pendingUndo;
      int tick;
   }
}
