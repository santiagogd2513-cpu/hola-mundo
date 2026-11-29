package com.example.beautifuldecor.block;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ColdRoomBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final BooleanProperty OPEN = BlockStateProperties.f_61446_;
   public static final IntegerProperty PART = IntegerProperty.m_61631_("part", 0, 26);
   public static final int LIGHT_PART = 16;
   private static final int DOOR_LOWER = 1;
   private static final int DOOR_UPPER = 4;
   private static final double T = 2.0;
   private static final VoxelShape[][][] SHAPES = buildAllShapes();

   public ColdRoomBlock(Properties properties) {
      super(properties);
      this.m_49959_(
         (BlockState)((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(OPEN, Boolean.FALSE))
            .m_61124_(PART, 0)
      );
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, OPEN, PART});
   }

   private static VoxelShape px(double x1, double y1, double z1, double x2, double y2, double z2) {
      return Shapes.m_83048_(x1 / 16.0, y1 / 16.0, z1 / 16.0, x2 / 16.0, y2 / 16.0, z2 / 16.0);
   }

   private static VoxelShape northShape(int part, boolean doorOpen) {
      int colX = part % 3;
      int row = part / 3 % 3;
      int depth = part / 9;
      boolean floor = row == 0;
      boolean ceiling = row == 2;
      boolean left = colX == 0;
      boolean right = colX == 2;
      boolean front = depth == 0;
      boolean back = depth == 2;
      boolean door = colX == 1 && depth == 0 && row <= 1;
      double y0 = floor ? 2.0 : 0.0;
      double y1 = ceiling ? 14.0 : 16.0;
      double zf = front ? 2.0 : 0.0;
      double zb = back ? 14.0 : 16.0;
      VoxelShape shape = Shapes.m_83040_();
      if (floor) {
         shape = Shapes.m_83110_(shape, px(0.0, 0.0, 0.0, 16.0, 2.0, 16.0));
      }

      if (ceiling) {
         shape = Shapes.m_83110_(shape, px(0.0, 14.0, 0.0, 16.0, 16.0, 16.0));
      }

      if (left) {
         shape = Shapes.m_83110_(shape, px(14.0, y0, zf, 16.0, y1, zb));
      }

      if (right) {
         shape = Shapes.m_83110_(shape, px(0.0, y0, zf, 2.0, y1, zb));
      }

      if (back) {
         shape = Shapes.m_83110_(shape, px(0.0, y0, 14.0, 16.0, y1, 16.0));
      }

      if (front && !door) {
         shape = Shapes.m_83110_(shape, px(0.0, y0, 0.0, 16.0, y1, 2.0));
      }

      if (door) {
         shape = Shapes.m_83110_(shape, px(0.0, y0, 0.0, 1.5, 16.0, 2.0));
         shape = Shapes.m_83110_(shape, px(14.5, y0, 0.0, 16.0, 16.0, 2.0));
         if (row == 1) {
            shape = Shapes.m_83110_(shape, px(1.5, 15.0, 0.0, 14.5, 16.0, 2.0));
         }

         if (!doorOpen) {
            if (row == 0) {
               shape = Shapes.m_83110_(shape, px(1.5, 2.0, 0.0, 14.5, 16.0, 3.0));
            } else {
               shape = Shapes.m_83110_(shape, px(1.5, 0.0, 0.0, 14.5, 15.0, 3.0));
            }
         }
      }

      return shape;
   }

   private static VoxelShape[][][] buildAllShapes() {
      VoxelShape[][][] all = new VoxelShape[4][27][2];

      for (int part = 0; part < 27; part++) {
         for (int open = 0; open < 2; open++) {
            VoxelShape north = northShape(part, open == 1);

            for (Direction facing : Plane.HORIZONTAL) {
               all[facing.m_122416_()][part][open] = ShapeRotator.rotate(north, facing);
            }
         }
      }

      return all;
   }

   private static VoxelShape shapeFor(BlockState state, boolean collision) {
      int open = collision && state.m_61143_(OPEN) ? 1 : 0;
      return SHAPES[((Direction)state.m_61143_(FACING)).m_122416_()][state.m_61143_(PART)][open];
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor(state, false);
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor(state, true);
   }

   public VoxelShape m_7952_(BlockState state, BlockGetter level, BlockPos pos) {
      return shapeFor(state, true);
   }

   public boolean m_7923_(BlockState state) {
      return true;
   }

   private static BlockPos partPos(BlockPos origin, Direction facing, int colX, int row, int depth) {
      return origin.m_5484_(facing.m_122428_(), colX).m_6630_(row).m_5484_(facing.m_122424_(), depth);
   }

   private static BlockPos originOf(BlockPos pos, BlockState state) {
      int part = (Integer)state.m_61143_(PART);
      Direction facing = (Direction)state.m_61143_(FACING);
      return pos.m_5484_(facing.m_122427_(), part % 3).m_6625_(part / 3 % 3).m_5484_(facing, part / 9);
   }

   @Nullable
   public BlockState m_5573_(BlockPlaceContext context) {
      Direction facing = context.m_8125_().m_122424_();
      BlockPos origin = context.m_8083_();
      Level level = context.m_43725_();

      for (int part = 0; part < 27; part++) {
         BlockPos p = partPos(origin, facing, part % 3, part / 3 % 3, part / 9);
         if (level.m_151570_(p) || !level.m_8055_(p).m_60629_(context)) {
            return null;
         }
      }

      return (BlockState)((BlockState)((BlockState)this.m_49966_().m_61124_(FACING, facing)).m_61124_(OPEN, Boolean.FALSE)).m_61124_(PART, 0);
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (!level.f_46443_) {
         Direction facing = (Direction)state.m_61143_(FACING);

         for (int part = 1; part < 27; part++) {
            BlockPos p = partPos(pos, facing, part % 3, part / 3 % 3, part / 9);
            level.m_7731_(p, (BlockState)((BlockState)state.m_61124_(PART, part)).m_61124_(OPEN, Boolean.FALSE), 3);
         }
      }
   }

   public void m_5707_(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.f_46443_ && !player.m_7500_() && (Integer)state.m_61143_(PART) != 0) {
         BlockPos origin = originOf(pos, state);
         BlockState originState = level.m_8055_(origin);
         if (originState.m_60713_(this)) {
            Block.m_49881_(originState, level, origin, null, player, player.m_21205_());
         }
      }

      super.m_5707_(level, pos, state, player);
   }

   public void m_6810_(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
      if (!state.m_60713_(newState.m_60734_())) {
         Direction facing = (Direction)state.m_61143_(FACING);
         BlockPos origin = originOf(pos, state);

         for (int part = 0; part < 27; part++) {
            BlockPos p = partPos(origin, facing, part % 3, part / 3 % 3, part / 9);
            if (!p.equals(pos)) {
               BlockState s = level.m_8055_(p);
               if (s.m_60713_(this) && s.m_61143_(FACING) == facing && (Integer)s.m_61143_(PART) == part) {
                  level.m_7471_(p, false);
               }
            }
         }
      }

      super.m_6810_(state, level, pos, newState, isMoving);
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      int part = (Integer)state.m_61143_(PART);
      if (part != 1 && part != 4) {
         return InteractionResult.PASS;
      } else {
         if (!level.f_46443_) {
            boolean open = !(Boolean)state.m_61143_(OPEN);
            Direction facing = (Direction)state.m_61143_(FACING);
            BlockPos origin = originOf(pos, state);

            for (int doorPart : new int[]{1, 4}) {
               BlockPos p = partPos(origin, facing, doorPart % 3, doorPart / 3 % 3, doorPart / 9);
               BlockState s = level.m_8055_(p);
               if (s.m_60713_(this)) {
                  level.m_7731_(p, (BlockState)s.m_61124_(OPEN, open), 3);
               }
            }

            level.m_5594_(null, pos, open ? SoundEvents.f_12056_ : SoundEvents.f_12055_, SoundSource.BLOCKS, 0.8F, 0.8F);
         }

         return InteractionResult.m_19078_(level.f_46443_);
      }
   }
}
