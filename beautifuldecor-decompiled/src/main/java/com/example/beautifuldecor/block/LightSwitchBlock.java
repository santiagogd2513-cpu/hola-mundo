package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.LightSwitchBlockEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class LightSwitchBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final BooleanProperty ON = BooleanProperty.m_61465_("on");
   private static final VoxelShape NORTH_SHAPE = Shapes.m_83048_(0.25, 0.25, 0.6875, 0.75, 0.75, 1.0);
   private static final VoxelShape SOUTH_SHAPE = Shapes.m_83048_(0.25, 0.25, 0.0, 0.75, 0.75, 0.3125);
   private static final VoxelShape EAST_SHAPE = Shapes.m_83048_(0.0, 0.25, 0.25, 0.3125, 0.75, 0.75);
   private static final VoxelShape WEST_SHAPE = Shapes.m_83048_(0.6875, 0.25, 0.25, 1.0, 0.75, 0.75);

   public LightSwitchBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(ON, false));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, ON});
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      Direction clickedFace = context.m_43719_();
      Direction facing = clickedFace.m_122434_().m_122479_() ? clickedFace : context.m_8125_().m_122424_();
      return (BlockState)((BlockState)this.m_49966_().m_61124_(FACING, facing)).m_61124_(ON, false);
   }

   public boolean m_7898_(BlockState state, LevelReader level, BlockPos pos) {
      Direction wallDirection = ((Direction)state.m_61143_(FACING)).m_122424_();
      BlockPos wallPos = pos.m_121945_(wallDirection);
      return level.m_8055_(wallPos).m_60783_(level, wallPos, (Direction)state.m_61143_(FACING));
   }

   public BlockState m_7417_(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return direction == ((Direction)state.m_61143_(FACING)).m_122424_() && !this.m_7898_(state, level, pos)
         ? Blocks.f_50016_.m_49966_()
         : super.m_7417_(state, direction, neighborState, level, pos, neighborPos);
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

   public RenderShape m_7514_(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return new LightSwitchBlockEntity(pos, state);
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      super.m_6402_(level, pos, state, placer, stack);
      if (!level.f_46443_) {
         if (level.m_7702_(pos) instanceof LightSwitchBlockEntity lightSwitch) {
            lightSwitch.clearLinkedLights();
         }

         if (stack.m_41782_() && stack.m_41783_().m_128425_("BlockEntityTag", 10)) {
            CompoundTag blockEntityTag = stack.m_41783_().m_128469_("BlockEntityTag");
            blockEntityTag.m_128473_("LinkedLights");
         }
      }
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (player.m_6144_()) {
         if (!level.f_46443_) {
            LightSwitchBlockEntity.toggleLinkMode(level, pos, player);
         }

         return InteractionResult.m_19078_(level.f_46443_);
      } else {
         if (!level.f_46443_) {
            boolean turnOn = !(Boolean)state.m_61143_(ON);
            if (level.m_7702_(pos) instanceof LightSwitchBlockEntity lightSwitch) {
               turnOn = lightSwitch.toggleLights();
            }

            level.m_7731_(pos, (BlockState)state.m_61124_(ON, turnOn), 3);
            level.m_5594_(null, pos, SoundEvents.f_12088_, SoundSource.BLOCKS, 0.55F, turnOn ? 0.85F : 0.65F);
         }

         return InteractionResult.m_19078_(level.f_46443_);
      }
   }
}
