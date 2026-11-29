package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.init.ModFluids;
import com.example.beautifuldecor.init.ModItems;
import com.example.beautifuldecor.item.HoseItem;
import com.example.beautifuldecor.item.PumpNozzleItem;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.templates.FluidTank;

public class TrailerEntity extends Entity implements HoseTarget {
   public static final int CARGO = 0;
   public static final int LOGS = 1;
   public static final int TANK = 2;
   public static final int CARRIER = 3;
   public static final double AXLE_BACK = 10.0;
   public static final double AXLE_BACK_CARRIER = 13.25;
   private static final double WHEEL_RADIUS = 0.5;
   private static final double MAX_ARTICULATION = 82.0;
   public static final int MAX_LOGS = 440;
   private static final int LOG_KG = 100;
   public static final int TANK_CAPACITY = 32000;
   private static final int CARGO_ROWS = 6;
   private static final int EMPTY_KG = 6500;
   private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(TrailerEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> TRACTOR_ID = SynchedEntityData.defineId(TrailerEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<String> LOG_PILE = SynchedEntityData.defineId(TrailerEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<String> FLUID_ID = SynchedEntityData.defineId(TrailerEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Integer> RAMP = SynchedEntityData.defineId(TrailerEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> FLUID_AMOUNT = SynchedEntityData.defineId(TrailerEntity.class, EntityDataSerializers.INT);
   private static final VehicleHull.Spec HULL = new VehicleHull.Spec(2.6, 11.6, -5.8, 3.0);
   private static final VehicleHull.Spec HULL_CARRIER = new VehicleHull.Spec(2.8, 16.3, -8.15, 6.4);
   public static final double DECK_END = 16.25;
   private static final double[] SLOT_D = new double[]{3.3, 8.4, 13.5};
   private static final double[] DECK_H = new double[]{1.1875, 3.75};
   private static final double[] RAMP_LEN = new double[]{4.0, 8.5};
   private static final double GROUND_LEN = 2.5;
   private static final double GLIDE = 0.28;
   private static final float RAMP_SPEED = 0.02F;
   private final List<Item> logs = new ArrayList<>();
   private final SimpleContainer storage = new TrailerEntity.Box(this, 6);
   private final FluidTank tank = new FluidTank(32000);
   private BlockState[] pileStates = new BlockState[0];
   private float wheelRot;
   private float wheelRotO;
   private float pitch;
   private float pitchO;
   private int age;
   private double vy;
   private final Set<VehicleEntity> carried = new HashSet<>();
   private float rampLow;
   private float rampLowO;
   private float rampHigh;
   private float rampHighO;

   public TrailerEntity(EntityType<? extends TrailerEntity> type, Level level) {
      super(type, level);
      this.noCulling = true;
   }

   protected void defineSynchedData() {
      this.entityData.define(KIND, 0);
      this.entityData.define(RAMP, 0);
      this.entityData.define(TRACTOR_ID, -1);
      this.entityData.define(LOG_PILE, "");
      this.entityData.define(FLUID_ID, "");
      this.entityData.define(FLUID_AMOUNT, 0);
   }

   public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
      super.onSyncedDataUpdated(key);
      if (LOG_PILE.equals(key) && this.level().isClientSide) {
         this.rebuildPile((String)this.entityData.get(LOG_PILE));
      }
   }

   public int getKind() {
      return (Integer)this.entityData.get(KIND);
   }

   public void setKind(int kind) {
      this.entityData.set(KIND, Mth.clamp(kind, 0, 3));
   }

   private VehicleHull.Spec hull() {
      return this.getKind() == 3 ? HULL_CARRIER : HULL;
   }

   public double axleBack() {
      return this.getKind() == 3 ? 13.25 : 10.0;
   }

   public boolean isCoupled() {
      return (Integer)this.entityData.get(TRACTOR_ID) >= 0;
   }

   @Nullable
   public SemiTruckEntity getTractor() {
      int id = (Integer)this.entityData.get(TRACTOR_ID);
      if (id < 0) {
         return null;
      } else {
         return this.level().getEntity(id) instanceof SemiTruckEntity t && !t.isRemoved() ? t : null;
      }
   }

   public void setTractor(SemiTruckEntity tractor) {
      this.entityData.set(TRACTOR_ID, tractor.getId());
      this.pushMass(tractor);
   }

   public void release() {
      this.entityData.set(TRACTOR_ID, -1);
      this.setDeltaMovement(Vec3.ZERO);
   }

   public float getWheelRot(float partialTick) {
      return Mth.lerp(partialTick, this.wheelRotO, this.wheelRot);
   }

   public float getPitch(float partialTick) {
      return Mth.lerp(partialTick, this.pitchO, this.pitch);
   }

   public BlockState[] getPileStates() {
      return this.pileStates;
   }

   public FluidStack getFluid() {
      return this.tank.getFluid();
   }

   public int totalKg() {
      return switch (this.getKind()) {
         case 1 -> 6500 + this.logs.size() * 100;
         case 2 -> 6500 + this.tank.getFluidAmount();
         case 3 -> {
            double kg = 9000.0;

            for (VehicleEntity car : this.carried) {
               if (!car.isRemoved() && car.getCarrierId() == this.getId()) {
                  kg += car.totalMassKg();
               }
            }

            yield (int)kg;
         }
         default -> 6500 + this.cargoItems();
      };
   }

   private int cargoItems() {
      int n = 0;

      for (int i = 0; i < this.storage.getContainerSize(); i++) {
         n += this.storage.getItem(i).getCount();
      }

      return n;
   }

   private void pushMass(SemiTruckEntity tractor) {
      if (!this.level().isClientSide) {
         tractor.setTrailerKg(this.totalKg());
      }
   }

   public void follow(SemiTruckEntity tractor) {
      this.xo = this.getX();
      this.yo = this.getY();
      this.zo = this.getZ();
      this.xOld = this.xo;
      this.yOld = this.yo;
      this.zOld = this.zo;
      this.yRotO = this.getYRot();
      this.pitchO = this.pitch;
      this.wheelRotO = this.wheelRot;
      this.age++;
      double L = this.axleBack();
      Vec3 pin = tractor.hitchPoint();
      double yawRad = Math.toRadians(this.getYRot());
      double ax = this.getX() + Math.sin(yawRad) * L;
      double az = this.getZ() - Math.cos(yawRad) * L;
      double dx = ax - pin.x;
      double dz = az - pin.z;
      double len = Math.sqrt(dx * dx + dz * dz);
      float newYaw;
      if (!(len < 0.001) && !(len > L * 1.6)) {
         newYaw = (float)Math.toDegrees(Math.atan2(dx, -dz));
      } else {
         newYaw = tractor.getYRot();
      }

      float rel = Mth.wrapDegrees(newYaw - tractor.getYRot());
      rel = (float)Mth.clamp(rel, -82.0, 82.0);
      newYaw = tractor.getYRot() + rel;
      double moved = Math.sqrt(
         (pin.x - this.xo) * (pin.x - this.xo) + (pin.z - this.zo) * (pin.z - this.zo)
      );
      double dirX = -Math.sin(Math.toRadians(newYaw));
      double dirZ = Math.cos(Math.toRadians(newYaw));
      double along = (pin.x - this.xo) * dirX + (pin.z - this.zo) * dirZ;
      if (moved > 1.0E-4) {
         this.wheelRot = this.wheelRot + (float)Mth.clamp(Math.signum(along) * moved / 0.5, -2.2, 2.2);
      }

      this.setYRot(newYaw);
      this.setXRot(0.0F);
      this.setPos(pin.x, pin.y, pin.z);
      VehicleHull.refresh(this, this.hull());
      double yawNow = Math.toRadians(newYaw);
      double rx = pin.x + Math.sin(yawNow) * L;
      double rz = pin.z - Math.cos(yawNow) * L;
      double ground = this.groundAt(rx, pin.y + 1.2, rz, pin.y - 3.0);
      float target = (float)Math.toDegrees(Math.atan2(ground - pin.y, L));
      target = Mth.clamp(target, -18.0F, 18.0F);
      this.pitch = this.pitch + (target - this.pitch) * 0.25F;
      this.tickRamp();
      this.cargoTick(pin);
      if (!this.level().isClientSide && this.age % 10 == 0) {
         tractor.setTrailerKg(this.totalKg());
      }
   }

   private double groundAt(double x, double fromY, double z, double floorY) {
      MutableBlockPos pos = new MutableBlockPos();
      int bx = Mth.floor(x);
      int bz = Mth.floor(z);

      for (int by = Mth.floor(fromY); by >= Mth.floor(floorY); by--) {
         pos.set(bx, by, bz);
         BlockState state = this.level().getBlockState(pos);
         VoxelShape shape = state.getCollisionShape(this.level(), pos);
         if (!shape.isEmpty()) {
            return by + shape.max(Axis.Y);
         }
      }

      return floorY;
   }

   public void tick() {
      if (!this.isCoupled()) {
         super.tick();
         this.pitchO = this.pitch;
         this.pitch = this.pitch + (0.0F - this.pitch) * 0.2F;
         this.wheelRotO = this.wheelRot;
         if (!this.level().isClientSide) {
            this.settle();
            this.syncFluid();
         }

         VehicleHull.refresh(this, this.hull());
         if (this.getKind() == 3) {
            this.age++;
            this.tickRamp();
            this.cargoTick(this.position());
         }
      } else {
         if (!this.level().isClientSide) {
            SemiTruckEntity t = this.getTractor();
            if (t == null || t.getTrailerId() != this.getId()) {
               this.release();
            }
         }
      }
   }

   private void settle() {
      if (this.onGround()) {
         this.vy = -0.04;
      } else {
         this.vy = (this.vy - 0.0375) * 0.99;
      }

      this.setDeltaMovement(0.0, this.vy, 0.0);
      if (!this.onGround() || this.level().getGameTime() % 40L == 0L) {
         this.move(MoverType.SELF, this.getDeltaMovement());
      }
   }

   public void move(MoverType type, Vec3 delta) {
      VehicleHull.refresh(this, this.hull());
      super.move(type, delta);
      VehicleHull.fixPosition(this, this.hull());
   }

   public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
      if (!this.isCoupled()) {
         this.setPos(x, y, z);
         this.setRot(yRot, xRot);
         VehicleHull.refresh(this, this.hull());
      }
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      if (this.level().isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (player instanceof ServerPlayer sp) {
         ItemStack held = player.getItemInHand(hand);
         if (held.getItem() instanceof HoseItem) {
            return HoseItem.onTarget(sp, hand, held, this);
         } else {
            switch (this.getKind()) {
               case 1:
                  this.useLogs(sp, hand, held);
                  break;
               case 2:
                  this.useTank(sp, hand, held);
                  break;
               case 3:
                  this.cycleRamp(sp);
                  break;
               default:
                  this.useCargo(sp, hand, held);
            }

            if (this.getTractor() != null) {
               this.getTractor().setTrailerKg(this.totalKg());
            }

            return InteractionResult.CONSUME;
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   private void useCargo(ServerPlayer sp, InteractionHand hand, ItemStack held) {
      if (held.isEmpty()) {
         sp.openMenu(
            new SimpleMenuProvider(
               (id, inv, who) -> new ChestMenu(VehicleStorage.menuType(6), id, inv, this.storage, 6),
               Component.translatable("container.beautifuldecor.storage.trailer_cargo")
            )
         );
         this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.IRON_DOOR_OPEN, SoundSource.NEUTRAL, 0.6F, 0.9F);
      } else {
         int moved = 0;
         if (sp.isSecondaryUseActive()) {
            for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
               ItemStack s = sp.getInventory().getItem(i);
               if (!s.isEmpty() && ItemStack.isSameItemSameTags(s, held)) {
                  int before = s.getCount();
                  ItemStack rest = this.storage.addItem(s.copy());
                  moved += before - rest.getCount();
                  sp.getInventory().setItem(i, rest);
               }
            }
         } else {
            int before = held.getCount();
            ItemStack rest = this.storage.addItem(held.copy());
            moved = before - rest.getCount();
            if (!sp.getAbilities().instabuild) {
               sp.setItemInHand(hand, rest);
            }
         }

         if (moved > 0) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.5F, 1.0F);
            sp.displayClientMessage(Component.translatable("hud.beautifuldecor.trailer_loaded", new Object[]{moved, held.getHoverName()}), true);
         } else {
            sp.displayClientMessage(Component.translatable("hud.beautifuldecor.trailer_full"), true);
         }
      }
   }

   private void useLogs(ServerPlayer player, InteractionHand hand, ItemStack held) {
      if (held.is(ItemTags.LOGS)) {
         int want = player.isSecondaryUseActive() ? held.getCount() : 1;
         int space = 440 - this.logs.size();
         int n = Math.min(want, space);
         if (n <= 0) {
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.trailer_full"), true);
            return;
         }

         for (int i = 0; i < n; i++) {
            this.logs.add(held.getItem());
         }

         if (!player.getAbilities().instabuild) {
            held.shrink(n);
         }

         this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 0.8F, 0.9F);
         this.syncLogs();
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.trailer_logs", new Object[]{this.logs.size(), 440}), true);
      } else if (held.isEmpty() && !this.logs.isEmpty()) {
         Item last = this.logs.get(this.logs.size() - 1);
         int nx = 0;

         for (int max = player.isSecondaryUseActive() ? last.getMaxStackSize() : 1; nx < max && !this.logs.isEmpty() && this.logs.get(this.logs.size() - 1) == last; nx++) {
            this.logs.remove(this.logs.size() - 1);
         }

         ItemStack out = new ItemStack(last, nx);
         if (!player.getInventory().add(out)) {
            player.drop(out, false);
         }

         this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WOOD_BREAK, SoundSource.NEUTRAL, 0.6F, 1.1F);
         this.syncLogs();
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.trailer_logs", new Object[]{this.logs.size(), 440}), true);
      } else {
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.trailer_logs", new Object[]{this.logs.size(), 440}), true);
      }
   }

   private void syncLogs() {
      StringBuilder sb = new StringBuilder();
      Item cur = null;
      int n = 0;

      for (Item item : this.logs) {
         if (item != cur) {
            if (cur != null) {
               sb.append(BuiltInRegistries.ITEM.getKey(cur)).append('=').append(n).append(';');
            }

            cur = item;
            n = 0;
         }

         n++;
      }

      if (cur != null) {
         sb.append(BuiltInRegistries.ITEM.getKey(cur)).append('=').append(n).append(';');
      }

      this.entityData.set(LOG_PILE, sb.toString());
   }

   private void rebuildPile(String text) {
      List<BlockState> list = new ArrayList<>();

      for (String part : text.split(";")) {
         int eq = part.indexOf(61);
         if (eq > 0) {
            ResourceLocation id = ResourceLocation.tryParse(part.substring(0, eq));

            int n;
            try {
               n = Integer.parseInt(part.substring(eq + 1));
            } catch (NumberFormatException ignored) {
               continue;
            }

            if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
               Item item = (Item)BuiltInRegistries.ITEM.get(id);
               if (item instanceof BlockItem bi) {
                  BlockState state = bi.getBlock().defaultBlockState();
                  if (state.hasProperty(RotatedPillarBlock.AXIS)) {
                     state = (BlockState)state.setValue(RotatedPillarBlock.AXIS, Axis.Z);
                  }

                  for (int i = 0; i < n && list.size() < 440; i++) {
                     list.add(state);
                  }
               }
            }
         }
      }

      this.pileStates = list.toArray(new BlockState[0]);
   }

   public int getRamp() {
      return (Integer)this.entityData.get(RAMP);
   }

   public float getRampLow(float partialTick) {
      return Mth.lerp(partialTick, this.rampLowO, this.rampLow);
   }

   public float getRampHigh(float partialTick) {
      return Mth.lerp(partialTick, this.rampHighO, this.rampHigh);
   }

   private static float rampAngle(int deck) {
      return (float)Math.asin(DECK_H[deck] / RAMP_LEN[deck]);
   }

   private void tickRamp() {
      this.rampLowO = this.rampLow;
      this.rampHighO = this.rampHigh;
      int state = this.getRamp();
      float lowGoal = state == 1 ? rampAngle(0) : 0.0F;
      float highGoal = state == 2 ? rampAngle(1) : 0.0F;
      this.rampLow = this.rampLow + Mth.clamp(lowGoal - this.rampLow, -0.02F, 0.02F);
      this.rampHigh = this.rampHigh + Mth.clamp(highGoal - this.rampHigh, -0.02F, 0.02F);
   }

   private boolean rampReady(int deck) {
      return this.getRamp() == deck + 1 && Math.abs((deck == 0 ? this.rampLow : this.rampHigh) - rampAngle(deck)) < 0.02F;
   }

   public void cycleRamp(ServerPlayer player) {
      if (this.getKind() != 3) {
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.ramp_none"), true);
      } else {
         for (VehicleEntity car : this.carried) {
            if (car.carryDir != 0) {
               player.displayClientMessage(Component.translatable("hud.beautifuldecor.ramp_busy"), true);
               return;
            }
         }

         int next = (this.getRamp() + 1) % 3;
         this.entityData.set(RAMP, next);
         this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 0.8F, 0.6F);
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.ramp_" + (next == 0 ? "closed" : (next == 1 ? "low" : "high"))), true);
      }
   }

   public void registerCarried(VehicleEntity car) {
      this.carried.add(car);
   }

   private static double[] pathPoint(int slot, double s) {
      int deck = slot / 3;
      double rampEnd = 16.25 + Math.sqrt(RAMP_LEN[deck] * RAMP_LEN[deck] - DECK_H[deck] * DECK_H[deck]);
      double horiz = rampEnd - 16.25;
      if (s <= 2.5) {
         return new double[]{rampEnd + 2.5 - s, 0.0};
      } else if (s <= 2.5 + RAMP_LEN[deck]) {
         double u = (s - 2.5) / RAMP_LEN[deck];
         return new double[]{rampEnd - u * horiz, u * DECK_H[deck]};
      } else {
         return new double[]{16.25 - (s - 2.5 - RAMP_LEN[deck]), DECK_H[deck]};
      }
   }

   private static double pathLength(int slot) {
      int deck = slot / 3;
      return 2.5 + RAMP_LEN[deck] + (16.25 - SLOT_D[slot % 3]);
   }

   private void cargoTick(Vec3 pin) {
      if (this.getKind() == 3) {
         boolean server = !this.level().isClientSide;
         Iterator<VehicleEntity> it = this.carried.iterator();

         while (it.hasNext()) {
            VehicleEntity car = it.next();
            if (!car.isRemoved() && car.getCarrierId() == this.getId()) {
               if (server) {
                  int slot = car.getCarrySlot();
                  double len = pathLength(slot);
                  double prog = car.getCarryProg();
                  if (car.carryDir == 0 && prog < len - 0.01) {
                     car.carryDir = 1;
                  }

                  if (car.carryDir != 0) {
                     prog += car.carryDir * 0.28;
                     if (car.carryDir > 0 && prog >= len) {
                        prog = len;
                        car.carryDir = 0;
                     }

                     if (car.carryDir < 0 && prog <= 0.0) {
                        this.placeCar(car, pin, 0.0);
                        car.detach();
                        it.remove();
                        continue;
                     }

                     car.setCarryProg((float)prog);
                  } else if (this.wantsOut(car, slot)) {
                     car.carryDir = -1;
                  }
               }

               this.placeCar(car, pin, car.getCarryProg());
            } else {
               it.remove();
            }
         }

         if (server && this.age % 2 == 0 && this.getRamp() != 0) {
            this.loadScan(pin);
         }
      }
   }

   private void placeCar(VehicleEntity car, Vec3 pin, double prog) {
      double[] p = pathPoint(car.getCarrySlot(), prog);
      double yawRad = Math.toRadians(this.getYRot());
      double rise = Math.min(p[0], 16.25) * Math.sin(Math.toRadians(this.pitch));
      double x = pin.x + Math.sin(yawRad) * p[0];
      double z = pin.z - Math.cos(yawRad) * p[0];
      double y = pin.y + p[1] + rise;
      car.xo = car.getX();
      car.yo = car.getY();
      car.zo = car.getZ();
      car.yRotO = car.getYRot();
      if (!this.level().isClientSide) {
         car.setDeltaMovement(x - car.getX(), y - car.getY(), z - car.getZ());
      }

      car.setYRot(this.getYRot());
      car.setXRot(0.0F);
      car.setPos(x, y, z);
      car.refreshHull();
      car.fallDistance = 0.0F;
   }

   private boolean wantsOut(VehicleEntity car, int slot) {
      int deck = slot / 3;
      if (this.rampReady(deck) && car.getControllingPassenger() instanceof Player driver && !(Math.abs(driver.zza) < 0.1F)) {
         for (VehicleEntity other : this.carried) {
            if (other != car && other.getCarrierId() == this.getId() && other.getCarrySlot() / 3 == deck && other.getCarrySlot() > slot) {
               if (driver instanceof ServerPlayer sp && this.age % 20 == 0) {
                  sp.displayClientMessage(Component.translatable("hud.beautifuldecor.ramp_blocked"), true);
               }

               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private void loadScan(Vec3 pin) {
      int deck = this.getRamp() - 1;
      if (deck >= 0 && this.rampReady(deck)) {
         boolean[] used = new boolean[6];

         for (VehicleEntity car : this.carried) {
            if (car.getCarrierId() == this.getId()) {
               used[Mth.clamp(car.getCarrySlot(), 0, 5)] = true;
            }
         }

         int free = -1;

         for (int k = 0; k < 3; k++) {
            if (!used[deck * 3 + k]) {
               free = deck * 3 + k;
               break;
            }
         }

         if (free >= 0) {
            double yawRad = Math.toRadians(this.getYRot());
            double rampEnd = 16.25 + Math.sqrt(RAMP_LEN[deck] * RAMP_LEN[deck] - DECK_H[deck] * DECK_H[deck]);
            double startD = rampEnd + 2.5;
            double cx = pin.x + Math.sin(yawRad) * startD;
            double cz = pin.z - Math.cos(yawRad) * startD;
            AABB zone = new AABB(cx - 6.0, pin.y - 2.0, cz - 6.0, cx + 6.0, pin.y + 4.0, cz + 6.0);

            for (VehicleEntity carx : this.level().getEntitiesOfClass(VehicleEntity.class, zone)) {
               if (!carx.isCarried()
                  && (carx instanceof PickupEntity || carx instanceof SupercarEntity)
                  && carx.getControllingPassenger() instanceof Player driver
                  && !(driver.zza < 0.1F)
                  && !(Math.abs(carx.getVisualSpeed()) > 0.5F)) {
                  double dx = carx.getX() - pin.x;
                  double dz = carx.getZ() - pin.z;
                  double back = dx * Math.sin(yawRad) - dz * Math.cos(yawRad);
                  double lateral = dx * Math.cos(yawRad) + dz * Math.sin(yawRad);
                  double yawDiff = Math.abs(Mth.wrapDegrees(carx.getYRot() - this.getYRot()));
                  if (!(back < rampEnd + 0.3)
                     && !(back > startD + 2.5)
                     && !(Math.abs(lateral) > 0.8)
                     && !(yawDiff > 30.0)
                     && !(carx.getY() < pin.y - 1.0)
                     && !(carx.getY() > pin.y + 1.5)) {
                     carx.attachTo(this, free, (float)(startD - back));
                     this.carried.add(carx);
                     this.level().playSound(null, carx.getX(), carx.getY(), carx.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 0.8F, 0.8F);
                     return;
                  }
               }
            }
         }
      }
   }

   private void useTank(ServerPlayer player, InteractionHand hand, ItemStack held) {
      boolean creative = player.getAbilities().instabuild;
      if (held.isEmpty() && player.isShiftKeyDown() && this.tank.getFluid().getFluid() == ModFluids.AVIATION.get()) {
         player.setItemInHand(hand, PumpNozzleItem.createFromTanker((Item)ModItems.PUMP_NOZZLE_AVIATION.get(), this));
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.pump_nozzle_taken", new Object[]{this.tank.getFluid().getDisplayName()}), true);
         this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 0.8F, 1.2F);
      } else {
         Fluid bucketFluid = null;
         if (held.is(Items.WATER_BUCKET)) {
            bucketFluid = Fluids.WATER;
         } else if (held.is(Items.LAVA_BUCKET)) {
            bucketFluid = Fluids.LAVA;
         } else if (held.is(Items.MILK_BUCKET)) {
            bucketFluid = (Fluid)ForgeMod.MILK.get();
         }

         if (bucketFluid != null) {
            FluidStack in = new FluidStack(bucketFluid, 1000);
            if (this.tank.fill(in, FluidAction.SIMULATE) == 1000) {
               this.tank.fill(in, FluidAction.EXECUTE);
               if (!creative) {
                  player.setItemInHand(hand, new ItemStack(Items.BUCKET));
               }

               this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BUCKET_EMPTY, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
         } else if (held.is(Items.BUCKET)) {
            FluidStack inside = this.tank.getFluid();
            Item filled = null;
            if (inside.getAmount() >= 1000) {
               if (inside.getFluid() == Fluids.WATER) {
                  filled = Items.WATER_BUCKET;
               } else if (inside.getFluid() == Fluids.LAVA) {
                  filled = Items.LAVA_BUCKET;
               } else if (inside.getFluid() == ForgeMod.MILK.get()) {
                  filled = Items.MILK_BUCKET;
               }
            }

            if (filled != null) {
               this.tank.drain(1000, FluidAction.EXECUTE);
               if (!creative) {
                  held.shrink(1);
                  ItemStack out = new ItemStack(filled);
                  if (held.isEmpty()) {
                     player.setItemInHand(hand, out);
                  } else if (!player.getInventory().add(out)) {
                     player.drop(out, false);
                  }
               }

               this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BUCKET_FILL, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
         } else if (!held.isEmpty()) {
            FluidUtil.interactWithFluidHandler(player, hand, this.tank);
         }

         this.syncFluid();
         FluidStack now = this.tank.getFluid();
         if (now.isEmpty()) {
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.trailer_tank_empty", new Object[]{32}), true);
         } else if (now.getFluid() == ModFluids.AVIATION.get()) {
            player.displayClientMessage(
               Component.translatable("hud.beautifuldecor.trailer_tank_aviation", new Object[]{now.getDisplayName(), now.getAmount() / 1000, 32}), true
            );
         } else {
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.trailer_tank", new Object[]{now.getDisplayName(), now.getAmount() / 1000, 32}), true);
         }
      }
   }

   public boolean isTank() {
      return this.getKind() == 2;
   }

   @Override
   public boolean acceptsHose() {
      return this.isTank();
   }

   @Override
   public boolean hoseAccepts(FluidStack stack) {
      return this.isTank() && !stack.isEmpty() && (this.tank.isEmpty() || this.tank.getFluid().isFluidEqual(stack));
   }

   @Override
   public Vec3 hosePort(float partialTick) {
      Vec3 p = this.getPosition(partialTick);
      double yaw = Math.toRadians(this.getViewYRot(partialTick));
      double back = 5.94;
      return new Vec3(p.x + Math.sin(yaw) * back, p.y + 3.8, p.z - Math.cos(yaw) * back);
   }

   @Override
   public int hoseFill(FluidStack stack, boolean simulate) {
      if (!this.isTank()) {
         return 0;
      } else {
         int in = this.tank.fill(stack, simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE);
         if (!simulate && in > 0) {
            this.syncFluid();
         }

         return in;
      }
   }

   @Override
   public FluidStack hoseDrain(int max, boolean simulate) {
      if (!this.isTank()) {
         return FluidStack.EMPTY;
      } else {
         FluidStack out = this.tank.drain(max, simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE);
         if (!simulate && !out.isEmpty()) {
            this.syncFluid();
         }

         return out;
      }
   }

   private void syncFluid() {
      FluidStack fs = this.tank.getFluid();
      String id = fs.isEmpty() ? "" : String.valueOf(BuiltInRegistries.FLUID.getKey(fs.getFluid()));
      if (!id.equals(this.entityData.get(FLUID_ID))) {
         this.entityData.set(FLUID_ID, id);
      }

      if (fs.getAmount() != (Integer)this.entityData.get(FLUID_AMOUNT)) {
         this.entityData.set(FLUID_AMOUNT, fs.getAmount());
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.isRemoved() && !this.level().isClientSide) {
         if (!(source.getEntity() instanceof Player player && !this.isCoupled())) {
            return false;
         } else if (this.getKind() == 3 && !this.carried.isEmpty()) {
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.trailer_has_cars"), true);
            return true;
         } else if (this.getKind() == 2 && !this.tank.isEmpty()) {
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.trailer_drain_first"), true);
            return true;
         } else {
            if (!player.getAbilities().instabuild) {
               this.spawnAtLocation(this.getPickResult());
            }

            this.discard();
            return true;
         }
      } else {
         return false;
      }
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide && reason.shouldDestroy()) {
         VehicleStorage.drop(this, this.storage);

         for (VehicleEntity car : this.carried) {
            if (!car.isRemoved() && car.getCarrierId() == this.getId()) {
               car.detach();
            }
         }

         this.carried.clear();

         for (Item item : this.logs) {
            this.spawnAtLocation(new ItemStack(item));
         }

         this.logs.clear();
      }

      super.remove(reason);
   }

   public ItemStack getPickResult() {
      return switch (this.getKind()) {
         case 1 -> new ItemStack((ItemLike)ModItems.TRAILER_LOGS.get());
         case 2 -> new ItemStack((ItemLike)ModItems.TRAILER_TANK.get());
         case 3 -> new ItemStack((ItemLike)ModItems.TRAILER_CARRIER.get());
         default -> new ItemStack((ItemLike)ModItems.TRAILER_CARGO.get());
      };
   }

   public boolean isPickable() {
      return !this.isRemoved();
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
      return false;
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.setKind(tag.getInt("Kind"));
      this.logs.clear();
      ListTag list = tag.getList("Logs", 10);

      for (int i = 0; i < list.size(); i++) {
         CompoundTag c = list.getCompound(i);
         ResourceLocation id = ResourceLocation.tryParse(c.getString("id"));
         if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
            Item item = (Item)BuiltInRegistries.ITEM.get(id);

            for (int k = 0; k < c.getInt("n") && this.logs.size() < 440; k++) {
               this.logs.add(item);
            }
         }
      }

      this.syncLogs();
      if (tag.contains("Fluid", 10)) {
         this.tank.readFromNBT(tag.getCompound("Fluid"));
      }

      VehicleStorage.load(this.storage, tag);
      this.syncFluid();
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putInt("Kind", this.getKind());
      ListTag list = new ListTag();
      Item cur = null;
      int n = 0;

      for (Item item : this.logs) {
         if (item != cur) {
            if (cur != null) {
               list.add(logEntry(cur, n));
            }

            cur = item;
            n = 0;
         }

         n++;
      }

      if (cur != null) {
         list.add(logEntry(cur, n));
      }

      tag.put("Logs", list);
      CompoundTag fluid = new CompoundTag();
      this.tank.writeToNBT(fluid);
      tag.put("Fluid", fluid);
      VehicleStorage.save(this.storage, tag);
   }

   private static CompoundTag logEntry(Item item, int n) {
      CompoundTag c = new CompoundTag();
      c.putString("id", String.valueOf(BuiltInRegistries.ITEM.getKey(item)));
      c.putInt("n", n);
      return c;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return new ClientboundAddEntityPacket(this);
   }

   private static final class Box extends SimpleContainer {
      private final Entity owner;

      Box(Entity owner, int rows) {
         super(rows * 9);
         this.owner = owner;
      }

      public boolean stillValid(Player player) {
         return !this.owner.isRemoved() && player.distanceToSqr(this.owner) < 400.0;
      }
   }
}
