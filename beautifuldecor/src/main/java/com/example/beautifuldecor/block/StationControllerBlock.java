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
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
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
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING});
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      return (BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new StationControllerBlockEntity(pos, state);
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof StationControllerBlockEntity be) {
         ItemStack var16 = ItemStack.EMPTY;
         if (player.getMainHandItem().getItem() instanceof TrainRemoteItem) {
            var16 = player.getMainHandItem();
         } else if (player.getOffhandItem().getItem() instanceof TrainRemoteItem) {
            var16 = player.getOffhandItem();
         }

         TrainRoute route = null;
         if (!var16.isEmpty() && TrainRemoteItem.linked(var16) != null) {
            TrainCarEntity car = TrainRemoteItem.linkedCar(sl, var16);
            if (car == null) {
               return this.addPending(sl, sp, pos, be, var16);
            }

            TrainRemoteItem.applyPending(sp, car, var16);
            route = car.route();
            if (route.indexOf(pos) < 0) {
               if (route.stops.size() >= 32) {
                  sp.displayClientMessage(Component.translatable("message.beautifuldecor.station.full"), true);
                  return InteractionResult.CONSUME;
               }

               BlockPos rail = TrainRoute.findRail(sl, pos);
               if (rail == null) {
                  sp.displayClientMessage(Component.translatable("message.beautifuldecor.station.no_rail"), true);
                  return InteractionResult.CONSUME;
               }

               if (!route.stops.isEmpty()
                  && sl.isLoaded(route.stops.get(route.stops.size() - 1).ctrl)
                  && sl.getBlockState(route.stops.get(route.stops.size() - 1).ctrl).getBlock() instanceof StationControllerBlock last
                  && last.depot) {
                  sp.displayClientMessage(Component.translatable("message.beautifuldecor.station.after_depot"), true);
                  return InteractionResult.CONSUME;
               }

               if (this.depot && route.stops.isEmpty()) {
                  sp.displayClientMessage(Component.translatable("message.beautifuldecor.station.depot_not_first"), true);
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
               sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.5F);
               sp.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.2F);
               sp.displayClientMessage(
                  Component.translatable(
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
         if (list.getCompound(i).getLong("Ctrl") == pos.asLong()) {
            sp.displayClientMessage(Component.translatable("message.beautifuldecor.station.pending_dup", new Object[]{i + 1}), true);
            sp.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.8F, 0.8F);
            return InteractionResult.CONSUME;
         }
      }

      if (list.size() >= 32) {
         sp.displayClientMessage(Component.translatable("message.beautifuldecor.station.full"), true);
         return InteractionResult.CONSUME;
      } else if (!list.isEmpty() && list.getCompound(list.size() - 1).getBoolean("Depot")) {
         sp.displayClientMessage(Component.translatable("message.beautifuldecor.station.after_depot"), true);
         return InteractionResult.CONSUME;
      } else {
         BlockPos rail = TrainRoute.findRail(sl, pos);
         if (rail == null) {
            sp.displayClientMessage(Component.translatable("message.beautifuldecor.station.no_rail"), true);
            return InteractionResult.CONSUME;
         } else {
            CompoundTag t = new CompoundTag();
            t.putLong("Ctrl", pos.asLong());
            t.putLong("Rail", rail.asLong());
            t.putString("Name", be.getStationName());
            t.putInt("DwellSec", be.getDwellSec());
            t.putInt("Depart", be.getDepartKmh());
            t.putInt("Travel", be.getTravelKmh());
            t.putInt("Open", be.getOpenHour());
            t.putInt("Close", be.getCloseHour());
            t.putBoolean("Depot", this.depot);
            list.add(t);
            TrainRemoteItem.setPending(remote, list);
            sl.playSound(null, pos, (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.9F, 1.0F);
            sp.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 0.8F);
            sp.displayClientMessage(Component.translatable("message.beautifuldecor.station.pending", new Object[]{list.size()}), true);
            return InteractionResult.CONSUME;
         }
      }
   }
}
