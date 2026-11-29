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
   private static final EntityDataAccessor<Boolean> DATA_RETURNING = SynchedEntityData.m_135353_(ElevatorCabinEntity.class, EntityDataSerializers.f_135035_);
   private static final EntityDataAccessor<Integer> DATA_LANDED_Y = SynchedEntityData.m_135353_(ElevatorCabinEntity.class, EntityDataSerializers.f_135028_);
   private static final int NOT_LANDED = -2147483648;
   private int minX;
   private int minZ;
   private int sizeX;
   private int sizeY;
   private int sizeZ;
   private double floorTop;
   private BlockState[] palette = new BlockState[]{Blocks.f_50016_.m_49966_()};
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
   private BlockPos sourceCtrl = BlockPos.f_121853_;
   private BlockPos destCtrl = BlockPos.f_121853_;

   public ElevatorCabinEntity(EntityType<? extends ElevatorCabinEntity> type, Level level) {
      super(type, level);
      this.f_19811_ = true;
   }

   public static boolean isMovable(BlockState state) {
      if (!state.m_60795_() && !(state.m_60734_() instanceof LiquidBlock)) {
         Block block = state.m_60734_();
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
      palette.add(Blocks.f_50016_.m_49966_());
      index.put(palette.get(0), 0);
      MutableBlockPos p = new MutableBlockPos();
      List<BlockPos> toClear = new ArrayList<>();
      double[] layerTop = new double[sy];
      int[] layerSolid = new int[sy];

      for (int y = 0; y < sy; y++) {
         for (int z = 0; z < sz; z++) {
            for (int x = 0; x < sx; x++) {
               p.m_122178_(zone.minX() + x, zone.minY() + y, zone.minZ() + z);
               BlockState state = level.m_8055_(p);
               if (isMovable(state)) {
                  int i = (y * sz + z) * sx + x;
                  Integer paletteIndex = index.get(state);
                  if (paletteIndex == null) {
                     paletteIndex = palette.size();
                     palette.add(state);
                     index.put(state, paletteIndex);
                  }

                  cells[i] = paletteIndex;
                  if (state.m_155947_()) {
                     BlockEntity be = level.m_7702_(p);
                     if (be != null) {
                        cabin.blockEntities.put(i, be.m_187480_());
                     }
                  }

                  VoxelShape shape = state.m_60812_(level, p);
                  if (!shape.m_83281_()) {
                     layerSolid[y]++;
                     layerTop[y] = Math.max(layerTop[y], shape.m_83297_(Axis.Y));
                  }

                  toClear.add(p.m_7949_());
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
         level.m_46747_(pos);
         level.m_7731_(pos, Blocks.f_50016_.m_49966_(), 18);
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
      cabin.m_6034_(zone.minX() + sx / 2.0, zone.minY(), zone.minZ() + sz / 2.0);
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
         return this.matchesColumn(any.m_123341_(), any.m_123343_());
      } else if (any.m_123342_() != this.sourceCtrl.m_123342_()) {
         return false;
      } else {
         return this.axis == 0 ? any.m_123343_() == this.sourceCtrl.m_123343_() : any.m_123341_() == this.sourceCtrl.m_123341_();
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
         return (x != this.sourceCtrl.m_123341_() || z != this.sourceCtrl.m_123343_()) && (x != this.destCtrl.m_123341_() || z != this.destCtrl.m_123343_())
            ? x >= this.minX - 1 && x <= this.minX + this.sizeX && z >= this.minZ - 1 && z <= this.minZ + this.sizeZ
            : true;
      } else {
         return false;
      }
   }

   public void m_8119_() {
      super.m_8119_();
      if (this.ready) {
         if (this.m_9236_().f_46443_) {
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
                  if (this.m_9236_().f_46443_) {
                     this.keepOnFloor(this.riders());
                  } else {
                     this.arrive();
                  }
               } else {
                  if (this.m_9236_().f_46443_ && !this.humStarted) {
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
                  if (!this.m_9236_().f_46443_ && this.blockedAhead(dy)) {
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
            rider.m_6034_(rider.m_20185_() + dx, rider.m_20186_(), rider.m_20189_() + dz);
         } else {
            rider.m_6478_(MoverType.SHULKER, new Vec3(dx, 0.0, dz));
         }
      }
   }

   private void carry(Entity rider, double dy) {
      if (dy * dy <= 1.0E-7) {
         rider.m_6034_(rider.m_20185_(), rider.m_20186_() + dy, rider.m_20189_());
      } else {
         rider.m_6478_(MoverType.SHULKER, new Vec3(0.0, dy, 0.0));
      }

      if (dy < 0.0) {
         rider.f_19789_ = 0.0F;
      }
   }

   private void keepOnFloor(List<Entity> riders) {
      if (!(this.floorTop <= 0.0)) {
         double bottom = this.m_20186_();
         double top = bottom + this.floorTop;

         for (Entity rider : riders) {
            if (!(rider instanceof ServerPlayer)) {
               double feet = rider.m_20186_();
               if (ElevatorMotion.standing(feet, bottom, top) && this.insideFootprint(rider, this.originX(), this.originZ())) {
                  double lifted = ElevatorMotion.liftedFeet(feet, bottom, top);
                  if (lifted > feet) {
                     rider.m_6034_(rider.m_20185_(), lifted, rider.m_20189_());
                  }

                  Vec3 motion = rider.m_20184_();
                  if (motion.f_82480_ < 0.0) {
                     rider.m_20334_(motion.f_82479_, 0.0, motion.f_82481_);
                  }

                  rider.m_6853_(true);
                  rider.f_19789_ = 0.0F;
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
         this.m_20186_() + ElevatorMotion.riderBottom(),
         oz,
         ox + this.sizeX,
         this.m_20186_() + ElevatorMotion.riderTop(this.sizeY, this.floorTop),
         oz + this.sizeZ
      );
      boolean client = this.m_9236_().f_46443_;
      return this.m_9236_().m_6249_(this, zone, entity -> canCarry(entity, client));
   }

   private static boolean canCarry(Entity entity, boolean client) {
      if (!(entity instanceof ElevatorCabinEntity)
         && !(entity instanceof HangingEntity)
         && !entity.m_20159_()
         && !entity.f_19794_
         && !entity.m_5833_()
         && entity.m_6084_()) {
         if (entity instanceof Player player && player.m_150110_().f_35935_) {
            return false;
         } else {
            return client ? ElevatorClientHooks.isLocalPlayer(entity) : true;
         }
      } else {
         return false;
      }
   }

   private double originX() {
      return this.m_20185_() - this.sizeX / 2.0;
   }

   private double originZ() {
      return this.m_20189_() - this.sizeZ / 2.0;
   }

   private double axisPos() {
      return this.axis == 0 ? this.originX() : (this.axis == 2 ? this.originZ() : this.m_20186_());
   }

   private void setAxisPos(double value) {
      if (this.axis == 0) {
         this.m_6034_(value + this.sizeX / 2.0, this.m_20186_(), this.m_20189_());
      } else if (this.axis == 2) {
         this.m_6034_(this.m_20185_(), this.m_20186_(), value + this.sizeZ / 2.0);
      } else {
         this.m_6034_(this.m_20185_(), value, this.m_20189_());
      }

      this.refreshBox();
   }

   private boolean insideFootprint(Entity rider, double ox, double oz) {
      return rider.m_20185_() >= ox && rider.m_20185_() <= ox + this.sizeX && rider.m_20189_() >= oz && rider.m_20189_() <= oz + this.sizeZ;
   }

   private void refreshBox() {
      double top = this.floorTop > 0.0 ? this.floorTop : 0.05;
      double ox = this.originX();
      double oz = this.originZ();
      this.m_20011_(new AABB(ox, this.m_20186_(), oz, ox + this.sizeX, this.m_20186_() + top, oz + this.sizeZ));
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
            if (this.m_9236_().m_151562_(layer)) {
               return true;
            } else {
               for (int z = 0; z < this.sizeZ; z++) {
                  for (int x = 0; x < this.sizeX; x++) {
                     p.m_122178_(this.minX + x, layer, this.minZ + z);
                     BlockState state = this.m_9236_().m_8055_(p);
                     if (!state.m_60812_(this.m_9236_(), p).m_83281_()) {
                        return true;
                     }
                  }
               }

               return false;
            }
         } else {
            int baseY = (int)Math.round(this.m_20186_());
            int across = this.axis == 0 ? this.sizeZ : this.sizeX;

            for (int c = 0; c < across; c++) {
               if (this.axis == 0) {
                  p.m_122178_(layer, baseY, this.minZ + c);
               } else {
                  p.m_122178_(this.minX + c, baseY, layer);
               }

               if (!this.m_9236_().m_46749_(p)) {
                  return true;
               }

               for (int y = 0; y < ElevatorLines.sweepHeight(this.axis, this.sizeY); y++) {
                  if (this.axis == 0) {
                     p.m_122178_(layer, baseY + y, this.minZ + c);
                  } else {
                     p.m_122178_(this.minX + c, baseY + y, layer);
                  }

                  BlockState state = this.m_9236_().m_8055_(p);
                  if (!state.m_60812_(this.m_9236_(), p).m_83281_()) {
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
         this.f_19804_.m_135381_(DATA_RETURNING, true);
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

   public void m_7350_(EntityDataAccessor<?> key) {
      super.m_7350_(key);
      if ((DATA_RETURNING.equals(key) || DATA_LANDED_Y.equals(key)) && this.m_9236_().f_46443_) {
         this.pollSync();
      }
   }

   public void m_6453_(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
      if (!this.ready) {
         this.m_6034_(x, y, z);
      }
   }

   private void arrive() {
      if (!this.m_9236_().f_46443_ && !this.finished) {
         this.finished = true;
         this.setAxisPos(this.targetY);
         int base = (int)Math.round(this.targetY);
         this.placeBlocks(base);
         BlockPos controller = this.returning ? this.sourceCtrl : this.destCtrl;
         if (this.m_9236_().m_46749_(controller) && this.m_9236_().m_7702_(controller) instanceof ElevatorControllerBlockEntity ctrl) {
            ctrl.setCabinHere(true);
         }

         this.m_9236_()
            .m_6263_(
               null,
               this.m_20185_(),
               Math.round(this.m_20186_()) + 1.0,
               this.m_20189_(),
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
      this.f_19804_.m_135381_(DATA_LANDED_Y, baseY);
   }

   private void tickLanded() {
      this.refreshBox();
      if (this.m_9236_().f_46443_) {
         this.keepOnFloor(this.riders());
      } else {
         this.linger--;
         if (this.linger <= 0) {
            this.m_146870_();
         }
      }
   }

   private void pollSync() {
      if (this.ready) {
         if (!this.returning && !this.landed && Boolean.TRUE.equals(this.f_19804_.m_135370_(DATA_RETURNING))) {
            this.startReturn();
         }

         Integer landedY = (Integer)this.f_19804_.m_135370_(DATA_LANDED_Y);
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
      double low = (this.axis == 1 ? Math.min(this.m_20186_(), (double)baseY) : this.m_20186_()) - 1.5;
      double high = (this.axis == 1 ? Math.max(this.m_20186_(), (double)baseY) : this.m_20186_()) + ElevatorMotion.riderTop(this.sizeY, this.floorTop);
      double x0 = this.axis == 0 ? Math.min(ox, (double)baseY) : ox;
      double z0 = this.axis == 2 ? Math.min(oz, (double)baseY) : oz;
      double x1 = (this.axis == 0 ? Math.max(ox, (double)baseY) : ox) + this.sizeX;
      double z1 = (this.axis == 2 ? Math.max(oz, (double)baseY) : oz) + this.sizeZ;
      List<Entity> riders = this.m_9236_().m_6249_(this, new AABB(x0, low, z0, x1, high, z1), entity -> canCarry(entity, true));
      this.setAxisPos(baseY);
      if (!(this.floorTop <= 0.0)) {
         double finalTop = this.m_20186_() + this.floorTop;

         for (Entity rider : riders) {
            if (this.insideFootprint(rider, ox, oz)) {
               if (this.axis != 1 && rest != 0.0) {
                  rider.m_6034_(rider.m_20185_() + (this.axis == 0 ? rest : 0.0), rider.m_20186_(), rider.m_20189_() + (this.axis == 2 ? rest : 0.0));
               }

               double feet = rider.m_20186_();
               double lifted = ElevatorMotion.landedFeet(feet, finalTop, this.axis == 1 ? rest : 0.0);
               if (lifted > feet) {
                  rider.m_6034_(rider.m_20185_(), lifted, rider.m_20189_());
                  Vec3 motion = rider.m_20184_();
                  if (motion.f_82480_ < 0.0) {
                     rider.m_20334_(motion.f_82479_, 0.0, motion.f_82481_);
                  }

                  rider.m_6853_(true);
               }

               rider.f_19789_ = 0.0F;
            }
         }
      }
   }

   private void placeBlocks(int base) {
      int ox = this.axis == 0 ? base : (int)Math.round(this.originX());
      int oy = this.axis == 1 ? base : (int)Math.round(this.m_20186_());
      int oz = this.axis == 2 ? base : (int)Math.round(this.originZ());
      this.placeBlocksAt(ox, oy, oz);
   }

   private void placeBlocksAt(int ox, int baseY, int oz) {
      Level level = this.m_9236_();
      MutableBlockPos p = new MutableBlockPos();

      for (int y = 0; y < this.sizeY; y++) {
         for (int z = 0; z < this.sizeZ; z++) {
            for (int x = 0; x < this.sizeX; x++) {
               int i = (y * this.sizeZ + z) * this.sizeX + x;
               int paletteIndex = this.cells[i];
               if (paletteIndex != 0) {
                  p.m_122178_(ox + x, baseY + y, oz + z);
                  if (!level.m_151570_(p)) {
                     BlockState old = level.m_8055_(p);
                     if (!old.m_60795_() && !(old.m_60734_() instanceof LiquidBlock)) {
                        level.m_46961_(p, true);
                     }

                     level.m_7731_(p, this.palette[paletteIndex], 18);
                     CompoundTag tag = this.blockEntities.get(i);
                     if (tag != null) {
                        BlockEntity be = level.m_7702_(p);
                        if (be != null) {
                           be.m_142466_(tag);
                           be.m_6596_();
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void notifyNear(String key) {
      if (this.m_9236_() instanceof ServerLevel serverLevel) {
         for (ServerPlayer player : serverLevel.m_6907_()) {
            if (player.m_20280_(this) < 1024.0) {
               player.m_5661_(Component.m_237115_(key), true);
            }
         }
      }
   }

   public void m_142687_(RemovalReason reason) {
      if (!this.m_9236_().f_46443_ && this.ready && !this.finished && reason.m_146965_()) {
         this.finished = true;
         this.placeBlocks((int)Math.round(this.axisPos()));
      }

      super.m_142687_(reason);
   }

   public void m_142036_() {
      if (this.m_9236_().f_46443_ && this.ready && !this.finished && !this.landed) {
         double rest = this.targetY - this.axisPos();
         if (Math.abs(rest) > 1.0E-4 && Math.abs(rest) <= 1.0) {
            this.moveBy(rest, this.riders());
         }
      }
   }

   public boolean m_5829_() {
      return this.ready && this.floorTop > 0.0;
   }

   public boolean m_6087_() {
      return false;
   }

   public boolean m_6094_() {
      return false;
   }

   public boolean m_6469_(DamageSource source, float amount) {
      return false;
   }

   public boolean m_6673_(DamageSource source) {
      return true;
   }

   protected void m_8097_() {
      this.f_19804_.m_135372_(DATA_RETURNING, false);
      this.f_19804_.m_135372_(DATA_LANDED_Y, -2147483648);
   }

   protected void m_7380_(CompoundTag tag) {
      if (this.ready) {
         tag.m_128405_("MinX", this.minX);
         tag.m_128405_("MinZ", this.minZ);
         tag.m_128405_("SizeX", this.sizeX);
         tag.m_128405_("SizeY", this.sizeY);
         tag.m_128405_("SizeZ", this.sizeZ);
         tag.m_128347_("FloorTop", this.floorTop);
         ListTag list = new ListTag();

         for (BlockState state : this.palette) {
            list.add(writeState(state));
         }

         tag.m_128365_("Palette", list);
         tag.m_128385_("Cells", this.cells);
         ListTag entities = new ListTag();

         for (Entry<Integer, CompoundTag> entry : this.blockEntities.entrySet()) {
            CompoundTag item = new CompoundTag();
            item.m_128405_("I", entry.getKey());
            item.m_128365_("T", (Tag)entry.getValue());
            entities.add(item);
         }

         tag.m_128365_("BlockEntities", entities);
         tag.m_128347_("StartY", this.startY);
         tag.m_128347_("TargetY", this.targetY);
         tag.m_128347_("HomeY", this.homeY);
         tag.m_128350_("Speed", this.speed);
         tag.m_128405_("Wait", this.wait);
         tag.m_128379_("Returning", this.returning);
         tag.m_128405_("Axis", this.axis);
         tag.m_128405_("MoveTicks", this.moveTicks);
         tag.m_128379_("Landed", this.landed);
         tag.m_128356_("Source", this.sourceCtrl.m_121878_());
         tag.m_128356_("Dest", this.destCtrl.m_121878_());
      }
   }

   protected void m_7378_(CompoundTag tag) {
      if (tag.m_128441_("Cells")) {
         this.minX = tag.m_128451_("MinX");
         this.minZ = tag.m_128451_("MinZ");
         this.sizeX = tag.m_128451_("SizeX");
         this.sizeY = tag.m_128451_("SizeY");
         this.sizeZ = tag.m_128451_("SizeZ");
         this.floorTop = tag.m_128459_("FloorTop");
         ListTag list = tag.m_128437_("Palette", 10);
         this.palette = new BlockState[Math.max(1, list.size())];
         this.palette[0] = Blocks.f_50016_.m_49966_();

         for (int i = 0; i < list.size(); i++) {
            this.palette[i] = readState(list.m_128728_(i));
         }

         this.cells = tag.m_128465_("Cells");
         this.blockEntities.clear();
         ListTag entities = tag.m_128437_("BlockEntities", 10);

         for (int i = 0; i < entities.size(); i++) {
            CompoundTag item = entities.m_128728_(i);
            this.blockEntities.put(item.m_128451_("I"), item.m_128469_("T"));
         }

         this.startY = tag.m_128459_("StartY");
         this.targetY = tag.m_128459_("TargetY");
         this.homeY = tag.m_128459_("HomeY");
         this.speed = tag.m_128457_("Speed");
         this.wait = tag.m_128451_("Wait");
         this.returning = tag.m_128471_("Returning");
         int savedAxis = tag.m_128441_("Axis") ? tag.m_128451_("Axis") : 1;
         this.axis = savedAxis >= 0 && savedAxis <= 2 ? savedAxis : 1;
         this.f_19804_.m_135381_(DATA_RETURNING, this.returning);
         this.moveTicks = tag.m_128451_("MoveTicks");
         this.resumed = false;
         if (tag.m_128471_("Landed")) {
            this.finished = true;
            this.landed = true;
            this.linger = 1;
         }

         this.sourceCtrl = BlockPos.m_122022_(tag.m_128454_("Source"));
         this.destCtrl = BlockPos.m_122022_(tag.m_128454_("Dest"));
         this.ready = this.cells.length == this.sizeX * this.sizeY * this.sizeZ && this.cells.length > 0;
         this.buildDrawList();
         if (this.ready) {
            this.refreshBox();
         }
      }
   }

   private static CompoundTag writeState(BlockState state) {
      CompoundTag tag = new CompoundTag();
      tag.m_128359_("Name", BuiltInRegistries.f_256975_.m_7981_(state.m_60734_()).toString());
      CompoundTag props = new CompoundTag();

      for (Property<?> property : state.m_61147_()) {
         props.m_128359_(property.m_61708_(), propertyValue(state, property));
      }

      tag.m_128365_("Props", props);
      return tag;
   }

   private static <T extends Comparable<T>> String propertyValue(BlockState state, Property<T> property) {
      return property.m_6940_(state.m_61143_(property));
   }

   private static BlockState readState(CompoundTag tag) {
      ResourceLocation id = ResourceLocation.m_135820_(tag.m_128461_("Name"));
      Block block = id == null ? Blocks.f_50016_ : (Block)BuiltInRegistries.f_256975_.m_7745_(id);
      BlockState state = block.m_49966_();
      CompoundTag props = tag.m_128469_("Props");

      for (String key : props.m_128431_()) {
         Property<?> property = block.m_49965_().m_61081_(key);
         if (property != null) {
            state = withProperty(state, property, props.m_128461_(key));
         }
      }

      return state;
   }

   private static <T extends Comparable<T>> BlockState withProperty(BlockState state, Property<T> property, String value) {
      Optional<T> parsed = property.m_6215_(value);
      return parsed.isPresent() ? (BlockState)state.m_61124_(property, parsed.get()) : state;
   }

   public Packet<ClientGamePacketListener> m_5654_() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void writeSpawnData(FriendlyByteBuf buf) {
      buf.writeBoolean(this.ready);
      if (this.ready) {
         buf.writeInt(this.minX);
         buf.writeInt(this.minZ);
         buf.m_130130_(this.sizeX);
         buf.m_130130_(this.sizeY);
         buf.m_130130_(this.sizeZ);
         buf.writeDouble(this.floorTop);
         buf.writeByte(this.axis);
         buf.writeDouble(this.startY);
         buf.writeDouble(this.targetY);
         buf.writeDouble(this.homeY);
         buf.writeBoolean(this.returning);
         buf.writeFloat(this.speed);
         buf.m_130130_(this.wait);
         buf.m_130130_(this.palette.length);

         for (BlockState state : this.palette) {
            buf.m_130130_(Block.m_49956_(state));
         }

         int runs = 0;

         for (int i = 0; i < this.cells.length; i++) {
            if (i == 0 || this.cells[i] != this.cells[i - 1]) {
               runs++;
            }
         }

         buf.m_130130_(runs);
         int ix = 0;

         while (ix < this.cells.length) {
            int value = this.cells[ix];
            int j = ix;

            while (j < this.cells.length && this.cells[j] == value) {
               j++;
            }

            buf.m_130130_(value);
            buf.m_130130_(j - ix);
            ix = j;
         }
      }
   }

   public void readSpawnData(FriendlyByteBuf buf) {
      if (buf.readBoolean()) {
         this.minX = buf.readInt();
         this.minZ = buf.readInt();
         this.sizeX = buf.m_130242_();
         this.sizeY = buf.m_130242_();
         this.sizeZ = buf.m_130242_();
         this.floorTop = buf.readDouble();
         int readAxis = buf.readByte();
         this.axis = readAxis >= 0 && readAxis <= 2 ? readAxis : 1;
         this.startY = buf.readDouble();
         this.targetY = buf.readDouble();
         this.homeY = buf.readDouble();
         this.returning = buf.readBoolean();
         this.speed = buf.readFloat();
         this.wait = buf.m_130242_();
         int paletteSize = buf.m_130242_();
         this.palette = new BlockState[Math.max(1, paletteSize)];
         this.palette[0] = Blocks.f_50016_.m_49966_();

         for (int i = 0; i < paletteSize; i++) {
            this.palette[i] = Block.m_49803_(buf.m_130242_());
         }

         int total = this.sizeX * this.sizeY * this.sizeZ;
         this.cells = new int[total];
         int runs = buf.m_130242_();
         int at = 0;

         for (int r = 0; r < runs; r++) {
            int value = buf.m_130242_();
            int length = buf.m_130242_();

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
            (int)Math.round(this.originX()), (int)Math.floor(this.m_20186_()), (int)Math.round(this.originZ()), this.sizeX, this.sizeY, this.sizeZ
         );
   }
}
