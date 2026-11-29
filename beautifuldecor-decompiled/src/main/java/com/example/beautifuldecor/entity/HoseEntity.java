package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.block.entity.FuelPumpBlockEntity;
import com.example.beautifuldecor.init.ModEntities;
import com.example.beautifuldecor.init.ModFluids;
import com.example.beautifuldecor.init.ModItems;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;

public class HoseEntity extends Entity {
   public static final double MAX_LEN = 16.0;
   private static final int RATE = 25;
   public static final double PUMP_LEN = 8.0;
   public static final double AIR_LEN = 12.0;
   private static final int RATE_PUMP = 50;
   private static final EntityDataAccessor<Integer> TRAILER_ID = SynchedEntityData.m_135353_(HoseEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Boolean> FLOWING = SynchedEntityData.m_135353_(HoseEntity.class, EntityDataSerializers.f_135035_);
   private static final EntityDataAccessor<Integer> DIR = SynchedEntityData.m_135353_(HoseEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Optional<BlockPos>> TARGET_POS = SynchedEntityData.m_135353_(HoseEntity.class, EntityDataSerializers.f_135039_);
   private BlockPos barrel = BlockPos.f_121853_;
   @Nullable
   private UUID trailerUuid;
   private boolean active = true;
   private int missing;
   private boolean pump;
   @Nullable
   private UUID sourceUuid;
   @Nullable
   private Fluid filter;
   private int served;

   public HoseEntity(EntityType<? extends HoseEntity> type, Level level) {
      super(type, level);
      this.f_19811_ = true;
      this.m_20242_(true);
   }

   public static HoseEntity connect(ServerLevel level, BlockPos barrel, Entity target) {
      HoseEntity hose = (HoseEntity)((EntityType)ModEntities.HOSE.get()).m_20615_(level);
      hose.barrel = barrel;
      hose.trailerUuid = target.m_20148_();
      hose.f_19804_.m_135381_(TRAILER_ID, target.m_19879_());
      hose.f_19804_.m_135381_(DIR, level.m_7702_(barrel) instanceof FuelPumpBlockEntity ? 1 : 0);
      Vec3 toward = ((HoseTarget)target).hosePort(1.0F);
      hose.place(level, barrel, toward);
      return hose;
   }

   public static HoseEntity connectBlocks(ServerLevel level, BlockPos a, BlockPos b) {
      HoseEntity hose = (HoseEntity)((EntityType)ModEntities.HOSE.get()).m_20615_(level);
      hose.barrel = a;
      hose.f_19804_.m_135381_(TARGET_POS, Optional.of(b));
      boolean aPump = level.m_7702_(a) instanceof FuelPumpBlockEntity;
      boolean bPump = level.m_7702_(b) instanceof FuelPumpBlockEntity;
      hose.f_19804_.m_135381_(DIR, aPump && !bPump ? 1 : 0);
      hose.place(level, a, Vec3.m_82512_(b));
      return hose;
   }

   public static HoseEntity connectPump(ServerLevel level, FuelPumpBlockEntity pump, Entity target, Fluid fluid) {
      HoseEntity hose = (HoseEntity)((EntityType)ModEntities.HOSE.get()).m_20615_(level);
      hose.barrel = pump.m_58899_();
      hose.pump = true;
      hose.filter = fluid;
      hose.trailerUuid = target.m_20148_();
      hose.f_19804_.m_135381_(TRAILER_ID, target.m_19879_());
      Vec3 h = pump.holster(fluid == ModFluids.DIESEL.get());
      hose.m_6034_(h.f_82479_, h.f_82480_, h.f_82481_);
      level.m_7967_(hose);
      level.m_6263_(null, h.f_82479_, h.f_82480_, h.f_82481_, SoundEvents.f_11745_, SoundSource.NEUTRAL, 1.0F, 0.8F);
      level.m_6263_(null, h.f_82479_, h.f_82480_, h.f_82481_, SoundEvents.f_12088_, SoundSource.NEUTRAL, 0.8F, 1.4F);
      return hose;
   }

   public static HoseEntity connectTrailerNozzle(ServerLevel level, Entity trailer, Entity target, Fluid fluid) {
      HoseEntity hose = (HoseEntity)((EntityType)ModEntities.HOSE.get()).m_20615_(level);
      hose.barrel = trailer.m_20183_();
      hose.pump = true;
      hose.filter = fluid;
      hose.sourceUuid = trailer.m_20148_();
      hose.trailerUuid = target.m_20148_();
      hose.f_19804_.m_135381_(TRAILER_ID, target.m_19879_());
      Vec3 h = ((HoseTarget)trailer).hosePort(1.0F);
      hose.m_6034_(h.f_82479_, h.f_82480_, h.f_82481_);
      level.m_7967_(hose);
      level.m_6263_(null, h.f_82479_, h.f_82480_, h.f_82481_, SoundEvents.f_11745_, SoundSource.NEUTRAL, 1.0F, 0.8F);
      level.m_6263_(null, h.f_82479_, h.f_82480_, h.f_82481_, SoundEvents.f_12088_, SoundSource.NEUTRAL, 0.8F, 1.4F);
      return hose;
   }

   private void place(ServerLevel level, BlockPos at, Vec3 toward) {
      Vec3 center = Vec3.m_82539_(at);
      Vec3 d = toward.m_82492_(center.f_82479_, 0.0, center.f_82481_);
      double len = Math.hypot(d.f_82479_, d.f_82481_);
      double nx = len > 1.0E-4 ? d.f_82479_ / len : 1.0;
      double nz = len > 1.0E-4 ? d.f_82481_ / len : 0.0;
      this.m_6034_(center.f_82479_ + nx * 0.62, at.m_123342_() + 0.55, center.f_82481_ + nz * 0.62);
      level.m_7967_(this);
      level.m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11745_, SoundSource.NEUTRAL, 1.0F, 0.8F);
   }

   public BlockPos barrelPos() {
      return this.barrel;
   }

   public int trailerId() {
      return (Integer)this.f_19804_.m_135370_(TRAILER_ID);
   }

   public boolean isFlowing() {
      return (Boolean)this.f_19804_.m_135370_(FLOWING);
   }

   public boolean isPump() {
      return this.pump;
   }

   @Nullable
   public Fluid pumpFluid() {
      return this.filter;
   }

   @Nullable
   public BlockPos targetBlock() {
      return (BlockPos)((Optional)this.f_19804_.m_135370_(TARGET_POS)).orElse(null);
   }

   protected void m_8097_() {
      this.f_19804_.m_135372_(TRAILER_ID, -1);
      this.f_19804_.m_135372_(FLOWING, Boolean.FALSE);
      this.f_19804_.m_135372_(DIR, 0);
      this.f_19804_.m_135372_(TARGET_POS, Optional.empty());
   }

   protected void m_7378_(CompoundTag tag) {
      this.barrel = BlockPos.m_122022_(tag.m_128454_("Barrel"));
      this.trailerUuid = tag.m_128403_("Trailer") ? tag.m_128342_("Trailer") : null;
      this.f_19804_.m_135381_(DIR, tag.m_128451_("Dir") == 1 ? 1 : 0);
      this.active = !tag.m_128441_("Active") || tag.m_128471_("Active");
      if (tag.m_128441_("Target")) {
         this.f_19804_.m_135381_(TARGET_POS, Optional.of(BlockPos.m_122022_(tag.m_128454_("Target"))));
      }

      this.pump = tag.m_128471_("Pump");
      this.sourceUuid = tag.m_128403_("Source") ? tag.m_128342_("Source") : null;
      this.served = tag.m_128451_("Served");
      this.filter = tag.m_128441_("Filter") ? (Fluid)ForgeRegistries.FLUIDS.getValue(new ResourceLocation(tag.m_128461_("Filter"))) : null;
   }

   protected void m_7380_(CompoundTag tag) {
      tag.m_128356_("Barrel", this.barrel.m_121878_());
      if (this.trailerUuid != null) {
         tag.m_128362_("Trailer", this.trailerUuid);
      }

      tag.m_128405_("Dir", (Integer)this.f_19804_.m_135370_(DIR));
      tag.m_128379_("Active", this.active);
      BlockPos tb = this.targetBlock();
      if (tb != null) {
         tag.m_128356_("Target", tb.m_121878_());
      }

      tag.m_128379_("Pump", this.pump);
      if (this.sourceUuid != null) {
         tag.m_128362_("Source", this.sourceUuid);
      }

      tag.m_128405_("Served", this.served);
      if (this.filter != null) {
         ResourceLocation id = ForgeRegistries.FLUIDS.getKey(this.filter);
         if (id != null) {
            tag.m_128359_("Filter", id.toString());
         }
      }
   }

   public Packet<ClientGamePacketListener> m_5654_() {
      return new ClientboundAddEntityPacket(this);
   }

   public boolean m_6087_() {
      return true;
   }

   public ItemStack m_142340_() {
      return new ItemStack((ItemLike)ModItems.HOSE.get());
   }

   public void m_8119_() {
      super.m_8119_();
      if (!this.m_9236_().f_46443_ && this.m_9236_() instanceof ServerLevel sl) {
         HoseTarget var9 = null;
         Entity targetEntity = null;
         BlockPos tb = this.targetBlock();
         if (tb != null) {
            if (!sl.m_46805_(tb)) {
               this.setFlowing(false);
               return;
            }

            if (!(sl.m_7702_(tb) instanceof HoseTarget t) || !t.acceptsHose()) {
               this.release("hud.beautifuldecor.hose_barrel_gone");
               return;
            }

            var9 = t;
         } else if (this.trailerUuid != null) {
            Entity e = sl.m_8791_(this.trailerUuid);
            if (e instanceof HoseTarget t && !e.m_213877_() && t.acceptsHose()) {
               var9 = t;
               targetEntity = e;
            }
         }

         if (var9 == null) {
            if (++this.missing > (this.pump ? 40 : 1200)) {
               this.release(this.pump ? "hud.beautifuldecor.pump_hose_snapped" : "hud.beautifuldecor.hose_snapped");
            }

            this.setFlowing(false);
         } else {
            this.missing = 0;
            if (targetEntity != null && this.trailerId() != targetEntity.m_19879_()) {
               this.f_19804_.m_135381_(TRAILER_ID, targetEntity.m_19879_());
            }

            HoseTarget own;
            if (this.sourceUuid != null) {
               Entity src = sl.m_8791_(this.sourceUuid);
               if (!(src instanceof HoseTarget st) || src.m_213877_()) {
                  this.release("hud.beautifuldecor.pump_hose_snapped");
                  return;
               }

               own = st;
               Vec3 at = st.hosePort(1.0F);
               if (at.m_82557_(this.m_20182_()) > 1.0E-4) {
                  this.m_6034_(at.f_82479_, at.f_82480_, at.f_82481_);
               }
            } else {
               if (!sl.m_46805_(this.barrel)) {
                  return;
               }

               if (!(sl.m_7702_(this.barrel) instanceof HoseTarget st)) {
                  this.release("hud.beautifuldecor.hose_barrel_gone");
                  return;
               }

               own = st;
            }

            if (tb == null) {
               Vec3 port = var9.hosePort(1.0F);
               if (port.m_82554_(this.m_20182_()) > (this.sourceUuid != null ? 12.0 : (this.pump ? 8.0 : 16.0))) {
                  this.release(this.pump ? "hud.beautifuldecor.pump_hose_snapped" : "hud.beautifuldecor.hose_snapped");
                  return;
               }
            }

            if (!this.active) {
               this.setFlowing(false);
            } else {
               this.transfer(sl, own, var9);
            }
         }
      }
   }

   private FluidStack drainFrom(HoseTarget src, int max, boolean simulate) {
      return this.pump && this.filter != null ? src.hoseDrainFluid(this.filter, max, simulate) : src.hoseDrain(max, simulate);
   }

   private void transfer(ServerLevel sl, HoseTarget own, HoseTarget other) {
      boolean forward = this.pump || (Integer)this.f_19804_.m_135370_(DIR) == 0;
      HoseTarget src = forward ? own : other;
      HoseTarget dst = forward ? other : own;
      int rate = this.pump ? 50 : 25;
      int moved = 0;
      String stop = null;
      boolean ranDry = false;
      FluidStack out = this.drainFrom(src, rate, true);
      if (out.isEmpty()) {
         ranDry = true;
         stop = forward ? "hud.beautifuldecor.hose_barrel_empty" : "hud.beautifuldecor.hose_trailer_empty";
      } else {
         int in = dst.hoseFill(out, true);
         if (in <= 0) {
            stop = dst.hoseAccepts(out)
               ? (forward ? "hud.beautifuldecor.hose_trailer_full" : "hud.beautifuldecor.hose_barrel_full")
               : "hud.beautifuldecor.hose_incompatible";
         } else {
            FluidStack real = this.drainFrom(src, in, false);
            moved = dst.hoseFill(real, false);
         }
      }

      if (this.pump) {
         this.served += moved;
         if (stop != null) {
            this.finishPump(sl, ranDry);
         } else {
            this.setFlowing(moved > 0);
            if (moved > 0 && this.f_19797_ % 4 == 0) {
               this.notifyNear(
                  Component.m_237110_(
                     "hud.beautifuldecor.pump_counter", new Object[]{this.filter.getFluidType().getDescription(), String.format("%.2f", this.served / 1000.0)}
                  ),
                  10.0
               );
            }

            if (moved > 0 && this.f_19797_ % 8 == 0) {
               sl.m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11772_, SoundSource.NEUTRAL, 0.5F, 0.7F);
            }
         }
      } else if (stop != null) {
         this.active = false;
         this.setFlowing(false);
         this.notifyNear(Component.m_237115_(stop), 24.0);
         sl.m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11781_, SoundSource.NEUTRAL, 0.6F, 1.4F);
      } else {
         this.setFlowing(moved > 0);
         if (moved > 0 && this.f_19797_ % 10 == 0) {
            sl.m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11772_, SoundSource.NEUTRAL, 0.4F, 0.8F);
         }
      }
   }

   private void finishPump(ServerLevel sl, boolean ranDry) {
      Component fluidName = this.filter.getFluidType().getDescription();
      String amount = String.format("%.2f", this.served / 1000.0);
      this.notifyNear(
         ranDry
            ? Component.m_237110_("hud.beautifuldecor.pump_done_empty", new Object[]{fluidName, amount})
            : Component.m_237110_("hud.beautifuldecor.pump_done_full", new Object[]{amount, fluidName}),
         10.0
      );
      sl.m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_12011_, SoundSource.NEUTRAL, 0.7F, 1.5F);
      sl.m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_12088_, SoundSource.NEUTRAL, 0.8F, 1.0F);
      this.m_146870_();
   }

   private void setFlowing(boolean flowing) {
      if ((Boolean)this.f_19804_.m_135370_(FLOWING) != flowing) {
         this.f_19804_.m_135381_(FLOWING, flowing);
      }
   }

   private void notifyNear(Component message, double radius) {
      if (this.m_9236_() instanceof ServerLevel sl) {
         for (ServerPlayer p : sl.m_6907_()) {
            if (p.m_20280_(this) < radius * radius) {
               p.m_5661_(message, true);
            }
         }
      }
   }

   private void release(String messageKey) {
      this.notifyNear(Component.m_237115_(messageKey), this.pump ? 10.0 : 24.0);
      if (!this.pump) {
         this.m_19983_(new ItemStack((ItemLike)ModItems.HOSE.get()));
      }

      this.m_146870_();
   }

   public InteractionResult m_6096_(Player player, InteractionHand hand) {
      if (this.m_9236_().f_46443_) {
         return InteractionResult.SUCCESS;
      } else if (this.pump) {
         this.stowNozzle(player);
         return InteractionResult.CONSUME;
      } else if (player.m_6144_()) {
         int dir = 1 - (Integer)this.f_19804_.m_135370_(DIR);
         this.f_19804_.m_135381_(DIR, dir);
         this.active = true;
         player.m_5661_(Component.m_237115_(dir == 0 ? "hud.beautifuldecor.hose_dir_fill" : "hud.beautifuldecor.hose_dir_drain"), true);
         return InteractionResult.CONSUME;
      } else {
         ItemStack stack = new ItemStack((ItemLike)ModItems.HOSE.get());
         if (this.trailerUuid != null) {
            stack.m_41784_().m_128362_("Trailer", this.trailerUuid);
         } else if (this.targetBlock() != null) {
            stack.m_41784_().m_128356_("Barrel", this.targetBlock().m_121878_());
         }

         ItemStack inHand = player.m_21120_(hand);
         if (inHand.m_41619_()) {
            player.m_21008_(hand, stack);
         } else if (!player.m_150109_().m_36054_(stack)) {
            player.m_36176_(stack, false);
         }

         player.m_5661_(Component.m_237115_("hud.beautifuldecor.hose_released"), true);
         this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11794_, SoundSource.NEUTRAL, 1.0F, 1.0F);
         this.m_146870_();
         return InteractionResult.CONSUME;
      }
   }

   public boolean m_6469_(DamageSource source, float amount) {
      if (!this.m_213877_() && !this.m_9236_().f_46443_) {
         if (source.m_7639_() instanceof Player player && this.pump) {
            this.stowNozzle(player);
            return true;
         } else if (source.m_7639_() instanceof Player player) {
            ItemStack stack = new ItemStack((ItemLike)ModItems.HOSE.get());
            if (!player.m_150110_().f_35937_ && !player.m_150109_().m_36054_(stack)) {
               player.m_36176_(stack, false);
            }

            this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11794_, SoundSource.NEUTRAL, 1.0F, 1.0F);
            this.m_146870_();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private void stowNozzle(Player player) {
      if (this.served > 0 && this.filter != null) {
         player.m_5661_(
            Component.m_237110_(
               "hud.beautifuldecor.pump_done_stopped", new Object[]{String.format("%.2f", this.served / 1000.0), this.filter.getFluidType().getDescription()}
            ),
            true
         );
      } else {
         player.m_5661_(Component.m_237115_("hud.beautifuldecor.pump_nozzle_back"), true);
      }

      this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11794_, SoundSource.NEUTRAL, 1.0F, 1.2F);
      this.m_146870_();
   }
}
