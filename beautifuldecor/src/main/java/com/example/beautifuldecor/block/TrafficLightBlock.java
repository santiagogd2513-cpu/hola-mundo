package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.TrafficLightBlockEntity;
import com.example.beautifuldecor.init.ModBlockEntities;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TrafficLightBlock extends BaseEntityBlock {
   public static final EnumProperty<TrafficLightBlock.LightColor> COLOR = EnumProperty.create("color", TrafficLightBlock.LightColor.class);
   private static final VoxelShape SHAPE = Shapes.box(0.1875, 0.0, 0.1875, 0.8125, 1.0, 0.8125);
   private static final Map<UUID, BlockPos> PENDING_LINK = new HashMap<>();

   public TrafficLightBlock(Properties properties) {
      super(properties);
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(COLOR, TrafficLightBlock.LightColor.RED));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{COLOR});
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      return (BlockState)this.defaultBlockState().setValue(COLOR, TrafficLightBlock.LightColor.RED);
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new TrafficLightBlockEntity(pos, state);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      return level.isClientSide ? null : createTickerHelper(type, (BlockEntityType)ModBlockEntities.TRAFFIC_LIGHT.get(), TrafficLightBlockEntity::tick);
   }

   public static void playChangeSound(Level level, BlockPos pos) {
      level.playSound(null, pos, (SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.BLOCKS, 0.4F, 1.5F);
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty()) {
         return InteractionResult.PASS;
      } else if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (!(level.getBlockEntity(pos) instanceof TrafficLightBlockEntity be)) {
         return InteractionResult.CONSUME;
      } else if (!player.isShiftKeyDown()) {
         UUID uid = player.getUUID();
         BlockPos pending = PENDING_LINK.get(uid);
         if (pending == null) {
            PENDING_LINK.put(uid, pos.immutable());
            player.displayClientMessage(Component.literal("Semáforo seleccionado. Haz clic en otro semáforo para sincronizarlos (o en este mismo para cancelar)."), true);
            return InteractionResult.CONSUME;
         } else {
            PENDING_LINK.remove(uid);
            if (pending.equals(pos)) {
               if (be.getPartner() != null) {
                  BlockPos old = be.getPartner();
                  be.setPartner(null);
                  if (level.getBlockEntity(old) instanceof TrafficLightBlockEntity otherBe) {
                     otherBe.setPartner(null);
                  }

                  player.displayClientMessage(Component.literal("Semáforos desincronizados."), true);
               } else {
                  player.displayClientMessage(Component.literal("Selección cancelada."), true);
               }

               return InteractionResult.CONSUME;
            } else if (level.getBlockState(pending).getBlock() instanceof TrafficLightBlock && level.getBlockEntity(pending) instanceof TrafficLightBlockEntity otherBe) {
               be.setPartner(pending);
               otherBe.setPartner(pos.immutable());
               player.displayClientMessage(Component.literal("Semáforos sincronizados: uno en verde mientras el otro está en rojo."), true);
               return InteractionResult.CONSUME;
            } else {
               player.displayClientMessage(Component.literal("Ese primer bloque ya no es un semáforo válido."), true);
               return InteractionResult.CONSUME;
            }
         }
      } else {
         int[] presets = TrafficLightBlockEntity.CYCLE_PRESETS;
         int cur = be.getCycleTicks();
         int idx = 0;

         for (int i = 0; i < presets.length; i++) {
            if (presets[i] == cur) {
               idx = i;
               break;
            }
         }

         int next = presets[(idx + 1) % presets.length];
         be.setCycleTicks(next);
         player.displayClientMessage(Component.literal("Semáforo: ciclo de " + next / 20 + " segundos."), true);
         return InteractionResult.CONSUME;
      }
   }

   public static enum LightColor implements StringRepresentable {
      RED("red"),
      YELLOW("yellow"),
      GREEN("green");

      private final String name;

      private LightColor(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }
   }
}
