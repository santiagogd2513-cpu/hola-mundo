package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.CarWashButtonBlockEntity;
import com.example.beautifuldecor.init.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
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

public class CarWashButtonBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final BooleanProperty RUNNING = BooleanProperty.m_61465_("running");
   private static final VoxelShape SHAPE = Shapes.m_83048_(0.3125, 0.0, 0.3125, 0.6875, 0.5625, 0.6875);
   public static final int WASH_TICKS = 160;
   public static final int RADIUS = 5;

   public CarWashButtonBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(RUNNING, false));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, RUNNING});
   }

   @Nullable
   public BlockState m_5573_(BlockPlaceContext ctx) {
      return (BlockState)this.m_49966_().m_61124_(FACING, ctx.m_8125_());
   }

   public BlockState m_6843_(BlockState state, Rotation rot) {
      return (BlockState)state.m_61124_(FACING, rot.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public RenderShape m_7514_(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return new CarWashButtonBlockEntity(pos, state);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> m_142354_(Level level, BlockState state, BlockEntityType<T> type) {
      return level.f_46443_ ? null : m_152132_(type, (BlockEntityType)ModBlockEntities.CARWASH_BUTTON.get(), CarWashButtonBlockEntity::tick);
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.f_46443_) {
         return InteractionResult.SUCCESS;
      } else if ((Boolean)state.m_61143_(RUNNING)) {
         player.m_5661_(Component.m_237113_("El lavadero ya está en marcha."), true);
         return InteractionResult.CONSUME;
      } else {
         if (level.m_7702_(pos) instanceof CarWashButtonBlockEntity be) {
            be.start();
            level.m_7731_(pos, (BlockState)state.m_61124_(RUNNING, true), 3);
            player.m_5661_(Component.m_237113_("Lavadero en marcha."), true);
         }

         return InteractionResult.CONSUME;
      }
   }
}
