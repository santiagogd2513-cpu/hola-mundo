package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TallLampBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final IntegerProperty PART = IntegerProperty.create("part", 0, 8);
   public static final BooleanProperty LIT = BlockStateProperties.LIT;
   private static final VoxelShape[] POLE = ShapeRotator.all(Shapes.box(0.40625, 0.0, 0.40625, 0.59375, 1.0, 0.59375));
   private static final VoxelShape[] TOP = ShapeRotator.all(
      Shapes.or(Shapes.box(0.40625, 0.0, 0.40625, 0.59375, 0.9375, 0.59375), Shapes.box(0.4375, 0.84375, 0.0, 0.5625, 0.9375, 0.59375))
   );
   private static final VoxelShape[] ARM = ShapeRotator.all(Shapes.box(0.4375, 0.84375, 0.0, 0.5625, 0.9375, 1.0));
   private static final VoxelShape[] HEAD = ShapeRotator.all(
      Shapes.or(Shapes.box(0.4375, 0.84375, 0.3125, 0.5625, 0.9375, 1.0), Shapes.box(0.3125, 0.71875, 0.125, 0.6875, 0.875, 0.75))
   );
   private final boolean dbl;

   public TallLampBlock(Properties properties, boolean dbl) {
      super(properties);
      this.dbl = dbl;
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(PART, 0))
            .setValue(LIT, false)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, PART, LIT});
   }

   private static BlockPos topOf(BlockPos base) {
      return base.above(4);
   }

   private BlockPos[] cells(BlockPos base, Direction f) {
      BlockPos top = topOf(base);
      BlockPos[] c = new BlockPos[this.dbl ? 9 : 7];

      for (int i = 0; i < 5; i++) {
         c[i] = base.above(i);
      }

      c[5] = top.relative(f);
      c[6] = top.relative(f, 2);
      if (this.dbl) {
         c[7] = top.relative(f.getOpposite());
         c[8] = top.relative(f.getOpposite(), 2);
      }

      return c;
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      BlockPos pos = context.getClickedPos();
      Level level = context.getLevel();
      Direction f = context.getHorizontalDirection();
      if (pos.getY() + 5 >= level.getMaxBuildHeight()) {
         return null;
      } else {
         BlockPos[] c = this.cells(pos, f);

         for (int i = 1; i < c.length; i++) {
            if (!level.getBlockState(c[i]).canBeReplaced(context)) {
               return null;
            }
         }

         return (BlockState)((BlockState)this.defaultBlockState().setValue(FACING, f)).setValue(PART, 0);
      }
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      if ((Integer)state.getValue(PART) == 0) {
         Direction f = (Direction)state.getValue(FACING);
         BlockPos[] c = this.cells(pos, f);

         for (int i = 1; i < c.length; i++) {
            Direction face = i >= 7 ? f.getOpposite() : f;
            level.setBlock(c[i], (BlockState)((BlockState)state.setValue(PART, i)).setValue(FACING, face), 3);
         }

         for (int i : this.dbl ? new int[]{6, 8} : new int[]{6}) {
            level.scheduleTick(c[i], this, 20);
         }
      }
   }

   private static BlockPos baseOf(BlockPos pos, BlockState s) {
      int p = (Integer)s.getValue(PART);
      Direction f = (Direction)s.getValue(FACING);
      if (p <= 4) {
         return pos.below(p);
      } else {
         int k = p <= 6 ? p - 4 : p - 6;
         return pos.relative(f.getOpposite(), k).below(4);
      }
   }

   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.is(newState.getBlock()) && !level.isClientSide) {
         BlockPos base = baseOf(pos, state);
         Direction baseFacing = state.getValue(PART) >= 7 ? ((Direction)state.getValue(FACING)).getOpposite() : (Direction)state.getValue(FACING);
         BlockPos[] c = this.cells(base, baseFacing);
         if ((Integer)state.getValue(PART) != 0 && level.getBlockState(base).is(this)) {
            level.destroyBlock(base, true);
         }

         for (BlockPos p : c) {
            if (!p.equals(pos) && level.getBlockState(p).is(this)) {
               level.removeBlock(p, false);
            }
         }
      }

      super.onRemove(state, level, pos, newState, moving);
   }

   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      int part = (Integer)state.getValue(PART);
      if (part == 6 || part == 8) {
         boolean night = !level.isDay();
         if ((Boolean)state.getValue(LIT) != night) {
            level.setBlock(pos, (BlockState)state.setValue(LIT, night), 3);
         }

         level.scheduleTick(pos, this, 40);
      }
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
      int part = (Integer)state.getValue(PART);
      if (!level.isClientSide && (part == 6 || part == 8) && !old.is(this)) {
         level.scheduleTick(pos, this, 20);
      }
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      int i = ((Direction)state.getValue(FACING)).get2DDataValue();

      return switch (state.getValue(PART)) {
         case 4 -> this.dbl ? Shapes.or(TOP[i], TOP[((Direction)state.getValue(FACING)).getOpposite().get2DDataValue()]) : TOP[i];
         case 5, 7 -> ARM[i];
         case 6, 8 -> HEAD[i];
         default -> POLE[i];
      };
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }
}
