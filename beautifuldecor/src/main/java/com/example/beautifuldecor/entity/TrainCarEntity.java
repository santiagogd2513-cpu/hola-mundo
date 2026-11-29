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
   private static final EntityDataAccessor<Integer> PAINT_BODY = SynchedEntityData.defineId(TrainCarEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> PAINT_HANDLE = SynchedEntityData.defineId(TrainCarEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> PAINT_RIM = SynchedEntityData.defineId(TrainCarEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<String> PAINT_EXTRA = SynchedEntityData.defineId(TrainCarEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(TrainCarEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> FILL = SynchedEntityData.defineId(TrainCarEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<String> KIND = SynchedEntityData.defineId(TrainCarEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Boolean> DOORS = SynchedEntityData.defineId(TrainCarEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> TVS = SynchedEntityData.defineId(TrainCarEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> LIGHTS = SynchedEntityData.defineId(TrainCarEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> BRAKE_STATE = SynchedEntityData.defineId(TrainCarEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> ROLL_SIDE = SynchedEntityData.defineId(TrainCarEntity.class, EntityDataSerializers.INT);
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
      this.noCulling = true;
   }

   protected void defineSynchedData() {
      this.entityData.define(PAINT_BODY, -1);
      this.entityData.define(PAINT_HANDLE, -1);
      this.entityData.define(PAINT_RIM, -1);
      this.entityData.define(PAINT_EXTRA, "");
      this.entityData.define(VARIANT, 0);
      this.entityData.define(FILL, 0);
      this.entityData.define(KIND, "");
      this.entityData.define(BRAKE_STATE, 0);
      this.entityData.define(DOORS, Boolean.FALSE);
      this.entityData.define(TVS, 0);
      this.entityData.define(LIGHTS, Boolean.FALSE);
      this.entityData.define(ROLL_SIDE, 0);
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
      return (Boolean)this.entityData.get(LIGHTS);
   }

   private void toggleTrainLights(ServerPlayer player) {
      boolean on = !this.lightsOn();

      for (TrainCarEntity car : this.wholeTrain()) {
         if (car.variant().isLoco() && car.lightsOn() != on) {
            car.entityData.set(LIGHTS, on);
         }
      }

      if (this.lightsOn() != on) {
         this.entityData.set(LIGHTS, on);
      }

      this.level().playSound(null, this.getX(), this.getY() + 2.5, this.getZ(), SoundEvents.LEVER_CLICK, SoundSource.NEUTRAL, 0.8F, on ? 1.2F : 0.9F);
      player.displayClientMessage(Component.translatable(on ? "hud.beautifuldecor.train_lights_on" : "hud.beautifuldecor.train_lights_off"), true);
   }

   public boolean doorsOpen() {
      return (Boolean)this.entityData.get(DOORS);
   }

   public boolean hasDoors() {
      return this.variant().isCoach();
   }

   public int tvMask() {
      return (Integer)this.entityData.get(TVS);
   }

   public float doorProgress(float partialTick) {
      return Mth.lerp(partialTick, this.doorAnimO, this.doorAnim);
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
      seen.add(head.getUUID());
      TrainCarEntity c = head;

      for (int i = 0; i < 4096 && c.rearId != null; i++) {
         TrainCarEntity next = c.carById(c.rearId);
         if (next == null || !seen.add(next.getUUID())) {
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
            car.entityData.set(DOORS, open);
         }
      }
   }

   private void toggleTrainDoors(ServerPlayer player) {
      List<TrainCarEntity> cars = this.wholeTrain();
      boolean open = !this.doorsOpen();
      setDoors(cars, open);
      this.level()
         .playSound(
            null, this.getX(), this.getY() + 2.5, this.getZ(), open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.NEUTRAL, 1.0F, 1.1F
         );
      player.displayClientMessage(Component.translatable(open ? "hud.beautifuldecor.train_doors_open" : "hud.beautifuldecor.train_doors_closed"), true);
   }

   private boolean installTv() {
      int mask = this.tvMask();
      if (mask == 3) {
         return false;
      } else {
         int pick = mask == 0 ? 1 + this.random.nextInt(2) : (mask == 1 ? 2 : 1);
         this.entityData.set(TVS, mask | pick);
         return true;
      }
   }

   public int brakeState() {
      return (Integer)this.entityData.get(BRAKE_STATE);
   }

   public TrainCarEntity.Variant variant() {
      return TrainCarEntity.Variant.byOrdinal((Integer)this.entityData.get(VARIANT));
   }

   public void setVariant(TrainCarEntity.Variant variant) {
      this.entityData.set(VARIANT, variant.ordinal());
   }

   @Override
   public VehiclePaint.Kind paintKind() {
      return this.variant().kind;
   }

   @Override
   public int getPaintRaw(int channel) {
      return switch (channel) {
         case 0 -> this.entityData.get(PAINT_BODY);
         case 1 -> this.entityData.get(PAINT_HANDLE);
         case 2 -> this.entityData.get(PAINT_RIM);
         default -> channel >= 3 ? this.paintExtras.get((String)this.entityData.get(PAINT_EXTRA), channel - 3) : -1;
      };
   }

   @Override
   public void setPaintRaw(int channel, int rgbOrOriginal) {
      int value = VehiclePaint.clean(this.paintKind(), channel, rgbOrOriginal);
      switch (channel) {
         case 0:
            this.entityData.set(PAINT_BODY, value);
            break;
         case 1:
            this.entityData.set(PAINT_HANDLE, value);
            break;
         case 2:
            this.entityData.set(PAINT_RIM, value);
            break;
         default:
            if (channel >= 3 && channel < 17) {
               this.entityData.set(PAINT_EXTRA, PaintExtras.with((String)this.entityData.get(PAINT_EXTRA), channel - 3, value));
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
      return this.variant().emptyKg + this.fillUnits() * this.variant().kgPerUnit + this.getPassengers().size() * 80.0;
   }

   public String cargoKind() {
      return (String)this.entityData.get(KIND);
   }

   private void refreshKind() {
      Item best = null;
      long bestN = 0L;
      Map<Item, Long> sum = new HashMap<>();

      for (ItemStack h : this.hold) {
         long n = sum.merge(h.getItem(), (long)h.getCount() * unitsPer(h), Long::sum);
         if (n > bestN) {
            bestN = n;
            best = h.getItem();
         }
      }

      ResourceLocation key = best == null ? null : ForgeRegistries.ITEMS.getKey(best);
      String id = key == null ? "" : key.toString();
      if (!id.equals(this.entityData.get(KIND))) {
         this.entityData.set(KIND, id);
      }
   }

   public int fillUnits() {
      return (Integer)this.entityData.get(FILL);
   }

   public int maxUnits() {
      TrainCarEntity.Variant v = this.variant();
      return v.isSteam() ? v.capacity : (int)Math.round(v.capacity * 2.0);
   }

   public float fillFraction() {
      int cap = this.variant().capacity;
      return cap <= 0 ? 0.0F : Mth.clamp((float)this.fillUnits() / cap, 0.0F, (float)(this.variant().isSteam() ? 1.0 : 2.0));
   }

   public static boolean isCompactBlock(ItemStack stack) {
      return stack.is(Items.COAL_BLOCK) || stack.is(net.minecraftforge.common.Tags.Items.STORAGE_BLOCKS);
   }

   public static int unitsPer(ItemStack stack) {
      return isCompactBlock(stack) ? 9 : 1;
   }

   public static boolean isMineral(ItemStack stack) {
      return stack.is(net.minecraftforge.common.Tags.Items.ORES)
         || stack.is(net.minecraftforge.common.Tags.Items.INGOTS)
         || stack.is(net.minecraftforge.common.Tags.Items.GEMS)
         || stack.is(net.minecraftforge.common.Tags.Items.RAW_MATERIALS)
         || stack.is(net.minecraftforge.common.Tags.Items.STORAGE_BLOCKS)
         || stack.is(net.minecraftforge.common.Tags.Items.NUGGETS)
         || stack.is(net.minecraftforge.common.Tags.Items.DUSTS)
         || stack.is(Items.NETHERITE_SCRAP)
         || stack.is(Items.QUARTZ)
         || stack.is(Items.AMETHYST_SHARD)
         || stack.is(Items.LAPIS_LAZULI)
         || stack.is(Items.REDSTONE)
         || stack.is(Items.GLOWSTONE_DUST)
         || stack.is(Items.DIAMOND)
         || stack.is(Items.EMERALD)
         || stack.is(Items.COAL_ORE)
         || stack.is(Items.DEEPSLATE_COAL_ORE);
   }

   public static boolean accepts(TrainCarEntity.Cargo cargo, ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else {
         return switch (cargo) {
            case COAL -> stack.is(ItemTags.COALS) || stack.is(Items.COAL_BLOCK);
            case FOOD -> stack.getItem().isEdible();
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
         int n = Math.min(stack.getCount(), room);
         if (n <= 0) {
            return 0;
         } else {
            int left = n;

            for (ItemStack h : this.hold) {
               if (left <= 0) {
                  break;
               }

               if (ItemStack.isSameItemSameTags(h, stack)) {
                  int space = Math.min(h.getMaxStackSize(), 64) - h.getCount();
                  int put = Math.min(space, left);
                  if (put > 0) {
                     h.grow(put);
                     left -= put;
                  }
               }
            }

            while (left > 0) {
               ItemStack part = stack.copy();
               int put = Math.min(left, Math.min(part.getMaxStackSize(), 64));
               part.setCount(put);
               this.hold.add(part);
               left -= put;
            }

            stack.shrink(n);
            this.units += n * per;
            this.entityData.set(FILL, this.units);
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
         this.units = Math.max(0, this.units - out.getCount() * unitsPer(out));
         if (this.hold.isEmpty()) {
            this.units = 0;
         }

         this.entityData.set(FILL, this.units);
         this.refreshKind();
         return out;
      }
   }

   private void tellCargo(Player player) {
      TrainCarEntity.Variant v = this.variant();
      if (v.isSteam()) {
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.train_fuel", new Object[]{this.fillUnits(), v.capacity}), true);
      } else {
         player.displayClientMessage(
            Component.translatable(
               this.fillUnits() > v.capacity ? "hud.beautifuldecor.train_cargo_over" : "hud.beautifuldecor.train_cargo",
               new Object[]{this.fillUnits(), v.capacity, String.format("%.1f", this.totalMassKg() / 1000.0)}
            ),
            true
         );
      }
   }

   public Component getTypeName() {
      return Component.translatable("entity.beautifuldecor." + this.variant().id);
   }

   public boolean isPickable() {
      return !this.isRemoved();
   }

   public boolean canRiderInteract() {
      return true;
   }

   public boolean isPushable() {
      return false;
   }

   protected boolean canAddPassenger(Entity passenger) {
      return !this.isRolled() && this.getPassengers().size() < this.variant().seats();
   }

   public void positionRider(Entity passenger, MoveFunction callback) {
      if (this.hasPassenger(passenger)) {
         double[][] seats = TrainSeats.of(this.variant().id);
         if (seats.length != 0) {
            int index = Math.min(this.getPassengers().indexOf(passenger), seats.length - 1);
            double side = seats[index][0];
            double fwd = seats[index][2];
            double height = seats[index][1];
            float yaw = this.getYRot() * 0.017453292F;
            double fx = -Mth.sin(yaw);
            double fz = Mth.cos(yaw);
            double lx = Mth.cos(yaw);
            double lz = Mth.sin(yaw);
            double theta = -this.getXRot() * 0.017453292F;
            double up = height * Math.cos(theta) + fwd * Math.sin(theta);
            double f = fwd * Math.cos(theta) - height * Math.sin(theta);
            callback.accept(passenger, this.getX() + fx * f + lx * side, this.getY() + up, this.getZ() + fz * f + lz * side);
         }
      }
   }

   public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
      float yaw = this.getYRot() * 0.017453292F;
      double lx = Mth.cos(yaw);
      double lz = Mth.sin(yaw);

      for (double d : new double[]{2.6, -2.6}) {
         Vec3 pos = new Vec3(this.getX() + lx * d, this.getY() + 0.1, this.getZ() + lz * d);
         if (this.level().noCollision(passenger, passenger.getBoundingBox().move(pos.subtract(passenger.position())))) {
            return pos;
         }
      }

      return super.getDismountLocationForPassenger(passenger);
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      boolean client = this.level().isClientSide;
      ItemStack held = player.getItemInHand(hand);
      TrainCarEntity.Variant v = this.variant();
      if (held.getItem() instanceof TrainCarItem carItem) {
         return client ? InteractionResult.SUCCESS : carItem.attachToTrain(player, this, held);
      } else {
         double[] lightBtn = lightButton(v.id);
         if (hand == InteractionHand.MAIN_HAND && v.isLoco() && lightBtn != null && this.lookingAt(player, lightBtn, 0.17)) {
            if (!client && player instanceof ServerPlayer sp) {
               this.toggleTrainLights(sp);
            }

            return InteractionResult.sidedSuccess(client);
         } else {
            double[] doorBtn = doorButton(v.id);
            if (hand != InteractionHand.MAIN_HAND
               || !v.isLoco()
               || doorBtn == null
               || !this.lookingAt(player, doorBtn) && !this.lookingAt(player, new double[]{-doorBtn[0], doorBtn[1], doorBtn[2]})) {
               if (v.isCoach()
                  && !held.isEmpty()
                  && held.getItem() == ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "ad_tv"))) {
                  if (!client) {
                     if (this.installTv()) {
                        if (!player.getAbilities().instabuild) {
                           held.shrink(1);
                        }

                        this.level()
                           .playSound(null, this.getX(), this.getY() + 2.0, this.getZ(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.NEUTRAL, 1.0F, 1.0F);
                     } else if (player instanceof ServerPlayer sp) {
                        sp.displayClientMessage(Component.translatable("message.beautifuldecor.train_tv_full"), true);
                     }
                  }

                  return InteractionResult.sidedSuccess(client);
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
                     this.level()
                        .playSound(
                           null,
                           this.getX(),
                           this.getY() + 2.5,
                           this.getZ(),
                           SoundEvents.STONE_BUTTON_CLICK_ON,
                           SoundSource.NEUTRAL,
                           1.0F,
                           head.emergency ? 0.7F : 1.2F
                        );
                     if (player instanceof ServerPlayer sp) {
                        sp.displayClientMessage(
                           Component.translatable(head.emergency ? "hud.beautifuldecor.train_emergency_on" : "hud.beautifuldecor.train_emergency_off"), true
                        );
                     }
                  }

                  return InteractionResult.sidedSuccess(client);
               } else if (held.getItem() instanceof TrainRemoteItem) {
                  if (!client && player instanceof ServerPlayer sp) {
                     if (v.isLoco()) {
                        TrainRemoteItem.link(held, this.getUUID());
                        TrainRemoteItem.openMenu(sp, this);
                     } else {
                        sp.displayClientMessage(Component.translatable("message.beautifuldecor.train_remote.only_loco"), true);
                     }
                  }

                  return InteractionResult.sidedSuccess(client);
               } else if (v.cargo != TrainCarEntity.Cargo.NONE && this.acceptsItem(held)) {
                  if (client) {
                     return InteractionResult.SUCCESS;
                  } else {
                     int moved = this.addCargo(held);
                     if (player.isSecondaryUseActive()) {
                        for (int i = 0; i < player.getInventory().getContainerSize() && this.fillUnits() < this.maxUnits(); i++) {
                           ItemStack slot = player.getInventory().getItem(i);
                           if (slot != held && ItemStack.isSameItemSameTags(slot, held)) {
                              moved += this.addCargo(slot);
                           }
                        }
                     }

                     if (moved > 0) {
                        this.level()
                           .playSound(null, this.getX(), this.getY() + 1.5, this.getZ(), SoundEvents.GRAVEL_PLACE, SoundSource.NEUTRAL, 0.8F, 0.9F);
                     }

                     this.tellCargo(player);
                     return InteractionResult.CONSUME;
                  }
               } else if (v.isCoach() && !this.doorsOpen() && !player.isSecondaryUseActive()) {
                  if (!client && player instanceof ServerPlayer spx) {
                     spx.displayClientMessage(Component.translatable("message.beautifuldecor.train_doors_closed_board"), true);
                  }

                  return InteractionResult.sidedSuccess(client);
               } else if (!v.isLoco() && !v.isCoach()) {
                  if (player.isSecondaryUseActive()) {
                     if (client) {
                        return InteractionResult.SUCCESS;
                     } else {
                        if (this.hasCargo()) {
                           ItemStack out = this.takeCargo();
                           if (out != null && !player.getInventory().add(out)) {
                              this.spawnAtLocation(out);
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

                     return InteractionResult.sidedSuccess(client);
                  }
               } else if (player.isSecondaryUseActive()) {
                  if (!this.isVehicle()) {
                     if (!client) {
                        this.pickUp(player);
                     }

                     return InteractionResult.sidedSuccess(client);
                  } else {
                     return InteractionResult.PASS;
                  }
               } else if (client) {
                  return InteractionResult.SUCCESS;
               } else if (!player.startRiding(this)) {
                  if (v.isCoach()) {
                     player.displayClientMessage(Component.translatable("hud.beautifuldecor.train_full"), true);
                  }

                  return InteractionResult.PASS;
               } else {
                  if (player instanceof ServerPlayer spx) {
                     int idx = this.getPassengers().indexOf(player);
                     if (v.isLoco() && idx == 0) {
                        spx.displayClientMessage(Component.translatable("hud.beautifuldecor.train_controls"), true);
                     } else if (v.isCoach()) {
                        spx.displayClientMessage(Component.translatable("hud.beautifuldecor.train_seated", new Object[]{idx + 1, v.seats()}), true);
                     }
                  }

                  return InteractionResult.CONSUME;
               }
            } else {
               if (!client && player instanceof ServerPlayer spxx) {
                  this.toggleTrainDoors(spxx);
               }

               return InteractionResult.sidedSuccess(client);
            }
         }
      }
   }

   private void pickUp(Player player) {
      ItemStack stack = VehiclePaint.carry(this, this.getPickResult());
      if (!player.getAbilities().instabuild && !player.getInventory().add(stack)) {
         this.spawnAtLocation(stack);
      }

      this.discard();
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.isRemoved() && !this.level().isClientSide) {
         if (source.getEntity() instanceof Player player && !this.isVehicle()) {
            if (!player.getAbilities().instabuild) {
               this.spawnAtLocation(VehiclePaint.carry(this, this.getPickResult()));
            }

            this.discard();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public ItemStack getPickResult() {
      return new ItemStack(this.variant().item());
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide) {
         VehicleLights.clear(this);
      }

      if (!this.level().isClientSide && reason.shouldDestroy()) {
         for (ItemStack stack : this.hold) {
            this.spawnAtLocation(stack);
         }

         this.hold.clear();
         this.unlinkNeighbours();
      }

      super.remove(reason);
   }

   public TrainRoute route() {
      return this.route;
   }

   public void setInput(int flags) {
      this.inputFlags = flags & 7;
      this.inputTime = this.level().getGameTime();
   }

   private RailPath.Lookup lookup() {
      Level level = this.level();
      int family = this.variant().family;
      MutableBlockPos pos = new MutableBlockPos();
      return (x, y, z) -> {
         pos.set(x, y, z);
         if (!level.hasChunkAt(pos)) {
            return null;
         } else {
            BlockState state = level.getBlockState(pos);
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
      BlockPos base = this.blockPosition();

      for (int dy = 0; dy >= -2; dy--) {
         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               int x = base.getX() + dx;
               int y = base.getY() + dy;
               int z = base.getZ() + dz;
               RailPath.Piece shape = lk.shapeAt(x, y, z);
               if (shape != null) {
                  double[] t = new double[2];
                  shape.tangent(shape.length() / 2.0, t);
                  float yaw = this.getYRot() * 0.017453292F;
                  double dot = t[0] * -Mth.sin(yaw) + t[1] * Mth.cos(yaw);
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
         float yaw = h > 1.0E-4 ? RailPath.yawOf(dx, dz) : this.getYRot();
         float pitch = h > 1.0E-4 ? (float)(-Math.toDegrees(Math.atan2(dy, h))) : 0.0F;
         pitch = Mth.clamp(pitch, -80.0F, 80.0F);
         this.slope = (float)((this.cur.slope() + rc.slope()) * 0.5);
         this.setPos((f[0] + r[0]) / 2.0, (f[1] + r[1]) / 2.0, (f[2] + r[2]) / 2.0);
         this.setRot(yaw, pitch);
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
         double g = groundTop(this.level(), f[0], f[2], f[1] + 0.5);
         if (g > f[1] - this.dropF) {
            this.touchdown = this.touchdown | this.dropF > 0.3;
            this.dropF = Math.max(0.0, f[1] - g);
            this.vyF = 0.0;
         }
      }

      if (this.dropR > 0.0) {
         double[] r = new double[3];
         this.rcCache.worldPoint(r);
         double g = groundTop(this.level(), r[0], r[2], r[1] + 0.5);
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
      if (!(Math.abs(v) * 72.0 < 20.0) && this.level() instanceof ServerLevel sl) {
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

            float yaw = lead.getYRot() * 0.017453292F;
            Vec3 motion = new Vec3(-Mth.sin(yaw) * v, 0.0, Mth.cos(yaw) * v);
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
      if (!(sp * 72.0 < 20.0) && this.level() instanceof ServerLevel sl) {
         ArrayList var9 = new ArrayList();

         for (HullPart part : this.hullParts) {
            if (part != null) {
               var9.add(part.getBoundingBox());
            }
         }

         if (var9.isEmpty()) {
            var9.add(this.getBoundingBox());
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
      return (Integer)this.entityData.get(ROLL_SIDE) != 0;
   }

   public float getRollOver(float partialTick) {
      return Mth.lerp(partialTick, this.rollAngleO, this.rollAngle);
   }

   private void tickRollAngle() {
      this.rollAngleO = this.rollAngle;
      float goal = ((Integer)this.entityData.get(ROLL_SIDE)).intValue() * 90.0F;
      float diff = goal - this.rollAngle;
      if (Math.abs(diff) < 0.6F) {
         this.rollAngle = goal;
      } else {
         this.rollAngle = this.rollAngle + (diff * 0.12F + Math.signum(diff) * 0.5F);
      }
   }

   private boolean derailCheck(double v, boolean enabled) {
      float yaw = this.getYRot();
      boolean followed = this.derailDelay > 0 && --this.derailDelay == 0;
      if (Float.isNaN(this.lastYaw)) {
         this.lastYaw = yaw;
         return enabled && followed;
      } else {
         float d = Mth.wrapDegrees(yaw - this.lastYaw);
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
         double vx = this.getX() - this.prevPX;
         double vz = this.getZ() - this.prevPZ;
         double sp = Math.hypot(vx, vz);
         float yawRad = this.getYRot() * 0.017453292F;
         double along = vx * -Mth.sin(yawRad) + vz * Mth.cos(yawRad);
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
         this.entityData.set(ROLL_SIDE, side);
         this.free = true;
         this.wreck = false;
         this.speed = 0.0;
         this.runaway = false;
         this.derailDelay = 0;
         double mps = sp * 20.0;
         float damage = (float)Math.max(0.0, Math.min(20.0, (mps - 6.0) * 0.45));
         Vec3 slide = new Vec3(vx, 0.0, vz);
         Vec3 out = new Vec3(Mth.cos(yawRad), 0.0, Mth.sin(yawRad)).scale(side * 0.35);

         for (Entity passenger : new ArrayList<>(this.getPassengers())) {
            passenger.stopRiding();
            passenger.setDeltaMovement(slide.scale(0.8).add(out).add(0.0, 0.3, 0.0));
            passenger.hurtMarked = true;
            if (damage > 0.0F) {
               passenger.hurt(this.damageSources().flyIntoWall(), damage);
            }
         }

         if (this.level() instanceof ServerLevel sl) {
            sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 1.6F, 0.4F);
            sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GLASS_BREAK, SoundSource.NEUTRAL, 1.0F, 0.6F);
            sl.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.5, this.getZ(), (int)Math.min(40.0, 8.0 + mps), 1.5, 0.4, 1.5, 0.05);
         }
      }
   }

   public boolean isDerailed() {
      return this.free || this.wreck;
   }

   public void craneRightUp() {
      this.entityData.set(ROLL_SIDE, 0);
   }

   @Nullable
   private RailPath.Cursor nearestRail(int radius) {
      RailPath.Lookup lk = this.lookup();
      BlockPos base = this.blockPosition();
      double bestD = 1.7976931348623157E308;
      RailPath.Cursor best = null;

      for (int dy = -3; dy <= 3; dy++) {
         for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
               int x = base.getX() + dx;
               int y = base.getY() + dy;
               int z = base.getZ() + dz;
               RailPath.Piece shape = lk.shapeAt(x, y, z);
               if (shape != null) {
                  double d = (x + 0.5 - this.getX()) * (x + 0.5 - this.getX())
                     + (z + 0.5 - this.getZ()) * (z + 0.5 - this.getZ())
                     + dy * dy * 0.5;
                  if (!(d >= bestD)) {
                     double[] t = new double[2];
                     shape.tangent(shape.length() / 2.0, t);
                     float yaw = this.getYRot() * 0.017453292F;
                     double dot = t[0] * -Mth.sin(yaw) + t[1] * Mth.cos(yaw);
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
         this.entityData.set(ROLL_SIDE, 0);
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
      float yaw = this.getYRot() * 0.017453292F;
      this.fvx = -Mth.sin(yaw) * v;
      this.fvz = Mth.cos(yaw) * v;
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
      this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 1.2F, 0.5F);
   }

   private static double groundTop(Level lv, double x, double z, double fromY) {
      int bx = Mth.floor(x);
      int bz = Mth.floor(z);
      int y0 = Mth.floor(fromY);
      MutableBlockPos mp = new MutableBlockPos();

      for (int y = y0; y >= Math.max(lv.getMinBuildHeight(), y0 - 14); y--) {
         mp.set(bx, y, bz);
         if (!lv.hasChunkAt(mp)) {
            return -1.0E9;
         }

         BlockState st = lv.getBlockState(mp);
         if (!st.isAir()) {
            VoxelShape shape = st.getCollisionShape(lv, mp);
            if (!shape.isEmpty()) {
               return y + shape.max(Axis.Y);
            }
         }
      }

      return -1.0E9;
   }

   private void tickFree() {
      double half = this.variant().wheelbase * 0.5;
      float yaw = this.getYRot() * 0.017453292F;
      if (this.getY() < this.level().getMinBuildHeight() - 64) {
         this.discard();
      } else if (this.wreck) {
         this.wreckTick(half, yaw);
      } else {
         this.crashFree();
         double oldY = this.getY();
         float oldPitch = this.getXRot();
         this.fvy = Math.max(this.fvy - 0.0375, -3.0);
         double nx = this.getX() + this.fvx;
         double ny = oldY + this.fvy;
         double nz = this.getZ() + this.fvz;
         double along = this.fvx * -Mth.sin(yaw) + this.fvz * Mth.cos(yaw);
         double hv = Math.hypot(this.fvx, this.fvz) * (along >= 0.0 ? 1.0 : -1.0);
         float target = Mth.clamp((float)(-Math.toDegrees(Math.atan2(this.fvy, hv))), -75.0F, 75.0F);
         float pitch = oldPitch + (target - oldPitch) * 0.06F;
         double sin = Math.sin(Math.toRadians(pitch));
         double sinOld = Math.sin(Math.toRadians(oldPitch));
         double worst = 0.0;

         for (double k : new double[]{-half, 0.0, half}) {
            double sx = nx - Mth.sin(yaw) * k;
            double sz = nz + Mth.cos(yaw) * k;
            double sy = ny - k * sin;
            double syOld = oldY - k * sinOld;
            double g = groundTop(this.level(), sx, sz, Math.max(sy, syOld) + 1.0);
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

         this.setPos(nx, ny, nz);
         this.setRot(this.getYRot(), pitch);
         this.updateHull();
      }
   }

   private void wreckTick(double half, float yaw) {
      boolean crashed = this.crashFree();
      double friction = this.isRolled() ? 0.95 : 0.88;
      this.fvx *= friction;
      this.fvz *= friction;
      if (this.isRolled() && Math.hypot(this.fvx, this.fvz) > 0.1 && this.level() instanceof ServerLevel sl) {
         float yr = this.getYRot() * 0.017453292F;
         double edge = ((Integer)this.entityData.get(ROLL_SIDE)).intValue() * 1.5;
         double ex = this.getX() + Mth.cos(yr) * edge;
         double ez = this.getZ() + Mth.sin(yr) * edge;
         sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, ex, this.getY() + 0.2, ez, 4, 0.3, 0.1, 0.3, 0.4);
         if (this.tickCount % 7 == 0) {
            sl.playSound(null, ex, this.getY(), ez, SoundEvents.GRINDSTONE_USE, SoundSource.NEUTRAL, 1.0F, 0.5F);
         }
      }

      if (Math.hypot(this.fvx, this.fvz) < 0.01) {
         this.fvx = 0.0;
         this.fvz = 0.0;
      }

      double nx = this.getX() + this.fvx;
      double nz = this.getZ() + this.fvz;
      if (!crashed && (this.fvx != 0.0 || this.fvz != 0.0)) {
         BlockPos ahead = BlockPos.containing(nx + this.fvx * 6.0, this.getY() + 1.0, nz + this.fvz * 6.0);
         if (this.level().hasChunkAt(ahead) && !this.level().getBlockState(ahead).getCollisionShape(this.level(), ahead).isEmpty()) {
            this.fvx = 0.0;
            this.fvz = 0.0;
            nx = this.getX();
            nz = this.getZ();
         }
      }

      double gF = groundTop(this.level(), nx - Mth.sin(yaw) * half, nz + Mth.cos(yaw) * half, this.getY() + 2.0);
      double gR = groundTop(this.level(), nx + Mth.sin(yaw) * half, nz - Mth.cos(yaw) * half, this.getY() + 2.0);
      float pitch = this.getXRot();
      double ny = this.getY();
      if (gF > -1.0E8 && gR > -1.0E8) {
         float goal = Mth.clamp((float)(-Math.toDegrees(Math.atan2(gF - gR, 2.0 * half))), -45.0F, 45.0F);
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

      this.setPos(nx, ny, nz);
      this.setRot(this.getYRot(), pitch);
      this.updateHull();
   }

   private void land(double impact) {
      double metersPerSecond = impact * 20.0;
      if (!(metersPerSecond < 5.0) && this.level() instanceof ServerLevel sl) {
         double fallHeight = metersPerSecond * metersPerSecond / 30.0;
         float damage = (float)((fallHeight - 4.0) * 0.6);
         if (damage >= 1.0F) {
            for (Entity p : this.getPassengers()) {
               if (p instanceof LivingEntity living) {
                  living.hurt(this.damageSources().fall(), damage);
               }
            }
         }

         sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 1.5F, 0.45F);
         if (metersPerSecond > 14.0) {
            sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.NEUTRAL, 1.0F, 0.8F);
         }

         sl.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.5, this.getZ(), (int)Math.min(40.0, metersPerSecond), 2.0, 0.4, 2.0, 0.05);
      }
   }

   @Nullable
   private TrainCarEntity carById(@Nullable UUID id) {
      if (id != null && this.level() instanceof ServerLevel server) {
         return server.getEntity(id) instanceof TrainCarEntity car && !car.isRemoved() ? car : null;
      } else {
         return null;
      }
   }

   public void coupleBehind(TrainCarEntity behind) {
      this.rearId = behind.getUUID();
      behind.frontId = this.getUUID();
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
      if (front != null && this.getUUID().equals(front.rearId)) {
         front.rearId = null;
      }

      if (rear != null && this.getUUID().equals(rear.frontId)) {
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

      float yaw = this.getYRot();
      double yawRad = yaw * 0.017453292F;
      double fx = -Math.sin(yawRad);
      double fz = Math.cos(yawRad);
      double theta = -this.getXRot() * 0.017453292F;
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
         Vec3 base = new Vec3(this.getX() + fx * f + lx, this.getY() + up, this.getZ() + fz * f + lz);
         this.hullParts[i].place(VehicleHull.box(base, yaw, spec));
      }

      VehicleHull.Spec whole = rolled ? new VehicleHull.Spec(top, length, 0.0, 3.0) : new VehicleHull.Spec(3.0, length, 0.0, top);
      this.setBoundingBox(VehicleHull.box(this.position().add(lx, 0.0, lz), yaw, whole).inflate(0.0, 1.5, 0.0));
   }

   public void tick() {
      this.tickRollAngle();
      this.tickCore();
      this.updateHull();
      if (!this.level().isClientSide) {
         VehicleImpact.tick(this, VehicleImpact.TRAIN, null);
         VehicleLights.updateAhead(this, this.variant().isLoco() && this.lightsOn(), this.variant().length / 2.0);
      }
   }

   private void tickCore() {
      super.tick();
      if (this.level().isClientSide) {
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
         this.setDeltaMovement(Vec3.ZERO);
      } else {
         this.tickFree();
      }
   }

   private void driveChain() {
      RailPath.Lookup lk = this.lookup();
      List<TrainCarEntity> chain = new ArrayList<>();
      Set<UUID> seen = new HashSet<>();
      chain.add(this);
      seen.add(this.getUUID());
      boolean complete = true;
      TrainCarEntity last = this;

      for (int i = 0; i < 4096 && last.rearId != null; i++) {
         TrainCarEntity next = last.carById(last.rearId);
         if (next == null) {
            complete = false;
            break;
         }

         if (!seen.add(next.getUUID())) {
            last.rearId = null;
            break;
         }

         next.frontId = last.getUUID();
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
      long now = this.level().getGameTime();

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

            if (!car.getPassengers().isEmpty() && car.getPassengers().get(0) instanceof Player p) {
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
      if (autoCar != null && this.level() instanceof ServerLevel sl) {
         if (this.tickCount % 10 == 0) {
            this.keepChunks(sl, chain, autoCar.route);
         }

         if (complete && flags == 0 && !this.emergency) {
            auto = autoCar.route.tick(sl, this.cur.copy(), this.variant().family, this.speed, empty, total, topMs, this.variant().inset());
            this.announce(chain, auto);
            if (this.tickCount % 40 == 0 && this.level() instanceof ServerLevel statusLevel) {
               Component status = autoCar.route.status();

               for (ServerPlayer holder : statusLevel.players()) {
                  for (ItemStack held : new ItemStack[]{holder.getMainHandItem(), holder.getOffhandItem()}) {
                     if (held.getItem() instanceof TrainRemoteItem && autoCar.getUUID().equals(TrainRemoteItem.linked(held))) {
                        holder.displayClientMessage(status, true);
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
         if ((Integer)carx.entityData.get(BRAKE_STATE) != brakeState) {
            carx.entityData.set(BRAKE_STATE, brakeState);
         }
      }

      boolean blocked = false;

      for (TrainCarEntity carxx : chain) {
         carxx.revalidate(lk);
      }

      boolean runOff = Math.abs(v) > 0.12;

      for (TrainCarEntity carxx : chain) {
         carxx.prevPX = carxx.getX();
         carxx.prevPZ = carxx.getZ();
      }

      if (v != 0.0) {
         RailPath.Cursor lead = v > 0.0 ? this.cur.copy() : chain.get(chain.size() - 1).rearCursor(lk);
         double moved = lead.advance(v, lk);
         if (Math.abs(moved) < Math.abs(v) - 1.0E-6 && !runOff) {
            blocked = true;
            if (Math.abs(v) > 0.4 && driver instanceof ServerPlayer sp) {
               sp.displayClientMessage(Component.translatable("hud.beautifuldecor.train_end_of_track"), true);
               this.level().playSound(null, this.getX(), this.getY() + 1.0, this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 1.0F, 0.6F);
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
      boolean derailOn = TrainDerail.enabled(this.level());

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

      if (driver instanceof ServerPlayer sp && this.tickCount % 4 == 0) {
         String grade = Math.abs(slope) < 0.02 ? "—" : (slope > 0.0 ? "↑" : "↓") + String.format("%.0f%%", Math.abs(slope) * 100.0);
         boolean steamTrain = this.variant().isSteam();
         sp.displayClientMessage(
            Component.translatable(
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
               .append(this.emergency ? Component.translatable("hud.beautifuldecor.train_emergency_tag") : Component.empty()),
            true
         );
      }
   }

   private void keepChunks(ServerLevel sl, List<TrainCarEntity> chain, TrainRoute route) {
      Set<Long> near = new HashSet<>();

      for (TrainCarEntity car : chain) {
         near.add(TrainAuto.chunkKey(Mth.floor(car.getX()), Mth.floor(car.getZ())));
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
      float yaw = this.getYRot() * 0.017453292F;
      double theta = -this.getXRot() * 0.017453292F;
      double up = b[1] * Math.cos(theta) + b[2] * Math.sin(theta);
      double f = b[2] * Math.cos(theta) - b[1] * Math.sin(theta);
      double px = this.getX() - Mth.sin(yaw) * f + Mth.cos(yaw) * b[0];
      double py = this.getY() + up;
      double pz = this.getZ() + Mth.cos(yaw) * f + Mth.sin(yaw) * b[0];
      Vec3 eye = player.getEyePosition();
      Vec3 look = player.getViewVector(1.0F);
      double t = (px - eye.x) * look.x + (py - eye.y) * look.y + (pz - eye.z) * look.z;
      if (!(t < 0.1) && !(t > 3.2)) {
         double cx = eye.x + look.x * t - px;
         double cy = eye.y + look.y * t - py;
         double cz = eye.z + look.z * t - pz;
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
               title = Component.literal(out.sayName);
               sub = Component.translatable("hud.beautifuldecor.say_next");
               break;
            case "arrived":
               phrase = (SoundEvent)ModSounds.TRAIN_SAY_ARRIVED.get();
               title = Component.literal(out.sayName);
               sub = Component.translatable("hud.beautifuldecor.say_arrived");
               break;
            case "final":
               phrase = (SoundEvent)ModSounds.TRAIN_SAY_FINAL.get();
               title = Component.literal(out.sayName);
               sub = Component.translatable("hud.beautifuldecor.say_final");
               break;
            default:
               phrase = (SoundEvent)ModSounds.TRAIN_SAY_DEPARTING.get();
               title = Component.translatable("hud.beautifuldecor.say_departing");
               sub = Component.translatable("hud.beautifuldecor.say_destination", new Object[]{out.sayDest == null ? "" : out.sayDest});
         }

         for (TrainCarEntity car : chain) {
            for (Entity p : car.getPassengers()) {
               if (p instanceof ServerPlayer sp) {
                  sp.playNotifySound((SoundEvent)ModSounds.TRAIN_CHIME.get(), SoundSource.NEUTRAL, 0.8F, 1.0F);
                  sp.connection.send(new ClientboundSetTitlesAnimationPacket(5, 60, 15));
                  sp.connection.send(new ClientboundSetSubtitleTextPacket(sub));
                  sp.connection.send(new ClientboundSetTitleTextPacket(title));
                  sp.playNotifySound(phrase, SoundSource.NEUTRAL, 1.0F, 1.0F);
               }
            }
         }
      }
   }

   private void announce(List<TrainCarEntity> chain, TrainRoute.Out out) {
      this.megaphone(chain, out);
      Component msg = null;
      if (out.stuck) {
         msg = Component.translatable("hud.beautifuldecor.train_auto_stuck");
      } else if (out.parked) {
         msg = Component.translatable("hud.beautifuldecor.train_auto_parked");
      }

      if (msg != null) {
         for (TrainCarEntity car : chain) {
            for (Entity p : car.getPassengers()) {
               if (p instanceof ServerPlayer sp) {
                  sp.displayClientMessage(msg, true);
               }
            }
         }

         if (out.stuck) {
            for (Player px : this.level().players()) {
               if (px.distanceToSqr(this) < 4096.0 && px instanceof ServerPlayer sp && !this.hasPassenger(sp)) {
                  sp.displayClientMessage(msg, true);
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
            h.shrink(1);
            if (h.isEmpty()) {
               this.hold.remove(i);
            }

            done = true;
         }
      }

      if (!done && !this.hold.isEmpty()) {
         ItemStack h = this.hold.get(this.hold.size() - 1);
         h.shrink(1);
         if (h.isEmpty()) {
            this.hold.remove(this.hold.size() - 1);
         }

         this.hold.add(new ItemStack(Items.COAL, 8));
      }

      this.units = Math.max(0, this.units - 1);
      if (this.hold.isEmpty()) {
         this.units = 0;
      }

      this.entityData.set(FILL, this.units);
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
      this.doorAnim = this.doorAnim + Mth.clamp(goal - this.doorAnim, -0.07F, 0.07F);
      double dx = this.getX() - this.xo;
      double dz = this.getZ() - this.zo;
      float yaw = this.getYRot() * 0.017453292F;
      double forward = dx * -Mth.sin(yaw) + dz * Mth.cos(yaw);
      this.visualSpeed = (float)forward;
      this.wheelAngleO = this.wheelAngle;
      this.wheelAngle += (float)(forward / 0.5);
      if (this.wheelAngle > 100.53097F || this.wheelAngle < -100.53097F) {
         this.wheelAngle = 0.0F;
         this.wheelAngleO = 0.0F;
      }

      if (this.variant().isSteam() && this.fillUnits() > 0) {
         boolean classic = this.variant() == TrainCarEntity.Variant.STEAM_CLASSIC;
         if (this.tickCount % (Math.abs(this.visualSpeed) > 0.05F ? 2 : 8) == 0) {
            double fwd = classic ? 9.1 : 7.5;
            double up = (classic ? 6.3 : 5.0) * Math.cos(-this.getXRot() * 0.017453292F) + fwd * Math.sin(-this.getXRot() * 0.017453292F);
            this.level()
               .addParticle(
                  ParticleTypes.CAMPFIRE_COSY_SMOKE,
                  this.getX() - Mth.sin(yaw) * fwd,
                  this.getY() + up,
                  this.getZ() + Mth.cos(yaw) * fwd,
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
                  double wx = this.getX() - Mth.sin(yaw) * z + Mth.cos(yaw) * x;
                  double wz = this.getZ() + Mth.cos(yaw) * z + Mth.sin(yaw) * x;
                  this.level()
                     .addParticle(
                        ParticleTypes.ELECTRIC_SPARK,
                        wx,
                        this.getY() + 0.2,
                        wz,
                        (this.random.nextDouble() - 0.5) * 0.3,
                        0.1 + this.random.nextDouble() * 0.2,
                        (this.random.nextDouble() - 0.5) * 0.3
                     );
                  if (!metro && this.random.nextInt(6) == 0) {
                     this.level().addParticle(ParticleTypes.FLAME, wx, this.getY() + 0.2, wz, 0.0, 0.05, 0.0);
                  }
               }
            }
         }
      }
   }

   public double movingSpeed() {
      double moved = Math.sqrt(this.position().distanceToSqr(this.xo, this.yo, this.zo));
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
         double x = this.getX() + (this.lerpX - this.getX()) / this.lerpSteps;
         double y = this.getY() + (this.lerpY - this.getY()) / this.lerpSteps;
         double z = this.getZ() + (this.lerpZ - this.getZ()) / this.lerpSteps;
         double yawDiff = Mth.wrapDegrees(this.lerpYRot - this.getYRot());
         this.setYRot(this.getYRot() + (float)yawDiff / this.lerpSteps);
         this.setXRot(this.getXRot() + (float)(this.lerpXRot - this.getXRot()) / this.lerpSteps);
         this.lerpSteps--;
         this.setPos(x, y, z);
         this.setRot(this.getYRot(), this.getXRot());
      }
   }

   public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
      this.lerpX = x;
      this.lerpY = y;
      this.lerpZ = z;
      this.lerpYRot = yRot;
      this.lerpXRot = xRot;
      this.lerpSteps = 2;
   }

   public float getWheelAngle(float partialTick) {
      return Mth.lerp(partialTick, this.wheelAngleO, this.wheelAngle);
   }

   public float getPitchVisual(float partialTick) {
      return Mth.lerp(partialTick, this.xRotO, this.getXRot());
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      VehiclePaint.read(this, tag);
      if (tag.contains("Variant")) {
         this.entityData.set(VARIANT, tag.getInt("Variant"));
      }

      this.hold.clear();
      this.units = 0;
      ListTag list = tag.getList("Hold", 10);

      for (int i = 0; i < list.size(); i++) {
         ItemStack stack = ItemStack.of(list.getCompound(i));
         if (!stack.isEmpty()) {
            this.hold.add(stack);
            this.units = this.units + stack.getCount() * unitsPer(stack);
         }
      }

      this.entityData.set(FILL, this.units);
      this.refreshKind();
      this.entityData.set(DOORS, tag.getBoolean("Doors"));
      this.entityData.set(TVS, tag.getInt("Tvs") & 3);
      this.entityData.set(LIGHTS, tag.getBoolean("Lights"));
      this.frontId = tag.hasUUID("Front") ? tag.getUUID("Front") : null;
      this.rearId = tag.hasUUID("Rear") ? tag.getUUID("Rear") : null;
      this.speed = tag.getDouble("Speed");
      this.emergency = tag.getBoolean("Emergency");
      if (tag.contains("Route")) {
         this.route.load(tag.getCompound("Route"));
      }

      this.wreck = tag.getBoolean("Wreck");
      this.free = this.wreck || tag.getBoolean("Free");
      this.entityData.set(ROLL_SIDE, Mth.clamp(tag.getInt("RollSide"), -1, 1));
      this.rollAngle = this.rollAngleO = ((Integer)this.entityData.get(ROLL_SIDE)).intValue() * 90.0F;
      this.fvx = tag.getDouble("Fvx");
      this.fvy = tag.getDouble("Fvy");
      this.fvz = tag.getDouble("Fvz");
      if (tag.getBoolean("Placed")) {
         this.cur = new RailPath.Cursor(
            tag.getInt("CurX"),
            tag.getInt("CurY"),
            tag.getInt("CurZ"),
            RailPath.Shape.NORTH_SOUTH,
            tag.getDouble("CurS"),
            tag.getInt("CurDir") >= 0 ? 1 : -1
         );
         this.placed = true;
      }
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      VehiclePaint.write(this, tag);
      tag.putInt("Variant", (Integer)this.entityData.get(VARIANT));
      tag.putBoolean("Doors", this.doorsOpen());
      tag.putInt("Tvs", this.tvMask());
      if (this.lightsOn()) {
         tag.putBoolean("Lights", true);
      }

      ListTag list = new ListTag();

      for (ItemStack stack : this.hold) {
         list.add(stack.save(new CompoundTag()));
      }

      tag.put("Hold", list);
      if (this.frontId != null) {
         tag.putUUID("Front", this.frontId);
      }

      if (this.rearId != null) {
         tag.putUUID("Rear", this.rearId);
      }

      tag.putDouble("Speed", this.speed);
      if (this.isRolled()) {
         tag.putInt("RollSide", (Integer)this.entityData.get(ROLL_SIDE));
      }

      if (this.emergency) {
         tag.putBoolean("Emergency", true);
      }

      if (!this.route.stops.isEmpty() || !this.route.name.isEmpty()) {
         tag.put("Route", this.route.save());
      }

      if (this.free || this.wreck) {
         tag.putBoolean(this.wreck ? "Wreck" : "Free", true);
         tag.putDouble("Fvx", this.fvx);
         tag.putDouble("Fvy", this.fvy);
         tag.putDouble("Fvz", this.fvz);
      }

      if (this.placed && this.cur != null) {
         tag.putBoolean("Placed", true);
         tag.putInt("CurX", this.cur.x);
         tag.putInt("CurY", this.cur.y);
         tag.putInt("CurZ", this.cur.z);
         tag.putDouble("CurS", this.cur.s);
         tag.putInt("CurDir", this.cur.dir);
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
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
         return all[Mth.clamp(i, 0, all.length - 1)];
      }
   }
}
