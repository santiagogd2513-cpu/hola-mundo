package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public abstract class BulkTruckEntity extends VehicleEntity {
   public static final int ACTION_WORK = 10;
   public static final int NONE = 0;
   public static final int SAND = 1;
   public static final int GRAVEL = 2;
   public static final int ASPHALT = 3;
   public static final int CONCRETE = 4;
   private static final EntityDataAccessor<Integer> UNITS = SynchedEntityData.defineId(BulkTruckEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> LOAD_KIND = SynchedEntityData.defineId(BulkTruckEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> DUMPING = SynchedEntityData.defineId(BulkTruckEntity.class, EntityDataSerializers.BOOLEAN);
   private String itemId = "";
   private float tilt;
   private float tiltO;
   private float drumRot;
   private float drumRotO;

   protected BulkTruckEntity(EntityType<? extends BulkTruckEntity> type, Level level) {
      super(type, level);
   }

   public abstract int capacity();

   protected abstract boolean accepts(int var1);

   protected abstract boolean releaseReady();

   protected abstract double releaseDistance();

   public static double kgPerUnit(int kind) {
      return switch (kind) {
         case 1 -> 16.0;
         case 2 -> 17.0;
         case 3 -> 19.0;
         case 4 -> 20.0;
         default -> 0.0;
      };
   }

   public static int kindOf(ItemStack stack) {
      if (stack.isEmpty()) {
         return 0;
      } else if (stack.is(ItemTags.SAND)) {
         return 1;
      } else if (stack.is(Items.GRAVEL)) {
         return 2;
      } else {
         ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
         String path = key.getPath();
         if (!path.equals("black_concrete") && !path.equals("black_concrete_powder") && !path.equals("blackstone")) {
            return !key.getNamespace().equals("minecraft") || !path.endsWith("_concrete") && !path.endsWith("_concrete_powder") ? 0 : 4;
         } else {
            return 3;
         }
      }
   }

   @Override
   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(UNITS, 0);
      this.entityData.define(LOAD_KIND, 0);
      this.entityData.define(DUMPING, false);
   }

   public int getUnits() {
      return (Integer)this.entityData.get(UNITS);
   }

   public int getLoadKind() {
      return (Integer)this.entityData.get(LOAD_KIND);
   }

   public boolean isDumping() {
      return (Boolean)this.entityData.get(DUMPING);
   }

   public float getFill() {
      return Mth.clamp((float)this.getUnits() / this.capacity(), 0.0F, 1.0F);
   }

   public float getTilt(float partial) {
      return Mth.lerp(partial, this.tiltO, this.tilt);
   }

   public float getDrumRot(float partial) {
      return Mth.lerp(partial, this.drumRotO, this.drumRot);
   }

   @Override
   public double totalMassKg() {
      return super.totalMassKg() + this.getUnits() * kgPerUnit(this.getLoadKind());
   }

   @Override
   public InteractionResult interact(Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      int kind = kindOf(held);
      if (player.getVehicle() == this || kind == 0) {
         return super.interact(player, hand);
      } else if (this.level().isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (!this.accepts(kind)) {
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.bulk_refuse"), true);
         return InteractionResult.CONSUME;
      } else {
         String id = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
         if (this.getUnits() > 0 && !id.equals(this.itemId)) {
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.bulk_other"), true);
            return InteractionResult.CONSUME;
         } else {
            int moved = this.addCargo(player, held, id, kind);
            if (player.isSecondaryUseActive()) {
               for (int i = 0; i < player.getInventory().getContainerSize() && this.getUnits() < this.capacity(); i++) {
                  ItemStack slot = player.getInventory().getItem(i);
                  if (slot != held && ItemStack.isSameItemSameTags(slot, held)) {
                     moved += this.addCargo(player, slot, id, kind);
                  }
               }
            }

            if (moved > 0) {
               this.level().playSound(null, this.getX(), this.getY() + 1.5, this.getZ(), SoundEvents.GRAVEL_PLACE, SoundSource.NEUTRAL, 0.8F, 0.9F);
            }

            this.tell(player);
            return InteractionResult.CONSUME;
         }
      }
   }

   private int addCargo(Player player, ItemStack stack, String id, int kind) {
      int room = this.capacity() - this.getUnits();
      int n = Math.min(stack.getCount(), room);
      if (n <= 0) {
         return 0;
      } else {
         if (!player.getAbilities().instabuild) {
            stack.shrink(n);
         }

         this.itemId = id;
         this.entityData.set(LOAD_KIND, kind);
         this.entityData.set(UNITS, this.getUnits() + n);
         return n;
      }
   }

   private void tell(Player player) {
      Item item = this.itemId.isEmpty() ? null : (Item)BuiltInRegistries.ITEM.get(new ResourceLocation(this.itemId));
      Component name = (Component)(item != null && item != Items.AIR ? item.getDescription() : Component.translatable("hud.beautifuldecor.bulk_empty"));
      player.displayClientMessage(
         Component.translatable(
            "hud.beautifuldecor.bulk_cargo",
            new Object[]{this.getUnits(), this.capacity(), String.format("%.1f", this.getUnits() * kgPerUnit(this.getLoadKind()) / 1000.0), name}
         ),
         true
      );
   }

   @Override
   protected void cabAction(ServerPlayer player, int action) {
      if (action == 10) {
         if (this.isDumping()) {
            this.entityData.set(DUMPING, false);
         } else if (this.getUnits() > 0) {
            this.entityData.set(DUMPING, true);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 0.8F, 0.7F);
         } else {
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.bulk_empty_truck"), true);
         }
      }
   }

   @Override
   public void tick() {
      super.tick();
      this.tiltO = this.tilt;
      float target = this.isDumping() ? 1.0F : 0.0F;
      this.tilt = this.tilt + Mth.clamp(target - this.tilt, -0.025F, 0.025F);
      this.drumRotO = this.drumRot;
      boolean running = this.getControllingPassenger() != null;
      float speed = (running ? 0.07F : 0.0F) + (this.getUnits() > 0 ? 0.04F : 0.0F) + (this.isDumping() ? 0.1F : 0.0F);
      this.drumRot += speed;
      if (!this.level().isClientSide && this.isDumping()) {
         if (this.getUnits() <= 0) {
            this.entityData.set(DUMPING, false);
         } else if (this.releaseReady() && this.tickCount % 2 == 0) {
            this.release(48);
         }
      }
   }

   private void release(int amount) {
      Item item = (Item)BuiltInRegistries.ITEM.get(new ResourceLocation(this.itemId));
      int n = Math.min(amount, this.getUnits());
      if (n > 0 && item != Items.AIR) {
         float yaw = this.getYRot() * 0.017453292F;
         double fx = -Mth.sin(yaw);
         double fz = Mth.cos(yaw);
         double d = this.releaseDistance();
         ItemEntity out = new ItemEntity(
            this.level(), this.getX() - fx * d, this.getY() + 0.9, this.getZ() - fz * d, new ItemStack(item, n), -fx * 0.12, 0.05, -fz * 0.12
         );
         out.setDefaultPickUpDelay();
         this.level().addFreshEntity(out);
         int left = this.getUnits() - n;
         this.entityData.set(UNITS, left);
         if (left <= 0) {
            this.entityData.set(LOAD_KIND, 0);
            this.itemId = "";
         }
      } else {
         this.entityData.set(UNITS, 0);
      }
   }

   @Override
   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide && reason.shouldDestroy() && this.getUnits() > 0 && !this.itemId.isEmpty()) {
         Item item = (Item)BuiltInRegistries.ITEM.get(new ResourceLocation(this.itemId));
         int left = this.getUnits();
         this.entityData.set(UNITS, 0);
         if (item != Items.AIR) {
            while (left > 0) {
               int n = Math.min(left, item.getMaxStackSize(new ItemStack(item)));
               this.spawnAtLocation(new ItemStack(item, n));
               left -= n;
            }
         }
      }

      super.remove(reason);
   }

   @Override
   protected void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.itemId = tag.getString("BulkItem");
      int units = Mth.clamp(tag.getInt("BulkUnits"), 0, this.capacity());
      this.entityData.set(UNITS, units);
      this.entityData.set(LOAD_KIND, units > 0 ? Mth.clamp(tag.getInt("BulkKind"), 0, 4) : 0);
   }

   @Override
   protected void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putString("BulkItem", this.itemId);
      tag.putInt("BulkUnits", this.getUnits());
      tag.putInt("BulkKind", this.getLoadKind());
   }

   protected static Vec3 forward(float yawDeg) {
      float yaw = yawDeg * 0.017453292F;
      return new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
   }

   protected static SoundEvent start() {
      return (SoundEvent)ModSounds.DELIVERY_TRUCK_START.get();
   }

   @Override
   public double[][] headlightOffsets() {
      return new double[][]{{-0.95, 1.15, 1.5}, {0.95, 1.15, 1.5}};
   }
}
