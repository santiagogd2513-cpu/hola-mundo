package com.example.beautifuldecor.block;

import com.example.beautifuldecor.entity.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SofaBlock extends Block {
   public static final BooleanProperty LEFT_CONNECTED = BooleanProperty.create("left_connected");
   public static final BooleanProperty RIGHT_CONNECTED = BooleanProperty.create("right_connected");
   public static final EnumProperty<SofaBlock.Corner> CORNER = EnumProperty.create("corner", SofaBlock.Corner.class);
   private static final VoxelShape SHAPE = Shapes.box(0.0, 0.0, 0.0, 1.0, 0.75, 1.0);

   public SofaBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(ModBlock.FACING, Direction.NORTH))
                  .setValue(LEFT_CONNECTED, false))
               .setValue(RIGHT_CONNECTED, false))
            .setValue(CORNER, SofaBlock.Corner.NONE)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{ModBlock.FACING, LEFT_CONNECTED, RIGHT_CONNECTED, CORNER});
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      BlockState state = (BlockState)this.defaultBlockState().setValue(ModBlock.FACING, context.getHorizontalDirection().getOpposite());
      return this.updateConnections(state, context.getLevel(), context.getClickedPos());
   }

   public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return this.updateConnections(state, level, pos);
   }

   private BlockState updateConnections(BlockState state, BlockGetter level, BlockPos pos) {
      Direction facing = (Direction)state.getValue(ModBlock.FACING);
      Direction leftDir = facing.getCounterClockWise();
      Direction rightDir = facing.getClockWise();
      SofaBlock.Corner corner = SofaBlock.Corner.NONE;
      Direction frontFacing = this.matchingFacing(level.getBlockState(pos.relative(facing)));
      if (frontFacing == leftDir) {
         corner = SofaBlock.Corner.RIGHT;
      } else if (frontFacing == rightDir) {
         corner = SofaBlock.Corner.LEFT;
      }

      boolean left = this.isStraightNeighbor(level.getBlockState(pos.relative(leftDir)), facing)
         || this.isElbowNeighbor(level.getBlockState(pos.relative(leftDir)), leftDir);
      boolean right = this.isStraightNeighbor(level.getBlockState(pos.relative(rightDir)), facing)
         || this.isElbowNeighbor(level.getBlockState(pos.relative(rightDir)), rightDir);
      if (corner == SofaBlock.Corner.LEFT) {
         left = false;
      } else if (corner == SofaBlock.Corner.RIGHT) {
         right = false;
      }

      return (BlockState)((BlockState)((BlockState)state.setValue(LEFT_CONNECTED, left)).setValue(RIGHT_CONNECTED, right)).setValue(CORNER, corner);
   }

   private Direction matchingFacing(BlockState neighbor) {
      return neighbor.getBlock() == this && neighbor.hasProperty(ModBlock.FACING) ? (Direction)neighbor.getValue(ModBlock.FACING) : null;
   }

   private boolean isStraightNeighbor(BlockState neighbor, Direction facing) {
      return this.matchingFacing(neighbor) == facing;
   }

   private boolean isElbowNeighbor(BlockState neighbor, Direction sideDir) {
      return this.matchingFacing(neighbor) == sideDir.getOpposite();
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (hand == InteractionHand.MAIN_HAND && !player.isShiftKeyDown()) {
         if (!level.isClientSide) {
            SeatEntity seat = new SeatEntity(level, pos, 0.4);
            level.addFreshEntity(seat);
            player.startRiding(seat);
         }

         return InteractionResult.sidedSuccess(level.isClientSide);
      } else {
         return InteractionResult.PASS;
      }
   }

   public static enum Corner implements StringRepresentable {
      NONE("none"),
      LEFT("left"),
      RIGHT("right");

      private final String name;

      private Corner(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }

      @Override
      public String toString() {
         return this.name;
      }
   }
}
