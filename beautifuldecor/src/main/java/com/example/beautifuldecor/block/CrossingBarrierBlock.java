package com.example.beautifuldecor.block;

import com.example.beautifuldecor.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CrossingBarrierBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
   public static final IntegerProperty ARM = IntegerProperty.create("arm", 0, 3);
   public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 2);
   private static final Direction[] DIRS = new Direction[]{Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};
   private static final VoxelShape[][][] COLLISION = new VoxelShape[4][4][3];
   private static final VoxelShape[] TOWER = new VoxelShape[4];
   private static final VoxelShape[][][] OUTLINE = new VoxelShape[4][4][3];

   public CrossingBarrierBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.EAST)).setValue(PART, 0))
               .setValue(ARM, 0))
            .setValue(LEVEL, 0)
      );
   }

   private static VoxelShape rot(Direction f, double x1, double y1, double z1, double x2, double y2, double z2) {
      int n = f == Direction.SOUTH ? 1 : (f == Direction.WEST ? 2 : (f == Direction.NORTH ? 3 : 0));
      double a1 = x1;
      double b1 = z1;
      double a2 = x2;
      double b2 = z2;

      for (int i = 0; i < n; i++) {
         double na1 = 16.0 - b2;
         double na2 = 16.0 - b1;
         double nb1 = a1;
         double nb2 = a2;
         a1 = na1;
         a2 = na2;
         b1 = nb1;
         b2 = nb2;
      }

      return Shapes.box(a1 / 16.0, y1 / 16.0, b1 / 16.0, a2 / 16.0, y2 / 16.0, b2 / 16.0);
   }

   private static int dirIndex(Direction f) {
      return f == Direction.SOUTH ? 1 : (f == Direction.WEST ? 2 : (f == Direction.NORTH ? 3 : 0));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, PART, ARM, LEVEL});
   }

   public BlockState rotate(BlockState state, Rotation rot) {
      return (BlockState)state.setValue(FACING, rot.rotate((Direction)state.getValue(FACING)));
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      if ((Integer)state.getValue(LEVEL) > 0) {
         return state.getValue(ARM) == 0 ? TOWER[dirIndex((Direction)state.getValue(FACING))] : Shapes.empty();
      } else {
         return OUTLINE[dirIndex((Direction)state.getValue(FACING))][state.getValue(ARM)][state.getValue(PART)];
      }
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      if ((Integer)state.getValue(LEVEL) > 0) {
         return state.getValue(ARM) == 0 ? TOWER[dirIndex((Direction)state.getValue(FACING))] : Shapes.empty();
      } else {
         return COLLISION[dirIndex((Direction)state.getValue(FACING))][state.getValue(ARM)][state.getValue(PART)];
      }
   }

   public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.isClientSide && !player.isCreative()) {
         Block.popResource(level, pos, new ItemStack((ItemLike)ModItems.CROSSING_BARRIER.get()));
      }

      super.playerWillDestroy(level, pos, state, player);
   }

   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.is(newState.getBlock()) && !level.isClientSide) {
         Direction f = (Direction)state.getValue(FACING);
         BlockPos base = pos.below((Integer)state.getValue(LEVEL)).relative(f.getOpposite(), (Integer)state.getValue(PART));

         for (int i = 0; i < 5; i++) {
            BlockPos p = i < 3 ? base.relative(f, i) : base.above(i - 2);
            if (!p.equals(pos)) {
               BlockState other = level.getBlockState(p);
               if (other.getBlock() == this
                  && other.getValue(FACING) == f
                  && (Integer)other.getValue(PART) == (i < 3 ? i : 0)
                  && (Integer)other.getValue(LEVEL) == (i < 3 ? 0 : i - 2)) {
                  level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
               }
            }
         }
      }

      super.onRemove(state, level, pos, newState, moving);
   }

   static {
      for (int d = 0; d < 4; d++) {
         for (int arm = 0; arm < 4; arm++) {
            for (int part = 0; part < 3; part++) {
               Direction f = DIRS[d];
               VoxelShape small = rot(f, 6.0, 6.0, 6.0, 10.0, 10.0, 10.0);
               VoxelShape coll;
               VoxelShape out;
               if (arm >= 2) {
                  coll = rot(f, 0.0, 0.0, 6.0, 16.0, 16.0, 10.0);
                  out = coll;
               } else if (arm == 1 && part == 0) {
                  coll = rot(f, 0.0, 0.0, 6.0, 8.0, 16.0, 10.0);
                  out = coll;
               } else if (arm == 0 && part == 0) {
                  coll = rot(f, 0.0, 0.0, 6.0, 4.0, 16.0, 10.0);
                  out = coll;
               } else {
                  coll = Shapes.empty();
                  out = small;
               }

               COLLISION[d][arm][part] = coll;
               TOWER[d] = rot(f, 0.0, 0.0, 6.0, 4.0, 16.0, 10.0);
               OUTLINE[d][arm][part] = out;
            }
         }
      }
   }
}
