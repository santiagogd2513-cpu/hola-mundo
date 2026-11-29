package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.TollBoothBlockEntity;
import com.example.beautifuldecor.block.entity.TollMechanismBlockEntity;
import com.example.beautifuldecor.init.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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

public class TollBoothBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final BooleanProperty OPEN = BooleanProperty.m_61465_("open");
   private static final VoxelShape SHAPE = Shapes.m_83048_(0.125, 0.0, 0.125, 0.875, 0.9375, 0.875);
   public static final int OPEN_HOLD_TICKS = 120;
   private static final int LINK_RANGE = 10;

   public TollBoothBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(OPEN, false));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, OPEN});
   }

   @Nullable
   public BlockState m_5573_(BlockPlaceContext ctx) {
      return (BlockState)this.m_49966_().m_61124_(FACING, ctx.m_8125_().m_122424_());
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
      return new TollBoothBlockEntity(pos, state);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> m_142354_(Level level, BlockState state, BlockEntityType<T> type) {
      return level.f_46443_ ? null : m_152132_(type, (BlockEntityType)ModBlockEntities.TOLL_BOOTH.get(), TollBoothBlockEntity::tick);
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.f_46443_) {
         return InteractionResult.SUCCESS;
      } else {
         if (level.m_7702_(pos) instanceof TollBoothBlockEntity be) {
            be.pay(120);
            int linked = 0;

            for (BlockPos p : BlockPos.m_121940_(pos.m_7918_(-10, -4, -10), pos.m_7918_(10, 4, 10))) {
               if (level.m_8055_(p).m_60734_() instanceof TollMechanismBlock && level.m_7702_(p) instanceof TollMechanismBlockEntity mbe) {
                  mbe.triggerOpen(120);
                  linked++;
               }
            }

            level.m_5594_(null, pos, (SoundEvent)SoundEvents.f_12211_.m_203334_(), SoundSource.BLOCKS, 0.6F, 1.3F);
            player.m_5661_(
               Component.m_237113_(linked > 0 ? "Pagado. Abriendo la barrera." : "Pagado, pero no hay ninguna barrera de peaje cerca (menos de 10 bloques)."),
               true
            );
         }

         return InteractionResult.CONSUME;
      }
   }
}
