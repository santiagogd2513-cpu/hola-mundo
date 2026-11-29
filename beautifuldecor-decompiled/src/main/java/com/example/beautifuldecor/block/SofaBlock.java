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
   public static final BooleanProperty LEFT_CONNECTED = BooleanProperty.m_61465_("left_connected");
   public static final BooleanProperty RIGHT_CONNECTED = BooleanProperty.m_61465_("right_connected");
   public static final EnumProperty<SofaBlock.Corner> CORNER = EnumProperty.m_61587_("corner", SofaBlock.Corner.class);
   private static final VoxelShape SHAPE = Shapes.m_83048_(0.0, 0.0, 0.0, 1.0, 0.75, 1.0);

   public SofaBlock(Properties properties) {
      super(properties);
      this.m_49959_(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(ModBlock.FACING, Direction.NORTH))
                  .m_61124_(LEFT_CONNECTED, false))
               .m_61124_(RIGHT_CONNECTED, false))
            .m_61124_(CORNER, SofaBlock.Corner.NONE)
      );
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{ModBlock.FACING, LEFT_CONNECTED, RIGHT_CONNECTED, CORNER});
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      BlockState state = (BlockState)this.m_49966_().m_61124_(ModBlock.FACING, context.m_8125_().m_122424_());
      return this.updateConnections(state, context.m_43725_(), context.m_8083_());
   }

   public BlockState m_7417_(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return this.updateConnections(state, level, pos);
   }

   private BlockState updateConnections(BlockState state, BlockGetter level, BlockPos pos) {
      Direction facing = (Direction)state.m_61143_(ModBlock.FACING);
      Direction leftDir = facing.m_122428_();
      Direction rightDir = facing.m_122427_();
      SofaBlock.Corner corner = SofaBlock.Corner.NONE;
      Direction frontFacing = this.matchingFacing(level.m_8055_(pos.m_121945_(facing)));
      if (frontFacing == leftDir) {
         corner = SofaBlock.Corner.RIGHT;
      } else if (frontFacing == rightDir) {
         corner = SofaBlock.Corner.LEFT;
      }

      boolean left = this.isStraightNeighbor(level.m_8055_(pos.m_121945_(leftDir)), facing)
         || this.isElbowNeighbor(level.m_8055_(pos.m_121945_(leftDir)), leftDir);
      boolean right = this.isStraightNeighbor(level.m_8055_(pos.m_121945_(rightDir)), facing)
         || this.isElbowNeighbor(level.m_8055_(pos.m_121945_(rightDir)), rightDir);
      if (corner == SofaBlock.Corner.LEFT) {
         left = false;
      } else if (corner == SofaBlock.Corner.RIGHT) {
         right = false;
      }

      return (BlockState)((BlockState)((BlockState)state.m_61124_(LEFT_CONNECTED, left)).m_61124_(RIGHT_CONNECTED, right)).m_61124_(CORNER, corner);
   }

   private Direction matchingFacing(BlockState neighbor) {
      return neighbor.m_60734_() == this && neighbor.m_61138_(ModBlock.FACING) ? (Direction)neighbor.m_61143_(ModBlock.FACING) : null;
   }

   private boolean isStraightNeighbor(BlockState neighbor, Direction facing) {
      return this.matchingFacing(neighbor) == facing;
   }

   private boolean isElbowNeighbor(BlockState neighbor, Direction sideDir) {
      return this.matchingFacing(neighbor) == sideDir.m_122424_();
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (hand == InteractionHand.MAIN_HAND && !player.m_6144_()) {
         if (!level.f_46443_) {
            SeatEntity seat = new SeatEntity(level, pos, 0.4);
            level.m_7967_(seat);
            player.m_20329_(seat);
         }

         return InteractionResult.m_19078_(level.f_46443_);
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

      public String m_7912_() {
         return this.name;
      }

      @Override
      public String toString() {
         return this.name;
      }
   }
}
