package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.StationControllerBlockEntity;
import com.example.beautifuldecor.entity.TrainCarEntity;
import com.example.beautifuldecor.entity.TrainRoute;
import com.example.beautifuldecor.item.TrainRemoteItem;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.StationOpenPacket;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

public class StationControllerBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   private final boolean depot;

   public boolean isDepot() {
      return this.depot;
   }

   public StationControllerBlock(Properties properties) {
      this(properties, false);
   }

   public StationControllerBlock(Properties properties, boolean depot) {
      super(properties);
      this.depot = depot;
      this.m_49959_((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING});
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      return (BlockState)this.m_49966_().m_61124_(FACING, context.m_8125_().m_122424_());
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }

   public RenderShape m_7514_(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return new StationControllerBlockEntity(pos, state);
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.f_46443_) {
         return InteractionResult.SUCCESS;
      } else if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp && level.m_7702_(pos) instanceof StationControllerBlockEntity be) {
         ItemStack var16 = ItemStack.f_41583_;
         if (player.m_21205_().m_41720_() instanceof TrainRemoteItem) {
            var16 = player.m_21205_();
         } else if (player.m_21206_().m_41720_() instanceof TrainRemoteItem) {
            var16 = player.m_21206_();
         }

         TrainRoute route = null;
         if (!var16.m_41619_() && TrainRemoteItem.linked(var16) != null) {
            TrainCarEntity car = TrainRemoteItem.linkedCar(sl, var16);
            if (car == null) {
               return this.addPending(sl, sp, pos, be, var16);
            }

            TrainRemoteItem.applyPending(sp, car, var16);
            route = car.route();
            if (route.indexOf(pos) < 0) {
               if (route.stops.size() >= 32) {
                  sp.m_5661_(Component.m_237115_("message.beautifuldecor.station.full"), true);
                  return InteractionResult.CONSUME;
               }

               BlockPos rail = TrainRoute.findRail(sl, pos);
               if (rail == null) {
                  sp.m_5661_(Component.m_237115_("message.beautifuldecor.station.no_rail"), true);
                  return InteractionResult.CONSUME;
               }

               if (!route.stops.isEmpty()
                  && sl.m_46749_(route.stops.get(route.stops.size() - 1).ctrl)
                  && sl.m_8055_(route.stops.get(route.stops.size() - 1).ctrl).m_60734_() instanceof StationControllerBlock last
                  && last.depot) {
                  sp.m_5661_(Component.m_237115_("message.beautifuldecor.station.after_depot"), true);
                  return InteractionResult.CONSUME;
               }

               if (this.depot && route.stops.isEmpty()) {
                  sp.m_5661_(Component.m_237115_("message.beautifuldecor.station.depot_not_first"), true);
                  return InteractionResult.CONSUME;
               }

               TrainRoute.Stop stop = new TrainRoute.Stop(pos, rail);
               stop.name = be.getStationName();
               stop.dwell = be.getDwellSec();
               stop.depart = be.getDepartKmh();
               stop.travel = be.getTravelKmh();
               stop.open = be.getOpenHour();
               stop.close = be.getCloseHour();
               route.stops.add(stop);
               route.invalidate();
               sl.m_5594_(null, pos, SoundEvents.f_144243_, SoundSource.BLOCKS, 0.8F, 1.5F);
               sp.m_6330_(SoundEvents.f_11871_, SoundSource.PLAYERS, 0.8F, 1.2F);
               sp.m_5661_(
                  Component.m_237110_(
                     this.depot ? "message.beautifuldecor.station.depot_added" : "message.beautifuldecor.station.added",
                     new Object[]{this.depot ? stop.label(route.stops.size() - 1) : route.stops.size(), stop.label(route.stops.size() - 1)}
                  ),
                  true
               );
               return InteractionResult.CONSUME;
            }
         }

         int index = route == null ? -1 : route.indexOf(pos);
         int total = route == null ? 0 : route.stops.size();
         ModMessages.sendToPlayer(
            sp,
            new StationOpenPacket(
               pos, be.getStationName(), be.getDwellSec(), be.getDepartKmh(), be.getTravelKmh(), be.getOpenHour(), be.getCloseHour(), index, total
            )
         );
         return InteractionResult.CONSUME;
      } else {
         return InteractionResult.CONSUME;
      }
   }

   private InteractionResult addPending(ServerLevel sl, ServerPlayer sp, BlockPos pos, StationControllerBlockEntity be, ItemStack remote) {
      ListTag list = TrainRemoteItem.pending(remote);

      for (int i = 0; i < list.size(); i++) {
         if (list.m_128728_(i).m_128454_("Ctrl") == pos.m_121878_()) {
            sp.m_5661_(Component.m_237110_("message.beautifuldecor.station.pending_dup", new Object[]{i + 1}), true);
            sp.m_6330_((SoundEvent)SoundEvents.f_12209_.m_203334_(), SoundSource.PLAYERS, 0.8F, 0.8F);
            return InteractionResult.CONSUME;
         }
      }

      if (list.size() >= 32) {
         sp.m_5661_(Component.m_237115_("message.beautifuldecor.station.full"), true);
         return InteractionResult.CONSUME;
      } else if (!list.isEmpty() && list.m_128728_(list.size() - 1).m_128471_("Depot")) {
         sp.m_5661_(Component.m_237115_("message.beautifuldecor.station.after_depot"), true);
         return InteractionResult.CONSUME;
      } else {
         BlockPos rail = TrainRoute.findRail(sl, pos);
         if (rail == null) {
            sp.m_5661_(Component.m_237115_("message.beautifuldecor.station.no_rail"), true);
            return InteractionResult.CONSUME;
         } else {
            CompoundTag t = new CompoundTag();
            t.m_128356_("Ctrl", pos.m_121878_());
            t.m_128356_("Rail", rail.m_121878_());
            t.m_128359_("Name", be.getStationName());
            t.m_128405_("DwellSec", be.getDwellSec());
            t.m_128405_("Depart", be.getDepartKmh());
            t.m_128405_("Travel", be.getTravelKmh());
            t.m_128405_("Open", be.getOpenHour());
            t.m_128405_("Close", be.getCloseHour());
            t.m_128379_("Depot", this.depot);
            list.add(t);
            TrainRemoteItem.setPending(remote, list);
            sl.m_5594_(null, pos, (SoundEvent)SoundEvents.f_12210_.m_203334_(), SoundSource.BLOCKS, 0.9F, 1.0F);
            sp.m_6330_(SoundEvents.f_11871_, SoundSource.PLAYERS, 0.8F, 0.8F);
            sp.m_5661_(Component.m_237110_("message.beautifuldecor.station.pending", new Object[]{list.size()}), true);
            return InteractionResult.CONSUME;
         }
      }
   }
}
