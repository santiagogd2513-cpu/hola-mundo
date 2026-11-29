package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.LightSwitchBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ToggleBlock extends Block {
   public static final BooleanProperty OPEN = BooleanProperty.m_61465_("open");
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final VoxelShape DOOR_SHAPE = Shapes.m_83048_(0.0, 0.0, 0.375, 1.0, 2.0, 0.625);
   public static final VoxelShape SMALL_SHAPE = Shapes.m_83048_(0.2, 0.0, 0.2, 0.8, 0.6, 0.8);
   public static final VoxelShape DOG_DOOR_SHAPE = Shapes.m_83048_(0.125, 0.0, 0.375, 0.875, 0.75, 0.625);
   private final VoxelShape shape;
   private final VoxelShape[] rotatedShapes;
   private final boolean isLight;

   public ToggleBlock(Properties properties, VoxelShape shape, boolean isLight) {
      super(properties);
      this.shape = shape;
      this.isLight = isLight;
      this.rotatedShapes = isLight ? null : ShapeRotator.all(shape);
      this.m_49959_((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(OPEN, Boolean.FALSE)).m_61124_(FACING, Direction.NORTH));
   }

   public ToggleBlock(Properties properties) {
      this(properties, DOOR_SHAPE, false);
   }

   public ToggleBlock(Properties properties, boolean unusedGarageFlag) {
      this(properties, DOOR_SHAPE, false);
   }

   public boolean isSwitchableLight() {
      return this.isLight;
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{OPEN, FACING});
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      return (BlockState)((BlockState)this.m_49966_().m_61124_(FACING, context.m_8125_().m_122424_())).m_61124_(OPEN, false);
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }

   private VoxelShape shapeFor(BlockState state) {
      return this.rotatedShapes == null ? this.shape : this.rotatedShapes[((Direction)state.m_61143_(FACING)).m_122416_()];
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shapeFor(state);
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return state.m_61143_(OPEN) ? Shapes.m_83040_() : this.shapeFor(state);
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.f_46443_) {
         if (this.isLight && LightSwitchBlockEntity.tryLinkActiveSwitch(level, pos, player)) {
            return InteractionResult.SUCCESS;
         }

         boolean open = !(Boolean)state.m_61143_(OPEN);
         level.m_7731_(pos, (BlockState)state.m_61124_(OPEN, open), 3);
         if (this.isLight) {
            level.m_5594_(null, pos, open ? SoundEvents.f_11771_ : SoundEvents.f_11937_, SoundSource.BLOCKS, 0.5F, open ? 1.2F : 0.8F);
         } else {
            level.m_5594_(null, pos, open ? SoundEvents.f_12627_ : SoundEvents.f_12626_, SoundSource.BLOCKS, 0.8F, 1.0F);
         }
      }

      return InteractionResult.m_19078_(level.f_46443_);
   }
}
