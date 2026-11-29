package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.block.FreightRailBlock;
import com.example.beautifuldecor.client.TrainSounds;
import com.example.beautifuldecor.init.ModItems;
import com.example.beautifuldecor.init.ModSounds;
import com.example.beautifuldecor.item.TrainCarItem;
import com.example.beautifuldecor.item.TrainRemoteItem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.registries.ForgeRegistries;

public class TrainCarEntity extends Entity implements PaintableVehicle {
   public static final double COUPLING_GAP = 0.5;
   private static final int MAX_CARS = 4096;
   public static final int MAX_TRAIN_CARS = 500;
   public static final double PASSENGER_KG = 80.0;
   private static final int INPUT_TIMEOUT = 10;
   private static final EntityDataAccessor<Integer> PAINT_BODY = SynchedEntityData.m_135353_(TrainCarEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> PAINT_HANDLE = SynchedEntityData.m_135353_(TrainCarEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> PAINT_RIM = SynchedEntityData.m_135353_(TrainCarEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<String> PAINT_EXTRA = SynchedEntityData.m_135353_(TrainCarEntity.class, EntityDataSerializers.f_135030_);
   private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.m_135353_(TrainCarEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> FILL = SynchedEntityData.m_135353_(TrainCarEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<String> KIND = SynchedEntityData.m_135353_(TrainCarEntity.class, EntityDataSerializers.f_135030_);
   private static final EntityDataAccessor<Boolean> DOORS = SynchedEntityData.m_135353_(TrainCarEntity.class, EntityDataSerializers.f_135035_);
   private static final EntityDataAccessor<Integer> TVS = SynchedEntityData.m_135353_(TrainCarEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Boolean> LIGHTS = SynchedEntityData.m_135353_(TrainCarEntity.class, EntityDataSerializers.f_135035_);
   private static final EntityDataAccessor<Integer> BRAKE_STATE = SynchedEntityData.m_135353_(TrainCarEntity.class, EntityDataSerializers.f_135028_);
   private static final EntityDataAccessor<Integer> ROLL_SIDE = SynchedEntityData.m_135353_(TrainCarEntity.class, EntityDataSerializers.f_135028_);
   @Nullable
   private RailPath.Cursor cur;
   private boolean placed;
   @Nullable
   private UUID frontId;
   @Nullable
   private UUID rearId;
   private int missingFront;
   private double speed;
   private double fuelAcc;
   public static final double FALL_GRAVITY = 0.0375;
   private static final double RUN_OFF_SPEED = 0.12;
   private double overhang;
   private double dropF;
   private double dropR;
   private double vyF;
   private double vyR;
   private boolean free;
   private boolean wreck;
   private double fvx;
   private double fvy;
   private double fvz;
   private boolean runaway;
   private float slope;
   private float rollAngle;
   private float rollAngleO;
   private float lastYaw = 0.0F / 0.0F;
   private double lateralEma;
   private int tipTicks;
   private int tipSide = 1;
   private int derailDelay;
   private int derailSide = 1;
   private double prevPX;
   private double prevPZ;
   private int inputFlags;
   private long inputTime = -9223372036854775808L;
   private final TrainRoute route = new TrainRoute();
   private boolean emergency;
   public Object soundRoll;
   public Object soundBrake;
   public Object soundEmergency;
   private final ArrayList<ItemStack> hold = new ArrayList<>();
   private int units;
   private int lerpSteps;
   private double lerpX;
   private double lerpY;
   private double lerpZ;
   private double lerpYRot;
   private double lerpXRot;
   private float wheelAngle;
   private float wheelAngleO;
   private float visualSpeed;
   @Nullable
   private int[] paintPreview;
   private final PaintExtras paintExtras = new PaintExtras();
   private float doorAnim;
   private float doorAnimO;
   public static final double OVERFILL = 2.0;
   public static final int INPUT_FORWARD = 1;
   public static final int INPUT_BACK = 2;
   public static final int INPUT_BRAKE = 4;
   @Nullable
   private RailPath.Cursor rcCache;
   private double gapR;
   private boolean frontLost;
   private boolean rearLost;
   private boolean touchdown;
   public boolean craneHold;
   private static final double HULL_WIDTH = 3.0;
   private static final double HULL_BOTTOM = 0.5;
   private static final double HULL_TILE = 2.5;
   private HullPart[] hullParts = new HullPart[0];
   private int hullCount = -1;

   public static double stride(TrainCarEntity.Variant ahead, TrainCarEntity.Variant behind) {
      return ahead.inset() + 0.5 + behind.inset();
   }

   public TrainCarEntity(EntityType<? extends TrainCarEntity> type, Level level) {
      super(type, level);
      this.f_19811_ = true;
   }

   protected void m_8097_() {
      this.f_19804_.m_135372_(PAINT_BODY, -1);
      this.f_19804_.m_135372_(PAINT_HANDLE, -1);
      this.f_19804_.m_135372_(PAINT_RIM, -1);
      this.f_19804_.m_135372_(PAINT_EXTRA, "");
      this.f_19804_.m_135372_(VARIANT, 0);
      this.f_19804_.m_135372_(FILL, 0);
      this.f_19804_.m_135372_(KIND, "");
      this.f_19804_.m_135372_(BRAKE_STATE, 0);
      this.f_19804_.m_135372_(DOORS, Boolean.FALSE);
      this.f_19804_.m_135372_(TVS, 0);
      this.f_19804_.m_135372_(LIGHTS, Boolean.FALSE);
      this.f_19804_.m_135372_(ROLL_SIDE, 0);
   }

   public static double[] doorButton(String id) {
      return switch (id) {
         case "steam_classic", "steam_modern" -> new double[]{-0.75, 2.75, 1.25};
         case "metro_head" -> new double[]{-0.75, 3.0, 6.25};
         default -> null;
      };
   }

   public static double[] lightButton(String id) {
      return switch (id) {
         case "freight_loco" -> new double[]{0.42, 2.84, -6.5};
         case "steam_classic", "steam_modern" -> new double[]{0.42, 2.75, 1.25};
         case "metro_head" -> new double[]{0.42, 2.84, 6.25};
         default -> null;
      };
   }

   public boolean lightsOn() {
      return (Boolean)this.f_19804_.m_135370_(LIGHTS);
   }

   private void toggleTrainLights(ServerPlayer player) {
      boolean on = !this.lightsOn();

      for (TrainCarEntity car : this.wholeTrain()) {
         if (car.variant().isLoco() && car.lightsOn() != on) {
            car.f_19804_.m_135381_(LIGHTS, on);
         }
      }

      if (this.lightsOn() != on) {
         this.f_19804_.m_135381_(LIGHTS, on);
      }

      this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_() + 2.5, this.m_20189_(), SoundEvents.f_12088_, SoundSource.NEUTRAL, 0.8F, on ? 1.2F : 0.9F);
      player.m_5661_(Component.m_237115_(on ? "hud.beautifuldecor.train_lights_on" : "hud.beautifuldecor.train_lights_off"), true);
   }

   public boolean doorsOpen() {
      return (Boolean)this.f_19804_.m_135370_(DOORS);
   }

   public boolean hasDoors() {
      return this.variant().isCoach();
   }

   public int tvMask() {
      return (Integer)this.f_19804_.m_135370_(TVS);
   }

   public float doorProgress(float partialTick) {
      return Mth.m_14179_(partialTick, this.doorAnimO, this.doorAnim);
   }

   public int trainLength() {
      return this.wholeTrain().size();
   }

   public TrainCarEntity tailOfTrain() {
      List<TrainCarEntity> all = this.wholeTrain();
      return all.get(all.size() - 1);
   }

   private List<TrainCarEntity> wholeTrain() {
      TrainCarEntity head = this;

      for (int guard = 0; guard < 4096 && head.frontId != null; guard++) {
         TrainCarEntity next = head.carById(head.frontId);
         if (next == null) {
            break;
         }

         head = next;
      }

      List<TrainCarEntity> out = new ArrayList<>();
      Set<UUID> seen = new HashSet<>();
      out.add(head);
      seen.add(head.m_20148_());
      TrainCarEntity c = head;

      for (int i = 0; i < 4096 && c.rearId != null; i++) {
         TrainCarEntity next = c.carById(c.rearId);
         if (next == null || !seen.add(next.m_20148_())) {
            break;
         }

         out.add(next);
         c = next;
      }

      return out;
   }

   private static void setDoors(List<TrainCarEntity> cars, boolean open) {
      for (TrainCarEntity car : cars) {
         if (car.doorsOpen() != open) {
            car.f_19804_.m_135381_(DOORS, open);
         }
      }
   }

   private void toggleTrainDoors(ServerPlayer player) {
      List<TrainCarEntity> cars = this.wholeTrain();
      boolean open = !this.doorsOpen();
      setDoors(cars, open);
      this.m_9236_()
         .m_6263_(
            null, this.m_20185_(), this.m_20186_() + 2.5, this.m_20189_(), open ? SoundEvents.f_12056_ : SoundEvents.f_12055_, SoundSource.NEUTRAL, 1.0F, 1.1F
         );
      player.m_5661_(Component.m_237115_(open ? "hud.beautifuldecor.train_doors_open" : "hud.beautifuldecor.train_doors_closed"), true);
   }

   private boolean installTv() {
      int mask = this.tvMask();
      if (mask == 3) {
         return false;
      } else {
         int pick = mask == 0 ? 1 + this.f_19796_.m_188503_(2) : (mask == 1 ? 2 : 1);
         this.f_19804_.m_135381_(TVS, mask | pick);
         return true;
      }
   }

   public int brakeState() {
      return (Integer)this.f_19804_.m_135370_(BRAKE_STATE);
   }

   public TrainCarEntity.Variant variant() {
      return TrainCarEntity.Variant.byOrdinal((Integer)this.f_19804_.m_135370_(VARIANT));
   }

   public void setVariant(TrainCarEntity.Variant variant) {
      this.f_19804_.m_135381_(VARIANT, variant.ordinal());
   }

   @Override
   public VehiclePaint.Kind paintKind() {
      return this.variant().kind;
   }

   @Override
   public int getPaintRaw(int channel) {
      return switch (channel) {
         case 0 -> this.f_19804_.m_135370_(PAINT_BODY);
         case 1 -> this.f_19804_.m_135370_(PAINT_HANDLE);
         case 2 -> this.f_19804_.m_135370_(PAINT_RIM);
         default -> channel >= 3 ? this.paintExtras.get((String)this.f_19804_.m_135370_(PAINT_EXTRA), channel - 3) : -1;
      };
   }

   @Override
   public void setPaintRaw(int channel, int rgbOrOriginal) {
      int value = VehiclePaint.clean(this.paintKind(), channel, rgbOrOriginal);
      switch (channel) {
         case 0:
            this.f_19804_.m_135381_(PAINT_BODY, value);
            break;
         case 1:
            this.f_19804_.m_135381_(PAINT_HANDLE, value);
            break;
         case 2:
            this.f_19804_.m_135381_(PAINT_RIM, value);
            break;
         default:
            if (channel >= 3 && channel < 17) {
               this.f_19804_.m_135381_(PAINT_EXTRA, PaintExtras.with((String)this.f_19804_.m_135370_(PAINT_EXTRA), channel - 3, value));
            }
      }
   }

   @Nullable
   @Override
   public int[] getPaintPreview() {
      return this.paintPreview;
   }

   @Override
   public void setPaintPreview(@Nullable int[] colors) {
      this.paintPreview = colors == null ? null : (int[])colors.clone();
   }

   public double totalMassKg() {
      return this.variant().emptyKg + this.fillUnits() * this.variant().kgPerUnit + this.m_20197_().size() * 80.0;
   }

   public String cargoKind() {
      return (String)this.f_19804_.m_135370_(KIND);
   }

   private void refreshKind() {
      Item best = null;
      long bestN = 0L;
      Map<Item, Long> sum = new HashMap<>();

      for (ItemStack h : this.hold) {
         long n = sum.merge(h.m_41720_(), (long)h.m_41613_() * unitsPer(h), Long::sum);
         if (n > bestN) {
            bestN = n;
            best = h.m_41720_();
         }
      }

      ResourceLocation key = best == null ? null : ForgeRegistries.ITEMS.getKey(best);
      String id = key == null ? "" : key.toString();
      if (!id.equals(this.f_19804_.m_135370_(KIND))) {
         this.f_19804_.m_135381_(KIND, id);
      }
   }

   public int fillUnits() {
      return (Integer)this.f_19804_.m_135370_(FILL);
   }

   public int maxUnits() {
      TrainCarEntity.Variant v = this.variant();
      return v.isSteam() ? v.capacity : (int)Math.round(v.capacity * 2.0);
   }

   public float fillFraction() {
      int cap = this.variant().capacity;
      return cap <= 0 ? 0.0F : Mth.m_14036_((float)this.fillUnits() / cap, 0.0F, (float)(this.variant().isSteam() ? 1.0 : 2.0));
   }

   public static boolean isCompactBlock(ItemStack stack) {
      return stack.m_150930_(Items.f_42200_) || stack.m_204117_(net.minecraftforge.common.Tags.Items.STORAGE_BLOCKS);
   }

   public static int unitsPer(ItemStack stack) {
      return isCompactBlock(stack) ? 9 : 1;
   }

   public static boolean isMineral(ItemStack stack) {
      return stack.m_204117_(net.minecraftforge.common.Tags.Items.ORES)
         || stack.m_204117_(net.minecraftforge.common.Tags.Items.INGOTS)
         || stack.m_204117_(net.minecraftforge.common.Tags.Items.GEMS)
         || stack.m_204117_(net.minecraftforge.common.Tags.Items.RAW_MATERIALS)
         || stack.m_204117_(net.minecraftforge.common.Tags.Items.STORAGE_BLOCKS)
         || stack.m_204117_(net.minecraftforge.common.Tags.Items.NUGGETS)
         || stack.m_204117_(net.minecraftforge.common.Tags.Items.DUSTS)
         || stack.m_150930_(Items.f_42419_)
         || stack.m_150930_(Items.f_42692_)
         || stack.m_150930_(Items.f_151049_)
         || stack.m_150930_(Items.f_42534_)
         || stack.m_150930_(Items.f_42451_)
         || stack.m_150930_(Items.f_42525_)
         || stack.m_150930_(Items.f_42415_)
         || stack.m_150930_(Items.f_42616_)
         || stack.m_150930_(Items.f_41835_)
         || stack.m_150930_(Items.f_150963_);
   }

   public static boolean accepts(TrainCarEntity.Cargo cargo, ItemStack stack) {
      if (stack.m_41619_()) {
         return false;
      } else {
         return switch (cargo) {
            case COAL -> stack.m_204117_(ItemTags.f_13160_) || stack.m_150930_(Items.f_42200_);
            case FOOD -> stack.m_41720_().m_41472_();
            case MINERAL -> isMineral(stack);
            default -> false;
         };
      }
   }

   public boolean acceptsItem(ItemStack stack) {
      return accepts(this.variant().cargo, stack);
   }

   public boolean hasCargo() {
      return this.units > 0 || this.fillUnits() > 0;
   }

   public int addCargo(ItemStack stack) {
      if (!this.acceptsItem(stack)) {
         return 0;
      } else {
         int per = unitsPer(stack);
         int room = (this.maxUnits() - this.units) / per;
         int n = Math.min(stack.m_41613_(), room);
         if (n <= 0) {
            return 0;
         } else {
            int left = n;

            for (ItemStack h : this.hold) {
               if (left <= 0) {
                  break;
               }

               if (ItemStack.m_150942_(h, stack)) {
                  int space = Math.min(h.m_41741_(), 64) - h.m_41613_();
                  int put = Math.min(space, left);
                  if (put > 0) {
                     h.m_41769_(put);
                     left -= put;
                  }
               }
            }

            while (left > 0) {
               ItemStack part = stack.m_41777_();
               int put = Math.min(left, Math.min(part.m_41741_(), 64));
               part.m_41764_(put);
               this.hold.add(part);
               left -= put;
            }

            stack.m_41774_(n);
            this.units += n * per;
            this.f_19804_.m_135381_(FILL, this.units);
            this.refreshKind();
            return n;
         }
      }
   }

   @Nullable
   public ItemStack takeCargo() {
      if (this.hold.isEmpty()) {
         return null;
      } else {
         ItemStack out = this.hold.remove(this.hold.size() - 1);
         this.units = Math.max(0, this.units - out.m_41613_() * unitsPer(out));
         if (this.hold.isEmpty()) {
            this.units = 0;
         }

         this.f_19804_.m_135381_(FILL, this.units);
         this.refreshKind();
         return out;
      }
   }

   private void tellCargo(Player player) {
      TrainCarEntity.Variant v = this.variant();
      if (v.isSteam()) {
         player.m_5661_(Component.m_237110_("hud.beautifuldecor.train_fuel", new Object[]{this.fillUnits(), v.capacity}), true);
      } else {
         player.m_5661_(
            Component.m_237110_(
               this.fillUnits() > v.capacity ? "hud.beautifuldecor.train_cargo_over" : "hud.beautifuldecor.train_cargo",
               new Object[]{this.fillUnits(), v.capacity, String.format("%.1f", this.totalMassKg() / 1000.0)}
            ),
            true
         );
      }
   }

   public Component m_5677_() {
      return Component.m_237115_("entity.beautifuldecor." + this.variant().id);
   }

   public boolean m_6087_() {
      return !this.m_213877_();
   }

   public boolean canRiderInteract() {
      return true;
   }

   public boolean m_6094_() {
      return false;
   }

   protected boolean m_7310_(Entity passenger) {
      return !this.isRolled() && this.m_20197_().size() < this.variant().seats();
   }

   public void m_19956_(Entity passenger, MoveFunction callback) {
      if (this.m_20363_(passenger)) {
         double[][] seats = TrainSeats.of(this.variant().id);
         if (seats.length != 0) {
            int index = Math.min(this.m_20197_().indexOf(passenger), seats.length - 1);
            double side = seats[index][0];
            double fwd = seats[index][2];
            double height = seats[index][1];
            float yaw = this.m_146908_() * 0.017453292F;
            double fx = -Mth.m_14031_(yaw);
            double fz = Mth.m_14089_(yaw);
            double lx = Mth.m_14089_(yaw);
            double lz = Mth.m_14031_(yaw);
            double theta = -this.m_146909_() * 0.017453292F;
            double up = height * Math.cos(theta) + fwd * Math.sin(theta);
            double f = fwd * Math.cos(theta) - height * Math.sin(theta);
            callback.m_20372_(passenger, this.m_20185_() + fx * f + lx * side, this.m_20186_() + up, this.m_20189_() + fz * f + lz * side);
         }
      }
   }

   public Vec3 m_7688_(LivingEntity passenger) {
      float yaw = this.m_146908_() * 0.017453292F;
      double lx = Mth.m_14089_(yaw);
      double lz = Mth.m_14031_(yaw);

      for (double d : new double[]{2.6, -2.6}) {
         Vec3 pos = new Vec3(this.m_20185_() + lx * d, this.m_20186_() + 0.1, this.m_20189_() + lz * d);
         if (this.m_9236_().m_45756_(passenger, passenger.m_20191_().m_82383_(pos.m_82546_(passenger.m_20182_())))) {
            return pos;
         }
      }

      return super.m_7688_(passenger);
   }

   public InteractionResult m_6096_(Player player, InteractionHand hand) {
      boolean client = this.m_9236_().f_46443_;
      ItemStack held = player.m_21120_(hand);
      TrainCarEntity.Variant v = this.variant();
      if (held.m_41720_() instanceof TrainCarItem carItem) {
         return client ? InteractionResult.SUCCESS : carItem.attachToTrain(player, this, held);
      } else {
         double[] lightBtn = lightButton(v.id);
         if (hand == InteractionHand.MAIN_HAND && v.isLoco() && lightBtn != null && this.lookingAt(player, lightBtn, 0.17)) {
            if (!client && player instanceof ServerPlayer sp) {
               this.toggleTrainLights(sp);
            }

            return InteractionResult.m_19078_(client);
         } else {
            double[] doorBtn = doorButton(v.id);
            if (hand != InteractionHand.MAIN_HAND
               || !v.isLoco()
               || doorBtn == null
               || !this.lookingAt(player, doorBtn) && !this.lookingAt(player, new double[]{-doorBtn[0], doorBtn[1], doorBtn[2]})) {
               if (v.isCoach()
                  && !held.m_41619_()
                  && held.m_41720_() == ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "ad_tv"))) {
                  if (!client) {
                     if (this.installTv()) {
                        if (!player.m_150110_().f_35937_) {
                           held.m_41774_(1);
                        }

                        this.m_9236_()
                           .m_6263_(null, this.m_20185_(), this.m_20186_() + 2.0, this.m_20189_(), SoundEvents.f_12013_, SoundSource.NEUTRAL, 1.0F, 1.0F);
                     } else if (player instanceof ServerPlayer sp) {
                        sp.m_5661_(Component.m_237115_("message.beautifuldecor.train_tv_full"), true);
                     }
                  }

                  return InteractionResult.m_19078_(client);
               } else if (hand == InteractionHand.MAIN_HAND && v.isLoco() && this.lookingAtButton(player)) {
                  if (!client) {
                     TrainCarEntity head = this;

                     for (int guard = 0; guard < 64 && head.frontId != null; guard++) {
                        TrainCarEntity next = head.carById(head.frontId);
                        if (next == null) {
                           break;
                        }

                        head = next;
                     }

                     head.emergency = !head.emergency;
                     this.m_9236_()
                        .m_6263_(
                           null,
                           this.m_20185_(),
                           this.m_20186_() + 2.5,
                           this.m_20189_(),
                           SoundEvents.f_12444_,
                           SoundSource.NEUTRAL,
                           1.0F,
                           head.emergency ? 0.7F : 1.2F
                        );
                     if (player instanceof ServerPlayer sp) {
                        sp.m_5661_(
                           Component.m_237115_(head.emergency ? "hud.beautifuldecor.train_emergency_on" : "hud.beautifuldecor.train_emergency_off"), true
                        );
                     }
                  }

                  return InteractionResult.m_19078_(client);
               } else if (held.m_41720_() instanceof TrainRemoteItem) {
                  if (!client && player instanceof ServerPlayer sp) {
                     if (v.isLoco()) {
                        TrainRemoteItem.link(held, this.m_20148_());
                        TrainRemoteItem.openMenu(sp, this);
                     } else {
                        sp.m_5661_(Component.m_237115_("message.beautifuldecor.train_remote.only_loco"), true);
                     }
                  }

                  return InteractionResult.m_19078_(client);
               } else if (v.cargo != TrainCarEntity.Cargo.NONE && this.acceptsItem(held)) {
                  if (client) {
                     return InteractionResult.SUCCESS;
                  } else {
                     int moved = this.addCargo(held);
                     if (player.m_36341_()) {
                        for (int i = 0; i < player.m_150109_().m_6643_() && this.fillUnits() < this.maxUnits(); i++) {
                           ItemStack slot = player.m_150109_().m_8020_(i);
                           if (slot != held && ItemStack.m_150942_(slot, held)) {
                              moved += this.addCargo(slot);
                           }
                        }
                     }

                     if (moved > 0) {
                        this.m_9236_()
                           .m_6263_(null, this.m_20185_(), this.m_20186_() + 1.5, this.m_20189_(), SoundEvents.f_11996_, SoundSource.NEUTRAL, 0.8F, 0.9F);
                     }

                     this.tellCargo(player);
                     return InteractionResult.CONSUME;
                  }
               } else if (v.isCoach() && !this.doorsOpen() && !player.m_36341_()) {
                  if (!client && player instanceof ServerPlayer spx) {
                     spx.m_5661_(Component.m_237115_("message.beautifuldecor.train_doors_closed_board"), true);
                  }

                  return InteractionResult.m_19078_(client);
               } else if (!v.isLoco() && !v.isCoach()) {
                  if (player.m_36341_()) {
                     if (client) {
                        return InteractionResult.SUCCESS;
                     } else {
                        if (this.hasCargo()) {
                           ItemStack out = this.takeCargo();
                           if (out != null && !player.m_150109_().m_36054_(out)) {
                              this.m_19983_(out);
                           }

                           this.tellCargo(player);
                        } else {
                           this.pickUp(player);
                        }

                        return InteractionResult.CONSUME;
                     }
                  } else {
                     if (!client) {
                        this.tellCargo(player);
                     }

                     return InteractionResult.m_19078_(client);
                  }
               } else if (player.m_36341_()) {
                  if (!this.m_20160_()) {
                     if (!client) {
                        this.pickUp(player);
                     }

                     return InteractionResult.m_19078_(client);
                  } else {
                     return InteractionResult.PASS;
                  }
               } else if (client) {
                  return InteractionResult.SUCCESS;
               } else if (!player.m_20329_(this)) {
                  if (v.isCoach()) {
                     player.m_5661_(Component.m_237115_("hud.beautifuldecor.train_full"), true);
                  }

                  return InteractionResult.PASS;
               } else {
                  if (player instanceof ServerPlayer spx) {
                     int idx = this.m_20197_().indexOf(player);
                     if (v.isLoco() && idx == 0) {
                        spx.m_5661_(Component.m_237115_("hud.beautifuldecor.train_controls"), true);
                     } else if (v.isCoach()) {
                        spx.m_5661_(Component.m_237110_("hud.beautifuldecor.train_seated", new Object[]{idx + 1, v.seats()}), true);
                     }
                  }

                  return InteractionResult.CONSUME;
               }
            } else {
               if (!client && player instanceof ServerPlayer spxx) {
                  this.toggleTrainDoors(spxx);
               }

               return InteractionResult.m_19078_(client);
            }
         }
      }
   }

   private void pickUp(Player player) {
      ItemStack stack = VehiclePaint.carry(this, this.m_142340_());
      if (!player.m_150110_().f_35937_ && !player.m_150109_().m_36054_(stack)) {
         this.m_19983_(stack);
      }

      this.m_146870_();
   }

   public boolean m_6469_(DamageSource source, float amount) {
      if (!this.m_213877_() && !this.m_9236_().f_46443_) {
         if (source.m_7639_() instanceof Player player && !this.m_20160_()) {
            if (!player.m_150110_().f_35937_) {
               this.m_19983_(VehiclePaint.carry(this, this.m_142340_()));
            }

            this.m_146870_();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public ItemStack m_142340_() {
      return new ItemStack(this.variant().item());
   }

   public void m_142687_(RemovalReason reason) {
      if (!this.m_9236_().f_46443_) {
         VehicleLights.clear(this);
      }

      if (!this.m_9236_().f_46443_ && reason.m_146965_()) {
         for (ItemStack stack : this.hold) {
            this.m_19983_(stack);
         }

         this.hold.clear();
         this.unlinkNeighbours();
      }

      super.m_142687_(reason);
   }

   public TrainRoute route() {
      return this.route;
   }

   public void setInput(int flags) {
      this.inputFlags = flags & 7;
      this.inputTime = this.m_9236_().m_46467_();
   }

   private RailPath.Lookup lookup() {
      Level level = this.m_9236_();
      int family = this.variant().family;
      MutableBlockPos pos = new MutableBlockPos();
      return (x, y, z) -> {
         pos.m_122178_(x, y, z);
         if (!level.m_46805_(pos)) {
            return null;
         } else {
            BlockState state = level.m_8055_(pos);
            return FreightRailBlock.pieceAt(level, pos, state, family);
         }
      };
   }

   public boolean isPlaced() {
      return this.placed;
   }

   public boolean onRails() {
      return this.placed && this.cur != null && !this.free && !this.wreck;
   }

   public void placeOn(RailPath.Cursor cursor) {
      this.cur = cursor;
      this.placed = true;
      this.updatePose(this.lookup());
   }

   @Nullable
   public RailPath.Cursor frontCursor() {
      return this.cur == null ? null : this.cur.copy();
   }

   @Nullable
   public RailPath.Cursor rearCursor(RailPath.Lookup lookup) {
      if (this.cur == null) {
         return null;
      } else {
         RailPath.Cursor c = this.cur.copy();
         c.advance(-this.variant().wheelbase, lookup);
         return c;
      }
   }

   public RailPath.Lookup railLookup() {
      return this.lookup();
   }

   private void snapToRail() {
      RailPath.Lookup lk = this.lookup();
      BlockPos base = this.m_20183_();

      for (int dy = 0; dy >= -2; dy--) {
         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               int x = base.m_123341_() + dx;
               int y = base.m_123342_() + dy;
               int z = base.m_123343_() + dz;
               RailPath.Piece shape = lk.shapeAt(x, y, z);
               if (shape != null) {
                  double[] t = new double[2];
                  shape.tangent(shape.length() / 2.0, t);
                  float yaw = this.m_146908_() * 0.017453292F;
                  double dot = t[0] * -Mth.m_14031_(yaw) + t[1] * Mth.m_14089_(yaw);
                  RailPath.Cursor c = new RailPath.Cursor(x, y, z, shape, shape.length() / 2.0, dot >= 0.0 ? 1 : -1);
                  c.advance(this.variant().wheelbase / 2.0, lk);
                  this.placeOn(c);
                  return;
               }
            }
         }
      }
   }

   private void updatePose(RailPath.Lookup lookup) {
      if (this.cur != null) {
         RailPath.Cursor rc = this.rcCache != null ? this.rcCache : this.rearBogie(lookup);
         this.rcCache = null;
         double[] f = new double[3];
         double[] r = new double[3];
         this.frontPoint(f);
         rc.worldPoint(r);
         double dx = f[0] - r[0];
         double dz = f[2] - r[2];
         double h0 = Math.hypot(dx, dz);
         if (this.gapR > 0.05 && h0 > 1.0E-4) {
            r[0] -= dx / h0 * this.gapR;
            r[2] -= dz / h0 * this.gapR;
         }

         f[1] -= this.dropF;
         r[1] -= this.dropR;
         dx = f[0] - r[0];
         double dy = f[1] - r[1];
         dz = f[2] - r[2];
         double h = Math.hypot(dx, dz);
         float yaw = h > 1.0E-4 ? RailPath.yawOf(dx, dz) : this.m_146908_();
         float pitch = h > 1.0E-4 ? (float)(-Math.toDegrees(Math.atan2(dy, h))) : 0.0F;
         pitch = Mth.m_14036_(pitch, -80.0F, 80.0F);
         this.slope = (float)((this.cur.slope() + rc.slope()) * 0.5);
         this.m_6034_((f[0] + r[0]) / 2.0, (f[1] + r[1]) / 2.0, (f[2] + r[2]) / 2.0);
         this.m_19915_(yaw, pitch);
         this.updateHull();
      }
   }

   private RailPath.Cursor rearBogie(RailPath.Lookup lookup) {
      double need = Math.max(0.5, this.variant().wheelbase - this.overhang);
      RailPath.Cursor rc = this.cur.copy();
      double mv = rc.advance(-need, lookup);
      this.gapR = Math.max(0.0, need - Math.abs(mv));
      return rc;
   }

   private void frontPoint(double[] f) {
      this.cur.worldPoint(f);
      if (this.overhang > 0.0) {
         double[] t = new double[2];
         this.cur.shape.tangent(this.cur.s, t);
         double len = Math.hypot(t[0], t[1]);
         if (len > 1.0E-6) {
            f[0] += t[0] / len * this.cur.dir * this.overhang;
            f[2] += t[1] / len * this.cur.dir * this.overhang;
         }

         f[1] += this.cur.slope() * this.overhang;
      }
   }

   private void moveAlong(double step, RailPath.Lookup lk, boolean runOff) {
      double s = step;
      if (step < 0.0 && this.overhang > 0.0) {
         double back = Math.min(this.overhang, -step);
         this.overhang -= back;
         s = step + back;
      }

      if (s != 0.0) {
         double got = this.cur.advance(s, lk);
         if (runOff && s > 0.0 && got < s - 1.0E-6) {
            this.overhang += s - got;
         }
      }
   }

   private void checkBogies(RailPath.Lookup lk) {
      this.rcCache = this.rearBogie(lk);
      this.frontLost = lk.shapeAt(this.cur.x, this.cur.y, this.cur.z) == null;
      this.rearLost = this.gapR > 0.05 || lk.shapeAt(this.rcCache.x, this.rcCache.y, this.rcCache.z) == null;
      boolean fallF = this.frontLost || this.overhang > 0.05;
      if (fallF) {
         this.vyF = Math.max(this.vyF - 0.0375, -3.0);
         this.dropF = this.dropF - this.vyF;
      } else if (this.dropF > 0.0) {
         this.dropF = 0.0;
         this.vyF = 0.0;
      }

      if (this.rearLost) {
         this.vyR = Math.max(this.vyR - 0.0375, -3.0);
         this.dropR = this.dropR - this.vyR;
      } else if (this.dropR > 0.0) {
         this.dropR = 0.0;
         this.vyR = 0.0;
      }

      this.touchdown = false;
      if (this.dropF > 0.0) {
         double[] f = new double[3];
         this.frontPoint(f);
         double g = groundTop(this.m_9236_(), f[0], f[2], f[1] + 0.5);
         if (g > f[1] - this.dropF) {
            this.touchdown = this.touchdown | this.dropF > 0.3;
            this.dropF = Math.max(0.0, f[1] - g);
            this.vyF = 0.0;
         }
      }

      if (this.dropR > 0.0) {
         double[] r = new double[3];
         this.rcCache.worldPoint(r);
         double g = groundTop(this.m_9236_(), r[0], r[2], r[1] + 0.5);
         if (g > r[1] - this.dropR) {
            this.touchdown = this.touchdown | this.dropR > 0.3;
            this.dropR = Math.max(0.0, r[1] - g);
            this.vyR = 0.0;
         }
      }
   }

   private boolean shouldGoFree() {
      double half = this.variant().wheelbase * 0.5;
      return this.overhang >= half
         || this.dropF > half
         || this.dropR > half
         || this.touchdown
         || this.frontLost && this.rearLost && (this.dropF > 0.6 || this.dropR > 0.6);
   }

   private double crashOnRails(List<TrainCarEntity> chain, RailPath.Lookup lk, double v, double totalKg) {
      if (!(Math.abs(v) * 72.0 < 20.0) && this.m_9236_() instanceof ServerLevel sl) {
         TrainCarEntity lead = v > 0.0 ? chain.get(0) : chain.get(chain.size() - 1);
         if (!lead.free && !lead.wreck && lead.cur != null) {
            RailPath.Cursor c = v > 0.0 ? lead.cur.copy() : lead.rearCursor(lk);
            double sign = v > 0.0 ? 1.0 : -1.0;
            double reach = Math.abs(v) * 2.0 + 2.5;
            List<double[]> points = new ArrayList<>();
            double[] w = new double[3];

            for (double d = 0.0; d <= reach; d += 0.5) {
               c.worldPoint(w);
               points.add(new double[]{w[0], w[1], w[2], d});
               if (Math.abs(c.advance(sign * 0.5, lk)) < 0.25) {
                  break;
               }
            }

            float yaw = lead.m_146908_() * 0.017453292F;
            Vec3 motion = new Vec3(-Mth.m_14031_(yaw) * v, 0.0, Mth.m_14089_(yaw) * v);
            return VehicleCrash.processPath(sl, lead, points, 3.0, motion, totalKg);
         } else {
            return -1.0;
         }
      } else {
         return -1.0;
      }
   }

   private boolean crashFree() {
      double sp = Math.hypot(this.fvx, this.fvz);
      if (!(sp * 72.0 < 20.0) && this.m_9236_() instanceof ServerLevel sl) {
         ArrayList var9 = new ArrayList();

         for (HullPart part : this.hullParts) {
            if (part != null) {
               var9.add(part.m_20191_());
            }
         }

         if (var9.isEmpty()) {
            var9.add(this.m_20191_());
         }

         double cap = VehicleCrash.process(
            sl, this, var9, new Vec3(this.fvx, 0.0, this.fvz), this.totalMassKg(), this.wreck ? VehicleCrash.Mode.GROUND : VehicleCrash.Mode.STRICT, 1.5
         );
         if (cap < 0.0) {
            return false;
         } else {
            double k = Math.min(1.0, cap / sp);
            this.fvx *= k;
            this.fvz *= k;
            return true;
         }
      } else {
         return false;
      }
   }

   public boolean isRolled() {
      return (Integer)this.f_19804_.m_135370_(ROLL_SIDE) != 0;
   }

   public float getRollOver(float partialTick) {
      return Mth.m_14179_(partialTick, this.rollAngleO, this.rollAngle);
   }

   private void tickRollAngle() {
      this.rollAngleO = this.rollAngle;
      float goal = ((Integer)this.f_19804_.m_135370_(ROLL_SIDE)).intValue() * 90.0F;
      float diff = goal - this.rollAngle;
      if (Math.abs(diff) < 0.6F) {
         this.rollAngle = goal;
      } else {
         this.rollAngle = this.rollAngle + (diff * 0.12F + Math.signum(diff) * 0.5F);
      }
   }

   private boolean derailCheck(double v, boolean enabled) {
      float yaw = this.m_146908_();
      boolean followed = this.derailDelay > 0 && --this.derailDelay == 0;
      if (Float.isNaN(this.lastYaw)) {
         this.lastYaw = yaw;
         return enabled && followed;
      } else {
         float d = Mth.m_14177_(yaw - this.lastYaw);
         this.lastYaw = yaw;
         double lateral = Math.abs(v) * Math.toRadians(Math.abs(d));
         this.lateralEma = this.lateralEma + (lateral - this.lateralEma) * 0.5;
         if (Math.abs(d) > 0.02F) {
            this.tipSide = (d >= 0.0F ? 1 : -1) * (v >= 0.0 ? 1 : -1);
         }

         boolean tip = enabled && Math.abs(v) > 0.3 && this.lateralEma > TrainDerail.limit(hullTop(this.variant()));
         this.tipTicks = tip ? this.tipTicks + 1 : Math.max(0, this.tipTicks - 1);
         if (this.tipTicks >= 4) {
            this.derailSide = this.tipSide;
            return true;
         } else {
            return enabled && followed;
         }
      }
   }

   private void derail(int side) {
      if (!this.free && !this.wreck && side != 0) {
         double vx = this.m_20185_() - this.prevPX;
         double vz = this.m_20189_() - this.prevPZ;
         double sp = Math.hypot(vx, vz);
         float yawRad = this.m_146908_() * 0.017453292F;
         double along = vx * -Mth.m_14031_(yawRad) + vz * Mth.m_14089_(yawRad);
         this.fvx = vx;
         this.fvz = vz;
         this.fvy = (this.vyF + this.vyR) * 0.5 + along * this.slope;
         TrainCarEntity rear = this.carById(this.rearId);
         TrainCarEntity front = this.carById(this.frontId);
         if (rear != null) {
            rear.runaway = true;
            rear.derailSide = side;
            rear.derailDelay = Math.max(2, (int)Math.ceil(this.variant().length / Math.max(sp, 0.2)));
         }

         if (front != null) {
            TrainCarEntity head = front;

            for (int i = 0; i < 4096 && head.frontId != null; i++) {
               TrainCarEntity up = head.carById(head.frontId);
               if (up == null) {
                  break;
               }

               head = up;
            }

            head.emergency = true;
         }

         this.unlinkNeighbours();
         this.f_19804_.m_135381_(ROLL_SIDE, side);
         this.free = true;
         this.wreck = false;
         this.speed = 0.0;
         this.runaway = false;
         this.derailDelay = 0;
         double mps = sp * 20.0;
         float damage = (float)Math.max(0.0, Math.min(20.0, (mps - 6.0) * 0.45));
         Vec3 slide = new Vec3(vx, 0.0, vz);
         Vec3 out = new Vec3(Mth.m_14089_(yawRad), 0.0, Mth.m_14031_(yawRad)).m_82490_(side * 0.35);

         for (Entity passenger : new ArrayList(this.m_20197_())) {
            passenger.m_8127_();
            passenger.m_20256_(slide.m_82490_(0.8).m_82549_(out).m_82520_(0.0, 0.3, 0.0));
            passenger.f_19864_ = true;
            if (damage > 0.0F) {
               passenger.m_6469_(this.m_269291_().m_269515_(), damage);
            }
         }

         if (this.m_9236_() instanceof ServerLevel sl) {
            sl.m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11668_, SoundSource.NEUTRAL, 1.6F, 0.4F);
            sl.m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11983_, SoundSource.NEUTRAL, 1.0F, 0.6F);
            sl.m_8767_(ParticleTypes.f_123759_, this.m_20185_(), this.m_20186_() + 0.5, this.m_20189_(), (int)Math.min(40.0, 8.0 + mps), 1.5, 0.4, 1.5, 0.05);
         }
      }
   }

   public boolean isDerailed() {
      return this.free || this.wreck;
   }

   public void craneRightUp() {
      this.f_19804_.m_135381_(ROLL_SIDE, 0);
   }

   @Nullable
   private RailPath.Cursor nearestRail(int radius) {
      RailPath.Lookup lk = this.lookup();
      BlockPos base = this.m_20183_();
      double bestD = 1.7976931348623157E308;
      RailPath.Cursor best = null;

      for (int dy = -3; dy <= 3; dy++) {
         for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
               int x = base.m_123341_() + dx;
               int y = base.m_123342_() + dy;
               int z = base.m_123343_() + dz;
               RailPath.Piece shape = lk.shapeAt(x, y, z);
               if (shape != null) {
                  double d = (x + 0.5 - this.m_20185_()) * (x + 0.5 - this.m_20185_())
                     + (z + 0.5 - this.m_20189_()) * (z + 0.5 - this.m_20189_())
                     + dy * dy * 0.5;
                  if (!(d >= bestD)) {
                     double[] t = new double[2];
                     shape.tangent(shape.length() / 2.0, t);
                     float yaw = this.m_146908_() * 0.017453292F;
                     double dot = t[0] * -Mth.m_14031_(yaw) + t[1] * Mth.m_14089_(yaw);
                     RailPath.Cursor c = new RailPath.Cursor(x, y, z, shape, shape.length() / 2.0, dot >= 0.0 ? 1 : -1);
                     bestD = d;
                     best = c;
                  }
               }
            }
         }
      }

      if (best != null) {
         best.advance(this.variant().wheelbase / 2.0, lk);
      }

      return best;
   }

   public boolean canReRail(int radius) {
      return this.nearestRail(radius) != null;
   }

   public boolean reRail(int radius) {
      RailPath.Cursor c = this.nearestRail(radius);
      if (c == null) {
         return false;
      } else {
         this.f_19804_.m_135381_(ROLL_SIDE, 0);
         this.free = false;
         this.wreck = false;
         this.craneHold = false;
         this.runaway = false;
         this.emergency = false;
         this.derailDelay = 0;
         this.tipTicks = 0;
         this.lateralEma = 0.0;
         this.lastYaw = 0.0F / 0.0F;
         this.fvx = 0.0;
         this.fvy = 0.0;
         this.fvz = 0.0;
         this.dropF = 0.0;
         this.dropR = 0.0;
         this.vyF = 0.0;
         this.vyR = 0.0;
         this.overhang = 0.0;
         this.gapR = 0.0;
         this.frontLost = false;
         this.rearLost = false;
         this.touchdown = false;
         this.speed = 0.0;
         this.placeOn(c);
         return true;
      }
   }

   private void goFree(double v) {
      float yaw = this.m_146908_() * 0.017453292F;
      this.fvx = -Mth.m_14031_(yaw) * v;
      this.fvz = Mth.m_14089_(yaw) * v;
      this.fvy = (this.vyF + this.vyR) * 0.5 + v * this.slope;
      TrainCarEntity rear = this.carById(this.rearId);
      if (rear != null) {
         rear.runaway = true;
      }

      this.unlinkNeighbours();
      this.free = true;
      this.wreck = false;
      this.speed = 0.0;
      this.runaway = false;
      this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11668_, SoundSource.NEUTRAL, 1.2F, 0.5F);
   }

   private static double groundTop(Level lv, double x, double z, double fromY) {
      int bx = Mth.m_14107_(x);
      int bz = Mth.m_14107_(z);
      int y0 = Mth.m_14107_(fromY);
      MutableBlockPos mp = new MutableBlockPos();

      for (int y = y0; y >= Math.max(lv.m_141937_(), y0 - 14); y--) {
         mp.m_122178_(bx, y, bz);
         if (!lv.m_46805_(mp)) {
            return -1.0E9;
         }

         BlockState st = lv.m_8055_(mp);
         if (!st.m_60795_()) {
            VoxelShape shape = st.m_60812_(lv, mp);
            if (!shape.m_83281_()) {
               return y + shape.m_83297_(Axis.Y);
            }
         }
      }

      return -1.0E9;
   }

   private void tickFree() {
      double half = this.variant().wheelbase * 0.5;
      float yaw = this.m_146908_() * 0.017453292F;
      if (this.m_20186_() < this.m_9236_().m_141937_() - 64) {
         this.m_146870_();
      } else if (this.wreck) {
         this.wreckTick(half, yaw);
      } else {
         this.crashFree();
         double oldY = this.m_20186_();
         float oldPitch = this.m_146909_();
         this.fvy = Math.max(this.fvy - 0.0375, -3.0);
         double nx = this.m_20185_() + this.fvx;
         double ny = oldY + this.fvy;
         double nz = this.m_20189_() + this.fvz;
         double along = this.fvx * -Mth.m_14031_(yaw) + this.fvz * Mth.m_14089_(yaw);
         double hv = Math.hypot(this.fvx, this.fvz) * (along >= 0.0 ? 1.0 : -1.0);
         float target = Mth.m_14036_((float)(-Math.toDegrees(Math.atan2(this.fvy, hv))), -75.0F, 75.0F);
         float pitch = oldPitch + (target - oldPitch) * 0.06F;
         double sin = Math.sin(Math.toRadians(pitch));
         double sinOld = Math.sin(Math.toRadians(oldPitch));
         double worst = 0.0;

         for (double k : new double[]{-half, 0.0, half}) {
            double sx = nx - Mth.m_14031_(yaw) * k;
            double sz = nz + Mth.m_14089_(yaw) * k;
            double sy = ny - k * sin;
            double syOld = oldY - k * sinOld;
            double g = groundTop(this.m_9236_(), sx, sz, Math.max(sy, syOld) + 1.0);
            worst = Math.max(worst, g - sy);
         }

         if (worst > 0.0) {
            double impact = Math.abs(this.fvy);
            ny += Math.min(worst, 2.5);
            if (worst > 1.5) {
               this.fvx = 0.0;
               this.fvz = 0.0;
            }

            this.land(impact);
            double keep = this.isRolled() ? 0.95 : 0.7;
            this.fvx *= keep;
            this.fvz *= keep;
            this.fvy = 0.0;
            this.wreck = true;
         }

         this.m_6034_(nx, ny, nz);
         this.m_19915_(this.m_146908_(), pitch);
         this.updateHull();
      }
   }

   private void wreckTick(double half, float yaw) {
      boolean crashed = this.crashFree();
      double friction = this.isRolled() ? 0.95 : 0.88;
      this.fvx *= friction;
      this.fvz *= friction;
      if (this.isRolled() && Math.hypot(this.fvx, this.fvz) > 0.1 && this.m_9236_() instanceof ServerLevel sl) {
         float yr = this.m_146908_() * 0.017453292F;
         double edge = ((Integer)this.f_19804_.m_135370_(ROLL_SIDE)).intValue() * 1.5;
         double ex = this.m_20185_() + Mth.m_14089_(yr) * edge;
         double ez = this.m_20189_() + Mth.m_14031_(yr) * edge;
         sl.m_8767_(ParticleTypes.f_175830_, ex, this.m_20186_() + 0.2, ez, 4, 0.3, 0.1, 0.3, 0.4);
         if (this.f_19797_ % 7 == 0) {
            sl.m_6263_(null, ex, this.m_20186_(), ez, SoundEvents.f_11998_, SoundSource.NEUTRAL, 1.0F, 0.5F);
         }
      }

      if (Math.hypot(this.fvx, this.fvz) < 0.01) {
         this.fvx = 0.0;
         this.fvz = 0.0;
      }

      double nx = this.m_20185_() + this.fvx;
      double nz = this.m_20189_() + this.fvz;
      if (!crashed && (this.fvx != 0.0 || this.fvz != 0.0)) {
         BlockPos ahead = BlockPos.m_274561_(nx + this.fvx * 6.0, this.m_20186_() + 1.0, nz + this.fvz * 6.0);
         if (this.m_9236_().m_46805_(ahead) && !this.m_9236_().m_8055_(ahead).m_60812_(this.m_9236_(), ahead).m_83281_()) {
            this.fvx = 0.0;
            this.fvz = 0.0;
            nx = this.m_20185_();
            nz = this.m_20189_();
         }
      }

      double gF = groundTop(this.m_9236_(), nx - Mth.m_14031_(yaw) * half, nz + Mth.m_14089_(yaw) * half, this.m_20186_() + 2.0);
      double gR = groundTop(this.m_9236_(), nx + Mth.m_14031_(yaw) * half, nz - Mth.m_14089_(yaw) * half, this.m_20186_() + 2.0);
      float pitch = this.m_146909_();
      double ny = this.m_20186_();
      if (gF > -1.0E8 && gR > -1.0E8) {
         float goal = Mth.m_14036_((float)(-Math.toDegrees(Math.atan2(gF - gR, 2.0 * half))), -45.0F, 45.0F);
         pitch += (goal - pitch) * 0.12F;
         double sin = Math.sin(Math.toRadians(pitch));
         double rest = Math.max(gF + half * sin, gR - half * sin);
         if (rest < ny - 0.6) {
            this.wreck = false;
            this.fvy = 0.0;
         } else {
            ny += (rest - ny) * 0.5;
         }
      }

      this.m_6034_(nx, ny, nz);
      this.m_19915_(this.m_146908_(), pitch);
      this.updateHull();
   }

   private void land(double impact) {
      double metersPerSecond = impact * 20.0;
      if (!(metersPerSecond < 5.0) && this.m_9236_() instanceof ServerLevel sl) {
         double fallHeight = metersPerSecond * metersPerSecond / 30.0;
         float damage = (float)((fallHeight - 4.0) * 0.6);
         if (damage >= 1.0F) {
            for (Entity p : this.m_20197_()) {
               if (p instanceof LivingEntity living) {
                  living.m_6469_(this.m_269291_().m_268989_(), damage);
               }
            }
         }

         sl.m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11668_, SoundSource.NEUTRAL, 1.5F, 0.45F);
         if (metersPerSecond > 14.0) {
            sl.m_6263_(null, this.m_20185_(), this.m_20186_(), this.m_20189_(), SoundEvents.f_11913_, SoundSource.NEUTRAL, 1.0F, 0.8F);
         }

         sl.m_8767_(ParticleTypes.f_123759_, this.m_20185_(), this.m_20186_() + 0.5, this.m_20189_(), (int)Math.min(40.0, metersPerSecond), 2.0, 0.4, 2.0, 0.05);
      }
   }

   @Nullable
   private TrainCarEntity carById(@Nullable UUID id) {
      if (id != null && this.m_9236_() instanceof ServerLevel server) {
         return server.m_8791_(id) instanceof TrainCarEntity car && !car.m_213877_() ? car : null;
      } else {
         return null;
      }
   }

   public void coupleBehind(TrainCarEntity behind) {
      this.rearId = behind.m_20148_();
      behind.frontId = this.m_20148_();
   }

   public boolean isHead() {
      return this.frontId == null;
   }

   public boolean isTail() {
      return this.rearId == null;
   }

   private void unlinkNeighbours() {
      TrainCarEntity front = this.carById(this.frontId);
      TrainCarEntity rear = this.carById(this.rearId);
      if (front != null && this.m_20148_().equals(front.rearId)) {
         front.rearId = null;
      }

      if (rear != null && this.m_20148_().equals(rear.frontId)) {
         rear.frontId = null;
      }

      this.frontId = null;
      this.rearId = null;
   }

   public int carsBehindIncludingThis() {
      int n = 1;
      TrainCarEntity c = this;

      for (int i = 0; i < 4096; i++) {
         c = c.carById(c.rearId);
         if (c == null) {
            break;
         }

         n++;
      }

      return n;
   }

   public boolean isMultipartEntity() {
      return true;
   }

   public PartEntity<?>[] getParts() {
      return this.hullParts;
   }

   private static double hullTop(TrainCarEntity.Variant v) {
      switch (v) {
         case COAL_WAGON:
            return 3.5;
         case FOOD_WAGON:
            return 3.75;
         case MINERAL_WAGON:
            return 4.0;
         case FREIGHT_LOCO:
         case STEAM_CLASSIC:
         case STEAM_MODERN:
            return 5.0;
         default:
            return 5.25;
      }
   }

   private void updateHull() {
      TrainCarEntity.Variant v = this.variant();
      double length = v.length;
      double top = hullTop(v);
      int n = Math.max(1, (int)Math.ceil(length / 2.5));
      if (n != this.hullCount) {
         HullPart[] parts = new HullPart[n];

         for (int i = 0; i < n; i++) {
            parts[i] = new HullPart(this);
         }

         this.hullParts = parts;
         this.hullCount = n;
      }

      float yaw = this.m_146908_();
      double yawRad = yaw * 0.017453292F;
      double fx = -Math.sin(yawRad);
      double fz = Math.cos(yawRad);
      double theta = -this.m_146909_() * 0.017453292F;
      double sinT = Math.sin(theta);
      double cosT = Math.cos(theta);
      double tile = length / n;
      boolean rolled = Math.abs(this.rollAngle) >= 45.0F;
      double bottom = rolled ? 0.0 : 0.5;
      double lateral = rolled ? (this.rollAngle > 0.0F ? 1.0 : -1.0) * (1.5 + top / 2.0) : 0.0;
      double lx = Math.cos(yawRad) * lateral;
      double lz = Math.sin(yawRad) * lateral;
      VehicleHull.Spec spec = rolled ? new VehicleHull.Spec(top, tile, 0.0, 3.0) : new VehicleHull.Spec(3.0, tile, 0.0, top - 0.5);

      for (int i = 0; i < n; i++) {
         double zt = -length / 2.0 + tile * (i + 0.5);
         double f = zt * cosT - bottom * sinT;
         double up = bottom * cosT + zt * sinT;
         Vec3 base = new Vec3(this.m_20185_() + fx * f + lx, this.m_20186_() + up, this.m_20189_() + fz * f + lz);
         this.hullParts[i].place(VehicleHull.box(base, yaw, spec));
      }

      VehicleHull.Spec whole = rolled ? new VehicleHull.Spec(top, length, 0.0, 3.0) : new VehicleHull.Spec(3.0, length, 0.0, top);
      this.m_20011_(VehicleHull.box(this.m_20182_().m_82520_(lx, 0.0, lz), yaw, whole).m_82377_(0.0, 1.5, 0.0));
   }

   public void m_8119_() {
      this.tickRollAngle();
      this.tickCore();
      this.updateHull();
      if (!this.m_9236_().f_46443_) {
         VehicleImpact.tick(this, VehicleImpact.TRAIN, null);
         VehicleLights.updateAhead(this, this.variant().isLoco() && this.lightsOn(), this.variant().length / 2.0);
      }
   }

   private void tickCore() {
      super.m_8119_();
      if (this.m_9236_().f_46443_) {
         this.clientTick();
      } else if (!this.free && !this.wreck) {
         if (!this.placed || this.cur == null) {
            this.snapToRail();
         } else if (this.frontId != null) {
            if (this.carById(this.frontId) == null) {
               if (++this.missingFront > 2400) {
                  this.frontId = null;
                  this.missingFront = 0;
               }

               this.speed = 0.0;
            } else {
               this.missingFront = 0;
            }
         } else {
            this.driveChain();
         }
      } else if (this.craneHold) {
         this.m_20256_(Vec3.f_82478_);
      } else {
         this.tickFree();
      }
   }

   private void driveChain() {
      RailPath.Lookup lk = this.lookup();
      List<TrainCarEntity> chain = new ArrayList<>();
      Set<UUID> seen = new HashSet<>();
      chain.add(this);
      seen.add(this.m_20148_());
      boolean complete = true;
      TrainCarEntity last = this;

      for (int i = 0; i < 4096 && last.rearId != null; i++) {
         TrainCarEntity next = last.carById(last.rearId);
         if (next == null) {
            complete = false;
            break;
         }

         if (!seen.add(next.m_20148_())) {
            last.rearId = null;
            break;
         }

         next.frontId = last.m_20148_();
         if (!next.placed || next.cur == null) {
            next.snapToRail();
            complete = false;
            break;
         }

         chain.add(next);
         last = next;
      }

      double empty = 0.0;
      double total = 0.0;
      double slopeSum = 0.0;
      int locos = 0;
      double locoMass = 0.0;
      double power = 0.0;
      double topMs = 1.7976931348623157E308;
      int fuelLeft = 0;
      List<TrainCarEntity> burners = new ArrayList<>();
      int flags = 0;
      Player driver = null;
      long now = this.m_9236_().m_46467_();

      for (TrainCarEntity car : chain) {
         double m = car.totalMassKg();
         empty += car.variant().emptyKg;
         total += m;
         slopeSum += m * car.slope;
         topMs = Math.min(topMs, car.variant().topKmh / 3.6);
         if (car.variant().powerW > 0.0 && (!car.variant().isSteam() || car.fillUnits() > 0)) {
            locoMass += car.variant().emptyKg;
            power += car.variant().powerW;
            if (car.variant().isSteam()) {
               burners.add(car);
            }
         }

         if (car.variant().isLoco()) {
            locos++;
            if (car.variant().isSteam()) {
               fuelLeft += car.fillUnits();
            }

            if (!car.m_20197_().isEmpty() && car.m_20197_().get(0) instanceof Player p) {
               if (driver == null) {
                  driver = p;
               }

               if (now - car.inputTime <= 10L) {
                  flags |= car.inputFlags;
               }
            }
         }
      }

      double slope = total > 0.0 ? slopeSum / total : 0.0;
      TrainCarEntity autoCar = null;

      for (TrainCarEntity car : chain) {
         if (car.variant().isLoco() && car.route.active()) {
            autoCar = car;
            break;
         }
      }

      TrainRoute.Out auto = null;
      if (autoCar != null && this.m_9236_() instanceof ServerLevel sl) {
         if (this.f_19797_ % 10 == 0) {
            this.keepChunks(sl, chain, autoCar.route);
         }

         if (complete && flags == 0 && !this.emergency) {
            auto = autoCar.route.tick(sl, this.cur.copy(), this.variant().family, this.speed, empty, total, topMs, this.variant().inset());
            this.announce(chain, auto);
            if (this.f_19797_ % 40 == 0 && this.m_9236_() instanceof ServerLevel statusLevel) {
               Component status = autoCar.route.status();

               for (ServerPlayer holder : statusLevel.m_6907_()) {
                  for (ItemStack held : new ItemStack[]{holder.m_21205_(), holder.m_21206_()}) {
                     if (held.m_41720_() instanceof TrainRemoteItem && autoCar.m_20148_().equals(TrainRemoteItem.linked(held))) {
                        holder.m_5661_(status, true);
                        break;
                     }
                  }
               }
            }

            if (auto.doors != 0) {
               setDoors(chain, auto.doors == 1);
            } else if (auto.departed != null || auto.arrived != null) {
               setDoors(chain, false);
            }
         } else {
            autoCar.route.invalidate();
         }
      }

      double v = this.speed;
      int drive = 0;
      boolean brake = false;
      boolean hand = false;
      if (this.emergency) {
         brake = true;
         hand = true;
      } else if (auto != null) {
         drive = auto.drive;
         brake = auto.brake;
         hand = auto.hand;
      } else if (driver != null) {
         boolean fwd = (flags & 1) != 0;
         boolean back = (flags & 2) != 0;
         if ((flags & 4) != 0) {
            brake = true;
            hand = true;
         } else if (fwd) {
            drive = 1;
         } else if (back) {
            if (v > 0.02) {
               brake = true;
            } else {
               drive = -1;
            }
         }
      } else {
         hand = true;
      }

      if (this.runaway) {
         drive = 0;
         brake = false;
         hand = false;
         if (Math.abs(v) < 0.006) {
            this.runaway = false;
         }
      }

      if (!complete) {
         v = 0.0;
      } else if (hand && Math.abs(v) < 0.004) {
         v = 0.0;
      } else {
         v = TrainPhysics.step(v, empty, total, locoMass, power, topMs, slope, drive, brake, hand);
         if (drive != 0) {
            for (TrainCarEntity carx : burners) {
               carx.burn(0.02);
            }
         }
      }

      int brakeState = this.emergency ? (Math.abs(this.speed) > 0.01 ? 2 : 0) : (brake && Math.abs(this.speed) > 0.05 ? 1 : 0);

      for (TrainCarEntity carx : chain) {
         if ((Integer)carx.f_19804_.m_135370_(BRAKE_STATE) != brakeState) {
            carx.f_19804_.m_135381_(BRAKE_STATE, brakeState);
         }
      }

      boolean blocked = false;

      for (TrainCarEntity carxx : chain) {
         carxx.revalidate(lk);
      }

      boolean runOff = Math.abs(v) > 0.12;

      for (TrainCarEntity carxx : chain) {
         carxx.prevPX = carxx.m_20185_();
         carxx.prevPZ = carxx.m_20189_();
      }

      if (v != 0.0) {
         RailPath.Cursor lead = v > 0.0 ? this.cur.copy() : chain.get(chain.size() - 1).rearCursor(lk);
         double moved = lead.advance(v, lk);
         if (Math.abs(moved) < Math.abs(v) - 1.0E-6 && !runOff) {
            blocked = true;
            if (Math.abs(v) > 0.4 && driver instanceof ServerPlayer sp) {
               sp.m_5661_(Component.m_237115_("hud.beautifuldecor.train_end_of_track"), true);
               this.m_9236_().m_6263_(null, this.m_20185_(), this.m_20186_() + 1.0, this.m_20189_(), SoundEvents.f_11668_, SoundSource.NEUTRAL, 1.0F, 0.6F);
            }

            v = 0.0;
         }

         double step = runOff ? v : moved;
         if (step != 0.0) {
            for (TrainCarEntity carxx : chain) {
               carxx.moveAlong(step, lk, runOff);
            }
         }
      }

      List<TrainCarEntity> toFree = new ArrayList<>();
      List<TrainCarEntity> toDerail = new ArrayList<>();
      boolean derailOn = TrainDerail.enabled(this.m_9236_());

      for (TrainCarEntity carxx : chain) {
         carxx.speed = v;
         carxx.checkBogies(lk);
         carxx.updatePose(lk);
         if (carxx.shouldGoFree()) {
            toFree.add(carxx);
         } else if (carxx.derailCheck(v, derailOn)) {
            toDerail.add(carxx);
         }
      }

      for (TrainCarEntity carxxx : toFree) {
         carxxx.goFree(v);
      }

      for (TrainCarEntity carxxx : toDerail) {
         carxxx.derail(carxxx.derailSide);
      }

      double crashCap = this.crashOnRails(chain, lk, v, total);
      if (crashCap >= 0.0) {
         v = VehicleCrash.capSpeed(v, crashCap);

         for (TrainCarEntity carxxx : chain) {
            if (!carxxx.free && !carxxx.wreck) {
               carxxx.speed = v;
            }
         }
      }

      if (driver instanceof ServerPlayer sp && this.f_19797_ % 4 == 0) {
         String grade = Math.abs(slope) < 0.02 ? "—" : (slope > 0.0 ? "↑" : "↓") + String.format("%.0f%%", Math.abs(slope) * 100.0);
         boolean steamTrain = this.variant().isSteam();
         sp.m_5661_(
            Component.m_237110_(
                  steamTrain && power <= 0.0 ? "hud.beautifuldecor.train_no_fuel" : "hud.beautifuldecor.train_status",
                  new Object[]{
                     String.format("%.0f", Math.abs(v) * 72.0),
                     chain.size(),
                     String.format("%.0f", total / 1000.0),
                     grade,
                     locos,
                     steamTrain ? String.valueOf(fuelLeft) : "—"
                  }
               )
               .m_7220_(this.emergency ? Component.m_237115_("hud.beautifuldecor.train_emergency_tag") : Component.m_237119_()),
            true
         );
      }
   }

   private void keepChunks(ServerLevel sl, List<TrainCarEntity> chain, TrainRoute route) {
      Set<Long> near = new HashSet<>();

      for (TrainCarEntity car : chain) {
         near.add(TrainAuto.chunkKey(Mth.m_14107_(car.m_20185_()), Mth.m_14107_(car.m_20189_())));
         if (car.cur != null) {
            near.add(TrainAuto.chunkKey(car.cur.x, car.cur.z));
         }
      }

      Set<Long> far = new HashSet<>(route.pathChunks());
      far.removeAll(near);
      TrainChunks.keep(sl, near, far);
   }

   private boolean lookingAtButton(Player player) {
      double[] b = TrainSeats.button(this.variant().id);
      return b != null && this.lookingAt(player, b);
   }

   private boolean lookingAt(Player player, double[] b) {
      return this.lookingAt(player, b, 0.3);
   }

   private boolean lookingAt(Player player, double[] b, double radius) {
      float yaw = this.m_146908_() * 0.017453292F;
      double theta = -this.m_146909_() * 0.017453292F;
      double up = b[1] * Math.cos(theta) + b[2] * Math.sin(theta);
      double f = b[2] * Math.cos(theta) - b[1] * Math.sin(theta);
      double px = this.m_20185_() - Mth.m_14031_(yaw) * f + Mth.m_14089_(yaw) * b[0];
      double py = this.m_20186_() + up;
      double pz = this.m_20189_() + Mth.m_14089_(yaw) * f + Mth.m_14031_(yaw) * b[0];
      Vec3 eye = player.m_146892_();
      Vec3 look = player.m_20252_(1.0F);
      double t = (px - eye.f_82479_) * look.f_82479_ + (py - eye.f_82480_) * look.f_82480_ + (pz - eye.f_82481_) * look.f_82481_;
      if (!(t < 0.1) && !(t > 3.2)) {
         double cx = eye.f_82479_ + look.f_82479_ * t - px;
         double cy = eye.f_82480_ + look.f_82480_ * t - py;
         double cz = eye.f_82481_ + look.f_82481_ * t - pz;
         return cx * cx + cy * cy + cz * cz < radius * radius;
      } else {
         return false;
      }
   }

   private void megaphone(List<TrainCarEntity> chain, TrainRoute.Out out) {
      if (out.say != null) {
         String var6 = out.say;
         SoundEvent phrase;
         Component title;
         Component sub;
         switch (var6) {
            case "next":
               phrase = (SoundEvent)ModSounds.TRAIN_SAY_NEXT.get();
               title = Component.m_237113_(out.sayName);
               sub = Component.m_237115_("hud.beautifuldecor.say_next");
               break;
            case "arrived":
               phrase = (SoundEvent)ModSounds.TRAIN_SAY_ARRIVED.get();
               title = Component.m_237113_(out.sayName);
               sub = Component.m_237115_("hud.beautifuldecor.say_arrived");
               break;
            case "final":
               phrase = (SoundEvent)ModSounds.TRAIN_SAY_FINAL.get();
               title = Component.m_237113_(out.sayName);
               sub = Component.m_237115_("hud.beautifuldecor.say_final");
               break;
            default:
               phrase = (SoundEvent)ModSounds.TRAIN_SAY_DEPARTING.get();
               title = Component.m_237115_("hud.beautifuldecor.say_departing");
               sub = Component.m_237110_("hud.beautifuldecor.say_destination", new Object[]{out.sayDest == null ? "" : out.sayDest});
         }

         for (TrainCarEntity car : chain) {
            for (Entity p : car.m_20197_()) {
               if (p instanceof ServerPlayer sp) {
                  sp.m_6330_((SoundEvent)ModSounds.TRAIN_CHIME.get(), SoundSource.NEUTRAL, 0.8F, 1.0F);
                  sp.f_8906_.m_9829_(new ClientboundSetTitlesAnimationPacket(5, 60, 15));
                  sp.f_8906_.m_9829_(new ClientboundSetSubtitleTextPacket(sub));
                  sp.f_8906_.m_9829_(new ClientboundSetTitleTextPacket(title));
                  sp.m_6330_(phrase, SoundSource.NEUTRAL, 1.0F, 1.0F);
               }
            }
         }
      }
   }

   private void announce(List<TrainCarEntity> chain, TrainRoute.Out out) {
      this.megaphone(chain, out);
      Component msg = null;
      if (out.stuck) {
         msg = Component.m_237115_("hud.beautifuldecor.train_auto_stuck");
      } else if (out.parked) {
         msg = Component.m_237115_("hud.beautifuldecor.train_auto_parked");
      }

      if (msg != null) {
         for (TrainCarEntity car : chain) {
            for (Entity p : car.m_20197_()) {
               if (p instanceof ServerPlayer sp) {
                  sp.m_5661_(msg, true);
               }
            }
         }

         if (out.stuck) {
            for (Player px : this.m_9236_().m_6907_()) {
               if (px.m_20280_(this) < 4096.0 && px instanceof ServerPlayer sp && !this.m_20363_(sp)) {
                  sp.m_5661_(msg, true);
               }
            }
         }
      }
   }

   private void burn(double amount) {
      this.fuelAcc += amount;

      while (this.fuelAcc >= 1.0 && this.units > 0) {
         this.fuelAcc--;
         this.burnOne();
      }
   }

   private void burnOne() {
      boolean done = false;

      for (int i = this.hold.size() - 1; i >= 0 && !done; i--) {
         ItemStack h = this.hold.get(i);
         if (unitsPer(h) == 1) {
            h.m_41774_(1);
            if (h.m_41619_()) {
               this.hold.remove(i);
            }

            done = true;
         }
      }

      if (!done && !this.hold.isEmpty()) {
         ItemStack h = this.hold.get(this.hold.size() - 1);
         h.m_41774_(1);
         if (h.m_41619_()) {
            this.hold.remove(this.hold.size() - 1);
         }

         this.hold.add(new ItemStack(Items.f_42413_, 8));
      }

      this.units = Math.max(0, this.units - 1);
      if (this.hold.isEmpty()) {
         this.units = 0;
      }

      this.f_19804_.m_135381_(FILL, this.units);
   }

   private void revalidate(RailPath.Lookup lk) {
      RailPath.Piece now = lk.shapeAt(this.cur.x, this.cur.y, this.cur.z);
      if (now != null && now != this.cur.shape) {
         this.cur.shape = now;
         this.cur.s = Math.min(this.cur.s, now.length());
      }
   }

   private void clientTick() {
      this.tickLerp();
      this.doorAnimO = this.doorAnim;
      float goal = this.doorsOpen() ? 1.0F : 0.0F;
      this.doorAnim = this.doorAnim + Mth.m_14036_(goal - this.doorAnim, -0.07F, 0.07F);
      double dx = this.m_20185_() - this.f_19854_;
      double dz = this.m_20189_() - this.f_19856_;
      float yaw = this.m_146908_() * 0.017453292F;
      double forward = dx * -Mth.m_14031_(yaw) + dz * Mth.m_14089_(yaw);
      this.visualSpeed = (float)forward;
      this.wheelAngleO = this.wheelAngle;
      this.wheelAngle += (float)(forward / 0.5);
      if (this.wheelAngle > 100.53097F || this.wheelAngle < -100.53097F) {
         this.wheelAngle = 0.0F;
         this.wheelAngleO = 0.0F;
      }

      if (this.variant().isSteam() && this.fillUnits() > 0) {
         boolean classic = this.variant() == TrainCarEntity.Variant.STEAM_CLASSIC;
         if (this.f_19797_ % (Math.abs(this.visualSpeed) > 0.05F ? 2 : 8) == 0) {
            double fwd = classic ? 9.1 : 7.5;
            double up = (classic ? 6.3 : 5.0) * Math.cos(-this.m_146909_() * 0.017453292F) + fwd * Math.sin(-this.m_146909_() * 0.017453292F);
            this.m_9236_()
               .m_7106_(
                  ParticleTypes.f_123777_,
                  this.m_20185_() - Mth.m_14031_(yaw) * fwd,
                  this.m_20186_() + up,
                  this.m_20189_() + Mth.m_14089_(yaw) * fwd,
                  0.0,
                  0.07,
                  0.0
               );
         }
      }

      TrainSounds.tick(this);
      if (this.brakeState() == 2 && Math.abs(this.visualSpeed) > 0.05F) {
         boolean metro = this.variant().isMetro();
         double half = this.variant().wheelbase / 2.0;

         for (int i = 0; i < (metro ? 1 : 3); i++) {
            for (double z : new double[]{-half, half}) {
               for (double x : new double[]{-1.3, 1.3}) {
                  double wx = this.m_20185_() - Mth.m_14031_(yaw) * z + Mth.m_14089_(yaw) * x;
                  double wz = this.m_20189_() + Mth.m_14089_(yaw) * z + Mth.m_14031_(yaw) * x;
                  this.m_9236_()
                     .m_7106_(
                        ParticleTypes.f_175830_,
                        wx,
                        this.m_20186_() + 0.2,
                        wz,
                        (this.f_19796_.m_188500_() - 0.5) * 0.3,
                        0.1 + this.f_19796_.m_188500_() * 0.2,
                        (this.f_19796_.m_188500_() - 0.5) * 0.3
                     );
                  if (!metro && this.f_19796_.m_188503_(6) == 0) {
                     this.m_9236_().m_7106_(ParticleTypes.f_123744_, wx, this.m_20186_() + 0.2, wz, 0.0, 0.05, 0.0);
                  }
               }
            }
         }
      }
   }

   public double movingSpeed() {
      double moved = Math.sqrt(this.m_20182_().m_82531_(this.f_19854_, this.f_19855_, this.f_19856_));
      return !this.free && !this.wreck ? Math.max(Math.abs(this.speed), moved) : moved;
   }

   public boolean isMovingNow() {
      return this.movingSpeed() > 0.01;
   }

   public float visualSpeed() {
      return this.visualSpeed;
   }

   public void soundDone(int mode) {
      if (mode == 0) {
         this.soundRoll = null;
      } else if (mode == 1) {
         this.soundBrake = null;
      } else {
         this.soundEmergency = null;
      }
   }

   private void tickLerp() {
      if (this.lerpSteps > 0) {
         double x = this.m_20185_() + (this.lerpX - this.m_20185_()) / this.lerpSteps;
         double y = this.m_20186_() + (this.lerpY - this.m_20186_()) / this.lerpSteps;
         double z = this.m_20189_() + (this.lerpZ - this.m_20189_()) / this.lerpSteps;
         double yawDiff = Mth.m_14175_(this.lerpYRot - this.m_146908_());
         this.m_146922_(this.m_146908_() + (float)yawDiff / this.lerpSteps);
         this.m_146926_(this.m_146909_() + (float)(this.lerpXRot - this.m_146909_()) / this.lerpSteps);
         this.lerpSteps--;
         this.m_6034_(x, y, z);
         this.m_19915_(this.m_146908_(), this.m_146909_());
      }
   }

   public void m_6453_(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
      this.lerpX = x;
      this.lerpY = y;
      this.lerpZ = z;
      this.lerpYRot = yRot;
      this.lerpXRot = xRot;
      this.lerpSteps = 2;
   }

   public float getWheelAngle(float partialTick) {
      return Mth.m_14179_(partialTick, this.wheelAngleO, this.wheelAngle);
   }

   public float getPitchVisual(float partialTick) {
      return Mth.m_14179_(partialTick, this.f_19860_, this.m_146909_());
   }

   protected void m_7378_(CompoundTag tag) {
      VehiclePaint.read(this, tag);
      if (tag.m_128441_("Variant")) {
         this.f_19804_.m_135381_(VARIANT, tag.m_128451_("Variant"));
      }

      this.hold.clear();
      this.units = 0;
      ListTag list = tag.m_128437_("Hold", 10);

      for (int i = 0; i < list.size(); i++) {
         ItemStack stack = ItemStack.m_41712_(list.m_128728_(i));
         if (!stack.m_41619_()) {
            this.hold.add(stack);
            this.units = this.units + stack.m_41613_() * unitsPer(stack);
         }
      }

      this.f_19804_.m_135381_(FILL, this.units);
      this.refreshKind();
      this.f_19804_.m_135381_(DOORS, tag.m_128471_("Doors"));
      this.f_19804_.m_135381_(TVS, tag.m_128451_("Tvs") & 3);
      this.f_19804_.m_135381_(LIGHTS, tag.m_128471_("Lights"));
      this.frontId = tag.m_128403_("Front") ? tag.m_128342_("Front") : null;
      this.rearId = tag.m_128403_("Rear") ? tag.m_128342_("Rear") : null;
      this.speed = tag.m_128459_("Speed");
      this.emergency = tag.m_128471_("Emergency");
      if (tag.m_128441_("Route")) {
         this.route.load(tag.m_128469_("Route"));
      }

      this.wreck = tag.m_128471_("Wreck");
      this.free = this.wreck || tag.m_128471_("Free");
      this.f_19804_.m_135381_(ROLL_SIDE, Mth.m_14045_(tag.m_128451_("RollSide"), -1, 1));
      this.rollAngle = this.rollAngleO = ((Integer)this.f_19804_.m_135370_(ROLL_SIDE)).intValue() * 90.0F;
      this.fvx = tag.m_128459_("Fvx");
      this.fvy = tag.m_128459_("Fvy");
      this.fvz = tag.m_128459_("Fvz");
      if (tag.m_128471_("Placed")) {
         this.cur = new RailPath.Cursor(
            tag.m_128451_("CurX"),
            tag.m_128451_("CurY"),
            tag.m_128451_("CurZ"),
            RailPath.Shape.NORTH_SOUTH,
            tag.m_128459_("CurS"),
            tag.m_128451_("CurDir") >= 0 ? 1 : -1
         );
         this.placed = true;
      }
   }

   protected void m_7380_(CompoundTag tag) {
      VehiclePaint.write(this, tag);
      tag.m_128405_("Variant", (Integer)this.f_19804_.m_135370_(VARIANT));
      tag.m_128379_("Doors", this.doorsOpen());
      tag.m_128405_("Tvs", this.tvMask());
      if (this.lightsOn()) {
         tag.m_128379_("Lights", true);
      }

      ListTag list = new ListTag();

      for (ItemStack stack : this.hold) {
         list.add(stack.m_41739_(new CompoundTag()));
      }

      tag.m_128365_("Hold", list);
      if (this.frontId != null) {
         tag.m_128362_("Front", this.frontId);
      }

      if (this.rearId != null) {
         tag.m_128362_("Rear", this.rearId);
      }

      tag.m_128347_("Speed", this.speed);
      if (this.isRolled()) {
         tag.m_128405_("RollSide", (Integer)this.f_19804_.m_135370_(ROLL_SIDE));
      }

      if (this.emergency) {
         tag.m_128379_("Emergency", true);
      }

      if (!this.route.stops.isEmpty() || !this.route.name.isEmpty()) {
         tag.m_128365_("Route", this.route.save());
      }

      if (this.free || this.wreck) {
         tag.m_128379_(this.wreck ? "Wreck" : "Free", true);
         tag.m_128347_("Fvx", this.fvx);
         tag.m_128347_("Fvy", this.fvy);
         tag.m_128347_("Fvz", this.fvz);
      }

      if (this.placed && this.cur != null) {
         tag.m_128379_("Placed", true);
         tag.m_128405_("CurX", this.cur.x);
         tag.m_128405_("CurY", this.cur.y);
         tag.m_128405_("CurZ", this.cur.z);
         tag.m_128347_("CurS", this.cur.s);
         tag.m_128405_("CurDir", this.cur.dir);
      }
   }

   public Packet<ClientGamePacketListener> m_5654_() {
      return new ClientboundAddEntityPacket(this);
   }

   public static enum Cargo {
      NONE,
      COAL,
      FOOD,
      MINERAL;
   }

   public static enum Drive {
      NONE,
      DIESEL,
      STEAM,
      ELECTRIC,
      EMU;
   }

   public static enum Variant {
      FREIGHT_LOCO(
         "freight_loco",
         VehiclePaint.Kind.FREIGHT_LOCO,
         120000.0,
         TrainCarEntity.Cargo.NONE,
         0,
         0.0,
         20.0,
         11.0,
         0,
         130.0,
         3000000.0,
         TrainCarEntity.Drive.DIESEL,
         () -> (Item)ModItems.FREIGHT_LOCO.get()
      ),
      COAL_WAGON(
         "coal_wagon",
         VehiclePaint.Kind.COAL_WAGON,
         25000.0,
         TrainCarEntity.Cargo.COAL,
         8000,
         16.0,
         14.0,
         9.0,
         0,
         130.0,
         0.0,
         TrainCarEntity.Drive.NONE,
         () -> (Item)ModItems.COAL_WAGON.get()
      ),
      FOOD_WAGON(
         "food_wagon",
         VehiclePaint.Kind.FOOD_WAGON,
         22000.0,
         TrainCarEntity.Cargo.FOOD,
         5600,
         12.0,
         14.0,
         9.0,
         0,
         130.0,
         0.0,
         TrainCarEntity.Drive.NONE,
         () -> (Item)ModItems.FOOD_WAGON.get()
      ),
      MINERAL_WAGON(
         "mineral_wagon",
         VehiclePaint.Kind.MINERAL_WAGON,
         27000.0,
         TrainCarEntity.Cargo.MINERAL,
         10000,
         25.0,
         14.0,
         9.0,
         0,
         130.0,
         0.0,
         TrainCarEntity.Drive.NONE,
         () -> (Item)ModItems.MINERAL_WAGON.get()
      ),
      STEAM_CLASSIC(
         "steam_classic",
         VehiclePaint.Kind.STEAM_CLASSIC,
         105000.0,
         TrainCarEntity.Cargo.COAL,
         1200,
         16.0,
         22.0,
         14.0,
         1,
         80.0,
         2200000.0,
         TrainCarEntity.Drive.STEAM,
         () -> (Item)ModItems.STEAM_CLASSIC.get()
      ),
      STEAM_MODERN(
         "steam_modern",
         VehiclePaint.Kind.STEAM_MODERN,
         112000.0,
         TrainCarEntity.Cargo.COAL,
         1200,
         16.0,
         22.0,
         14.0,
         1,
         80.0,
         2400000.0,
         TrainCarEntity.Drive.STEAM,
         () -> (Item)ModItems.STEAM_MODERN.get()
      ),
      COACH_LOW(
         "coach_low",
         VehiclePaint.Kind.COACH_LOW,
         36000.0,
         TrainCarEntity.Cargo.NONE,
         0,
         0.0,
         20.0,
         14.0,
         1,
         80.0,
         0.0,
         TrainCarEntity.Drive.NONE,
         () -> (Item)ModItems.COACH_LOW.get()
      ),
      COACH_MID(
         "coach_mid",
         VehiclePaint.Kind.COACH_MID,
         40000.0,
         TrainCarEntity.Cargo.NONE,
         0,
         0.0,
         20.0,
         14.0,
         1,
         80.0,
         0.0,
         TrainCarEntity.Drive.NONE,
         () -> (Item)ModItems.COACH_MID.get()
      ),
      COACH_HIGH(
         "coach_high",
         VehiclePaint.Kind.COACH_HIGH,
         44000.0,
         TrainCarEntity.Cargo.NONE,
         0,
         0.0,
         20.0,
         14.0,
         1,
         80.0,
         0.0,
         TrainCarEntity.Drive.NONE,
         () -> (Item)ModItems.COACH_HIGH.get()
      ),
      METRO_HEAD(
         "metro_head",
         VehiclePaint.Kind.METRO_HEAD,
         62000.0,
         TrainCarEntity.Cargo.NONE,
         0,
         0.0,
         20.0,
         14.0,
         2,
         284.0,
         2400000.0,
         TrainCarEntity.Drive.ELECTRIC,
         () -> (Item)ModItems.METRO_HEAD.get()
      ),
      METRO_CAR(
         "metro_car",
         VehiclePaint.Kind.METRO_CAR,
         42000.0,
         TrainCarEntity.Cargo.NONE,
         0,
         0.0,
         20.0,
         14.0,
         2,
         284.0,
         1200000.0,
         TrainCarEntity.Drive.EMU,
         () -> (Item)ModItems.METRO_CAR.get()
      );

      public final String id;
      public final VehiclePaint.Kind kind;
      public final double emptyKg;
      public final TrainCarEntity.Cargo cargo;
      public final int capacity;
      public final double kgPerUnit;
      public final double length;
      public final double wheelbase;
      public final int family;
      public final double topKmh;
      public final double powerW;
      public final TrainCarEntity.Drive drive;
      private final Supplier<Item> item;

      private Variant(
         String id,
         VehiclePaint.Kind kind,
         double emptyKg,
         TrainCarEntity.Cargo cargo,
         int capacity,
         double kgPerUnit,
         double length,
         double wheelbase,
         int family,
         double topKmh,
         double powerW,
         TrainCarEntity.Drive drive,
         Supplier<Item> item
      ) {
         this.id = id;
         this.kind = kind;
         this.emptyKg = emptyKg;
         this.cargo = cargo;
         this.capacity = capacity;
         this.kgPerUnit = kgPerUnit;
         this.length = length;
         this.wheelbase = wheelbase;
         this.family = family;
         this.topKmh = topKmh;
         this.powerW = powerW;
         this.drive = drive;
         this.item = item;
      }

      public Item item() {
         return this.item.get();
      }

      public double inset() {
         return (this.length - this.wheelbase) / 2.0;
      }

      public boolean isLoco() {
         return this.drive == TrainCarEntity.Drive.DIESEL || this.drive == TrainCarEntity.Drive.STEAM || this.drive == TrainCarEntity.Drive.ELECTRIC;
      }

      public boolean isMetro() {
         return this.family == 2;
      }

      public boolean isSteam() {
         return this.drive == TrainCarEntity.Drive.STEAM;
      }

      public boolean isCoach() {
         return !this.isLoco() && this.cargo == TrainCarEntity.Cargo.NONE;
      }

      public boolean hasGlass() {
         return this.isLoco() || this.isCoach();
      }

      public int seats() {
         return TrainSeats.of(this.id).length;
      }

      public static TrainCarEntity.Variant byOrdinal(int i) {
         TrainCarEntity.Variant[] all = values();
         return all[Mth.m_14045_(i, 0, all.length - 1)];
      }
   }
}
