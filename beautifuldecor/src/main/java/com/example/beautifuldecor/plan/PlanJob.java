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
      BlockEntity be = level.getBlockEntity(pos);
      if (be != null && data != null) {
         CompoundTag tag = data.copy();
         if (tag.contains("Corner", 4) && tag.contains("x", 3) && tag.contains("z", 3)) {
            BlockPos was = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
            BlockPos c = BlockPos.of(tag.getLong("Corner"));
            tag.putLong(
               "Corner", c.offset(pos.getX() - was.getX(), pos.getY() - was.getY(), pos.getZ() - was.getZ()).asLong()
            );
         }

         tag.putInt("x", pos.getX());
         tag.putInt("y", pos.getY());
         tag.putInt("z", pos.getZ());

         try {
            be.load(tag);
            be.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
         } catch (RuntimeException ignored) {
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
            p.set(this.minX + x, this.minY + y, this.minZ + z);
            if (this.level.isOutsideBuildHeight(p)) {
               this.builder.set(i, Blocks.AIR.defaultBlockState(), null);
            } else {
               BlockState state = this.level.getBlockState(p);
               CompoundTag be = null;
               if (state.hasBlockEntity()) {
                  BlockEntity entity = this.level.getBlockEntity(p);
                  if (entity != null) {
                     be = entity.saveWithFullMetadata();
                  }
               }

               this.builder.set(i, state, be);
            }
         }

         AABB box = new AABB(this.minX, this.minY, this.minZ, this.minX + this.sx, this.minY + this.sy, this.minZ + this.sz);
         int entityCount = 0;

         for (Entity e : this.level.getEntities((Entity)null, box, en -> !(en instanceof Player) && !en.isPassenger())) {
            if (entityCount >= 3000) {
               break;
            }

            CompoundTag tag = new CompoundTag();
            if (e.save(tag)) {
               tag.remove("UUID");
               ListTag rel = new ListTag();
               rel.add(DoubleTag.valueOf(e.getX() - this.minX));
               rel.add(DoubleTag.valueOf(e.getY() - this.minY));
               rel.add(DoubleTag.valueOf(e.getZ() - this.minZ));
               tag.put("Pos", rel);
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
         this.minX = min.getX();
         this.minY = min.getY();
         this.minZ = min.getZ();
         this.sx = sx;
         this.sy = sy;
         this.sz = sz;
         this.to = to;
         this.replaceMode = replaceMode;
         this.from = from;
         this.undo = new PlanUndo(level.dimension());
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
            p.set(this.minX + x, this.minY + y, this.minZ + z);
            if (!this.level.isOutsideBuildHeight(p)) {
               BlockState old = this.level.getBlockState(p);
               if (old != this.to && (!this.replaceMode || (this.from == null ? !old.isAir() : old.is(this.from)))) {
                  BlockPos fixed = p.immutable();
                  BlockEntity oldBe = old.hasBlockEntity() ? this.level.getBlockEntity(fixed) : null;
                  this.undo.record(fixed, old, oldBe != null ? oldBe.saveWithFullMetadata() : null);
                  if (oldBe != null) {
                     this.level.removeBlockEntity(fixed);
                  }

                  this.level.setBlock(fixed, this.to, 18);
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
         this.undo = new PlanUndo(level.dimension());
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
            if (!ns.isAir() || !this.ignoreAir) {
               int x = i % sx;
               int t = i / sx;
               int z = t % sz;
               int y = t / sz;
               p.set(this.origin.getX() + x, this.origin.getY() + y, this.origin.getZ() + z);
               if (!this.level.isOutsideBuildHeight(p)) {
                  BlockState old = this.level.getBlockState(p);
                  CompoundTag newBe = this.clip.blockEntities.get(i);
                  BlockEntity oldBe = old.hasBlockEntity() ? this.level.getBlockEntity(p) : null;
                  if (old != ns || newBe != null && oldBe != null) {
                     BlockPos fixed = p.immutable();
                     this.undo.record(fixed, old, oldBe != null ? oldBe.saveWithFullMetadata() : null);
                     if (old == ns) {
                        loadBlockEntity(this.level, fixed, ns, newBe);
                     } else {
                        if (oldBe != null) {
                           this.level.removeBlockEntity(fixed);
                        }

                        this.level.setBlock(fixed, ns, 18);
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
            CompoundTag tag = source.copy();
            if (tag.contains("Pos", 9) && tag.getList("Pos", 6).size() == 3) {
               double x = this.origin.getX() + tag.getList("Pos", 6).getDouble(0);
               double y = this.origin.getY() + tag.getList("Pos", 6).getDouble(1);
               double z = this.origin.getZ() + tag.getList("Pos", 6).getDouble(2);
               ListTag pos = new ListTag();
               pos.add(DoubleTag.valueOf(x));
               pos.add(DoubleTag.valueOf(y));
               pos.add(DoubleTag.valueOf(z));
               tag.put("Pos", pos);
               tag.remove("UUID");
               if (tag.contains("TileX")) {
                  tag.putInt("TileX", Mth.floor(x));
                  tag.putInt("TileY", Mth.floor(y));
                  tag.putInt("TileZ", Mth.floor(z));
               }

               try {
                  Entity entity = EntityType.loadEntityRecursive(tag, this.level, e -> e);
                  if (entity != null) {
                     entity.setUUID(UUID.randomUUID());
                     this.level.addFreshEntityWithPassengers(entity);
                     this.undo.spawned.add(entity.getUUID());
                     this.changed++;
                  }
               } catch (RuntimeException ignored) {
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
            BlockPos pos = BlockPos.of(this.undo.positions.getLong(i));
            BlockState old = this.undo.states.get(i);
            CompoundTag be = this.undo.blockEntities.get(i);
            BlockState cur = this.level.getBlockState(pos);
            if (cur != old) {
               if (cur.hasBlockEntity()) {
                  this.level.removeBlockEntity(pos);
               }

               this.level.setBlock(pos, old, 18);
            }

            if (be != null) {
               loadBlockEntity(this.level, pos, old, be);
            }

            this.changed++;
         }

         for (UUID id : this.undo.spawned) {
            Entity e = this.level.getEntity(id);
            if (e != null) {
               e.discard();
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
