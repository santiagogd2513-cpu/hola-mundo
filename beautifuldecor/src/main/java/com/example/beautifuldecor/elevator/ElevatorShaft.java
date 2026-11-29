package com.example.beautifuldecor.elevator;

import com.example.beautifuldecor.block.ElevatorControllerBlock;
import com.example.beautifuldecor.block.entity.ElevatorControllerBlockEntity;
import com.example.beautifuldecor.entity.ElevatorCabinEntity;
import com.example.beautifuldecor.init.ModBlocks;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class ElevatorShaft {
   public static final int DEPARTURE_WAIT = 24;
   private static final int CABIN_SEARCH = 268;
   private static final int MAX_NETWORK = 256;

   private ElevatorShaft() {
   }

   public static List<BlockPos> column(Level level, BlockPos any) {
      List<BlockPos> result = new ArrayList<>();
      MutableBlockPos p = new MutableBlockPos(any.getX(), 0, any.getZ());

      for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
         p.setY(y);
         if (level.getBlockState(p).is((Block)ModBlocks.ELEVATOR_CONTROLLER.get())) {
            result.add(p.immutable());
         }
      }

      return result;
   }

   public static String defaultName(int index) {
      return "Piso " + (index + 1);
   }

   public static List<ElevatorShaft.Floor> floors(Level level, BlockPos any) {
      List<ElevatorShaft.Floor> floors = new ArrayList<>();
      List<BlockPos> column = column(level, any);

      for (int i = 0; i < column.size(); i++) {
         BlockPos pos = column.get(i);
         if (level.getBlockEntity(pos) instanceof ElevatorControllerBlockEntity be) {
            String name = be.getFloorName().isEmpty() ? defaultName(i) : be.getFloorName();
            floors.add(new ElevatorShaft.Floor(pos, name, be.isCabinHere()));
         }
      }

      return floors;
   }

   public static List<BlockPos> row(Level level, BlockPos any, int axis) {
      List<BlockPos> result = new ArrayList<>();
      MutableBlockPos p = new MutableBlockPos();
      int center = axis == 0 ? any.getX() : any.getZ();

      for (int c = center - 128; c <= center + 128; c++) {
         if (axis == 0) {
            p.set(c, any.getY(), any.getZ());
         } else {
            p.set(any.getX(), any.getY(), c);
         }

         if (level.isLoaded(p) && level.getBlockState(p).is((Block)ModBlocks.ELEVATOR_CONTROLLER.get())) {
            result.add(p.immutable());
         }
      }

      return result;
   }

   public static List<BlockPos> line(Level level, BlockPos any, int axis) {
      return axis == 1 ? column(level, any) : row(level, any, axis);
   }

   public static int lineAxis(BlockPos a, BlockPos b) {
      return ElevatorLines.lineAxis(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ());
   }

   public static boolean sameCabin(ElevatorControllerBlockEntity a, ElevatorControllerBlockEntity b) {
      return a.getFacing() == b.getFacing()
         && a.getWidth() == b.getWidth()
         && a.getDepth() == b.getDepth()
         && a.getHeight() == b.getHeight()
         && a.getOffsetX() == b.getOffsetX()
         && a.getOffsetY() == b.getOffsetY()
         && a.getOffsetZ() == b.getOffsetZ();
   }

   public static boolean linked(Level level, BlockPos a, BlockPos b) {
      int axis = lineAxis(a, b);
      if ((axis == 0 || axis == 2) && ElevatorLines.inRange(axis, a.getX(), a.getZ(), b.getX(), b.getZ())) {
         ElevatorControllerBlockEntity ca = controller(level, a);
         ElevatorControllerBlockEntity cb = controller(level, b);
         if (ca != null && cb != null && sameCabin(ca, cb)) {
            List<ElevatorZone> parked = new ArrayList<>();

            for (BlockPos stop : row(level, a, axis)) {
               ElevatorControllerBlockEntity be = controller(level, stop);
               if (be != null && be.isCabinHere()) {
                  parked.add(be.zone());
               }
            }

            return sweepIsClear(level, ca.zone(), cb.zone(), parked, ElevatorLines.sweepHeight(axis, ca.zone().sizeY()));
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static List<ElevatorShaft.Stop> stops(Level level, BlockPos own) {
      List<ElevatorShaft.Stop> stops = new ArrayList<>();
      List<BlockPos> column = column(level, own);

      for (int i = column.size() - 1; i >= 0; i--) {
         BlockPos pos = column.get(i);
         ElevatorControllerBlockEntity be = controller(level, pos);
         if (be != null) {
            stops.add(new ElevatorShaft.Stop(pos, be.getFloorName().isEmpty() ? defaultName(i) : be.getFloorName(), be.isCabinHere(), 1));
         }
      }

      for (int axis : new int[]{0, 2}) {
         List<BlockPos> row = row(level, own, axis);

         for (int ix = 0; ix < row.size(); ix++) {
            BlockPos pos = row.get(ix);
            if (!pos.equals(own) && linked(level, own, pos)) {
               ElevatorControllerBlockEntity be = controller(level, pos);
               if (be != null) {
                  stops.add(new ElevatorShaft.Stop(pos, be.getFloorName().isEmpty() ? "Parada " + (ix + 1) : be.getFloorName(), be.isCabinHere(), axis));
               }
            }
         }
      }

      return stops;
   }

   public static Set<BlockPos> network(Level level, BlockPos start) {
      Set<BlockPos> seen = new LinkedHashSet<>();
      Deque<BlockPos> queue = new ArrayDeque<>();
      seen.add(start);
      queue.add(start);

      while (!queue.isEmpty() && seen.size() < 256) {
         BlockPos node = queue.poll();
         List<BlockPos> next = new ArrayList<>(column(level, node));

         for (int axis : new int[]{0, 2}) {
            for (BlockPos other : row(level, node, axis)) {
               if (!seen.contains(other) && linked(level, node, other)) {
                  next.add(other);
               }
            }
         }

         for (BlockPos otherx : next) {
            if (seen.size() >= 256) {
               break;
            }

            if (seen.add(otherx)) {
               queue.add(otherx);
            }
         }
      }

      return seen;
   }

   @Nullable
   public static ElevatorControllerBlockEntity controller(Level level, BlockPos pos) {
      if (!level.isLoaded(pos)) {
         return null;
      } else {
         return level.getBlockEntity(pos) instanceof ElevatorControllerBlockEntity be ? be : null;
      }
   }

   @Nullable
   public static ElevatorCabinEntity travellingCabin(Level level, BlockPos any) {
      AABB box = new AABB(
         any.getX() - 268, level.getMinBuildHeight(), any.getZ() - 268, any.getX() + 268 + 1, level.getMaxBuildHeight(), any.getZ() + 268 + 1
      );
      List<ElevatorCabinEntity> found = level.getEntitiesOfClass(ElevatorCabinEntity.class, box, cabin -> cabin.matchesStop(any));
      return found.isEmpty() ? null : found.get(0);
   }

   private static boolean cabinHeadingNear(Level level, BlockPos any) {
      AABB box = new AABB(
         any.getX() - 268, level.getMinBuildHeight(), any.getZ() - 268, any.getX() + 268 + 1, level.getMaxBuildHeight(), any.getZ() + 268 + 1
      );
      return !level.getEntitiesOfClass(
            ElevatorCabinEntity.class,
            box,
            cabin -> cabin.isTravelling()
               && (cabin.matchesStop(any) || lineAxis(cabin.getSourceController(), any) != -1 || lineAxis(cabin.getDestController(), any) != -1)
         )
         .isEmpty();
   }

   public static void applySettings(
      ServerLevel level,
      BlockPos pos,
      Direction facing,
      int width,
      int depth,
      int height,
      int offX,
      int offY,
      int offZ,
      float speed,
      String name,
      @Nullable ServerPlayer who
   ) {
      ElevatorControllerBlockEntity self = controller(level, pos);
      if (self != null) {
         if (travellingCabin(level, pos) != null) {
            tell(who, "message.beautifuldecor.elevator.busy_settings");
         } else {
            self.setFloorName(name);
            Set<BlockPos> group = network(level, pos);

            for (BlockPos other : group) {
               ElevatorControllerBlockEntity be = controller(level, other);
               if (be != null) {
                  be.setShape(width, depth, height, speed);
                  be.setOffset(offX, offY, offZ);
               }
            }

            if (facing.getAxis().isHorizontal()) {
               for (BlockPos otherx : group) {
                  BlockState state = level.getBlockState(otherx);
                  if (state.getValue(ElevatorControllerBlock.FACING) != facing) {
                     level.setBlock(otherx, (BlockState)state.setValue(ElevatorControllerBlock.FACING, facing), 3);
                  }
               }
            }

            tell(who, "message.beautifuldecor.elevator.saved");
         }
      }
   }

   public static void joinColumn(ServerLevel level, BlockPos newPos) {
      ElevatorControllerBlockEntity self = controller(level, newPos);
      if (self != null) {
         BlockPos nearest = null;

         for (BlockPos other : column(level, newPos)) {
            if (!other.equals(newPos)
               && (nearest == null || Math.abs(other.getY() - newPos.getY()) < Math.abs(nearest.getY() - newPos.getY()))) {
               nearest = other;
            }
         }

         if (nearest == null) {
            for (int axis : new int[]{0, 2}) {
               for (BlockPos otherx : row(level, newPos, axis)) {
                  if (!otherx.equals(newPos) && (nearest == null || newPos.distManhattan(otherx) < newPos.distManhattan(nearest))) {
                     nearest = otherx;
                  }
               }
            }

            if (nearest == null) {
               self.setCabinHereSilently(true);
               return;
            }
         }

         ElevatorControllerBlockEntity ref = controller(level, nearest);
         if (ref != null) {
            self.copyShapeFrom(ref);
            BlockState state = level.getBlockState(newPos);
            Direction facing = (Direction)level.getBlockState(nearest).getValue(ElevatorControllerBlock.FACING);
            if (state.getValue(ElevatorControllerBlock.FACING) != facing) {
               level.setBlock(newPos, (BlockState)state.setValue(ElevatorControllerBlock.FACING, facing), 3);
            }
         }
      }
   }

   public static void requestTrip(ServerLevel level, BlockPos targetPos, @Nullable ServerPlayer who) {
      requestTrip(level, targetPos, null, who);
   }

   public static void requestTrip(ServerLevel level, BlockPos targetPos, @Nullable BlockPos callerPos, @Nullable ServerPlayer who) {
      ElevatorControllerBlockEntity target = controller(level, targetPos);
      if (target == null) {
         tell(who, "message.beautifuldecor.elevator.missing");
      } else if (travellingCabin(level, targetPos) == null && (callerPos == null || travellingCabin(level, callerPos) == null)) {
         int shared = callerPos == null ? 1 : lineAxis(callerPos, targetPos);
         if (shared == -1) {
            shared = 1;
         }

         BlockPos sourcePos = nearestCabin(level, targetPos, target, line(level, targetPos, shared));
         if (sourcePos == null) {
            sourcePos = cabinByBlocks(level, target, line(level, targetPos, shared), shared);
         }

         if (sourcePos == null) {
            for (int axis : new int[]{1, 0, 2}) {
               if (axis != shared) {
                  sourcePos = nearestCabin(level, targetPos, target, line(level, targetPos, axis));
                  if (sourcePos != null) {
                     break;
                  }
               }
            }
         }

         if (sourcePos == null) {
            if (cabinHeadingNear(level, targetPos)) {
               tell(who, "message.beautifuldecor.elevator.busy");
               return;
            }

            if (networkHasCabin(level, targetPos)) {
               tell(who, "message.beautifuldecor.elevator.not_straight");
               return;
            }

            sourcePos = targetPos;
            target.setCabinHereSilently(true);
         }

         if (sourcePos.equals(targetPos)) {
            tell(who, "message.beautifuldecor.elevator.here");
         } else {
            ElevatorControllerBlockEntity source = controller(level, sourcePos);
            if (source == null) {
               tell(who, "message.beautifuldecor.elevator.missing");
            } else {
               int axisx = lineAxis(sourcePos, targetPos);
               if (axisx == -1) {
                  tell(who, "message.beautifuldecor.elevator.missing");
               } else if (axisx != 1 && !sameCabin(source, target)) {
                  tell(who, "message.beautifuldecor.elevator.mismatch");
               } else {
                  ElevatorZone from = source.zone();
                  ElevatorZone to = from.shifted(
                     targetPos.getX() - sourcePos.getX(),
                     targetPos.getY() - sourcePos.getY(),
                     targetPos.getZ() - sourcePos.getZ()
                  );
                  if (to.minY() >= level.getMinBuildHeight() && to.maxY() < level.getMaxBuildHeight()) {
                     for (int cx = Math.min(from.minX(), to.minX()) >> 4; cx <= Math.max(from.maxX(), to.maxX()) >> 4; cx++) {
                        for (int cz = Math.min(from.minZ(), to.minZ()) >> 4; cz <= Math.max(from.maxZ(), to.maxZ()) >> 4; cz++) {
                           if (!level.hasChunk(cx, cz)) {
                              tell(who, "message.beautifuldecor.elevator.unloaded");
                              return;
                           }
                        }
                     }

                     if (!pathIsClear(level, from, to, axisx)) {
                        tell(who, axisx == 1 ? "message.beautifuldecor.elevator.blocked" : "message.beautifuldecor.elevator.blocked_side");
                     } else {
                        source.setCabinHere(false);
                        ElevatorCabinEntity cabin = ElevatorCabinEntity.capture(
                           level, from, axisx, to.minAlong(axisx), source.getSpeed(), sourcePos, targetPos, 24
                        );
                        level.addFreshEntity(cabin);
                     }
                  } else {
                     tell(who, "message.beautifuldecor.elevator.out_of_world");
                  }
               }
            }
         }
      } else {
         tell(who, "message.beautifuldecor.elevator.busy");
      }
   }

   private static boolean networkHasCabin(Level level, BlockPos any) {
      for (BlockPos pos : network(level, any)) {
         ElevatorControllerBlockEntity be = controller(level, pos);
         if (be != null && be.isCabinHere()) {
            return true;
         }
      }

      return false;
   }

   @Nullable
   private static BlockPos nearestCabin(Level level, BlockPos targetPos, ElevatorControllerBlockEntity target, List<BlockPos> line) {
      BlockPos best = null;

      for (BlockPos pos : line) {
         ElevatorControllerBlockEntity be = controller(level, pos);
         if (be != null && be.isCabinHere()) {
            int axis = lineAxis(pos, targetPos);
            if (axis != -1
               && (axis == 1 || pos.equals(targetPos) || sameCabin(be, target))
               && (best == null || pos.distManhattan(targetPos) < best.distManhattan(targetPos))) {
               best = pos;
            }
         }
      }

      return best;
   }

   @Nullable
   private static BlockPos cabinByBlocks(Level level, ElevatorControllerBlockEntity target, List<BlockPos> line, int axis) {
      int best = 0;
      BlockPos found = null;

      for (BlockPos pos : line) {
         ElevatorControllerBlockEntity be = controller(level, pos);
         if (be != null && (axis == 1 || sameCabin(be, target))) {
            int count = countMovable(level, be.zone(), 8);
            if (count > best) {
               best = count;
               found = pos;
            }
         }
      }

      if (found != null) {
         ElevatorControllerBlockEntity be = controller(level, found);
         if (be != null) {
            be.setCabinHereSilently(true);
         }
      }

      return found;
   }

   private static boolean pathIsClear(ServerLevel level, ElevatorZone from, ElevatorZone to, int axis) {
      return sweepIsClear(level, from, to, List.of(from), ElevatorLines.sweepHeight(axis, from.sizeY()));
   }

   private static boolean sweepIsClear(Level level, ElevatorZone a, ElevatorZone b, List<ElevatorZone> skip, int height) {
      int xMin = Math.min(a.minX(), b.minX());
      int xMax = Math.max(a.maxX(), b.maxX());
      int yMin = Math.min(a.minY(), b.minY());
      int yMax = Math.max(a.minY(), b.minY()) + Math.max(1, height) - 1;
      int zMin = Math.min(a.minZ(), b.minZ());
      int zMax = Math.max(a.maxZ(), b.maxZ());
      MutableBlockPos p = new MutableBlockPos();

      for (int z = zMin; z <= zMax; z++) {
         for (int x = xMin; x <= xMax; x++) {
            p.set(x, yMin, z);
            if (!level.isLoaded(p)) {
               return false;
            }

            for (int y = yMin; y <= yMax; y++) {
               if (!inAny(skip, x, y, z)) {
                  p.set(x, y, z);
                  BlockState state = level.getBlockState(p);
                  if (!state.getCollisionShape(level, p).isEmpty()) {
                     return false;
                  }
               }
            }
         }
      }

      return true;
   }

   private static boolean inAny(List<ElevatorZone> zones, int x, int y, int z) {
      for (ElevatorZone zone : zones) {
         if (zone.contains(x, y, z)) {
            return true;
         }
      }

      return false;
   }

   private static int countMovable(Level level, ElevatorZone zone, int cap) {
      int count = 0;
      MutableBlockPos p = new MutableBlockPos();

      for (int y = zone.minY(); y <= zone.maxY() && count < cap; y++) {
         for (int z = zone.minZ(); z <= zone.maxZ() && count < cap; z++) {
            for (int x = zone.minX(); x <= zone.maxX() && count < cap; x++) {
               p.set(x, y, z);
               if (ElevatorCabinEntity.isMovable(level.getBlockState(p))) {
                  count++;
               }
            }
         }
      }

      return count;
   }

   private static void tell(@Nullable ServerPlayer player, String key) {
      if (player != null) {
         player.displayClientMessage(Component.translatable(key), true);
      }
   }

   public record Floor(BlockPos pos, String name, boolean cabinHere) {
   }

   public record Stop(BlockPos pos, String name, boolean cabinHere, int axis) {
   }
}
