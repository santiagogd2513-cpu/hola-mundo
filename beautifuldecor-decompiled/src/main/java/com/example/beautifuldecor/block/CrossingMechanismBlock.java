package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.CrossingMechanismBlockEntity;
import com.example.beautifuldecor.init.ModBlockEntities;
import com.example.beautifuldecor.init.ModBlocks;
import com.example.beautifuldecor.init.ModItems;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.chat.Component;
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

public class CrossingMechanismBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   private static final VoxelShape SHAPE = Shapes.m_83048_(0.1875, 0.0, 0.1875, 0.8125, 0.875, 0.8125);

   public CrossingMechanismBlock(Properties properties) {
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
      return new CrossingMechanismBlockEntity(pos, state);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> m_142354_(Level level, BlockState state, BlockEntityType<T> type) {
      return level.f_46443_ ? null : m_152132_(type, (BlockEntityType)ModBlockEntities.CROSSING_MECHANISM.get(), CrossingMechanismBlockEntity::tick);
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
         if (f == null) {
            player.m_5661_(Component.m_237113_("Mecanismo sin barrera. Ponle la barrera con clic derecho en el lado por donde debe salir."), false);
            return InteractionResult.CONSUME;
         } else if (!player.m_6144_()) {
            boolean[] on = new boolean[]{false};
            int dist = CrossingNet.nearest(level, pos, on);
            int arm = level.m_7702_(pos) instanceof CrossingMechanismBlockEntity be ? be.armPosition() : -1;
            player.m_5661_(
               Component.m_237113_(
                  "Mecanismo · barrera hacia el "
                     + dirName(f)
                     + " · brazo "
                     + arm
                     + "/3 · "
                     + (
                        dist < 0
                           ? "ningún detector cargado"
                           : "detector a " + dist + " bloques (" + (on[0] ? "encendido" : "apagado") + (dist > 14 ? ", MUY LEJOS: máx. 14" : "") + ")"
                     )
                     + " · agáchate y haz clic para girar la barrera"
               ),
               false
            );
            return InteractionResult.CONSUME;
         } else {
            BlockState first = level.m_8055_(pos.m_5484_(f, 1));

            for (int i = 1; i <= 3; i++) {
               level.m_7731_(pos.m_5484_(f, i), Blocks.f_50016_.m_49966_(), 3);
            }

            for (int lv = 1; lv <= 2; lv++) {
               level.m_7731_(pos.m_5484_(f, 1).m_6630_(lv), Blocks.f_50016_.m_49966_(), 3);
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
                     .m_61124_(CrossingBarrierBlock.ARM, 0),
                  3
               );
            }

            ensureTower(level, pos, chosen, 0);
            level.m_7731_(pos, (BlockState)state.m_61124_(FACING, chosen), 3);
            if (level.m_7702_(pos) instanceof CrossingMechanismBlockEntity be) {
               be.resetArm();
            }

            player.m_5661_(Component.m_237113_("La barrera ahora sale hacia el " + dirName(chosen) + "."), true);
            return InteractionResult.CONSUME;
         }
      }
   }

   public static void setArm(Level level, BlockPos pos, int arm) {
      BlockState st = level.m_8055_(pos);
      if (st.m_60734_() instanceof CrossingMechanismBlock) {
         Direction f = (Direction)st.m_61143_(FACING);

         for (int i = 1; i <= 3; i++) {
            BlockPos p = pos.m_5484_(f, i);
            BlockState b = level.m_8055_(p);
            if (b.m_60713_((Block)ModBlocks.CROSSING_BARRIER.get())
               && b.m_61143_(CrossingBarrierBlock.FACING) == f
               && (Integer)b.m_61143_(CrossingBarrierBlock.ARM) != arm) {
               level.m_7731_(p, (BlockState)b.m_61124_(CrossingBarrierBlock.ARM, arm), 3);
            }
         }

         for (int lv = 1; lv <= 2; lv++) {
            BlockPos p = pos.m_5484_(f, 1).m_6630_(lv);
            BlockState b = level.m_8055_(p);
            if (b.m_60713_((Block)ModBlocks.CROSSING_BARRIER.get())
               && b.m_61143_(CrossingBarrierBlock.FACING) == f
               && (Integer)b.m_61143_(CrossingBarrierBlock.ARM) != arm) {
               level.m_7731_(p, (BlockState)b.m_61124_(CrossingBarrierBlock.ARM, arm), 3);
            }
         }

         level.m_5594_(null, pos, SoundEvents.f_12312_, SoundSource.BLOCKS, 0.25F, 1.6F);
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
