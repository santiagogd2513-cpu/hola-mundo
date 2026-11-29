package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.CrossingDetectorBlockEntity;
import com.example.beautifuldecor.init.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CrossingDetectorBlock extends BaseEntityBlock {
   public static final BooleanProperty POWERED = BlockStateProperties.f_61448_;
   private static final VoxelShape SHAPE = Shapes.m_83048_(0.25, 0.0, 0.25, 0.75, 0.6875, 0.75);

   public CrossingDetectorBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(POWERED, false));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{POWERED});
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public RenderShape m_7514_(BlockState state) {
      return RenderShape.MODEL;
   }

   public boolean m_7899_(BlockState state) {
      return true;
   }

   public int m_6378_(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
      return state.m_61143_(POWERED) ? 15 : 0;
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.f_46443_ && level.m_7702_(pos) instanceof CrossingDetectorBlockEntity be) {
         player.m_5661_(
            Component.m_237110_(
               "message.beautifuldecor.detector.report",
               new Object[]{
                  state.m_61143_(POWERED)
                     ? Component.m_237115_("message.beautifuldecor.detector.on")
                     : Component.m_237115_("message.beautifuldecor.detector.off"),
                  be.seenCars(),
                  be.movingCars()
               }
            ),
            true
         );
      }

      return InteractionResult.m_19078_(level.f_46443_);
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return new CrossingDetectorBlockEntity(pos, state);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> m_142354_(Level level, BlockState state, BlockEntityType<T> type) {
      return level.f_46443_ ? null : m_152132_(type, (BlockEntityType)ModBlockEntities.CROSSING_DETECTOR.get(), CrossingDetectorBlockEntity::tick);
   }
}
