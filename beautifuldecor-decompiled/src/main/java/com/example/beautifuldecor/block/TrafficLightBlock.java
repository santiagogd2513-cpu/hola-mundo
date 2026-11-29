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
   public static final EnumProperty<TrafficLightBlock.LightColor> COLOR = EnumProperty.m_61587_("color", TrafficLightBlock.LightColor.class);
   private static final VoxelShape SHAPE = Shapes.m_83048_(0.1875, 0.0, 0.1875, 0.8125, 1.0, 0.8125);
   private static final Map<UUID, BlockPos> PENDING_LINK = new HashMap<>();

   public TrafficLightBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(COLOR, TrafficLightBlock.LightColor.RED));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{COLOR});
   }

   @Nullable
   public BlockState m_5573_(BlockPlaceContext ctx) {
      return (BlockState)this.m_49966_().m_61124_(COLOR, TrafficLightBlock.LightColor.RED);
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public RenderShape m_7514_(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return new TrafficLightBlockEntity(pos, state);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> m_142354_(Level level, BlockState state, BlockEntityType<T> type) {
      return level.f_46443_ ? null : m_152132_(type, (BlockEntityType)ModBlockEntities.TRAFFIC_LIGHT.get(), TrafficLightBlockEntity::tick);
   }

   public static void playChangeSound(Level level, BlockPos pos) {
      level.m_5594_(null, pos, (SoundEvent)SoundEvents.f_12216_.m_203334_(), SoundSource.BLOCKS, 0.4F, 1.5F);
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (hand != InteractionHand.MAIN_HAND || !player.m_21205_().m_41619_()) {
         return InteractionResult.PASS;
      } else if (level.f_46443_) {
         return InteractionResult.SUCCESS;
      } else if (!(level.m_7702_(pos) instanceof TrafficLightBlockEntity be)) {
         return InteractionResult.CONSUME;
      } else if (!player.m_6144_()) {
         UUID uid = player.m_20148_();
         BlockPos pending = PENDING_LINK.get(uid);
         if (pending == null) {
            PENDING_LINK.put(uid, pos.m_7949_());
            player.m_5661_(Component.m_237113_("Semáforo seleccionado. Haz clic en otro semáforo para sincronizarlos (o en este mismo para cancelar)."), true);
            return InteractionResult.CONSUME;
         } else {
            PENDING_LINK.remove(uid);
            if (pending.equals(pos)) {
               if (be.getPartner() != null) {
                  BlockPos old = be.getPartner();
                  be.setPartner(null);
                  if (level.m_7702_(old) instanceof TrafficLightBlockEntity otherBe) {
                     otherBe.setPartner(null);
                  }

                  player.m_5661_(Component.m_237113_("Semáforos desincronizados."), true);
               } else {
                  player.m_5661_(Component.m_237113_("Selección cancelada."), true);
               }

               return InteractionResult.CONSUME;
            } else if (level.m_8055_(pending).m_60734_() instanceof TrafficLightBlock && level.m_7702_(pending) instanceof TrafficLightBlockEntity otherBe) {
               be.setPartner(pending);
               otherBe.setPartner(pos.m_7949_());
               player.m_5661_(Component.m_237113_("Semáforos sincronizados: uno en verde mientras el otro está en rojo."), true);
               return InteractionResult.CONSUME;
            } else {
               player.m_5661_(Component.m_237113_("Ese primer bloque ya no es un semáforo válido."), true);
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
         player.m_5661_(Component.m_237113_("Semáforo: ciclo de " + next / 20 + " segundos."), true);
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

      public String m_7912_() {
         return this.name;
      }
   }
}
