package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.TollMechanismBlockEntity;
import com.example.beautifuldecor.init.ModBlockEntities;
import com.example.beautifuldecor.init.ModBlocks;
import com.example.beautifuldecor.init.ModItems;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TollMechanismBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   private static final VoxelShape SHAPE = Shapes.m_83048_(0.1875, 0.0, 0.1875, 0.8125, 0.875, 0.8125);
   public static final int DEFAULT_OPEN_TICKS = 100;

   public TollMechanismBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING});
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
      return new TollMechanismBlockEntity(pos, state);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> m_142354_(Level level, BlockState state, BlockEntityType<T> type) {
      return level.f_46443_ ? null : m_152132_(type, (BlockEntityType)ModBlockEntities.TOLL_MECHANISM.get(), TollMechanismBlockEntity::tick);
   }

   public static boolean hasArm(Level level, BlockPos pos, Direction f) {
      BlockState b = level.m_8055_(pos.m_5484_(f, 1));
      return b.m_60713_((Block)ModBlocks.CROSSING_BARRIER.get()) && b.m_61143_(CrossingBarrierBlock.FACING) == f;
   }

   @Nullable
   public static Direction findArm(Level level, BlockPos pos) {
      for (Direction d : Plane.HORIZONTAL) {
         if (hasArm(level, pos, d)) {
            return d;
         }
      }

      return null;
   }

   private static String dirName(Direction d) {
      return switch (d) {
         case NORTH -> "norte";
         case SOUTH -> "sur";
         case EAST -> "este";
         default -> "oeste";
      };
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (hand != InteractionHand.MAIN_HAND || !player.m_21205_().m_41619_()) {
         return InteractionResult.PASS;
      } else if (level.f_46443_) {
         return InteractionResult.SUCCESS;
      } else {
         Direction f = findArm(level, pos);
         if (!player.m_6144_()) {
            if (f == null) {
               player.m_5661_(Component.m_237113_("Mecanismo de peaje sin barrera. Agáchate y haz clic para engancharle una."), false);
               return InteractionResult.CONSUME;
            } else {
               if (level.m_7702_(pos) instanceof TollMechanismBlockEntity be) {
                  be.triggerOpen(100);
                  level.m_5594_(null, pos, (SoundEvent)SoundEvents.f_12210_.m_203334_(), SoundSource.BLOCKS, 0.5F, 1.4F);
               }

               return InteractionResult.CONSUME;
            }
         } else {
            if (f == null) {
               f = (Direction)state.m_61143_(FACING);
            } else {
               for (int i = 1; i <= 3; i++) {
                  level.m_7731_(pos.m_5484_(f, i), Blocks.f_50016_.m_49966_(), 3);
               }

               for (int lv = 1; lv <= 2; lv++) {
                  level.m_7731_(pos.m_5484_(f, 1).m_6630_(lv), Blocks.f_50016_.m_49966_(), 3);
               }
            }

            Direction chosen = f;
            Direction c = f;

            for (int t = 0; t < 4; t++) {
               c = c.m_122427_();
               boolean free = true;

               for (int i = 1; i <= 3; i++) {
                  free &= level.m_8055_(pos.m_5484_(c, i)).m_247087_();
               }

               if (free) {
                  chosen = c;
                  break;
               }
            }

            for (int i = 1; i <= 3; i++) {
               level.m_7731_(
                  pos.m_5484_(chosen, i),
                  (BlockState)((BlockState)((BlockState)((Block)ModBlocks.CROSSING_BARRIER.get()).m_49966_().m_61124_(CrossingBarrierBlock.FACING, chosen))
                        .m_61124_(CrossingBarrierBlock.PART, i - 1))
                     .m_61124_(CrossingBarrierBlock.ARM, 3),
                  3
               );
            }

            ensureTower(level, pos, chosen, 3);
            level.m_7731_(pos, (BlockState)state.m_61124_(FACING, chosen), 3);
            if (level.m_7702_(pos) instanceof TollMechanismBlockEntity be) {
               be.resetClosed();
            }

            player.m_5661_(Component.m_237113_("La barrera del peaje ahora sale hacia el " + dirName(chosen) + "."), true);
            return InteractionResult.CONSUME;
         }
      }
   }

   public static void ensureTower(Level level, BlockPos pos, Direction f, int arm) {
      for (int lv = 1; lv <= 2; lv++) {
         BlockPos p = pos.m_5484_(f, 1).m_6630_(lv);
         BlockState b = level.m_8055_(p);
         if (!b.m_60713_((Block)ModBlocks.CROSSING_BARRIER.get()) && b.m_247087_()) {
            level.m_7731_(
               p,
               (BlockState)((BlockState)((BlockState)((BlockState)((Block)ModBlocks.CROSSING_BARRIER.get()).m_49966_().m_61124_(CrossingBarrierBlock.FACING, f))
                        .m_61124_(CrossingBarrierBlock.PART, 0))
                     .m_61124_(CrossingBarrierBlock.ARM, arm))
                  .m_61124_(CrossingBarrierBlock.LEVEL, lv),
               3
            );
         }
      }
   }

   public void m_6810_(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.m_60713_(newState.m_60734_()) && !level.f_46443_) {
         Direction f = (Direction)state.m_61143_(FACING);
         if (hasArm(level, pos, f)) {
            for (int i = 1; i <= 3; i++) {
               BlockPos p = pos.m_5484_(f, i);
               BlockState b = level.m_8055_(p);
               if (b.m_60713_((Block)ModBlocks.CROSSING_BARRIER.get()) && b.m_61143_(CrossingBarrierBlock.FACING) == f) {
                  level.m_7731_(p, Blocks.f_50016_.m_49966_(), 3);
               }
            }

            Block.m_49840_(level, pos, new ItemStack((ItemLike)ModItems.CROSSING_BARRIER.get()));
         }
      }

      super.m_6810_(state, level, pos, newState, moving);
   }
}
