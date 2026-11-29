package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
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

public class SignPostBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);
   private static final VoxelShape POLE = Shapes.box(0.4375, 0.0, 0.4375, 0.5625, 1.0, 0.5625);
   private static final VoxelShape[] POLE_SHAPES = ShapeRotator.all(POLE);
   private static final VoxelShape[] SIGN_SHAPES = ShapeRotator.all(
      Shapes.or(Shapes.box(0.4375, 0.0, 0.4375, 0.5625, 0.6875, 0.5625), Shapes.box(0.0625, 0.0625, 0.4, 0.9375, 0.9375, 0.4375))
   );

   public SignPostBlock(Properties properties) {
      super(properties);
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(PART, 3));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, PART});
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      BlockPos pos = context.getClickedPos();
      Level level = context.getLevel();
      return pos.getY() + 2 < level.getMaxBuildHeight() && level.getBlockState(pos.above()).canBeReplaced(context) && level.getBlockState(pos.above(2)).canBeReplaced(context)
         ? (BlockState)((BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())).setValue(PART, 0)
         : null;
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      if ((Integer)state.getValue(PART) == 0) {
         level.setBlock(pos.above(), (BlockState)state.setValue(PART, 1), 3);
         level.setBlock(pos.above(2), (BlockState)state.setValue(PART, 2), 3);
      }
   }

   private boolean same(BlockGetter level, BlockPos pos, BlockState me, int part) {
      BlockState s = level.getBlockState(pos);
      return s.is(this) && (Integer)s.getValue(PART) == part && s.getValue(FACING) == me.getValue(FACING);
   }

   public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      int part = (Integer)state.getValue(PART);
      if (part < 3 && dir.getAxis() == Axis.Y) {
         boolean ok = switch (part) {
            case 0 -> this.same(level, pos.above(), state, 1);
            case 1 -> {
               if (this.same(level, pos.below(), state, 0) && this.same(level, pos.above(), state, 2)) {
                  yield true;
               }

               yield false;
            }
            default -> this.same(level, pos.below(), state, 1);
         };
         if (!ok) {
            return Blocks.AIR.defaultBlockState();
         }
      }

      return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
   }

   public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      int part = (Integer)state.getValue(PART);
      if (!level.isClientSide && !player.isCreative() && (part == 1 || part == 2)) {
         BlockPos base = pos.below(part);
         if (this.same(level, base, state, 0)) {
            Block.popResource(level, base, new ItemStack(this.asItem()));
         }
      }

      super.playerWillDestroy(level, pos, state, player);
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      int i = ((Direction)state.getValue(FACING)).get2DDataValue();
      return state.getValue(PART) < 2 ? POLE_SHAPES[i] : SIGN_SHAPES[i];
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }
}
