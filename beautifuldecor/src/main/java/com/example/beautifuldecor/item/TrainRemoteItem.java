package com.example.beautifuldecor.item;

import com.example.beautifuldecor.block.StationControllerBlock;
import com.example.beautifuldecor.entity.TrainCarEntity;
import com.example.beautifuldecor.entity.TrainRoute;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.TrainMenuOpenPacket;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class TrainRemoteItem extends Item {
   public TrainRemoteItem() {
      super(new Properties().stacksTo(1));
   }

   @Nullable
   public static UUID linked(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      return tag != null && tag.hasUUID("Train") ? tag.getUUID("Train") : null;
   }

   public static void link(ItemStack stack, UUID id) {
      UUID before = linked(stack);
      if (before != null && !before.equals(id)) {
         stack.getOrCreateTag().remove("Pending");
      }

      stack.getOrCreateTag().putUUID("Train", id);
   }

   public static ListTag pending(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      return tag == null ? new ListTag() : tag.getList("Pending", 10).copy();
   }

   public static void setPending(ItemStack stack, ListTag list) {
      if (list.isEmpty()) {
         if (stack.getTag() != null) {
            stack.getTag().remove("Pending");
         }
      } else {
         stack.getOrCreateTag().put("Pending", list);
      }
   }

   public static int applyPending(ServerPlayer player, TrainCarEntity car, ItemStack remote) {
      ListTag list = pending(remote);
      if (list.isEmpty()) {
         return 0;
      } else {
         TrainRoute route = car.route();
         ServerLevel level = (ServerLevel)car.level();
         int added = 0;

         for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            BlockPos ctrl = BlockPos.of(t.getLong("Ctrl"));
            if (route.indexOf(ctrl) < 0 && route.stops.size() < 32) {
               if (!route.stops.isEmpty()) {
                  BlockPos lastCtrl = route.stops.get(route.stops.size() - 1).ctrl;
                  if (level.isLoaded(lastCtrl) && level.getBlockState(lastCtrl).getBlock() instanceof StationControllerBlock b && b.isDepot()) {
                     break;
                  }
               }

               TrainRoute.Stop stop = new TrainRoute.Stop(ctrl, BlockPos.of(t.getLong("Rail")));
               stop.name = t.getString("Name");
               stop.dwell = t.getInt("DwellSec");
               stop.depart = t.getInt("Depart");
               stop.travel = t.getInt("Travel");
               stop.open = t.getInt("Open");
               stop.close = t.getInt("Close");
               route.stops.add(stop);
               added++;
            }
         }

         setPending(remote, new ListTag());
         if (added > 0) {
            route.invalidate();
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
            player.displayClientMessage(Component.translatable("message.beautifuldecor.station.applied", new Object[]{added, route.stops.size()}), true);
         }

         return added;
      }
   }

   @Nullable
   public static TrainCarEntity linkedCar(ServerLevel level, ItemStack stack) {
      UUID id = linked(stack);
      if (id == null) {
         return null;
      } else {
         return level.getEntity(id) instanceof TrainCarEntity car && car.isAlive() ? car : null;
      }
   }

   public static void openMenu(ServerPlayer player, TrainCarEntity car) {
      for (ItemStack held : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) {
         if (held.getItem() instanceof TrainRemoteItem && car.getUUID().equals(linked(held))) {
            applyPending(player, car, held);
         }
      }

      TrainRoute r = car.route();
      List<String> names = new ArrayList<>();

      for (int i = 0; i < r.stops.size(); i++) {
         names.add(r.stops.get(i).label(i));
      }

      ModMessages.sendToPlayer(player, new TrainMenuOpenPacket(car.getId(), r.name, r.on, names));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
         TrainCarEntity car = linkedCar(sl, stack);
         if (car != null) {
            openMenu(sp, car);
         } else {
            player.displayClientMessage(
               Component.translatable(linked(stack) == null ? "message.beautifuldecor.train_remote.unlinked" : "message.beautifuldecor.train_remote.not_loaded"),
               true
            );
         }
      }

      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
   }
}
