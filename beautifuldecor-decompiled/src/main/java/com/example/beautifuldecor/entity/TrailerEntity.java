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
   private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.m_135353_(TrailerEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> TRACTOR_ID = SynchedEntityData.m_135353_(TrailerEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<String> LOG_PILE = SynchedEntityData.m_135353_(TrailerEntity.class, EntityDataSerializers.f_135030_);
   private static final EntityDataAccessor<String> FLUID_ID = SynchedEntityData.m_135353_(TrailerEntity.class, EntityDataSerializers.f_135030_);
   private static final EntityDataAccessor<Integer> RAMP = SynchedEntityData.m_135353_(TrailerEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> FLUID_AMOUNT = SynchedEntityData.m_135353_(TrailerEntity.class, EntityDataSerializers.f_135028_);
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
      this.f_19811_ = true;
   }

   protected void m_8097_() {
      this.f_19804_.m_135372_(KIND, 0);
      this.f_19804_.m_135372_(RAMP, 0);
      this.f_19804_.m_135372_(TRACTOR_ID, -1);
      this.f_19804_.m_135372_(LOG_PILE, "");
      this.f_19804_.m_135372_(FLUID_ID, "");
      this.f_19804_.m_135372_(FLUID_AMOUNT, 0);
   }

   public void m_7350_(EntityDataAccessor<?> key) {
      super.m_7350_(key);
      if (LOG_PILE.equals(key) && this.m_9236_().f_46443_) {
         this.rebuildPile((String)this.f_19804_.m_135370_(LOG_PILE));
      }
   }

   public int getKind() {
      return (Integer)this.f_19804_.m_135370_(KIND);
   }

   public void setKind(int kind) {
      this.f_19804_.m_135381_(KIND, Mth.m_14045_(kind, 0, 3));
   }

   private VehicleHull.Spec hull() {
      return this.getKind() == 3 ? HULL_CARRIER : HULL;
   }

   public double axleBack() {
      return this.getKind() == 3 ? 13.25 : 10.0;
   }

   public boolean isCoupled() {
      return (Integer)this.f_19804_.m_135370_(TRACTOR_ID) >= 0;
   }

   @Nullable
   public SemiTruckEntity getTractor() {
      int id = (Integer)this.f_19804_.m_135370_(TRACTOR_ID);
      if (id < 0) {
         return null;
      } else {
         return this.m_9236_().m_6815_(id) instanceof SemiTruckEntity t && !t.m_213877_() ? t : null;
      }
   }

   public void setTractor(SemiTruckEntity tractor) {
      this.f_19804_.m_135381_(TRACTOR_ID, tractor.m_19879_());
      this.pushMass(tractor);
   }

   public void release() {
      this.f_19804_.m_135381_(TRACTOR_ID, -1);
      this.m_20256_(Vec3.f_82478_);
   }

   public float getWheelRot(float partialTick) {
      return Mth.m_14179_(partialTick, this.wheelRotO, this.wheelRot);
   }

   public float getPitch(float partialTick) {
      return Mth.m_14179_(partialTick, this.pitchO, this.pitch);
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
               if (!car.m_213877_() && car.getCarrierId() == this.m_19879_()) {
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

      for (int i = 0; i < this.storage.m_6643_(); i++) {
         n += this.storage.m_8020_(i).m_41613_();
      }

      return n;
   }

   private void pushMass(SemiTruckEntity tractor) {
      if (!this.m_9236_().f_46443_) {
         tractor.setTrailerKg(this.totalKg());
      }
   }

   public void follow(SemiTruckEntity tractor) {
      this.f_19854_ = this.m_20185_();
      this.f_19855_ = this.m_20186_();
      this.f_19856_ = this.m_20189_();
      this.f_19790_ = this.f_19854_;
      this.f_19791_ = this.f_19855_;
      this.f_19792_ = this.f_19856_;
      this.f_19859_ = this.m_146908_();
      this.pitchO = this.pitch;
      this.wheelRotO = this.wheelRot;
      this.age++;
      double L = this.axleBack();
      Vec3 pin = tractor.hitchPoint();
      double yawRad = Math.toRadians(this.m_146908_());
      double ax = this.m_20185_() + Math.sin(yawRad) * L;
      double az = this.m_20189_() - Math.cos(yawRad) * L;
      double dx = ax - pin.f_82479_;
      double dz = az - pin.f_82481_;
      double len = Math.sqrt(dx * dx + dz * dz);
      float newYaw;
      if (!(len < 0.001) && !(len > L * 1.6)) {
         newYaw = (float)Math.toDegrees(Math.atan2(dx, -dz));
      } else {
         newYaw = tractor.m_146908_();
      }

      float rel = Mth.m_14177_(newYaw - tractor.m_146908_());
      rel = (float)Mth.m_14008_(rel, -82.0, 82.0);
      newYaw = tractor.m_146908_() + rel;
      double moved = Math.sqrt(
         (pin.f_82479_ - this.f_19854_) * (pin.f_82479_ - this.f_19854_) + (pin.f_82481_ - this.f_19856_) * (pin.f_82481_ - this.f_19856_)
      );
      double dirX = -Math.sin(Math.toRadians(newYaw));
      double dirZ = Math.cos(Math.toRadians(newYaw));
      double along = (pin.f_82479_ - this.f_19854_) * dirX + (pin.f_82481_ - this.f_19856_) * dirZ;
      if (moved > 1.0E-4) {
         this.wheelRot = this.wheelRot + (float)Mth.m_14008_(Math.signum(along) * moved / 0.5, -2.2, 2.2);
      }

      this.m_146922_(newYaw);
      this.m_146926_(0.0F);
      this.m_6034_(pin.f_82479_, pin.f_82480_, pin.f_82481_);
      VehicleHull.refresh(this, this.hull());
      double yawNow = Math.toRadians(newYaw);
      double rx = pin.f_82479_ + Math.sin(yawNow) * L;
      double rz = pin.f_82481_ - Math.cos(yawNow) * L;
      double ground = this.groundAt(rx, pin.f_82480_ + 1.2, rz, pin.f_82480_ - 3.0);
      float target = (float)Math.toDegrees(Math.atan2(ground - pin.f_82480_, L));
      target = Mth.m_14036_(target, -18.0F, 18.0F);
      this.pitch = this.pitch + (target - this.pitch) * 0.25F;
      this.tickRamp();
      this.cargoTick(pin);
      if (!this.m_9236_().f_46443_ && this.age % 10 == 0) {
         tractor.setTrailerKg(this.totalKg());
      }
   }

   private double groundAt(double x, double fromY, double z, double floorY) {
      MutableBlockPos pos = new MutableBlockPos();
      int bx = Mth.m_14107_(x);
      int bz = Mth.m_14107_(z);

      for (int by = Mth.m_14107_(fromY); by >= Mth.m_14107_(floorY); by--) {
         pos.m_122178_(bx, by, bz);
         BlockState state = this.m_9236_().m_8055_(pos);
         VoxelShape shape = state.m_60812_(this.m_9236_(), pos);
         if (!shape.m_83281_()) {
            return by + shape.m_83297_(Axis.Y);
         }
      }

      return floorY;
   }

   public void m_8119_() {
      if (!this.isCoupled()) {
         super.m_8119_();
         this.pitchO = this.pitch;
         this.pitch = this.pitch + (0.0F - this.pitch) * 0.2F;
         this.wheelRotO = this.wheelRot;
         if (!this.m_9236_().f_46443_) {
            this.settle();
            this.syncFluid();
         }

         VehicleHull.refresh(this, this.hull());
         if (this.getKind() == 3) {
            this.age++;
            this.tickRamp();
            this.cargoTick(this.m_20182_());
         }
      } else {
         if (!this.m_9236_().f_46443_) {
            SemiTruckEntity t = this.getTractor();
            if (t == null || t.getTrailerId() != this.m_19879_()) {
               this.release();
            }
         }
      }
   }

   private void settle() {
      if (this.m_20096_()) {
         this.vy = -0.04;
      } else {
         this.vy = (this.vy - 0.0375) * 0.99;
      }

      this.m_20334_(0.0, this.vy, 0.0);
      if (!this.m_20096_() || this.m_9236_().m_46467_() % 40L == 0L) {
         this.m_6478_(MoverType.SELF, this.m_20184_());
      }
   }

   public void m_6478_(MoverType type, Vec3 delta) {
      VehicleHull.refresh(this, this.hull());
      super.m_6478_(type, delta);
      VehicleHull.fixPosition(this, this.hull());
   }

   public void m_6453_(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
      if (!this.isCoupled()) {
         this.m_6034_(x, y, z);
         this.m_19915_(yRot, xRot);
         VehicleHull.refresh(this, this.hull());
      }
   }

   public InteractionResult m_6096_(Player player, InteractionHand hand) {
      if (this.m_9236_().f_46443_) {
         return InteractionResult.SUCCESS;
      } else if (player instanceof ServerPlayer sp) {
         ItemStack held = player.m_21120_(hand);
         if (held.m_41720_() instanceof HoseItem) {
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
      if (held.m_41619_()) {
         sp.m_5893_(
            new SimpleMenuProvider(
               (id, inv, who) -> new ChestMenu(VehicleStorage.menuType(6), id, inv, this.storage, 6),
               Component.m_237115_("container.beautifuldecor.storage.trailer_cargo")
            )
         );
         this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_12056_, SoundSource.NEUTRAL, 0.6F, 0.9F);
      } else {
         int moved = 0;
         if (sp.m_36341_()) {
            for (int i = 0; i < sp.m_150109_().m_6643_(); i++) {
               ItemStack s = sp.m_150109_().m_8020_(i);
               if (!s.m_41619_() && ItemStack.m_150942_(s, held)) {
                  int before = s.m_41613_();
                  ItemStack rest = this.storage.m_19173_(s.m_41777_());
                  moved += before - rest.m_41613_();
                  sp.m_150109_().m_6836_(i, rest);
               }
            }
         } else {
            int before = held.m_41613_();
            ItemStack rest = this.storage.m_19173_(held.m_41777_());
            moved = before - rest.m_41613_();
            if (!sp.m_150110_().f_35937_) {
               sp.m_21008_(hand, rest);
            }
         }

         if (moved > 0) {
            this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_12019_, SoundSource.NEUTRAL, 0.5F, 1.0F);
            sp.m_5661_(Component.m_237110_("hud.beautifuldecor.trailer_loaded", new Object[]{moved, held.m_41786_()}), true);
         } else {
            sp.m_5661_(Component.m_237115_("hud.beautifuldecor.trailer_full"), true);
         }
      }
   }

   private void useLogs(ServerPlayer player, InteractionHand hand, ItemStack held) {
      if (held.m_204117_(ItemTags.f_13182_)) {
         int want = player.m_36341_() ? held.m_41613_() : 1;
         int space = 440 - this.logs.size();
         int n = Math.min(want, space);
         if (n <= 0) {
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.trailer_full"), true);
            return;
         }

         for (int i = 0; i < n; i++) {
            this.logs.add(held.m_41720_());
         }

         if (!player.m_150110_().f_35937_) {
            held.m_41774_(n);
         }

         this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_12635_, SoundSource.NEUTRAL, 0.8F, 0.9F);
         this.syncLogs();
         player.m_5661_(Component.m_237110_("hud.beautifuldecor.trailer_logs", new Object[]{this.logs.size(), 440}), true);
      } else if (held.m_41619_() && !this.logs.isEmpty()) {
         Item last = this.logs.get(this.logs.size() - 1);
         int nx = 0;

         for (int max = player.m_36341_() ? last.m_41459_() : 1; nx < max && !this.logs.isEmpty() && this.logs.get(this.logs.size() - 1) == last; nx++) {
            this.logs.remove(this.logs.size() - 1);
         }

         ItemStack out = new ItemStack(last, nx);
         if (!player.m_150109_().m_36054_(out)) {
            player.m_36176_(out, false);
         }

         this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_12630_, SoundSource.NEUTRAL, 0.6F, 1.1F);
         this.syncLogs();
         player.m_5661_(Component.m_237110_("hud.beautifuldecor.trailer_logs", new Object[]{this.logs.size(), 440}), true);
      } else {
         player.m_5661_(Component.m_237110_("hud.beautifuldecor.trailer_logs", new Object[]{this.logs.size(), 440}), true);
      }
   }

   private void syncLogs() {
      StringBuilder sb = new StringBuilder();
      Item cur = null;
      int n = 0;

      for (Item item : this.logs) {
         if (item != cur) {
            if (cur != null) {
               sb.append(BuiltInRegistries.f_257033_.m_7981_(cur)).append('=').append(n).append(';');
            }

            cur = item;
            n = 0;
         }

         n++;
      }

      if (cur != null) {
         sb.append(BuiltInRegistries.f_257033_.m_7981_(cur)).append('=').append(n).append(';');
      }

      this.f_19804_.m_135381_(LOG_PILE, sb.toString());
   }

   private void rebuildPile(String text) {
      List<BlockState> list = new ArrayList<>();

      for (String part : text.split(";")) {
         int eq = part.indexOf(61);
         if (eq > 0) {
            ResourceLocation id = ResourceLocation.m_135820_(part.substring(0, eq));

            int n;
            try {
               n = Integer.parseInt(part.substring(eq + 1));
            } catch (NumberFormatException var14) {
               continue;
            }

            if (id != null && BuiltInRegistries.f_257033_.m_7804_(id)) {
               Item item = (Item)BuiltInRegistries.f_257033_.m_7745_(id);
               if (item instanceof BlockItem bi) {
                  BlockState state = bi.m_40614_().m_49966_();
                  if (state.m_61138_(RotatedPillarBlock.f_55923_)) {
                     state = (BlockState)state.m_61124_(RotatedPillarBlock.f_55923_, Axis.Z);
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
      return (Integer)this.f_19804_.m_135370_(RAMP);
   }

   public float getRampLow(float partialTick) {
      return Mth.m_14179_(partialTick, this.rampLowO, this.rampLow);
   }

   public float getRampHigh(float partialTick) {
      return Mth.m_14179_(partialTick, this.rampHighO, this.rampHigh);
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
      this.rampLow = this.rampLow + Mth.m_14036_(lowGoal - this.rampLow, -0.02F, 0.02F);
      this.rampHigh = this.rampHigh + Mth.m_14036_(highGoal - this.rampHigh, -0.02F, 0.02F);
   }

   private boolean rampReady(int deck) {
      return this.getRamp() == deck + 1 && Math.abs((deck == 0 ? this.rampLow : this.rampHigh) - rampAngle(deck)) < 0.02F;
   }

   public void cycleRamp(ServerPlayer player) {
      if (this.getKind() != 3) {
         player.m_5661_(Component.m_237115_("hud.beautifuldecor.ramp_none"), true);
      } else {
         for (VehicleEntity car : this.carried) {
            if (car.carryDir != 0) {
               player.m_5661_(Component.m_237115_("hud.beautifuldecor.ramp_busy"), true);
               return;
            }
         }

         int next = (this.getRamp() + 1) % 3;
         this.f_19804_.m_135381_(RAMP, next);
         this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_12312_, SoundSource.NEUTRAL, 0.8F, 0.6F);
         player.m_5661_(Component.m_237115_("hud.beautifuldecor.ramp_" + (next == 0 ? "closed" : (next == 1 ? "low" : "high"))), true);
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
         boolean server = !this.m_9236_().f_46443_;
         Iterator<VehicleEntity> it = this.carried.iterator();

         while (it.hasNext()) {
            VehicleEntity car = it.next();
            if (!car.m_213877_() && car.getCarrierId() == this.m_19879_()) {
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
      double yawRad = Math.toRadians(this.m_146908_());
      double rise = Math.min(p[0], 16.25) * Math.sin(Math.toRadians(this.pitch));
      double x = pin.f_82479_ + Math.sin(yawRad) * p[0];
      double z = pin.f_82481_ - Math.cos(yawRad) * p[0];
      double y = pin.f_82480_ + p[1] + rise;
      car.f_19854_ = car.m_20185_();
      car.f_19855_ = car.m_20186_();
      car.f_19856_ = car.m_20189_();
      car.f_19859_ = car.m_146908_();
      if (!this.m_9236_().f_46443_) {
         car.m_20334_(x - car.m_20185_(), y - car.m_20186_(), z - car.m_20189_());
      }

      car.m_146922_(this.m_146908_());
      car.m_146926_(0.0F);
      car.m_6034_(x, y, z);
      car.refreshHull();
      car.f_19789_ = 0.0F;
   }

   private boolean wantsOut(VehicleEntity car, int slot) {
      int deck = slot / 3;
      if (this.rampReady(deck) && car.m_6688_() instanceof Player driver && !(Math.abs(driver.f_20902_) < 0.1F)) {
         for (VehicleEntity other : this.carried) {
            if (other != car && other.getCarrierId() == this.m_19879_() && other.getCarrySlot() / 3 == deck && other.getCarrySlot() > slot) {
               if (driver instanceof ServerPlayer sp && this.age % 20 == 0) {
                  sp.m_5661_(Component.m_237115_("hud.beautifuldecor.ramp_blocked"), true);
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
            if (car.getCarrierId() == this.m_19879_()) {
               used[Mth.m_14045_(car.getCarrySlot(), 0, 5)] = true;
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
            double yawRad = Math.toRadians(this.m_146908_());
            double rampEnd = 16.25 + Math.sqrt(RAMP_LEN[deck] * RAMP_LEN[deck] - DECK_H[deck] * DECK_H[deck]);
            double startD = rampEnd + 2.5;
            double cx = pin.f_82479_ + Math.sin(yawRad) * startD;
            double cz = pin.f_82481_ - Math.cos(yawRad) * startD;
            AABB zone = new AABB(cx - 6.0, pin.f_82480_ - 2.0, cz - 6.0, cx + 6.0, pin.f_82480_ + 4.0, cz + 6.0);

            for (VehicleEntity carx : this.m_9236_().m_45976_(VehicleEntity.class, zone)) {
               if (!carx.isCarried()
                  && (carx instanceof PickupEntity || carx instanceof SupercarEntity)
                  && carx.m_6688_() instanceof Player driver
                  && !(driver.f_20902_ < 0.1F)
                  && !(Math.abs(carx.getVisualSpeed()) > 0.5F)) {
                  double dx = carx.m_20185_() - pin.f_82479_;
                  double dz = carx.m_20189_() - pin.f_82481_;
                  double back = dx * Math.sin(yawRad) - dz * Math.cos(yawRad);
                  double lateral = dx * Math.cos(yawRad) + dz * Math.sin(yawRad);
                  double yawDiff = Math.abs(Mth.m_14177_(carx.m_146908_() - this.m_146908_()));
                  if (!(back < rampEnd + 0.3)
                     && !(back > startD + 2.5)
                     && !(Math.abs(lateral) > 0.8)
                     && !(yawDiff > 30.0)
                     && !(carx.m_20186_() < pin.f_82480_ - 1.0)
                     && !(carx.m_20186_() > pin.f_82480_ + 1.5)) {
                     carx.attachTo(this, free, (float)(startD - back));
                     this.carried.add(carx);
                     this.m_9236_().m_6263_(null, carx.m_20185_(), carx.m_20186_(), carx.m_20189_(), SoundEvents.f_11745_, SoundSource.NEUTRAL, 0.8F, 0.8F);
                     return;
                  }
               }
            }
         }
      }
   }

   private void useTank(ServerPlayer player, InteractionHand hand, ItemStack held) {
      boolean creative = player.m_150110_().f_35937_;
      if (held.m_41619_() && player.m_6144_() && this.tank.getFluid().getFluid() == ModFluids.AVIATION.get()) {
         player.m_21008_(hand, PumpNozzleItem.createFromTanker((Item)ModItems.PUMP_NOZZLE_AVIATION.get(), this));
         player.m_5661_(Component.m_237110_("hud.beautifuldecor.pump_nozzle_taken", new Object[]{this.tank.getFluid().getDisplayName()}), true);
         this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11745_, SoundSource.NEUTRAL, 0.8F, 1.2F);
      } else {
         Fluid bucketFluid = null;
         if (held.m_150930_(Items.f_42447_)) {
            bucketFluid = Fluids.f_76193_;
         } else if (held.m_150930_(Items.f_42448_)) {
            bucketFluid = Fluids.f_76195_;
         } else if (held.m_150930_(Items.f_42455_)) {
            bucketFluid = (Fluid)ForgeMod.MILK.get();
         }

         if (bucketFluid != null) {
            FluidStack in = new FluidStack(bucketFluid, 1000);
            if (this.tank.fill(in, FluidAction.SIMULATE) == 1000) {
               this.tank.fill(in, FluidAction.EXECUTE);
               if (!creative) {
                  player.m_21008_(hand, new ItemStack(Items.f_42446_));
               }

               this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11778_, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
         } else if (held.m_150930_(Items.f_42446_)) {
            FluidStack inside = this.tank.getFluid();
            Item filled = null;
            if (inside.getAmount() >= 1000) {
               if (inside.getFluid() == Fluids.f_76193_) {
                  filled = Items.f_42447_;
               } else if (inside.getFluid() == Fluids.f_76195_) {
                  filled = Items.f_42448_;
               } else if (inside.getFluid() == ForgeMod.MILK.get()) {
                  filled = Items.f_42455_;
               }
            }

            if (filled != null) {
               this.tank.drain(1000, FluidAction.EXECUTE);
               if (!creative) {
                  held.m_41774_(1);
                  ItemStack out = new ItemStack(filled);
                  if (held.m_41619_()) {
                     player.m_21008_(hand, out);
                  } else if (!player.m_150109_().m_36054_(out)) {
                     player.m_36176_(out, false);
                  }
               }

               this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11781_, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
         } else if (!held.m_41619_()) {
            FluidUtil.interactWithFluidHandler(player, hand, this.tank);
         }

         this.syncFluid();
         FluidStack now = this.tank.getFluid();
         if (now.isEmpty()) {
            player.m_5661_(Component.m_237110_("hud.beautifuldecor.trailer_tank_empty", new Object[]{32}), true);
         } else if (now.getFluid() == ModFluids.AVIATION.get()) {
            player.m_5661_(
               Component.m_237110_("hud.beautifuldecor.trailer_tank_aviation", new Object[]{now.getDisplayName(), now.getAmount() / 1000, 32}), true
            );
         } else {
            player.m_5661_(Component.m_237110_("hud.beautifuldecor.trailer_tank", new Object[]{now.getDisplayName(), now.getAmount() / 1000, 32}), true);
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
      Vec3 p = this.m_20318_(partialTick);
      double yaw = Math.toRadians(this.m_5675_(partialTick));
      double back = 5.94;
      return new Vec3(p.f_82479_ + Math.sin(yaw) * back, p.f_82480_ + 3.8, p.f_82481_ - Math.cos(yaw) * back);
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
      String id = fs.isEmpty() ? "" : String.valueOf(BuiltInRegistries.f_257020_.m_7981_(fs.getFluid()));
      if (!id.equals(this.f_19804_.m_135370_(FLUID_ID))) {
         this.f_19804_.m_135381_(FLUID_ID, id);
      }

      if (fs.getAmount() != (Integer)this.f_19804_.m_135370_(FLUID_AMOUNT)) {
         this.f_19804_.m_135381_(FLUID_AMOUNT, fs.getAmount());
      }
   }

   public boolean m_6469_(DamageSource source, float amount) {
      if (!this.m_213877_() && !this.m_9236_().f_46443_) {
         if (!(source.m_7639_() instanceof Player player && !this.isCoupled())) {
            return false;
         } else if (this.getKind() == 3 && !this.carried.isEmpty()) {
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.trailer_has_cars"), true);
            return true;
         } else if (this.getKind() == 2 && !this.tank.isEmpty()) {
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.trailer_drain_first"), true);
            return true;
         } else {
            if (!player.m_150110_().f_35937_) {
               this.m_19983_(this.m_142340_());
            }

            this.m_146870_();
            return true;
         }
      } else {
         return false;
      }
   }

   public void m_142687_(RemovalReason reason) {
      if (!this.m_9236_().f_46443_ && reason.m_146965_()) {
         VehicleStorage.drop(this, this.storage);

         for (VehicleEntity car : this.carried) {
            if (!car.m_213877_() && car.getCarrierId() == this.m_19879_()) {
               car.detach();
            }
         }

         this.carried.clear();

         for (Item item : this.logs) {
            this.m_19983_(new ItemStack(item));
         }

         this.logs.clear();
      }

      super.m_142687_(reason);
   }

   public ItemStack m_142340_() {
      return switch (this.getKind()) {
         case 1 -> new ItemStack((ItemLike)ModItems.TRAILER_LOGS.get());
         case 2 -> new ItemStack((ItemLike)ModItems.TRAILER_TANK.get());
         case 3 -> new ItemStack((ItemLike)ModItems.TRAILER_CARRIER.get());
         default -> new ItemStack((ItemLike)ModItems.TRAILER_CARGO.get());
      };
   }

   public boolean m_6087_() {
      return !this.m_213877_();
   }

   public boolean m_5829_() {
      return false;
   }

   public boolean m_6094_() {
      return false;
   }

   public boolean m_142535_(float distance, float multiplier, DamageSource source) {
      return false;
   }

   protected void m_7378_(CompoundTag tag) {
      this.setKind(tag.m_128451_("Kind"));
      this.logs.clear();
      ListTag list = tag.m_128437_("Logs", 10);

      for (int i = 0; i < list.size(); i++) {
         CompoundTag c = list.m_128728_(i);
         ResourceLocation id = ResourceLocation.m_135820_(c.m_128461_("id"));
         if (id != null && BuiltInRegistries.f_257033_.m_7804_(id)) {
            Item item = (Item)BuiltInRegistries.f_257033_.m_7745_(id);

            for (int k = 0; k < c.m_128451_("n") && this.logs.size() < 440; k++) {
               this.logs.add(item);
            }
         }
      }

      this.syncLogs();
      if (tag.m_128425_("Fluid", 10)) {
         this.tank.readFromNBT(tag.m_128469_("Fluid"));
      }

      VehicleStorage.load(this.storage, tag);
      this.syncFluid();
   }

   protected void m_7380_(CompoundTag tag) {
      tag.m_128405_("Kind", this.getKind());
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

      tag.m_128365_("Logs", list);
      CompoundTag fluid = new CompoundTag();
      this.tank.writeToNBT(fluid);
      tag.m_128365_("Fluid", fluid);
      VehicleStorage.save(this.storage, tag);
   }

   private static CompoundTag logEntry(Item item, int n) {
      CompoundTag c = new CompoundTag();
      c.m_128359_("id", String.valueOf(BuiltInRegistries.f_257033_.m_7981_(item)));
      c.m_128405_("n", n);
      return c;
   }

   public Packet<ClientGamePacketListener> m_5654_() {
      return new ClientboundAddEntityPacket(this);
   }

   private static final class Box extends SimpleContainer {
      private final Entity owner;

      Box(Entity owner, int rows) {
         super(rows * 9);
         this.owner = owner;
      }

      public boolean m_6542_(Player player) {
         return !this.owner.m_213877_() && player.m_20280_(this.owner) < 400.0;
      }
   }
}
