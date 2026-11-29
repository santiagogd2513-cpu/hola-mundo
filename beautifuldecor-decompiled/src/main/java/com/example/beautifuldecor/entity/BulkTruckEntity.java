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
   private static final EntityDataAccessor<Integer> UNITS = SynchedEntityData.m_135353_(BulkTruckEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> LOAD_KIND = SynchedEntityData.m_135353_(BulkTruckEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Boolean> DUMPING = SynchedEntityData.m_135353_(BulkTruckEntity.class, EntityDataSerializers.f_135035_);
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
      if (stack.m_41619_()) {
         return 0;
      } else if (stack.m_204117_(ItemTags.f_13137_)) {
         return 1;
      } else if (stack.m_150930_(Items.f_41832_)) {
         return 2;
      } else {
         ResourceLocation key = BuiltInRegistries.f_257033_.m_7981_(stack.m_41720_());
         String path = key.m_135815_();
         if (!path.equals("black_concrete") && !path.equals("black_concrete_powder") && !path.equals("blackstone")) {
            return !key.m_135827_().equals("minecraft") || !path.endsWith("_concrete") && !path.endsWith("_concrete_powder") ? 0 : 4;
         } else {
            return 3;
         }
      }
   }

   @Override
   protected void m_8097_() {
      super.m_8097_();
      this.f_19804_.m_135372_(UNITS, 0);
      this.f_19804_.m_135372_(LOAD_KIND, 0);
      this.f_19804_.m_135372_(DUMPING, false);
   }

   public int getUnits() {
      return (Integer)this.f_19804_.m_135370_(UNITS);
   }

   public int getLoadKind() {
      return (Integer)this.f_19804_.m_135370_(LOAD_KIND);
   }

   public boolean isDumping() {
      return (Boolean)this.f_19804_.m_135370_(DUMPING);
   }

   public float getFill() {
      return Mth.m_14036_((float)this.getUnits() / this.capacity(), 0.0F, 1.0F);
   }

   public float getTilt(float partial) {
      return Mth.m_14179_(partial, this.tiltO, this.tilt);
   }

   public float getDrumRot(float partial) {
      return Mth.m_14179_(partial, this.drumRotO, this.drumRot);
   }

   @Override
   public double totalMassKg() {
      return super.totalMassKg() + this.getUnits() * kgPerUnit(this.getLoadKind());
   }

   @Override
   public InteractionResult m_6096_(Player player, InteractionHand hand) {
      ItemStack held = player.m_21120_(hand);
      int kind = kindOf(held);
      if (player.m_20202_() == this || kind == 0) {
         return super.m_6096_(player, hand);
      } else if (this.m_9236_().f_46443_) {
         return InteractionResult.SUCCESS;
      } else if (!this.accepts(kind)) {
         player.m_5661_(Component.m_237115_("hud.beautifuldecor.bulk_refuse"), true);
         return InteractionResult.CONSUME;
      } else {
         String id = BuiltInRegistries.f_257033_.m_7981_(held.m_41720_()).toString();
         if (this.getUnits() > 0 && !id.equals(this.itemId)) {
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.bulk_other"), true);
            return InteractionResult.CONSUME;
         } else {
            int moved = this.addCargo(player, held, id, kind);
            if (player.m_36341_()) {
               for (int i = 0; i < player.m_150109_().m_6643_() && this.getUnits() < this.capacity(); i++) {
                  ItemStack slot = player.m_150109_().m_8020_(i);
                  if (slot != held && ItemStack.m_150942_(slot, held)) {
                     moved += this.addCargo(player, slot, id, kind);
                  }
               }
            }

            if (moved > 0) {
               this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_() + 1.5, this.m_20189_(), SoundEvents.f_11996_, SoundSource.NEUTRAL, 0.8F, 0.9F);
            }

            this.tell(player);
            return InteractionResult.CONSUME;
         }
      }
   }

   private int addCargo(Player player, ItemStack stack, String id, int kind) {
      int room = this.capacity() - this.getUnits();
      int n = Math.min(stack.m_41613_(), room);
      if (n <= 0) {
         return 0;
      } else {
         if (!player.m_150110_().f_35937_) {
            stack.m_41774_(n);
         }

         this.itemId = id;
         this.f_19804_.m_135381_(LOAD_KIND, kind);
         this.f_19804_.m_135381_(UNITS, this.getUnits() + n);
         return n;
      }
   }

   private void tell(Player player) {
      Item item = this.itemId.isEmpty() ? null : (Item)BuiltInRegistries.f_257033_.m_7745_(new ResourceLocation(this.itemId));
      Component name = (Component)(item != null && item != Items.f_41852_ ? item.m_41466_() : Component.m_237115_("hud.beautifuldecor.bulk_empty"));
      player.m_5661_(
         Component.m_237110_(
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
            this.f_19804_.m_135381_(DUMPING, false);
         } else if (this.getUnits() > 0) {
            this.f_19804_.m_135381_(DUMPING, true);
            this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_12312_, SoundSource.NEUTRAL, 0.8F, 0.7F);
         } else {
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.bulk_empty_truck"), true);
         }
      }
   }

   @Override
   public void m_8119_() {
      super.m_8119_();
      this.tiltO = this.tilt;
      float target = this.isDumping() ? 1.0F : 0.0F;
      this.tilt = this.tilt + Mth.m_14036_(target - this.tilt, -0.025F, 0.025F);
      this.drumRotO = this.drumRot;
      boolean running = this.m_6688_() != null;
      float speed = (running ? 0.07F : 0.0F) + (this.getUnits() > 0 ? 0.04F : 0.0F) + (this.isDumping() ? 0.1F : 0.0F);
      this.drumRot += speed;
      if (!this.m_9236_().f_46443_ && this.isDumping()) {
         if (this.getUnits() <= 0) {
            this.f_19804_.m_135381_(DUMPING, false);
         } else if (this.releaseReady() && this.f_19797_ % 2 == 0) {
            this.release(48);
         }
      }
   }

   private void release(int amount) {
      Item item = (Item)BuiltInRegistries.f_257033_.m_7745_(new ResourceLocation(this.itemId));
      int n = Math.min(amount, this.getUnits());
      if (n > 0 && item != Items.f_41852_) {
         float yaw = this.m_146908_() * 0.017453292F;
         double fx = -Mth.m_14031_(yaw);
         double fz = Mth.m_14089_(yaw);
         double d = this.releaseDistance();
         ItemEntity out = new ItemEntity(
            this.m_9236_(), this.m_20185_() - fx * d, this.m_20186_() + 0.9, this.m_20189_() - fz * d, new ItemStack(item, n), -fx * 0.12, 0.05, -fz * 0.12
         );
         out.m_32060_();
         this.m_9236_().m_7967_(out);
         int left = this.getUnits() - n;
         this.f_19804_.m_135381_(UNITS, left);
         if (left <= 0) {
            this.f_19804_.m_135381_(LOAD_KIND, 0);
            this.itemId = "";
         }
      } else {
         this.f_19804_.m_135381_(UNITS, 0);
      }
   }

   @Override
   public void m_142687_(RemovalReason reason) {
      if (!this.m_9236_().f_46443_ && reason.m_146965_() && this.getUnits() > 0 && !this.itemId.isEmpty()) {
         Item item = (Item)BuiltInRegistries.f_257033_.m_7745_(new ResourceLocation(this.itemId));
         int left = this.getUnits();
         this.f_19804_.m_135381_(UNITS, 0);
         if (item != Items.f_41852_) {
            while (left > 0) {
               int n = Math.min(left, item.getMaxStackSize(new ItemStack(item)));
               this.m_19983_(new ItemStack(item, n));
               left -= n;
            }
         }
      }

      super.m_142687_(reason);
   }

   @Override
   protected void m_7378_(CompoundTag tag) {
      super.m_7378_(tag);
      this.itemId = tag.m_128461_("BulkItem");
      int units = Mth.m_14045_(tag.m_128451_("BulkUnits"), 0, this.capacity());
      this.f_19804_.m_135381_(UNITS, units);
      this.f_19804_.m_135381_(LOAD_KIND, units > 0 ? Mth.m_14045_(tag.m_128451_("BulkKind"), 0, 4) : 0);
   }

   @Override
   protected void m_7380_(CompoundTag tag) {
      super.m_7380_(tag);
      tag.m_128359_("BulkItem", this.itemId);
      tag.m_128405_("BulkUnits", this.getUnits());
      tag.m_128405_("BulkKind", this.getLoadKind());
   }

   protected static Vec3 forward(float yawDeg) {
      float yaw = yawDeg * 0.017453292F;
      return new Vec3(-Mth.m_14031_(yaw), 0.0, Mth.m_14089_(yaw));
   }

   protected static SoundEvent start() {
      return (SoundEvent)ModSounds.DELIVERY_TRUCK_START.get();
   }

   @Override
   public double[][] headlightOffsets() {
      return new double[][]{{-0.95, 1.15, 1.5}, {0.95, 1.15, 1.5}};
   }
}
