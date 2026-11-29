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
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final IntegerProperty PART = IntegerProperty.m_61631_("part", 0, 8);
   public static final BooleanProperty LIT = BlockStateProperties.f_61443_;
   private static final VoxelShape[] POLE = ShapeRotator.all(Shapes.m_83048_(0.40625, 0.0, 0.40625, 0.59375, 1.0, 0.59375));
   private static final VoxelShape[] TOP = ShapeRotator.all(
      Shapes.m_83110_(Shapes.m_83048_(0.40625, 0.0, 0.40625, 0.59375, 0.9375, 0.59375), Shapes.m_83048_(0.4375, 0.84375, 0.0, 0.5625, 0.9375, 0.59375))
   );
   private static final VoxelShape[] ARM = ShapeRotator.all(Shapes.m_83048_(0.4375, 0.84375, 0.0, 0.5625, 0.9375, 1.0));
   private static final VoxelShape[] HEAD = ShapeRotator.all(
      Shapes.m_83110_(Shapes.m_83048_(0.4375, 0.84375, 0.3125, 0.5625, 0.9375, 1.0), Shapes.m_83048_(0.3125, 0.71875, 0.125, 0.6875, 0.875, 0.75))
   );
   private final boolean dbl;

   public TallLampBlock(Properties properties, boolean dbl) {
      super(properties);
      this.dbl = dbl;
      this.m_49959_(
         (BlockState)((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(PART, 0))
            .m_61124_(LIT, false)
      );
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, PART, LIT});
   }

   private static BlockPos topOf(BlockPos base) {
      return base.m_6630_(4);
   }

   private BlockPos[] cells(BlockPos base, Direction f) {
      BlockPos top = topOf(base);
      BlockPos[] c = new BlockPos[this.dbl ? 9 : 7];

      for (int i = 0; i < 5; i++) {
         c[i] = base.m_6630_(i);
      }

      c[5] = top.m_121945_(f);
      c[6] = top.m_5484_(f, 2);
      if (this.dbl) {
         c[7] = top.m_121945_(f.m_122424_());
         c[8] = top.m_5484_(f.m_122424_(), 2);
      }

      return c;
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      BlockPos pos = context.m_8083_();
      Level level = context.m_43725_();
      Direction f = context.m_8125_();
      if (pos.m_123342_() + 5 >= level.m_151558_()) {
         return null;
      } else {
         BlockPos[] c = this.cells(pos, f);

         for (int i = 1; i < c.length; i++) {
            if (!level.m_8055_(c[i]).m_60629_(context)) {
               return null;
            }
         }

         return (BlockState)((BlockState)this.m_49966_().m_61124_(FACING, f)).m_61124_(PART, 0);
      }
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      if ((Integer)state.m_61143_(PART) == 0) {
         Direction f = (Direction)state.m_61143_(FACING);
         BlockPos[] c = this.cells(pos, f);

         for (int i = 1; i < c.length; i++) {
            Direction face = i >= 7 ? f.m_122424_() : f;
            level.m_7731_(c[i], (BlockState)((BlockState)state.m_61124_(PART, i)).m_61124_(FACING, face), 3);
         }

         for (int i : this.dbl ? new int[]{6, 8} : new int[]{6}) {
            level.m_186460_(c[i], this, 20);
         }
      }
   }

   private static BlockPos baseOf(BlockPos pos, BlockState s) {
      int p = (Integer)s.m_61143_(PART);
      Direction f = (Direction)s.m_61143_(FACING);
      if (p <= 4) {
         return pos.m_6625_(p);
      } else {
         int k = p <= 6 ? p - 4 : p - 6;
         return pos.m_5484_(f.m_122424_(), k).m_6625_(4);
      }
   }

   public void m_6810_(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.m_60713_(newState.m_60734_()) && !level.f_46443_) {
         BlockPos base = baseOf(pos, state);
         Direction baseFacing = state.m_61143_(PART) >= 7 ? ((Direction)state.m_61143_(FACING)).m_122424_() : (Direction)state.m_61143_(FACING);
         BlockPos[] c = this.cells(base, baseFacing);
         if ((Integer)state.m_61143_(PART) != 0 && level.m_8055_(base).m_60713_(this)) {
            level.m_46961_(base, true);
         }

         for (BlockPos p : c) {
            if (!p.equals(pos) && level.m_8055_(p).m_60713_(this)) {
               level.m_7471_(p, false);
            }
         }
      }

      super.m_6810_(state, level, pos, newState, moving);
   }

   public void m_213897_(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      int part = (Integer)state.m_61143_(PART);
      if (part == 6 || part == 8) {
         boolean night = !level.m_46461_();
         if ((Boolean)state.m_61143_(LIT) != night) {
            level.m_7731_(pos, (BlockState)state.m_61124_(LIT, night), 3);
         }

         level.m_186460_(pos, this, 40);
      }
   }

   public void m_6807_(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
      int part = (Integer)state.m_61143_(PART);
      if (!level.f_46443_ && (part == 6 || part == 8) && !old.m_60713_(this)) {
         level.m_186460_(pos, this, 20);
      }
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      int i = ((Direction)state.m_61143_(FACING)).m_122416_();

      return switch (state.m_61143_(PART)) {
         case 4 -> this.dbl ? Shapes.m_83110_(TOP[i], TOP[((Direction)state.m_61143_(FACING)).m_122424_().m_122416_()]) : TOP[i];
         case 5, 7 -> ARM[i];
         case 6, 8 -> HEAD[i];
         default -> POLE[i];
      };
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }
}
