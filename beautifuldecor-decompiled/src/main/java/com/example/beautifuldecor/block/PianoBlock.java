package com.example.beautifuldecor.block;

import com.example.beautifuldecor.init.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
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
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class PianoBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final IntegerProperty PX = IntegerProperty.m_61631_("px", 0, 1);
   public static final IntegerProperty NOTE = IntegerProperty.m_61631_("note", 0, 6);
   private static final VoxelShape[] SHAPES = ShapeRotator.all(ModBlock.m_49796_(0.0, 0.0, 2.0, 16.0, 10.0, 16.0));

   public PianoBlock(Properties properties) {
      super(properties);
      this.m_49959_(
         (BlockState)((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(PX, 0)).m_61124_(NOTE, 0)
      );
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, PX, NOTE});
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPES[((Direction)state.m_61143_(FACING)).m_122416_()];
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }

   private static BlockPos rightPos(BlockPos origin, Direction facing) {
      return origin.m_121945_(facing.m_122428_());
   }

   private static BlockPos originOf(BlockPos pos, BlockState state) {
      return state.m_61143_(PX) == 0 ? pos : pos.m_121945_(((Direction)state.m_61143_(FACING)).m_122427_());
   }

   @Nullable
   public BlockState m_5573_(BlockPlaceContext context) {
      Direction facing = context.m_8125_().m_122424_();
      Level level = context.m_43725_();
      BlockPos right = rightPos(context.m_8083_(), facing);
      return !level.m_151570_(right) && level.m_8055_(right).m_60629_(context)
         ? (BlockState)((BlockState)((BlockState)this.m_49966_().m_61124_(FACING, facing)).m_61124_(PX, 0)).m_61124_(NOTE, 0)
         : null;
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (!level.f_46443_) {
         level.m_7731_(rightPos(pos, (Direction)state.m_61143_(FACING)), (BlockState)((BlockState)state.m_61124_(PX, 1)).m_61124_(NOTE, 0), 3);
      }
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.f_46443_) {
         BlockPos origin = originOf(pos, state);
         BlockState originState = level.m_8055_(origin);
         if (!originState.m_60713_(this)) {
            return InteractionResult.PASS;
         }

         int note = (Integer)originState.m_61143_(NOTE);
         level.m_5594_(null, pos, (SoundEvent)ModSounds.PIANO_NOTES.get(note).get(), SoundSource.BLOCKS, 2.0F, 1.0F);
         if (level instanceof ServerLevel serverLevel) {
            serverLevel.m_8767_(ParticleTypes.f_123758_, pos.m_123341_() + 0.5, pos.m_123342_() + 1.2, pos.m_123343_() + 0.5, 0, note / 6.0, 0.0, 0.0, 1.0);
         }

         level.m_7731_(origin, (BlockState)originState.m_61124_(NOTE, (note + 1) % 7), 18);
      }

      return InteractionResult.m_19078_(level.f_46443_);
   }

   public void m_5707_(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.f_46443_ && !player.m_7500_() && (Integer)state.m_61143_(PX) == 1) {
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
         BlockPos other = state.m_61143_(PX) == 0 ? rightPos(origin, facing) : origin;
         BlockState s = level.m_8055_(other);
         if (s.m_60713_(this) && s.m_61143_(FACING) == facing && s.m_61143_(PX) != state.m_61143_(PX)) {
            level.m_7471_(other, false);
         }
      }

      super.m_6810_(state, level, pos, newState, isMoving);
   }
}
