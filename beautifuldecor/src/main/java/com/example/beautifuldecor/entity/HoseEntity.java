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
   private static final EntityDataAccessor<Integer> TRAILER_ID = SynchedEntityData.defineId(HoseEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> FLOWING = SynchedEntityData.defineId(HoseEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> DIR = SynchedEntityData.defineId(HoseEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Optional<BlockPos>> TARGET_POS = SynchedEntityData.defineId(HoseEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
   private BlockPos barrel = BlockPos.ZERO;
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
      this.noCulling = true;
      this.setNoGravity(true);
   }

   public static HoseEntity connect(ServerLevel level, BlockPos barrel, Entity target) {
      HoseEntity hose = (HoseEntity)((EntityType)ModEntities.HOSE.get()).create(level);
      hose.barrel = barrel;
      hose.trailerUuid = target.getUUID();
      hose.entityData.set(TRAILER_ID, target.getId());
      hose.entityData.set(DIR, level.getBlockEntity(barrel) instanceof FuelPumpBlockEntity ? 1 : 0);
      Vec3 toward = ((HoseTarget)target).hosePort(1.0F);
      hose.place(level, barrel, toward);
      return hose;
   }

   public static HoseEntity connectBlocks(ServerLevel level, BlockPos a, BlockPos b) {
      HoseEntity hose = (HoseEntity)((EntityType)ModEntities.HOSE.get()).create(level);
      hose.barrel = a;
      hose.entityData.set(TARGET_POS, Optional.of(b));
      boolean aPump = level.getBlockEntity(a) instanceof FuelPumpBlockEntity;
      boolean bPump = level.getBlockEntity(b) instanceof FuelPumpBlockEntity;
      hose.entityData.set(DIR, aPump && !bPump ? 1 : 0);
      hose.place(level, a, Vec3.atCenterOf(b));
      return hose;
   }

   public static HoseEntity connectPump(ServerLevel level, FuelPumpBlockEntity pump, Entity target, Fluid fluid) {
      HoseEntity hose = (HoseEntity)((EntityType)ModEntities.HOSE.get()).create(level);
      hose.barrel = pump.getBlockPos();
      hose.pump = true;
      hose.filter = fluid;
      hose.trailerUuid = target.getUUID();
      hose.entityData.set(TRAILER_ID, target.getId());
      Vec3 h = pump.holster(fluid == ModFluids.DIESEL.get());
      hose.setPos(h.x, h.y, h.z);
      level.addFreshEntity(hose);
      level.playSound(null, h.x, h.y, h.z, SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 1.0F, 0.8F);
      level.playSound(null, h.x, h.y, h.z, SoundEvents.LEVER_CLICK, SoundSource.NEUTRAL, 0.8F, 1.4F);
      return hose;
   }

   public static HoseEntity connectTrailerNozzle(ServerLevel level, Entity trailer, Entity target, Fluid fluid) {
      HoseEntity hose = (HoseEntity)((EntityType)ModEntities.HOSE.get()).create(level);
      hose.barrel = trailer.blockPosition();
      hose.pump = true;
      hose.filter = fluid;
      hose.sourceUuid = trailer.getUUID();
      hose.trailerUuid = target.getUUID();
      hose.entityData.set(TRAILER_ID, target.getId());
      Vec3 h = ((HoseTarget)trailer).hosePort(1.0F);
      hose.setPos(h.x, h.y, h.z);
      level.addFreshEntity(hose);
      level.playSound(null, h.x, h.y, h.z, SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 1.0F, 0.8F);
      level.playSound(null, h.x, h.y, h.z, SoundEvents.LEVER_CLICK, SoundSource.NEUTRAL, 0.8F, 1.4F);
      return hose;
   }

   private void place(ServerLevel level, BlockPos at, Vec3 toward) {
      Vec3 center = Vec3.atBottomCenterOf(at);
      Vec3 d = toward.subtract(center.x, 0.0, center.z);
      double len = Math.hypot(d.x, d.z);
      double nx = len > 1.0E-4 ? d.x / len : 1.0;
      double nz = len > 1.0E-4 ? d.z / len : 0.0;
      this.setPos(center.x + nx * 0.62, at.getY() + 0.55, center.z + nz * 0.62);
      level.addFreshEntity(this);
      level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 1.0F, 0.8F);
   }

   public BlockPos barrelPos() {
      return this.barrel;
   }

   public int trailerId() {
      return (Integer)this.entityData.get(TRAILER_ID);
   }

   public boolean isFlowing() {
      return (Boolean)this.entityData.get(FLOWING);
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
      return (BlockPos)((Optional)this.entityData.get(TARGET_POS)).orElse(null);
   }

   protected void defineSynchedData() {
      this.entityData.define(TRAILER_ID, -1);
      this.entityData.define(FLOWING, Boolean.FALSE);
      this.entityData.define(DIR, 0);
      this.entityData.define(TARGET_POS, Optional.empty());
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.barrel = BlockPos.of(tag.getLong("Barrel"));
      this.trailerUuid = tag.hasUUID("Trailer") ? tag.getUUID("Trailer") : null;
      this.entityData.set(DIR, tag.getInt("Dir") == 1 ? 1 : 0);
      this.active = !tag.contains("Active") || tag.getBoolean("Active");
      if (tag.contains("Target")) {
         this.entityData.set(TARGET_POS, Optional.of(BlockPos.of(tag.getLong("Target"))));
      }

      this.pump = tag.getBoolean("Pump");
      this.sourceUuid = tag.hasUUID("Source") ? tag.getUUID("Source") : null;
      this.served = tag.getInt("Served");
      this.filter = tag.contains("Filter") ? (Fluid)ForgeRegistries.FLUIDS.getValue(new ResourceLocation(tag.getString("Filter"))) : null;
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putLong("Barrel", this.barrel.asLong());
      if (this.trailerUuid != null) {
         tag.putUUID("Trailer", this.trailerUuid);
      }

      tag.putInt("Dir", (Integer)this.entityData.get(DIR));
      tag.putBoolean("Active", this.active);
      BlockPos tb = this.targetBlock();
      if (tb != null) {
         tag.putLong("Target", tb.asLong());
      }

      tag.putBoolean("Pump", this.pump);
      if (this.sourceUuid != null) {
         tag.putUUID("Source", this.sourceUuid);
      }

      tag.putInt("Served", this.served);
      if (this.filter != null) {
         ResourceLocation id = ForgeRegistries.FLUIDS.getKey(this.filter);
         if (id != null) {
            tag.putString("Filter", id.toString());
         }
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return new ClientboundAddEntityPacket(this);
   }

   public boolean isPickable() {
      return true;
   }

   public ItemStack getPickResult() {
      return new ItemStack((ItemLike)ModItems.HOSE.get());
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
         HoseTarget var9 = null;
         Entity targetEntity = null;
         BlockPos tb = this.targetBlock();
         if (tb != null) {
            if (!sl.hasChunkAt(tb)) {
               this.setFlowing(false);
               return;
            }

            if (!(sl.getBlockEntity(tb) instanceof HoseTarget t) || !t.acceptsHose()) {
               this.release("hud.beautifuldecor.hose_barrel_gone");
               return;
            }

            var9 = t;
         } else if (this.trailerUuid != null) {
            Entity e = sl.getEntity(this.trailerUuid);
            if (e instanceof HoseTarget t && !e.isRemoved() && t.acceptsHose()) {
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
            if (targetEntity != null && this.trailerId() != targetEntity.getId()) {
               this.entityData.set(TRAILER_ID, targetEntity.getId());
            }

            HoseTarget own;
            if (this.sourceUuid != null) {
               Entity src = sl.getEntity(this.sourceUuid);
               if (!(src instanceof HoseTarget st) || src.isRemoved()) {
                  this.release("hud.beautifuldecor.pump_hose_snapped");
                  return;
               }

               own = st;
               Vec3 at = st.hosePort(1.0F);
               if (at.distanceToSqr(this.position()) > 1.0E-4) {
                  this.setPos(at.x, at.y, at.z);
               }
            } else {
               if (!sl.hasChunkAt(this.barrel)) {
                  return;
               }

               if (!(sl.getBlockEntity(this.barrel) instanceof HoseTarget st)) {
                  this.release("hud.beautifuldecor.hose_barrel_gone");
                  return;
               }

               own = st;
            }

            if (tb == null) {
               Vec3 port = var9.hosePort(1.0F);
               if (port.distanceTo(this.position()) > (this.sourceUuid != null ? 12.0 : (this.pump ? 8.0 : 16.0))) {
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
      boolean forward = this.pump || (Integer)this.entityData.get(DIR) == 0;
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
            if (moved > 0 && this.tickCount % 4 == 0) {
               this.notifyNear(
                  Component.translatable(
                     "hud.beautifuldecor.pump_counter", new Object[]{this.filter.getFluidType().getDescription(), String.format("%.2f", this.served / 1000.0)}
                  ),
                  10.0
               );
            }

            if (moved > 0 && this.tickCount % 8 == 0) {
               sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BREWING_STAND_BREW, SoundSource.NEUTRAL, 0.5F, 0.7F);
            }
         }
      } else if (stop != null) {
         this.active = false;
         this.setFlowing(false);
         this.notifyNear(Component.translatable(stop), 24.0);
         sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BUCKET_FILL, SoundSource.NEUTRAL, 0.6F, 1.4F);
      } else {
         this.setFlowing(moved > 0);
         if (moved > 0 && this.tickCount % 10 == 0) {
            sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BREWING_STAND_BREW, SoundSource.NEUTRAL, 0.4F, 0.8F);
         }
      }
   }

   private void finishPump(ServerLevel sl, boolean ranDry) {
      Component fluidName = this.filter.getFluidType().getDescription();
      String amount = String.format("%.2f", this.served / 1000.0);
      this.notifyNear(
         ranDry
            ? Component.translatable("hud.beautifuldecor.pump_done_empty", new Object[]{fluidName, amount})
            : Component.translatable("hud.beautifuldecor.pump_done_full", new Object[]{amount, fluidName}),
         10.0
      );
      sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.NEUTRAL, 0.7F, 1.5F);
      sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.LEVER_CLICK, SoundSource.NEUTRAL, 0.8F, 1.0F);
      this.discard();
   }

   private void setFlowing(boolean flowing) {
      if ((Boolean)this.entityData.get(FLOWING) != flowing) {
         this.entityData.set(FLOWING, flowing);
      }
   }

   private void notifyNear(Component message, double radius) {
      if (this.level() instanceof ServerLevel sl) {
         for (ServerPlayer p : sl.players()) {
            if (p.distanceToSqr(this) < radius * radius) {
               p.displayClientMessage(message, true);
            }
         }
      }
   }

   private void release(String messageKey) {
      this.notifyNear(Component.translatable(messageKey), this.pump ? 10.0 : 24.0);
      if (!this.pump) {
         this.spawnAtLocation(new ItemStack((ItemLike)ModItems.HOSE.get()));
      }

      this.discard();
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      if (this.level().isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (this.pump) {
         this.stowNozzle(player);
         return InteractionResult.CONSUME;
      } else if (player.isShiftKeyDown()) {
         int dir = 1 - (Integer)this.entityData.get(DIR);
         this.entityData.set(DIR, dir);
         this.active = true;
         player.displayClientMessage(Component.translatable(dir == 0 ? "hud.beautifuldecor.hose_dir_fill" : "hud.beautifuldecor.hose_dir_drain"), true);
         return InteractionResult.CONSUME;
      } else {
         ItemStack stack = new ItemStack((ItemLike)ModItems.HOSE.get());
         if (this.trailerUuid != null) {
            stack.getOrCreateTag().putUUID("Trailer", this.trailerUuid);
         } else if (this.targetBlock() != null) {
            stack.getOrCreateTag().putLong("Barrel", this.targetBlock().asLong());
         }

         ItemStack inHand = player.getItemInHand(hand);
         if (inHand.isEmpty()) {
            player.setItemInHand(hand, stack);
         } else if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
         }

         player.displayClientMessage(Component.translatable("hud.beautifuldecor.hose_released"), true);
         this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.NEUTRAL, 1.0F, 1.0F);
         this.discard();
         return InteractionResult.CONSUME;
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.isRemoved() && !this.level().isClientSide) {
         if (source.getEntity() instanceof Player player && this.pump) {
            this.stowNozzle(player);
            return true;
         } else if (source.getEntity() instanceof Player player) {
            ItemStack stack = new ItemStack((ItemLike)ModItems.HOSE.get());
            if (!player.getAbilities().instabuild && !player.getInventory().add(stack)) {
               player.drop(stack, false);
            }

            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.NEUTRAL, 1.0F, 1.0F);
            this.discard();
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
         player.displayClientMessage(
            Component.translatable(
               "hud.beautifuldecor.pump_done_stopped", new Object[]{String.format("%.2f", this.served / 1000.0), this.filter.getFluidType().getDescription()}
            ),
            true
         );
      } else {
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.pump_nozzle_back"), true);
      }

      this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.NEUTRAL, 1.0F, 1.2F);
      this.discard();
   }
}
