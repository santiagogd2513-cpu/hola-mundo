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
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   private static final VoxelShape SHAPE = Shapes.box(0.1875, 0.0, 0.1875, 0.8125, 0.875, 0.8125);

   public CrossingMechanismBlock(Properties properties) {
      super(properties);
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING});
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      return (BlockState)this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
   }

   public BlockState rotate(BlockState state, Rotation rot) {
      return (BlockState)state.setValue(FACING, rot.rotate((Direction)state.getValue(FACING)));
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new CrossingMechanismBlockEntity(pos, state);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      return level.isClientSide ? null : createTickerHelper(type, (BlockEntityType)ModBlockEntities.CROSSING_MECHANISM.get(), CrossingMechanismBlockEntity::tick);
   }

   public static boolean hasArm(Level level, BlockPos pos, Direction f) {
      BlockState b = level.getBlockState(pos.relative(f, 1));
      return b.is((Block)ModBlocks.CROSSING_BARRIER.get()) && b.getValue(CrossingBarrierBlock.FACING) == f;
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

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty()) {
         return InteractionResult.PASS;
      } else if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         Direction f = findArm(level, pos);
         if (f == null) {
            player.displayClientMessage(Component.literal("Mecanismo sin barrera. Ponle la barrera con clic derecho en el lado por donde debe salir."), false);
            return InteractionResult.CONSUME;
         } else if (!player.isShiftKeyDown()) {
            boolean[] on = new boolean[]{false};
            int dist = CrossingNet.nearest(level, pos, on);
            int arm = level.getBlockEntity(pos) instanceof CrossingMechanismBlockEntity be ? be.armPosition() : -1;
            player.displayClientMessage(
               Component.literal(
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
            BlockState first = level.getBlockState(pos.relative(f, 1));

            for (int i = 1; i <= 3; i++) {
               level.setBlock(pos.relative(f, i), Blocks.AIR.defaultBlockState(), 3);
            }

            for (int lv = 1; lv <= 2; lv++) {
               level.setBlock(pos.relative(f, 1).above(lv), Blocks.AIR.defaultBlockState(), 3);
            }

            Direction chosen = f;
            Direction c = f;

            for (int t = 0; t < 4; t++) {
               c = c.getClockWise();
               boolean free = true;

               for (int i = 1; i <= 3; i++) {
                  free &= level.getBlockState(pos.relative(c, i)).canBeReplaced();
               }

               if (free) {
                  chosen = c;
                  break;
               }
            }

            for (int i = 1; i <= 3; i++) {
               level.setBlock(
                  pos.relative(chosen, i),
                  (BlockState)((BlockState)((BlockState)((Block)ModBlocks.CROSSING_BARRIER.get()).defaultBlockState().setValue(CrossingBarrierBlock.FACING, chosen))
                        .setValue(CrossingBarrierBlock.PART, i - 1))
                     .setValue(CrossingBarrierBlock.ARM, 0),
                  3
               );
            }

            ensureTower(level, pos, chosen, 0);
            level.setBlock(pos, (BlockState)state.setValue(FACING, chosen), 3);
            if (level.getBlockEntity(pos) instanceof CrossingMechanismBlockEntity be) {
               be.resetArm();
            }

            player.displayClientMessage(Component.literal("La barrera ahora sale hacia el " + dirName(chosen) + "."), true);
            return InteractionResult.CONSUME;
         }
      }
   }

   public static void setArm(Level level, BlockPos pos, int arm) {
      BlockState st = level.getBlockState(pos);
      if (st.getBlock() instanceof CrossingMechanismBlock) {
         Direction f = (Direction)st.getValue(FACING);

         for (int i = 1; i <= 3; i++) {
            BlockPos p = pos.relative(f, i);
            BlockState b = level.getBlockState(p);
            if (b.is((Block)ModBlocks.CROSSING_BARRIER.get())
               && b.getValue(CrossingBarrierBlock.FACING) == f
               && (Integer)b.getValue(CrossingBarrierBlock.ARM) != arm) {
               level.setBlock(p, (BlockState)b.setValue(CrossingBarrierBlock.ARM, arm), 3);
            }
         }

         for (int lv = 1; lv <= 2; lv++) {
            BlockPos p = pos.relative(f, 1).above(lv);
            BlockState b = level.getBlockState(p);
            if (b.is((Block)ModBlocks.CROSSING_BARRIER.get())
               && b.getValue(CrossingBarrierBlock.FACING) == f
               && (Integer)b.getValue(CrossingBarrierBlock.ARM) != arm) {
               level.setBlock(p, (BlockState)b.setValue(CrossingBarrierBlock.ARM, arm), 3);
            }
         }

         level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.25F, 1.6F);
      }
   }

   public static void ensureTower(Level level, BlockPos pos, Direction f, int arm) {
      for (int lv = 1; lv <= 2; lv++) {
         BlockPos p = pos.relative(f, 1).above(lv);
         BlockState b = level.getBlockState(p);
         if (!b.is((Block)ModBlocks.CROSSING_BARRIER.get()) && b.canBeReplaced()) {
            level.setBlock(
               p,
               (BlockState)((BlockState)((BlockState)((BlockState)((Block)ModBlocks.CROSSING_BARRIER.get()).defaultBlockState().setValue(CrossingBarrierBlock.FACING, f))
                        .setValue(CrossingBarrierBlock.PART, 0))
                     .setValue(CrossingBarrierBlock.ARM, arm))
                  .setValue(CrossingBarrierBlock.LEVEL, lv),
               3
            );
         }
      }
   }

   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.is(newState.getBlock()) && !level.isClientSide) {
         Direction f = (Direction)state.getValue(FACING);
         if (hasArm(level, pos, f)) {
            for (int i = 1; i <= 3; i++) {
               BlockPos p = pos.relative(f, i);
               BlockState b = level.getBlockState(p);
               if (b.is((Block)ModBlocks.CROSSING_BARRIER.get()) && b.getValue(CrossingBarrierBlock.FACING) == f) {
                  level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
               }
            }

            Block.popResource(level, pos, new ItemStack((ItemLike)ModItems.CROSSING_BARRIER.get()));
         }
      }

      super.onRemove(state, level, pos, newState, moving);
   }
}
