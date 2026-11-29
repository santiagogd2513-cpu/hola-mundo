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
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final IntegerProperty PART = IntegerProperty.m_61631_("part", 0, 2);
   public static final IntegerProperty ARM = IntegerProperty.m_61631_("arm", 0, 3);
   public static final IntegerProperty LEVEL = IntegerProperty.m_61631_("level", 0, 2);
   private static final Direction[] DIRS = new Direction[]{Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};
   private static final VoxelShape[][][] COLLISION = new VoxelShape[4][4][3];
   private static final VoxelShape[] TOWER = new VoxelShape[4];
   private static final VoxelShape[][][] OUTLINE = new VoxelShape[4][4][3];

   public CrossingBarrierBlock(Properties properties) {
      super(properties);
      this.m_49959_(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.EAST)).m_61124_(PART, 0))
               .m_61124_(ARM, 0))
            .m_61124_(LEVEL, 0)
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

      return Shapes.m_83048_(a1 / 16.0, y1 / 16.0, b1 / 16.0, a2 / 16.0, y2 / 16.0, b2 / 16.0);
   }

   private static int dirIndex(Direction f) {
      return f == Direction.SOUTH ? 1 : (f == Direction.WEST ? 2 : (f == Direction.NORTH ? 3 : 0));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, PART, ARM, LEVEL});
   }

   public BlockState m_6843_(BlockState state, Rotation rot) {
      return (BlockState)state.m_61124_(FACING, rot.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      if ((Integer)state.m_61143_(LEVEL) > 0) {
         return state.m_61143_(ARM) == 0 ? TOWER[dirIndex((Direction)state.m_61143_(FACING))] : Shapes.m_83040_();
      } else {
         return OUTLINE[dirIndex((Direction)state.m_61143_(FACING))][state.m_61143_(ARM)][state.m_61143_(PART)];
      }
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      if ((Integer)state.m_61143_(LEVEL) > 0) {
         return state.m_61143_(ARM) == 0 ? TOWER[dirIndex((Direction)state.m_61143_(FACING))] : Shapes.m_83040_();
      } else {
         return COLLISION[dirIndex((Direction)state.m_61143_(FACING))][state.m_61143_(ARM)][state.m_61143_(PART)];
      }
   }

   public void m_5707_(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.f_46443_ && !player.m_7500_()) {
         Block.m_49840_(level, pos, new ItemStack((ItemLike)ModItems.CROSSING_BARRIER.get()));
      }

      super.m_5707_(level, pos, state, player);
   }

   public void m_6810_(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.m_60713_(newState.m_60734_()) && !level.f_46443_) {
         Direction f = (Direction)state.m_61143_(FACING);
         BlockPos base = pos.m_6625_((Integer)state.m_61143_(LEVEL)).m_5484_(f.m_122424_(), (Integer)state.m_61143_(PART));

         for (int i = 0; i < 5; i++) {
            BlockPos p = i < 3 ? base.m_5484_(f, i) : base.m_6630_(i - 2);
            if (!p.equals(pos)) {
               BlockState other = level.m_8055_(p);
               if (other.m_60734_() == this
                  && other.m_61143_(FACING) == f
                  && (Integer)other.m_61143_(PART) == (i < 3 ? i : 0)
                  && (Integer)other.m_61143_(LEVEL) == (i < 3 ? 0 : i - 2)) {
                  level.m_7731_(p, Blocks.f_50016_.m_49966_(), 3);
               }
            }
         }
      }

      super.m_6810_(state, level, pos, newState, moving);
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
                  coll = Shapes.m_83040_();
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
