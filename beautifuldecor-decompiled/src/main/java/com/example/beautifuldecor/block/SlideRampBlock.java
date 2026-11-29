package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SlideRampBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final EnumProperty<SlideRampBlock.SlideShape> SHAPE = EnumProperty.m_61587_("shape", SlideRampBlock.SlideShape.class);
   private static final VoxelShape[][] SHAPES = new VoxelShape[3][4];

   public SlideRampBlock(Properties properties) {
      super(properties);
      this.m_49959_(
         (BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(SHAPE, SlideRampBlock.SlideShape.STRAIGHT)
      );
   }

   private static VoxelShape buildShape(SlideRampBlock.SlideShape shape, Direction facing) {
      VoxelShape result = Shapes.m_83040_();
      int turns = (facing.m_122416_() - Direction.NORTH.m_122416_() + 4) % 4;

      for (int j = 0; j < 8; j++) {
         for (int i = 0; i < 8; i++) {
            double cx = (i + 0.5) * 2.0;
            double cz = (j + 0.5) * 2.0;
            double height;
            if (shape == SlideRampBlock.SlideShape.STRAIGHT) {
               double h = 16.0 - j * 2.0;
               boolean rail = cx < 2.0 || cx > 14.0;
               height = rail ? Math.min(16.0, h + 3.0) : h;
            } else {
               double x = shape == SlideRampBlock.SlideShape.RIGHT ? cx : 16.0 - cx;
               double u = 16.0 - x;
               double w = 16.0 - cz;
               double r = Math.hypot(u, w);
               if (r >= 17.0) {
                  continue;
               }

               double h = Math.min(16.0, 1.0 + 15.0 * Math.toDegrees(Math.atan2(w, u)) / 90.0);
               boolean floor = r >= 2.0 && r < 14.0;
               height = floor ? h : Math.min(16.0, h + 3.0);
            }

            double x0 = i * 2.0 / 16.0;
            double x1 = (i + 1) * 2.0 / 16.0;
            double z0 = j * 2.0 / 16.0;
            double z1 = (j + 1) * 2.0 / 16.0;

            for (int t = 0; t < turns; t++) {
               double nx0 = 1.0 - z1;
               double nx1 = 1.0 - z0;
               double nz0 = x0;
               double nz1 = x1;
               x0 = nx0;
               x1 = nx1;
               z0 = nz0;
               z1 = nz1;
            }

            result = Shapes.m_83110_(result, Shapes.m_83048_(x0, 0.0, z0, x1, height / 16.0, z1));
         }
      }

      return result;
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, SHAPE});
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      BlockState state = (BlockState)this.m_49966_().m_61124_(FACING, context.m_8125_());
      return computeShape(state, context.m_43725_(), context.m_8083_());
   }

   private static boolean isSlideFacing(LevelAccessor level, BlockPos pos, Direction facing) {
      BlockState other = level.m_8055_(pos);
      return other.m_60734_() instanceof SlideRampBlock && other.m_61143_(FACING) == facing;
   }

   private static BlockState computeShape(BlockState state, LevelAccessor level, BlockPos pos) {
      Direction facing = (Direction)state.m_61143_(FACING);
      if (isSlideFacing(level, pos.m_121945_(facing).m_7494_(), facing)) {
         return (BlockState)state.m_61124_(SHAPE, SlideRampBlock.SlideShape.STRAIGHT);
      } else {
         Direction right = facing.m_122427_();
         Direction left = facing.m_122428_();
         if (isSlideFacing(level, pos.m_121945_(right).m_7494_(), right)) {
            return (BlockState)state.m_61124_(SHAPE, SlideRampBlock.SlideShape.RIGHT);
         } else {
            return isSlideFacing(level, pos.m_121945_(left).m_7494_(), left)
               ? (BlockState)state.m_61124_(SHAPE, SlideRampBlock.SlideShape.LEFT)
               : (BlockState)state.m_61124_(SHAPE, SlideRampBlock.SlideShape.STRAIGHT);
         }
      }
   }

   private static void refreshPrevious(Level level, BlockPos pos, BlockState state) {
      if (!level.f_46443_) {
         BlockPos previous = pos.m_121945_(((Direction)state.m_61143_(FACING)).m_122424_()).m_7495_();
         BlockState previousState = level.m_8055_(previous);
         if (previousState.m_60734_() instanceof SlideRampBlock) {
            BlockState updated = computeShape(previousState, level, previous);
            if (updated != previousState) {
               level.m_7731_(previous, updated, 3);
            }
         }
      }
   }

   public void m_6807_(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
      super.m_6807_(state, level, pos, oldState, moving);
      refreshPrevious(level, pos, state);
   }

   public void m_6810_(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      super.m_6810_(state, level, pos, newState, moving);
      if (!state.m_60713_(newState.m_60734_())) {
         refreshPrevious(level, pos, state);
      }
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPES[((SlideRampBlock.SlideShape)state.m_61143_(SHAPE)).ordinal()][((Direction)state.m_61143_(FACING)).m_122416_()];
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.m_5940_(state, level, pos, context);
   }

   static {
      for (SlideRampBlock.SlideShape shape : SlideRampBlock.SlideShape.values()) {
         for (Direction direction : Plane.HORIZONTAL) {
            SHAPES[shape.ordinal()][direction.m_122416_()] = buildShape(shape, direction);
         }
      }
   }

   public static enum SlideShape implements StringRepresentable {
      STRAIGHT("straight"),
      LEFT("left"),
      RIGHT("right");

      private final String name;

      private SlideShape(String name) {
         this.name = name;
      }

      public String m_7912_() {
         return this.name;
      }
   }
}
