package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.TelevisionBlockEntity;
import com.example.beautifuldecor.client.ClientHooks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class TelevisionBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final BooleanProperty ON = BooleanProperty.m_61465_("on");
   private static final VoxelShape DEFAULT_SHAPE = Shapes.m_83124_(
      Shapes.m_83048_(0.0, 0.1875, 0.43125, 1.0, 0.8875, 0.53125),
      new VoxelShape[]{Shapes.m_83048_(0.25, 0.0, 0.40625, 0.75, 0.09375, 0.59375), Shapes.m_83048_(0.4375, 0.09375, 0.45, 0.5625, 0.1875, 0.53125)}
   );
   private final VoxelShape[] shapes;

   public TelevisionBlock(Properties properties) {
      this(properties, DEFAULT_SHAPE);
   }

   public TelevisionBlock(Properties properties, VoxelShape northShape) {
      super(properties);
      this.shapes = ShapeRotator.all(northShape);
      this.m_49959_((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(ON, false));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, ON});
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      return (BlockState)this.m_49966_().m_61124_(FACING, context.m_8125_().m_122424_());
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shapes[((Direction)state.m_61143_(FACING)).m_122416_()];
   }

   public RenderShape m_7514_(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return new TelevisionBlockEntity(pos, state);
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.f_46443_) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openTelevisionScreen(pos));
      }

      return InteractionResult.m_19078_(level.f_46443_);
   }

   public static void applyPath(Level level, BlockPos pos, String path, boolean play) {
      if (!level.f_46443_) {
         if (level.m_7702_(pos) instanceof TelevisionBlockEntity tv) {
            String clean = path == null ? "" : path.trim();
            boolean shouldPlay = play && !clean.isEmpty();
            tv.apply(clean, shouldPlay);
            BlockState state = level.m_8055_(pos);
            if (state.m_60734_() instanceof BigTelevisionBlock big) {
               big.setOnAllParts(level, pos, state, shouldPlay);
            } else if (state.m_60734_() instanceof TelevisionBlock && state.m_61138_(ON)) {
               level.m_7731_(pos, (BlockState)state.m_61124_(ON, shouldPlay), 3);
            }

            level.m_5594_(null, pos, (SoundEvent)SoundEvents.f_12490_.m_203334_(), SoundSource.BLOCKS, 0.6F, shouldPlay ? 1.2F : 0.85F);
         }
      }
   }
}
