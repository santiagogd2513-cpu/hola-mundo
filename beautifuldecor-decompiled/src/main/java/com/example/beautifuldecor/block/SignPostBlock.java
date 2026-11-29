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
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final IntegerProperty PART = IntegerProperty.m_61631_("part", 0, 3);
   private static final VoxelShape POLE = Shapes.m_83048_(0.4375, 0.0, 0.4375, 0.5625, 1.0, 0.5625);
   private static final VoxelShape[] POLE_SHAPES = ShapeRotator.all(POLE);
   private static final VoxelShape[] SIGN_SHAPES = ShapeRotator.all(
      Shapes.m_83110_(Shapes.m_83048_(0.4375, 0.0, 0.4375, 0.5625, 0.6875, 0.5625), Shapes.m_83048_(0.0625, 0.0625, 0.4, 0.9375, 0.9375, 0.4375))
   );

   public SignPostBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(PART, 3));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, PART});
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      BlockPos pos = context.m_8083_();
      Level level = context.m_43725_();
      return pos.m_123342_() + 2 < level.m_151558_() && level.m_8055_(pos.m_7494_()).m_60629_(context) && level.m_8055_(pos.m_6630_(2)).m_60629_(context)
         ? (BlockState)((BlockState)this.m_49966_().m_61124_(FACING, context.m_8125_().m_122424_())).m_61124_(PART, 0)
         : null;
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      if ((Integer)state.m_61143_(PART) == 0) {
         level.m_7731_(pos.m_7494_(), (BlockState)state.m_61124_(PART, 1), 3);
         level.m_7731_(pos.m_6630_(2), (BlockState)state.m_61124_(PART, 2), 3);
      }
   }

   private boolean same(BlockGetter level, BlockPos pos, BlockState me, int part) {
      BlockState s = level.m_8055_(pos);
      return s.m_60713_(this) && (Integer)s.m_61143_(PART) == part && s.m_61143_(FACING) == me.m_61143_(FACING);
   }

   public BlockState m_7417_(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      int part = (Integer)state.m_61143_(PART);
      if (part < 3 && dir.m_122434_() == Axis.Y) {
         boolean ok = switch (part) {
            case 0 -> this.same(level, pos.m_7494_(), state, 1);
            case 1 -> {
               if (this.same(level, pos.m_7495_(), state, 0) && this.same(level, pos.m_7494_(), state, 2)) {
                  yield true;
               }

               yield false;
            }
            default -> this.same(level, pos.m_7495_(), state, 1);
         };
         if (!ok) {
            return Blocks.f_50016_.m_49966_();
         }
      }

      return super.m_7417_(state, dir, neighbor, level, pos, neighborPos);
   }

   public void m_5707_(Level level, BlockPos pos, BlockState state, Player player) {
      int part = (Integer)state.m_61143_(PART);
      if (!level.f_46443_ && !player.m_7500_() && (part == 1 || part == 2)) {
         BlockPos base = pos.m_6625_(part);
         if (this.same(level, base, state, 0)) {
            Block.m_49840_(level, base, new ItemStack(this.m_5456_()));
         }
      }

      super.m_5707_(level, pos, state, player);
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      int i = ((Direction)state.m_61143_(FACING)).m_122416_();
      return state.m_61143_(PART) < 2 ? POLE_SHAPES[i] : SIGN_SHAPES[i];
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }
}
