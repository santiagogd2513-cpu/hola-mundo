package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.GarageDoorBlockEntity;
import com.example.beautifuldecor.init.ModSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GarageDoorBlock extends Block implements EntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final IntegerProperty PART = IntegerProperty.create("part", 0, 8);
   public static final IntegerProperty RAISE = IntegerProperty.create("raise", 0, 12);
   public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
   public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
   public static final int MAX_RAISE = 12;
   private static final int STEP_TICKS = 2;
   private static final VoxelShape[][][] SHAPES = buildAllShapes();

   public GarageDoorBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH))
                     .setValue(PART, 0))
                  .setValue(RAISE, 0))
               .setValue(OPEN, Boolean.FALSE))
            .setValue(POWERED, Boolean.FALSE)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, PART, RAISE, OPEN, POWERED});
   }

   private static VoxelShape px(double x1, double y1, double z1, double x2, double y2, double z2) {
      return Shapes.box(x1 / 16.0, y1 / 16.0, z1 / 16.0, x2 / 16.0, y2 / 16.0, z2 / 16.0);
   }

   private static VoxelShape northShape(int part, int raise) {
      int col = part % 3;
      int row = part / 3;
      VoxelShape shape = Shapes.empty();
      double railTop = row == 2 ? 13.0 : 16.0;
      if (col == 0) {
         shape = Shapes.or(shape, px(14.0, 0.0, 4.0, 16.0, railTop, 12.0));
      } else if (col == 2) {
         shape = Shapes.or(shape, px(0.0, 0.0, 4.0, 2.0, railTop, 12.0));
      }

      if (row == 2) {
         shape = Shapes.or(shape, px(0.0, 13.0, 3.0, 16.0, 16.0, 13.0));
      }

      if (16 * row + 16 > 4 * raise) {
         double yLow = Math.max(0, 4 * raise - 16 * row);
         double xFrom = col == 2 ? 2.0 : 0.0;
         double xTo = col == 0 ? 14.0 : 16.0;
         shape = Shapes.or(shape, px(xFrom, yLow, 7.0, xTo, 16.0, 9.0));
      }

      return shape;
   }

   private static VoxelShape[][][] buildAllShapes() {
      VoxelShape[][][] all = new VoxelShape[4][9][13];

      for (int part = 0; part < 9; part++) {
         for (int raise = 0; raise <= 12; raise++) {
            VoxelShape north = northShape(part, raise);

            for (Direction facing : Plane.HORIZONTAL) {
               all[facing.get2DDataValue()][part][raise] = ShapeRotator.rotate(north, facing);
            }
         }
      }

      return all;
   }

   private static VoxelShape shapeFor(BlockState state) {
      return SHAPES[((Direction)state.getValue(FACING)).get2DDataValue()][state.getValue(PART)][state.getValue(RAISE)];
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor(state);
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor(state);
   }

   public PushReaction getPistonPushReaction(BlockState state) {
      return PushReaction.BLOCK;
   }

   public static BlockPos partPos(BlockPos origin, Direction facing, int part) {
      return origin.relative(facing.getCounterClockWise(), part % 3).above(part / 3);
   }

   public static BlockPos originOf(BlockPos pos, BlockState state) {
      int part = (Integer)state.getValue(PART);
      return pos.relative(((Direction)state.getValue(FACING)).getClockWise(), part % 3).below(part / 3);
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return state.getValue(PART) == 0 ? new GarageDoorBlockEntity(pos, state) : null;
   }

   public static int[] colorsAt(BlockGetter level, BlockPos pos, BlockState state) {
      return state.getBlock() instanceof GarageDoorBlock && level.getBlockEntity(originOf(pos, state)) instanceof GarageDoorBlockEntity door
         ? door.getColors()
         : GarageColors.defaults();
   }

   public static void applyColors(Level level, BlockPos pos, int[] colors) {
      BlockState state = level.getBlockState(pos);
      if (state.getBlock() instanceof GarageDoorBlock && level.getBlockEntity(originOf(pos, state)) instanceof GarageDoorBlockEntity door) {
         door.setColors(colors);
      }
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Direction facing = context.getHorizontalDirection().getOpposite();
      BlockPos origin = context.getClickedPos();
      Level level = context.getLevel();

      for (int part = 0; part < 9; part++) {
         BlockPos p = partPos(origin, facing, part);
         if (level.isOutsideBuildHeight(p) || !level.getBlockState(p).canBeReplaced(context)) {
            return null;
         }
      }

      return (BlockState)((BlockState)this.defaultBlockState().setValue(FACING, facing)).setValue(PART, 0);
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (!level.isClientSide) {
         Direction facing = (Direction)state.getValue(FACING);

         for (int part = 1; part < 9; part++) {
            level.setBlock(partPos(pos, facing, part), (BlockState)state.setValue(PART, part), 3);
         }

         this.updatePower(level, pos, facing);
      }
   }

   public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.isClientSide && !player.isCreative() && (Integer)state.getValue(PART) != 0) {
         BlockPos origin = originOf(pos, state);
         BlockState originState = level.getBlockState(origin);
         if (originState.is(this)) {
            Block.dropResources(originState, level, origin, null, player, player.getMainHandItem());
         }
      }

      super.playerWillDestroy(level, pos, state, player);
   }

   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
      if (!state.is(newState.getBlock())) {
         Direction facing = (Direction)state.getValue(FACING);
         BlockPos origin = originOf(pos, state);

         for (int part = 0; part < 9; part++) {
            BlockPos p = partPos(origin, facing, part);
            if (!p.equals(pos)) {
               BlockState s = level.getBlockState(p);
               if (s.is(this) && s.getValue(FACING) == facing && (Integer)s.getValue(PART) == part) {
                  level.removeBlock(p, false);
               }
            }
         }
      }

      super.onRemove(state, level, pos, newState, isMoving);
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.isClientSide) {
         this.setOpen(level, originOf(pos, state), (Direction)state.getValue(FACING), !(Boolean)state.getValue(OPEN));
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   private void setOpen(Level level, BlockPos origin, Direction facing, boolean open) {
      boolean changed = false;

      for (int part = 0; part < 9; part++) {
         BlockPos p = partPos(origin, facing, part);
         BlockState s = level.getBlockState(p);
         if (s.is(this) && (Boolean)s.getValue(OPEN) != open) {
            level.setBlock(p, (BlockState)s.setValue(OPEN, open), 2);
            changed = true;
         }
      }

      if (changed) {
         BlockPos center = partPos(origin, facing, 4);
         level.playSound(null, center, (SoundEvent)ModSounds.GARAGE_DOOR.get(), SoundSource.BLOCKS, 0.9F, open ? 1.0F : 0.92F);
         level.scheduleTick(origin, this, 2);
      }
   }

   public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
      if (!level.isClientSide) {
         this.updatePower(level, originOf(pos, state), (Direction)state.getValue(FACING));
      }
   }

   private void updatePower(Level level, BlockPos origin, Direction facing) {
      BlockState originState = level.getBlockState(origin);
      if (originState.is(this)) {
         boolean powered = false;

         for (int part = 0; part < 9 && !powered; part++) {
            powered = level.hasNeighborSignal(partPos(origin, facing, part));
         }

         if (powered != (Boolean)originState.getValue(POWERED)) {
            for (int part = 0; part < 9; part++) {
               BlockPos p = partPos(origin, facing, part);
               BlockState s = level.getBlockState(p);
               if (s.is(this)) {
                  level.setBlock(p, (BlockState)s.setValue(POWERED, powered), 2);
               }
            }

            if (powered != (Boolean)originState.getValue(OPEN)) {
               this.setOpen(level, origin, facing, powered);
            }
         }
      }
   }

   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      if ((Integer)state.getValue(PART) == 0) {
         Direction facing = (Direction)state.getValue(FACING);
         boolean open = (Boolean)state.getValue(OPEN);
         int raise = (Integer)state.getValue(RAISE);
         int next = open ? Math.min(12, raise + 1) : Math.max(0, raise - 1);
         if (next != raise) {
            if (!open && personUnder(level, pos, facing, next, raise)) {
               level.scheduleTick(pos, this, 4);
            } else {
               for (int part = 0; part < 9; part++) {
                  BlockPos p = partPos(pos, facing, part);
                  BlockState s = level.getBlockState(p);
                  if (s.is(this)) {
                     level.setBlock(p, (BlockState)s.setValue(RAISE, next), 2);
                  }
               }

               if (next != (open ? 12 : 0)) {
                  level.scheduleTick(pos, this, 2);
               } else if (!open) {
                  level.playSound(null, partPos(pos, facing, 4), SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 0.7F);
               }
            }
         }
      }
   }

   private static boolean personUnder(Level level, BlockPos origin, Direction facing, int nextRaise, int raise) {
      BlockPos last = partPos(origin, facing, 2);
      double minX = Math.min(origin.getX(), last.getX());
      double maxX = Math.max(origin.getX(), last.getX()) + 1.0;
      double minZ = Math.min(origin.getZ(), last.getZ());
      double maxZ = Math.max(origin.getZ(), last.getZ()) + 1.0;
      double y0 = origin.getY() + 0.25 * nextRaise;
      double y1 = origin.getY() + 0.25 * raise;
      if (facing.getAxis() == Axis.Z) {
         minZ = origin.getZ() + 0.4375;
         maxZ = origin.getZ() + 0.5625;
      } else {
         minX = origin.getX() + 0.4375;
         maxX = origin.getX() + 0.5625;
      }

      AABB band = new AABB(minX, y0, minZ, maxX, y1, maxZ);
      List<Entity> inside = level.getEntitiesOfClass(Entity.class, band, e -> !e.isSpectator() && (e instanceof LivingEntity || e.canBeCollidedWith()));
      return !inside.isEmpty();
   }
}
