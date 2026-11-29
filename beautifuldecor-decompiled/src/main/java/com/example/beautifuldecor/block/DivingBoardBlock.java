package com.example.beautifuldecor.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DivingBoardBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   private static final VoxelShape NORTH_SHAPE = Shapes.m_83124_(
      Shapes.m_83048_(0.1875, 0.6875, 0.0625, 0.8125, 0.8125, 0.9375),
      new VoxelShape[]{
         Shapes.m_83048_(0.25, 0.0, 0.6875, 0.375, 0.6875, 0.9375),
         Shapes.m_83048_(0.625, 0.0, 0.6875, 0.75, 0.6875, 0.9375),
         Shapes.m_83048_(0.25, 0.3125, 0.6875, 0.75, 0.4375, 0.9375)
      }
   );
   private static final VoxelShape SOUTH_SHAPE = Shapes.m_83124_(
      Shapes.m_83048_(0.1875, 0.6875, 0.0625, 0.8125, 0.8125, 0.9375),
      new VoxelShape[]{
         Shapes.m_83048_(0.25, 0.0, 0.0625, 0.375, 0.6875, 0.3125),
         Shapes.m_83048_(0.625, 0.0, 0.0625, 0.75, 0.6875, 0.3125),
         Shapes.m_83048_(0.25, 0.3125, 0.0625, 0.75, 0.4375, 0.3125)
      }
   );
   private static final VoxelShape EAST_SHAPE = Shapes.m_83124_(
      Shapes.m_83048_(0.0625, 0.6875, 0.1875, 0.9375, 0.8125, 0.8125),
      new VoxelShape[]{
         Shapes.m_83048_(0.0625, 0.0, 0.25, 0.3125, 0.6875, 0.375),
         Shapes.m_83048_(0.0625, 0.0, 0.625, 0.3125, 0.6875, 0.75),
         Shapes.m_83048_(0.0625, 0.3125, 0.25, 0.3125, 0.4375, 0.75)
      }
   );
   private static final VoxelShape WEST_SHAPE = Shapes.m_83124_(
      Shapes.m_83048_(0.0625, 0.6875, 0.1875, 0.9375, 0.8125, 0.8125),
      new VoxelShape[]{
         Shapes.m_83048_(0.6875, 0.0, 0.25, 0.9375, 0.6875, 0.375),
         Shapes.m_83048_(0.6875, 0.0, 0.625, 0.9375, 0.6875, 0.75),
         Shapes.m_83048_(0.6875, 0.3125, 0.25, 0.9375, 0.4375, 0.75)
      }
   );

   public DivingBoardBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING});
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      return (BlockState)this.m_49966_().m_61124_(FACING, context.m_8125_().m_122424_());
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return switch ((Direction)state.m_61143_(FACING)) {
         case NORTH -> NORTH_SHAPE;
         case SOUTH -> SOUTH_SHAPE;
         case EAST -> EAST_SHAPE;
         case WEST -> WEST_SHAPE;
         default -> Shapes.m_83144_();
      };
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.m_5940_(state, level, pos, context);
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.f_46443_) {
         Vec3 motion = player.m_20184_();
         player.m_20334_(motion.f_82479_, 0.95, motion.f_82481_);
         player.f_19864_ = true;
         player.m_5661_(Component.m_237115_("message.beautifuldecor.diving_board.bounce"), true);
         level.m_5594_(null, pos, SoundEvents.f_12391_, SoundSource.BLOCKS, 0.7F, 1.15F);
      }

      return InteractionResult.m_19078_(level.f_46443_);
   }
}
