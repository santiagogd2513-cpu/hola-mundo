package com.example.beautifuldecor.entity;

import com.example.beautifuldecor.block.ElevatorControllerBlock;
import com.example.beautifuldecor.block.ElevatorDisplayBlock;
import com.example.beautifuldecor.block.ElevatorDoorBlock;
import com.example.beautifuldecor.block.entity.ElevatorControllerBlockEntity;
import com.example.beautifuldecor.client.ElevatorClientHooks;
import com.example.beautifuldecor.elevator.ElevatorLines;
import com.example.beautifuldecor.elevator.ElevatorMotion;
import com.example.beautifuldecor.elevator.ElevatorZone;
import com.example.beautifuldecor.init.ModEntities;
import com.example.beautifuldecor.init.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

public class ElevatorCabinEntity extends Entity implements IEntityAdditionalSpawnData {
   public static final int MAX_CELLS = 60000;
   private static final EntityDataAccessor<Boolean> DATA_RETURNING = SynchedEntityData.defineId(ElevatorCabinEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> DATA_LANDED_Y = SynchedEntityData.defineId(ElevatorCabinEntity.class, EntityDataSerializers.INT);
   private static final int NOT_LANDED = -2147483648;
   private int minX;
   private int minZ;
   private int sizeX;
   private int sizeY;
   private int sizeZ;
   private double floorTop;
   private BlockState[] palette = new BlockState[]{Blocks.AIR.defaultBlockState()};
   private int[] cells = new int[0];
   private int[] drawList = new int[0];
   private final Map<Integer, CompoundTag> blockEntities = new HashMap<>();
   private int axis = 1;
   private double startY;
   private double targetY;
   private double homeY;
   private float speed;
   private int wait;
   private boolean returning;
   private int moveTicks;
   private boolean resumed;
   private boolean landed;
   private int linger;
   private int lastDir = 1;
   private boolean ready;
   private boolean finished;
   private boolean humStarted;
   private BlockPos sourceCtrl = BlockPos.ZERO;
   private BlockPos destCtrl = BlockPos.ZERO;

   public ElevatorCabinEntity(EntityType<? extends ElevatorCabinEntity> type, Level level) {
      super(type, level);
      this.noCulling = true;
   }

   public static boolean isMovable(BlockState state) {
      if (!state.isAir() && !(state.getBlock() instanceof LiquidBlock)) {
         Block block = state.getBlock();
         return !(block instanceof ElevatorControllerBlock) && !(block instanceof ElevatorDisplayBlock) && !(block instanceof ElevatorDoorBlock);
      } else {
         return false;
      }
   }

   public static ElevatorCabinEntity capture(
      ServerLevel level, ElevatorZone zone, int targetY, float blocksPerSecond, BlockPos sourceCtrl, BlockPos destCtrl, int waitTicks
   ) {
      return capture(level, zone, 1, targetY, blocksPerSecond, sourceCtrl, destCtrl, waitTicks);
   }

   public static ElevatorCabinEntity capture(
      ServerLevel level, ElevatorZone zone, int axis, int target, float blocksPerSecond, BlockPos sourceCtrl, BlockPos destCtrl, int waitTicks
   ) {
      ElevatorCabinEntity cabin = new ElevatorCabinEntity((EntityType<? extends ElevatorCabinEntity>)ModEntities.ELEVATOR_CABIN.get(), level);
      int sx = zone.sizeX();
      int sy = zone.sizeY();
      int sz = zone.sizeZ();
      int[] cells = new int[sx * sy * sz];
      Map<BlockState, Integer> index = new HashMap<>();
      List<BlockState> palette = new ArrayList<>();
      palette.add(Blocks.AIR.defaultBlockState());
      index.put(palette.get(0), 0);
      MutableBlockPos p = new MutableBlockPos();
      List<BlockPos> toClear = new ArrayList<>();
      double[] layerTop = new double[sy];
      int[] layerSolid = new int[sy];

      for (int y = 0; y < sy; y++) {
         for (int z = 0; z < sz; z++) {
            for (int x = 0; x < sx; x++) {
               p.set(zone.minX() + x, zone.minY() + y, zone.minZ() + z);
               BlockState state = level.getBlockState(p);
               if (isMovable(state)) {
                  int i = (y * sz + z) * sx + x;
                  Integer paletteIndex = index.get(state);
                  if (paletteIndex == null) {
                     paletteIndex = palette.size();
                     palette.add(state);
                     index.put(state, paletteIndex);
                  }

                  cells[i] = paletteIndex;
                  if (state.hasBlockEntity()) {
                     BlockEntity be = level.getBlockEntity(p);
                     if (be != null) {
                        cabin.blockEntities.put(i, be.saveWithFullMetadata());
                     }
                  }

                  VoxelShape shape = state.getCollisionShape(level, p);
                  if (!shape.isEmpty()) {
                     layerSolid[y]++;
                     layerTop[y] = Math.max(layerTop[y], shape.max(Axis.Y));
                  }

                  toClear.add(p.immutable());
               }
            }
         }
      }

      int layerCells = sx * sz;
      int first = -1;

      for (int y = 0; y < sy; y++) {
         if (layerSolid[y] * 10 >= layerCells * 6) {
            first = y;
            break;
         }
      }

      double floorTop = 0.0;
      if (first >= 0) {
         for (int yx = first; yx < sy && layerSolid[yx] * 10 >= layerCells * 6; yx++) {
            floorTop = yx + layerTop[yx];
         }
      }

      for (BlockPos pos : toClear) {
         level.removeBlockEntity(pos);
         level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18);
      }

      cabin.minX = zone.minX();
      cabin.minZ = zone.minZ();
      cabin.sizeX = sx;
      cabin.sizeY = sy;
      cabin.sizeZ = sz;
      cabin.palette = palette.toArray(new BlockState[0]);
      cabin.cells = cells;
      cabin.floorTop = floorTop;
      cabin.axis = axis;
      cabin.startY = zone.minAlong(axis);
      cabin.homeY = zone.minAlong(axis);
      cabin.targetY = target;
      cabin.speed = blocksPerSecond / 20.0F;
      cabin.wait = waitTicks;
      cabin.sourceCtrl = sourceCtrl;
      cabin.destCtrl = destCtrl;
      cabin.ready = true;
      cabin.setPos(zone.minX() + sx / 2.0, zone.minY(), zone.minZ() + sz / 2.0);
      cabin.refreshBox();
      return cabin;
   }

   public int getSizeX() {
      return this.sizeX;
   }

   public int getSizeY() {
      return this.sizeY;
   }

   public int getSizeZ() {
      return this.sizeZ;
   }

   public int[] getCells() {
      return this.cells;
   }

   public int[] getDrawList() {
      return this.drawList;
   }

   public BlockState paletteState(int index) {
      return index >= 0 && index < this.palette.length ? this.palette[index] : this.palette[0];
   }

   public boolean isReady() {
      return this.ready;
   }

   public boolean isLanded() {
      return this.landed;
   }

   public float getSpeedFraction() {
      if (this.ready && this.wait <= 0 && !(this.speed <= 0.0F)) {
         double remaining = Math.abs(this.targetY - this.axisPos());
         if (remaining < 1.0E-4) {
            return 0.0F;
         } else {
            double distance = Math.abs(this.targetY - this.startY);
            return (float)Math.min(1.0, ElevatorMotion.speedAt(this.speed, distance, this.moveTicks) / this.speed);
         }
      } else {
         return 0.0F;
      }
   }

   public boolean matchesStop(BlockPos any) {
      if (!this.ready || this.landed) {
         return false;
      } else if (any.equals(this.sourceCtrl) || any.equals(this.destCtrl)) {
         return true;
      } else if (this.axis == 1) {
         return this.matchesColumn(any.getX(), any.getZ());
      } else if (any.getY() != this.sourceCtrl.getY()) {
         return false;
      } else {
         return this.axis == 0 ? any.getZ() == this.sourceCtrl.getZ() : any.getX() == this.sourceCtrl.getX();
      }
   }

   public boolean isTravelling() {
      return this.ready && !this.landed;
   }

   public BlockPos getSourceController() {
      return this.sourceCtrl;
   }

   public BlockPos getDestController() {
      return this.destCtrl;
   }

   public boolean matchesColumn(int x, int z) {
      if (this.ready && !this.landed) {
         return (x != this.sourceCtrl.getX() || z != this.sourceCtrl.getZ()) && (x != this.destCtrl.getX() || z != this.destCtrl.getZ())
            ? x >= this.minX - 1 && x <= this.minX + this.sizeX && z >= this.minZ - 1 && z <= this.minZ + this.sizeZ
            : true;
      } else {
         return false;
      }
   }

   public void tick() {
      super.tick();
      if (this.ready) {
         if (this.level().isClientSide) {
            this.pollSync();
         }

         if (this.landed) {
            this.tickLanded();
         } else if (!this.finished) {
            this.refreshBox();
            if (this.wait > 0) {
               this.wait--;
               this.keepOnFloor(this.riders());
            } else {
               double remaining = this.targetY - this.axisPos();
               if (Math.abs(remaining) < 1.0E-4) {
                  if (this.level().isClientSide) {
                     this.keepOnFloor(this.riders());
                  } else {
                     this.arrive();
                  }
               } else {
                  if (this.level().isClientSide && !this.humStarted) {
                     this.humStarted = true;
                     ElevatorClientHooks.startHum(this);
                  }

                  this.lastDir = remaining > 0.0 ? 1 : -1;
                  double distance = Math.abs(this.targetY - this.startY);
                  double travelled = Math.abs(this.axisPos() - this.startY);
                  if (!this.resumed) {
                     this.resumed = true;
                     this.moveTicks = ElevatorMotion.ticksFor(this.speed, distance, travelled);
                  }

                  boolean last = ElevatorMotion.isLastStep(this.speed, distance, travelled, this.moveTicks);
                  double dy = this.lastDir * ElevatorMotion.stepFor(this.speed, distance, travelled, this.moveTicks);
                  this.moveTicks++;
                  if (!this.level().isClientSide && this.blockedAhead(dy)) {
                     this.handleBlocked();
                  } else {
                     List<Entity> riders = this.riders();
                     if (dy != 0.0) {
                        this.moveBy(dy, riders);
                     }

                     this.keepOnFloor(riders);
                     if (last) {
                        this.arrive();
                     }
                  }
               }
            }
         }
      }
   }

   private void moveBy(double dy, List<Entity> riders) {
      if (this.axis != 1) {
         this.setAxisPos(this.axisPos() + dy);

         for (Entity rider : riders) {
            this.carrySide(rider, dy);
         }
      } else {
         if (dy > 0.0) {
            for (Entity rider : riders) {
               this.carry(rider, dy);
            }

            this.setAxisPos(this.axisPos() + dy);
         } else {
            this.setAxisPos(this.axisPos() + dy);

            for (Entity rider : riders) {
               this.carry(rider, dy);
            }
         }
      }
   }

   private void carrySide(Entity rider, double d) {
      if (!(rider instanceof ServerPlayer)) {
         double dx = this.axis == 0 ? d : 0.0;
         double dz = this.axis == 2 ? d : 0.0;
         if (d * d <= 1.0E-7) {
            rider.setPos(rider.getX() + dx, rider.getY(), rider.getZ() + dz);
         } else {
            rider.move(MoverType.SHULKER, new Vec3(dx, 0.0, dz));
         }
      }
   }

   private void carry(Entity rider, double dy) {
      if (dy * dy <= 1.0E-7) {
         rider.setPos(rider.getX(), rider.getY() + dy, rider.getZ());
      } else {
         rider.move(MoverType.SHULKER, new Vec3(0.0, dy, 0.0));
      }

      if (dy < 0.0) {
         rider.fallDistance = 0.0F;
      }
   }

   private void keepOnFloor(List<Entity> riders) {
      if (!(this.floorTop <= 0.0)) {
         double bottom = this.getY();
         double top = bottom + this.floorTop;

         for (Entity rider : riders) {
            if (!(rider instanceof ServerPlayer)) {
               double feet = rider.getY();
               if (ElevatorMotion.standing(feet, bottom, top) && this.insideFootprint(rider, this.originX(), this.originZ())) {
                  double lifted = ElevatorMotion.liftedFeet(feet, bottom, top);
                  if (lifted > feet) {
                     rider.setPos(rider.getX(), lifted, rider.getZ());
                  }

                  Vec3 motion = rider.getDeltaMovement();
                  if (motion.y < 0.0) {
                     rider.setDeltaMovement(motion.x, 0.0, motion.z);
                  }

                  rider.setOnGround(true);
                  rider.fallDistance = 0.0F;
               }
            }
         }
      }
   }

   private List<Entity> riders() {
      double ox = this.originX();
      double oz = this.originZ();
      AABB zone = new AABB(
         ox,
         this.getY() + ElevatorMotion.riderBottom(),
         oz,
         ox + this.sizeX,
         this.getY() + ElevatorMotion.riderTop(this.sizeY, this.floorTop),
         oz + this.sizeZ
      );
      boolean client = this.level().isClientSide;
      return this.level().getEntities(this, zone, entity -> canCarry(entity, client));
   }

   private static boolean canCarry(Entity entity, boolean client) {
      if (!(entity instanceof ElevatorCabinEntity)
         && !(entity instanceof HangingEntity)
         && !entity.isPassenger()
         && !entity.noPhysics
         && !entity.isSpectator()
         && entity.isAlive()) {
         if (entity instanceof Player player && player.getAbilities().flying) {
            return false;
         } else {
            return client ? ElevatorClientHooks.isLocalPlayer(entity) : true;
         }
      } else {
         return false;
      }
   }

   private double originX() {
      return this.getX() - this.sizeX / 2.0;
   }

   private double originZ() {
      return this.getZ() - this.sizeZ / 2.0;
   }

   private double axisPos() {
      return this.axis == 0 ? this.originX() : (this.axis == 2 ? this.originZ() : this.getY());
   }

   private void setAxisPos(double value) {
      if (this.axis == 0) {
         this.setPos(value + this.sizeX / 2.0, this.getY(), this.getZ());
      } else if (this.axis == 2) {
         this.setPos(this.getX(), this.getY(), value + this.sizeZ / 2.0);
      } else {
         this.setPos(this.getX(), value, this.getZ());
      }

      this.refreshBox();
   }

   private boolean insideFootprint(Entity rider, double ox, double oz) {
      return rider.getX() >= ox && rider.getX() <= ox + this.sizeX && rider.getZ() >= oz && rider.getZ() <= oz + this.sizeZ;
   }

   private void refreshBox() {
      double top = this.floorTop > 0.0 ? this.floorTop : 0.05;
      double ox = this.originX();
      double oz = this.originZ();
      this.setBoundingBox(new AABB(ox, this.getY(), oz, ox + this.sizeX, this.getY() + top, oz + this.sizeZ));
   }

   private boolean blockedAhead(double dy) {
      double pos = this.axisPos();
      int size = this.axis == 0 ? this.sizeX : (this.axis == 2 ? this.sizeZ : this.sizeY);
      int layer = ElevatorLines.leadingSlice(pos, pos + dy, size);
      if (layer == -2147483648) {
         return false;
      } else {
         MutableBlockPos p = new MutableBlockPos();
         if (this.axis == 1) {
            if (this.level().isOutsideBuildHeight(layer)) {
               return true;
            } else {
               for (int z = 0; z < this.sizeZ; z++) {
                  for (int x = 0; x < this.sizeX; x++) {
                     p.set(this.minX + x, layer, this.minZ + z);
                     BlockState state = this.level().getBlockState(p);
                     if (!state.getCollisionShape(this.level(), p).isEmpty()) {
                        return true;
                     }
                  }
               }

               return false;
            }
         } else {
            int baseY = (int)Math.round(this.getY());
            int across = this.axis == 0 ? this.sizeZ : this.sizeX;

            for (int c = 0; c < across; c++) {
               if (this.axis == 0) {
                  p.set(layer, baseY, this.minZ + c);
               } else {
                  p.set(this.minX + c, baseY, layer);
               }

               if (!this.level().isLoaded(p)) {
                  return true;
               }

               for (int y = 0; y < ElevatorLines.sweepHeight(this.axis, this.sizeY); y++) {
                  if (this.axis == 0) {
                     p.set(layer, baseY + y, this.minZ + c);
                  } else {
                     p.set(this.minX + c, baseY + y, layer);
                  }

                  BlockState state = this.level().getBlockState(p);
                  if (!state.getCollisionShape(this.level(), p).isEmpty()) {
                     return true;
                  }
               }
            }

            return false;
         }
      }
   }

   private void handleBlocked() {
      if (!this.returning && Math.abs(this.axisPos() - this.homeY) > 1.0E-6) {
         this.startReturn();
         this.entityData.set(DATA_RETURNING, true);
         this.notifyNear("message.beautifuldecor.elevator.blocked");
      } else {
         int base = ElevatorLines.stuckBase(this.axisPos(), this.lastDir);
         this.finished = true;
         this.placeBlocks(base);
         this.notifyNear("message.beautifuldecor.elevator.stuck");
         this.land(base);
      }
   }

   private void startReturn() {
      this.returning = true;
      this.startY = this.axisPos();
      this.targetY = this.homeY;
      this.moveTicks = 0;
      this.resumed = true;
   }

   public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
      super.onSyncedDataUpdated(key);
      if ((DATA_RETURNING.equals(key) || DATA_LANDED_Y.equals(key)) && this.level().isClientSide) {
         this.pollSync();
      }
   }

   public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
      if (!this.ready) {
         this.setPos(x, y, z);
      }
   }

   private void arrive() {
      if (!this.level().isClientSide && !this.finished) {
         this.finished = true;
         this.setAxisPos(this.targetY);
         int base = (int)Math.round(this.targetY);
         this.placeBlocks(base);
         BlockPos controller = this.returning ? this.sourceCtrl : this.destCtrl;
         if (this.level().isLoaded(controller) && this.level().getBlockEntity(controller) instanceof ElevatorControllerBlockEntity ctrl) {
            ctrl.setCabinHere(true);
         }

         this.level()
            .playSound(
               null,
               this.getX(),
               Math.round(this.getY()) + 1.0,
               this.getZ(),
               (SoundEvent)ModSounds.ELEVATOR_DING.get(),
               SoundSource.BLOCKS,
               1.0F,
               1.0F
            );
         this.land(base);
      }
   }

   private void land(int baseY) {
      this.finished = true;
      this.landed = true;
      this.linger = 4;
      this.setAxisPos(baseY);
      this.entityData.set(DATA_LANDED_Y, baseY);
   }

   private void tickLanded() {
      this.refreshBox();
      if (this.level().isClientSide) {
         this.keepOnFloor(this.riders());
      } else {
         this.linger--;
         if (this.linger <= 0) {
            this.discard();
         }
      }
   }

   private void pollSync() {
      if (this.ready) {
         if (!this.returning && !this.landed && Boolean.TRUE.equals(this.entityData.get(DATA_RETURNING))) {
            this.startReturn();
         }

         Integer landedY = (Integer)this.entityData.get(DATA_LANDED_Y);
         if (!this.landed && landedY != null && landedY != -2147483648) {
            this.landOnClient(landedY);
         }
      }
   }

   private void landOnClient(int baseY) {
      this.landed = true;
      double rest = baseY - this.axisPos();
      double ox = this.originX();
      double oz = this.originZ();
      double low = (this.axis == 1 ? Math.min(this.getY(), (double)baseY) : this.getY()) - 1.5;
      double high = (this.axis == 1 ? Math.max(this.getY(), (double)baseY) : this.getY()) + ElevatorMotion.riderTop(this.sizeY, this.floorTop);
      double x0 = this.axis == 0 ? Math.min(ox, (double)baseY) : ox;
      double z0 = this.axis == 2 ? Math.min(oz, (double)baseY) : oz;
      double x1 = (this.axis == 0 ? Math.max(ox, (double)baseY) : ox) + this.sizeX;
      double z1 = (this.axis == 2 ? Math.max(oz, (double)baseY) : oz) + this.sizeZ;
      List<Entity> riders = this.level().getEntities(this, new AABB(x0, low, z0, x1, high, z1), entity -> canCarry(entity, true));
      this.setAxisPos(baseY);
      if (!(this.floorTop <= 0.0)) {
         double finalTop = this.getY() + this.floorTop;

         for (Entity rider : riders) {
            if (this.insideFootprint(rider, ox, oz)) {
               if (this.axis != 1 && rest != 0.0) {
                  rider.setPos(rider.getX() + (this.axis == 0 ? rest : 0.0), rider.getY(), rider.getZ() + (this.axis == 2 ? rest : 0.0));
               }

               double feet = rider.getY();
               double lifted = ElevatorMotion.landedFeet(feet, finalTop, this.axis == 1 ? rest : 0.0);
               if (lifted > feet) {
                  rider.setPos(rider.getX(), lifted, rider.getZ());
                  Vec3 motion = rider.getDeltaMovement();
                  if (motion.y < 0.0) {
                     rider.setDeltaMovement(motion.x, 0.0, motion.z);
                  }

                  rider.setOnGround(true);
               }

               rider.fallDistance = 0.0F;
            }
         }
      }
   }

   private void placeBlocks(int base) {
      int ox = this.axis == 0 ? base : (int)Math.round(this.originX());
      int oy = this.axis == 1 ? base : (int)Math.round(this.getY());
      int oz = this.axis == 2 ? base : (int)Math.round(this.originZ());
      this.placeBlocksAt(ox, oy, oz);
   }

   private void placeBlocksAt(int ox, int baseY, int oz) {
      Level level = this.level();
      MutableBlockPos p = new MutableBlockPos();

      for (int y = 0; y < this.sizeY; y++) {
         for (int z = 0; z < this.sizeZ; z++) {
            for (int x = 0; x < this.sizeX; x++) {
               int i = (y * this.sizeZ + z) * this.sizeX + x;
               int paletteIndex = this.cells[i];
               if (paletteIndex != 0) {
                  p.set(ox + x, baseY + y, oz + z);
                  if (!level.isOutsideBuildHeight(p)) {
                     BlockState old = level.getBlockState(p);
                     if (!old.isAir() && !(old.getBlock() instanceof LiquidBlock)) {
                        level.destroyBlock(p, true);
                     }

                     level.setBlock(p, this.palette[paletteIndex], 18);
                     CompoundTag tag = this.blockEntities.get(i);
                     if (tag != null) {
                        BlockEntity be = level.getBlockEntity(p);
                        if (be != null) {
                           be.load(tag);
                           be.setChanged();
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void notifyNear(String key) {
      if (this.level() instanceof ServerLevel serverLevel) {
         for (ServerPlayer player : serverLevel.players()) {
            if (player.distanceToSqr(this) < 1024.0) {
               player.displayClientMessage(Component.translatable(key), true);
            }
         }
      }
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide && this.ready && !this.finished && reason.shouldDestroy()) {
         this.finished = true;
         this.placeBlocks((int)Math.round(this.axisPos()));
      }

      super.remove(reason);
   }

   public void onClientRemoval() {
      if (this.level().isClientSide && this.ready && !this.finished && !this.landed) {
         double rest = this.targetY - this.axisPos();
         if (Math.abs(rest) > 1.0E-4 && Math.abs(rest) <= 1.0) {
            this.moveBy(rest, this.riders());
         }
      }
   }

   public boolean canBeCollidedWith() {
      return this.ready && this.floorTop > 0.0;
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public boolean isInvulnerableTo(DamageSource source) {
      return true;
   }

   protected void defineSynchedData() {
      this.entityData.define(DATA_RETURNING, false);
      this.entityData.define(DATA_LANDED_Y, -2147483648);
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      if (this.ready) {
         tag.putInt("MinX", this.minX);
         tag.putInt("MinZ", this.minZ);
         tag.putInt("SizeX", this.sizeX);
         tag.putInt("SizeY", this.sizeY);
         tag.putInt("SizeZ", this.sizeZ);
         tag.putDouble("FloorTop", this.floorTop);
         ListTag list = new ListTag();

         for (BlockState state : this.palette) {
            list.add(writeState(state));
         }

         tag.put("Palette", list);
         tag.putIntArray("Cells", this.cells);
         ListTag entities = new ListTag();

         for (Entry<Integer, CompoundTag> entry : this.blockEntities.entrySet()) {
            CompoundTag item = new CompoundTag();
            item.putInt("I", entry.getKey());
            item.put("T", (Tag)entry.getValue());
            entities.add(item);
         }

         tag.put("BlockEntities", entities);
         tag.putDouble("StartY", this.startY);
         tag.putDouble("TargetY", this.targetY);
         tag.putDouble("HomeY", this.homeY);
         tag.putFloat("Speed", this.speed);
         tag.putInt("Wait", this.wait);
         tag.putBoolean("Returning", this.returning);
         tag.putInt("Axis", this.axis);
         tag.putInt("MoveTicks", this.moveTicks);
         tag.putBoolean("Landed", this.landed);
         tag.putLong("Source", this.sourceCtrl.asLong());
         tag.putLong("Dest", this.destCtrl.asLong());
      }
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.contains("Cells")) {
         this.minX = tag.getInt("MinX");
         this.minZ = tag.getInt("MinZ");
         this.sizeX = tag.getInt("SizeX");
         this.sizeY = tag.getInt("SizeY");
         this.sizeZ = tag.getInt("SizeZ");
         this.floorTop = tag.getDouble("FloorTop");
         ListTag list = tag.getList("Palette", 10);
         this.palette = new BlockState[Math.max(1, list.size())];
         this.palette[0] = Blocks.AIR.defaultBlockState();

         for (int i = 0; i < list.size(); i++) {
            this.palette[i] = readState(list.getCompound(i));
         }

         this.cells = tag.getIntArray("Cells");
         this.blockEntities.clear();
         ListTag entities = tag.getList("BlockEntities", 10);

         for (int i = 0; i < entities.size(); i++) {
            CompoundTag item = entities.getCompound(i);
            this.blockEntities.put(item.getInt("I"), item.getCompound("T"));
         }

         this.startY = tag.getDouble("StartY");
         this.targetY = tag.getDouble("TargetY");
         this.homeY = tag.getDouble("HomeY");
         this.speed = tag.getFloat("Speed");
         this.wait = tag.getInt("Wait");
         this.returning = tag.getBoolean("Returning");
         int savedAxis = tag.contains("Axis") ? tag.getInt("Axis") : 1;
         this.axis = savedAxis >= 0 && savedAxis <= 2 ? savedAxis : 1;
         this.entityData.set(DATA_RETURNING, this.returning);
         this.moveTicks = tag.getInt("MoveTicks");
         this.resumed = false;
         if (tag.getBoolean("Landed")) {
            this.finished = true;
            this.landed = true;
            this.linger = 1;
         }

         this.sourceCtrl = BlockPos.of(tag.getLong("Source"));
         this.destCtrl = BlockPos.of(tag.getLong("Dest"));
         this.ready = this.cells.length == this.sizeX * this.sizeY * this.sizeZ && this.cells.length > 0;
         this.buildDrawList();
         if (this.ready) {
            this.refreshBox();
         }
      }
   }

   private static CompoundTag writeState(BlockState state) {
      CompoundTag tag = new CompoundTag();
      tag.putString("Name", BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
      CompoundTag props = new CompoundTag();

      for (Property<?> property : state.getProperties()) {
         props.putString(property.getName(), propertyValue(state, property));
      }

      tag.put("Props", props);
      return tag;
   }

   private static <T extends Comparable<T>> String propertyValue(BlockState state, Property<T> property) {
      return property.getName(state.getValue(property));
   }

   private static BlockState readState(CompoundTag tag) {
      ResourceLocation id = ResourceLocation.tryParse(tag.getString("Name"));
      Block block = id == null ? Blocks.AIR : (Block)BuiltInRegistries.BLOCK.get(id);
      BlockState state = block.defaultBlockState();
      CompoundTag props = tag.getCompound("Props");

      for (String key : props.getAllKeys()) {
         Property<?> property = block.getStateDefinition().getProperty(key);
         if (property != null) {
            state = withProperty(state, property, props.getString(key));
         }
      }

      return state;
   }

   private static <T extends Comparable<T>> BlockState withProperty(BlockState state, Property<T> property, String value) {
      Optional<T> parsed = property.getValue(value);
      return parsed.isPresent() ? (BlockState)state.setValue(property, parsed.get()) : state;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void writeSpawnData(FriendlyByteBuf buf) {
      buf.writeBoolean(this.ready);
      if (this.ready) {
         buf.writeInt(this.minX);
         buf.writeInt(this.minZ);
         buf.writeVarInt(this.sizeX);
         buf.writeVarInt(this.sizeY);
         buf.writeVarInt(this.sizeZ);
         buf.writeDouble(this.floorTop);
         buf.writeByte(this.axis);
         buf.writeDouble(this.startY);
         buf.writeDouble(this.targetY);
         buf.writeDouble(this.homeY);
         buf.writeBoolean(this.returning);
         buf.writeFloat(this.speed);
         buf.writeVarInt(this.wait);
         buf.writeVarInt(this.palette.length);

         for (BlockState state : this.palette) {
            buf.writeVarInt(Block.getId(state));
         }

         int runs = 0;

         for (int i = 0; i < this.cells.length; i++) {
            if (i == 0 || this.cells[i] != this.cells[i - 1]) {
               runs++;
            }
         }

         buf.writeVarInt(runs);
         int ix = 0;

         while (ix < this.cells.length) {
            int value = this.cells[ix];
            int j = ix;

            while (j < this.cells.length && this.cells[j] == value) {
               j++;
            }

            buf.writeVarInt(value);
            buf.writeVarInt(j - ix);
            ix = j;
         }
      }
   }

   public void readSpawnData(FriendlyByteBuf buf) {
      if (buf.readBoolean()) {
         this.minX = buf.readInt();
         this.minZ = buf.readInt();
         this.sizeX = buf.readVarInt();
         this.sizeY = buf.readVarInt();
         this.sizeZ = buf.readVarInt();
         this.floorTop = buf.readDouble();
         int readAxis = buf.readByte();
         this.axis = readAxis >= 0 && readAxis <= 2 ? readAxis : 1;
         this.startY = buf.readDouble();
         this.targetY = buf.readDouble();
         this.homeY = buf.readDouble();
         this.returning = buf.readBoolean();
         this.speed = buf.readFloat();
         this.wait = buf.readVarInt();
         int paletteSize = buf.readVarInt();
         this.palette = new BlockState[Math.max(1, paletteSize)];
         this.palette[0] = Blocks.AIR.defaultBlockState();

         for (int i = 0; i < paletteSize; i++) {
            this.palette[i] = Block.stateById(buf.readVarInt());
         }

         int total = this.sizeX * this.sizeY * this.sizeZ;
         this.cells = new int[total];
         int runs = buf.readVarInt();
         int at = 0;

         for (int r = 0; r < runs; r++) {
            int value = buf.readVarInt();
            int length = buf.readVarInt();

            for (int k = 0; k < length && at < total; k++) {
               this.cells[at++] = value;
            }
         }

         this.ready = total > 0;
         this.buildDrawList();
         if (this.ready) {
            this.refreshBox();
         }
      }
   }

   private void buildDrawList() {
      int count = 0;

      for (int cell : this.cells) {
         if (cell != 0) {
            count++;
         }
      }

      this.drawList = new int[count];
      int at = 0;

      for (int i = 0; i < this.cells.length; i++) {
         if (this.cells[i] != 0) {
            this.drawList[at++] = i;
         }
      }
   }

   @Nullable
   public ElevatorZone currentZone() {
      return !this.ready
         ? null
         : new ElevatorZone(
            (int)Math.round(this.originX()), (int)Math.floor(this.getY()), (int)Math.round(this.originZ()), this.sizeX, this.sizeY, this.sizeZ
         );
   }
}
