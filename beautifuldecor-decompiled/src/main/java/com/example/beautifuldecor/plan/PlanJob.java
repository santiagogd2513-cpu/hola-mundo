package com.example.beautifuldecor.plan;

import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

abstract class PlanJob {
   static final int FLAGS = 18;
   final ServerLevel level;
   final String label;

   PlanJob(ServerLevel level, String label) {
      this.level = level;
      this.label = label;
   }

   abstract boolean step(long var1);

   abstract float progress();

   abstract String progressKey();

   abstract String doneKey();

   @Nullable
   PlanUndo undoEntry() {
      return null;
   }

   abstract int changed();

   static void loadBlockEntity(ServerLevel level, BlockPos pos, BlockState state, CompoundTag data) {
      BlockEntity be = level.m_7702_(pos);
      if (be != null && data != null) {
         CompoundTag tag = data.m_6426_();
         if (tag.m_128425_("Corner", 4) && tag.m_128425_("x", 3) && tag.m_128425_("z", 3)) {
            BlockPos was = new BlockPos(tag.m_128451_("x"), tag.m_128451_("y"), tag.m_128451_("z"));
            BlockPos c = BlockPos.m_122022_(tag.m_128454_("Corner"));
            tag.m_128356_(
               "Corner", c.m_7918_(pos.m_123341_() - was.m_123341_(), pos.m_123342_() - was.m_123342_(), pos.m_123343_() - was.m_123343_()).m_121878_()
            );
         }

         tag.m_128405_("x", pos.m_123341_());
         tag.m_128405_("y", pos.m_123342_());
         tag.m_128405_("z", pos.m_123343_());

         try {
            be.m_142466_(tag);
            be.m_6596_();
            level.m_7260_(pos, state, state, 3);
         } catch (RuntimeException var8) {
         }
      }
   }

   static final class Copy extends PlanJob {
      private static final int MAX_ENTITIES = 3000;
      final int minX;
      final int minY;
      final int minZ;
      final int sx;
      final int sy;
      final int sz;
      final PlanClipboard.Builder builder;
      final Consumer<PlanClipboard> after;
      PlanClipboard result;
      private final int n;
      private int cursor;

      Copy(ServerLevel level, int minX, int minY, int minZ, int sx, int sy, int sz, BlockPos offset, Consumer<PlanClipboard> after) {
         super(level, "copy");
         this.minX = minX;
         this.minY = minY;
         this.minZ = minZ;
         this.sx = sx;
         this.sy = sy;
         this.sz = sz;
         this.n = sx * sy * sz;
         this.builder = new PlanClipboard.Builder(sx, sy, sz, offset);
         this.after = after;
      }

      @Override
      boolean step(long deadlineNanos) {
         MutableBlockPos p = new MutableBlockPos();
         int count = 0;

         while (this.cursor < this.n) {
            if ((++count & 63) == 0 && System.nanoTime() > deadlineNanos) {
               return false;
            }

            int i = this.cursor++;
            int x = i % this.sx;
            int t = i / this.sx;
            int z = t % this.sz;
            int y = t / this.sz;
            p.m_122178_(this.minX + x, this.minY + y, this.minZ + z);
            if (this.level.m_151570_(p)) {
               this.builder.set(i, Blocks.f_50016_.m_49966_(), null);
            } else {
               BlockState state = this.level.m_8055_(p);
               CompoundTag be = null;
               if (state.m_155947_()) {
                  BlockEntity entity = this.level.m_7702_(p);
                  if (entity != null) {
                     be = entity.m_187480_();
                  }
               }

               this.builder.set(i, state, be);
            }
         }

         AABB box = new AABB(this.minX, this.minY, this.minZ, this.minX + this.sx, this.minY + this.sy, this.minZ + this.sz);
         int entityCount = 0;

         for (Entity e : this.level.m_6249_((Entity)null, box, en -> !(en instanceof Player) && !en.m_20159_())) {
            if (entityCount >= 3000) {
               break;
            }

            CompoundTag tag = new CompoundTag();
            if (e.m_20223_(tag)) {
               tag.m_128473_("UUID");
               ListTag rel = new ListTag();
               rel.add(DoubleTag.m_128500_(e.m_20185_() - this.minX));
               rel.add(DoubleTag.m_128500_(e.m_20186_() - this.minY));
               rel.add(DoubleTag.m_128500_(e.m_20189_() - this.minZ));
               tag.m_128365_("Pos", rel);
               this.builder.entities.add(tag);
               entityCount++;
            }
         }

         this.result = this.builder.build();
         return true;
      }

      @Override
      float progress() {
         return this.n == 0 ? 1.0F : (float)this.cursor / this.n;
      }

      @Override
      String progressKey() {
         return "message.beautifuldecor.plan.copying";
      }

      @Override
      String doneKey() {
         return "message.beautifuldecor.plan.copied";
      }

      @Override
      int changed() {
         return 0;
      }
   }

   static final class Fill extends PlanJob {
      final int minX;
      final int minY;
      final int minZ;
      final int sx;
      final int sy;
      final int sz;
      final BlockState to;
      final boolean replaceMode;
      @Nullable
      final Block from;
      final PlanUndo undo;
      private int cursor;
      private int changed;

      Fill(ServerLevel level, BlockPos min, int sx, int sy, int sz, BlockState to, boolean replaceMode, @Nullable Block from) {
         super(level, "fill");
         this.minX = min.m_123341_();
         this.minY = min.m_123342_();
         this.minZ = min.m_123343_();
         this.sx = sx;
         this.sy = sy;
         this.sz = sz;
         this.to = to;
         this.replaceMode = replaceMode;
         this.from = from;
         this.undo = new PlanUndo(level.m_46472_());
      }

      @Override
      boolean step(long deadlineNanos) {
         int n = this.sx * this.sy * this.sz;
         MutableBlockPos p = new MutableBlockPos();
         int count = 0;

         while (this.cursor < n) {
            if ((++count & 63) == 0 && System.nanoTime() > deadlineNanos) {
               return false;
            }

            int i = this.cursor++;
            int x = i % this.sx;
            int t = i / this.sx;
            int z = t % this.sz;
            int y = t / this.sz;
            p.m_122178_(this.minX + x, this.minY + y, this.minZ + z);
            if (!this.level.m_151570_(p)) {
               BlockState old = this.level.m_8055_(p);
               if (old != this.to && (!this.replaceMode || (this.from == null ? !old.m_60795_() : old.m_60713_(this.from)))) {
                  BlockPos fixed = p.m_7949_();
                  BlockEntity oldBe = old.m_155947_() ? this.level.m_7702_(fixed) : null;
                  this.undo.record(fixed, old, oldBe != null ? oldBe.m_187480_() : null);
                  if (oldBe != null) {
                     this.level.m_46747_(fixed);
                  }

                  this.level.m_7731_(fixed, this.to, 18);
                  this.changed++;
               }
            }
         }

         return true;
      }

      @Override
      float progress() {
         int n = this.sx * this.sy * this.sz;
         return n == 0 ? 1.0F : (float)this.cursor / n;
      }

      @Override
      String progressKey() {
         return "message.beautifuldecor.plan.filling";
      }

      @Override
      String doneKey() {
         return "message.beautifuldecor.plan.filled";
      }

      @Override
      PlanUndo undoEntry() {
         return this.undo;
      }

      @Override
      int changed() {
         return this.changed;
      }
   }

   static final class Paste extends PlanJob {
      final PlanClipboard clip;
      final BlockPos origin;
      final boolean ignoreAir;
      final PlanUndo undo;
      private int cursor;
      private int changed;

      Paste(ServerLevel level, PlanClipboard clip, BlockPos origin, boolean ignoreAir) {
         super(level, "paste");
         this.clip = clip;
         this.origin = origin;
         this.ignoreAir = ignoreAir;
         this.undo = new PlanUndo(level.m_46472_());
      }

      @Override
      boolean step(long deadlineNanos) {
         int n = this.clip.ids.length;
         int sx = this.clip.sx;
         int sz = this.clip.sz;
         MutableBlockPos p = new MutableBlockPos();
         int count = 0;

         while (this.cursor < n) {
            if ((++count & 63) == 0 && System.nanoTime() > deadlineNanos) {
               return false;
            }

            int i = this.cursor++;
            BlockState ns = this.clip.palette.get(this.clip.ids[i]);
            if (!ns.m_60795_() || !this.ignoreAir) {
               int x = i % sx;
               int t = i / sx;
               int z = t % sz;
               int y = t / sz;
               p.m_122178_(this.origin.m_123341_() + x, this.origin.m_123342_() + y, this.origin.m_123343_() + z);
               if (!this.level.m_151570_(p)) {
                  BlockState old = this.level.m_8055_(p);
                  CompoundTag newBe = this.clip.blockEntities.get(i);
                  BlockEntity oldBe = old.m_155947_() ? this.level.m_7702_(p) : null;
                  if (old != ns || newBe != null && oldBe != null) {
                     BlockPos fixed = p.m_7949_();
                     this.undo.record(fixed, old, oldBe != null ? oldBe.m_187480_() : null);
                     if (old == ns) {
                        loadBlockEntity(this.level, fixed, ns, newBe);
                     } else {
                        if (oldBe != null) {
                           this.level.m_46747_(fixed);
                        }

                        this.level.m_7731_(fixed, ns, 18);
                        if (newBe != null) {
                           loadBlockEntity(this.level, fixed, ns, newBe);
                        }
                     }

                     this.changed++;
                  }
               }
            }
         }

         this.spawnEntities();
         return true;
      }

      private void spawnEntities() {
         for (CompoundTag source : this.clip.entities) {
            CompoundTag tag = source.m_6426_();
            if (tag.m_128425_("Pos", 9) && tag.m_128437_("Pos", 6).size() == 3) {
               double x = this.origin.m_123341_() + tag.m_128437_("Pos", 6).m_128772_(0);
               double y = this.origin.m_123342_() + tag.m_128437_("Pos", 6).m_128772_(1);
               double z = this.origin.m_123343_() + tag.m_128437_("Pos", 6).m_128772_(2);
               ListTag pos = new ListTag();
               pos.add(DoubleTag.m_128500_(x));
               pos.add(DoubleTag.m_128500_(y));
               pos.add(DoubleTag.m_128500_(z));
               tag.m_128365_("Pos", pos);
               tag.m_128473_("UUID");
               if (tag.m_128441_("TileX")) {
                  tag.m_128405_("TileX", Mth.m_14107_(x));
                  tag.m_128405_("TileY", Mth.m_14107_(y));
                  tag.m_128405_("TileZ", Mth.m_14107_(z));
               }

               try {
                  Entity entity = EntityType.m_20645_(tag, this.level, e -> e);
                  if (entity != null) {
                     entity.m_20084_(UUID.randomUUID());
                     this.level.m_47205_(entity);
                     this.undo.spawned.add(entity.m_20148_());
                     this.changed++;
                  }
               } catch (RuntimeException var12) {
               }
            }
         }
      }

      @Override
      String progressKey() {
         return "message.beautifuldecor.plan.pasting";
      }

      @Override
      String doneKey() {
         return "message.beautifuldecor.plan.pasted";
      }

      @Override
      PlanUndo undoEntry() {
         return this.undo;
      }

      @Override
      float progress() {
         return this.clip.ids.length == 0 ? 1.0F : (float)this.cursor / this.clip.ids.length;
      }

      @Override
      int changed() {
         return this.changed;
      }
   }

   static final class Revert extends PlanJob {
      final PlanUndo undo;
      private int cursor;
      private int changed;

      Revert(ServerLevel level, PlanUndo undo) {
         super(level, "undo");
         this.undo = undo;
         this.cursor = undo.size();
      }

      @Override
      boolean step(long deadlineNanos) {
         int count = 0;

         while (this.cursor > 0) {
            if ((++count & 63) == 0 && System.nanoTime() > deadlineNanos) {
               return false;
            }

            int i = --this.cursor;
            BlockPos pos = BlockPos.m_122022_(this.undo.positions.getLong(i));
            BlockState old = this.undo.states.get(i);
            CompoundTag be = this.undo.blockEntities.get(i);
            BlockState cur = this.level.m_8055_(pos);
            if (cur != old) {
               if (cur.m_155947_()) {
                  this.level.m_46747_(pos);
               }

               this.level.m_7731_(pos, old, 18);
            }

            if (be != null) {
               loadBlockEntity(this.level, pos, old, be);
            }

            this.changed++;
         }

         for (UUID id : this.undo.spawned) {
            Entity e = this.level.m_8791_(id);
            if (e != null) {
               e.m_146870_();
            }
         }

         this.undo.spawned.clear();
         return true;
      }

      @Override
      String progressKey() {
         return "message.beautifuldecor.plan.undoing";
      }

      @Override
      String doneKey() {
         return "message.beautifuldecor.plan.undone";
      }

      @Override
      float progress() {
         int total = this.undo.size();
         return total == 0 ? 1.0F : 1.0F - (float)this.cursor / total;
      }

      @Override
      int changed() {
         return this.changed;
      }
   }
}
