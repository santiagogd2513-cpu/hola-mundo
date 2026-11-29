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
      super(new Properties().m_41487_(1));
   }

   @Nullable
   public static UUID linked(ItemStack stack) {
      CompoundTag tag = stack.m_41783_();
      return tag != null && tag.m_128403_("Train") ? tag.m_128342_("Train") : null;
   }

   public static void link(ItemStack stack, UUID id) {
      UUID before = linked(stack);
      if (before != null && !before.equals(id)) {
         stack.m_41784_().m_128473_("Pending");
      }

      stack.m_41784_().m_128362_("Train", id);
   }

   public static ListTag pending(ItemStack stack) {
      CompoundTag tag = stack.m_41783_();
      return tag == null ? new ListTag() : tag.m_128437_("Pending", 10).m_6426_();
   }

   public static void setPending(ItemStack stack, ListTag list) {
      if (list.isEmpty()) {
         if (stack.m_41783_() != null) {
            stack.m_41783_().m_128473_("Pending");
         }
      } else {
         stack.m_41784_().m_128365_("Pending", list);
      }
   }

   public static int applyPending(ServerPlayer player, TrainCarEntity car, ItemStack remote) {
      ListTag list = pending(remote);
      if (list.isEmpty()) {
         return 0;
      } else {
         TrainRoute route = car.route();
         ServerLevel level = (ServerLevel)car.m_9236_();
         int added = 0;

         for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.m_128728_(i);
            BlockPos ctrl = BlockPos.m_122022_(t.m_128454_("Ctrl"));
            if (route.indexOf(ctrl) < 0 && route.stops.size() < 32) {
               if (!route.stops.isEmpty()) {
                  BlockPos lastCtrl = route.stops.get(route.stops.size() - 1).ctrl;
                  if (level.m_46749_(lastCtrl) && level.m_8055_(lastCtrl).m_60734_() instanceof StationControllerBlock b && b.isDepot()) {
                     break;
                  }
               }

               TrainRoute.Stop stop = new TrainRoute.Stop(ctrl, BlockPos.m_122022_(t.m_128454_("Rail")));
               stop.name = t.m_128461_("Name");
               stop.dwell = t.m_128451_("DwellSec");
               stop.depart = t.m_128451_("Depart");
               stop.travel = t.m_128451_("Travel");
               stop.open = t.m_128451_("Open");
               stop.close = t.m_128451_("Close");
               route.stops.add(stop);
               added++;
            }
         }

         setPending(remote, new ListTag());
         if (added > 0) {
            route.invalidate();
            player.m_6330_(SoundEvents.f_12275_, SoundSource.PLAYERS, 0.6F, 1.4F);
            player.m_5661_(Component.m_237110_("message.beautifuldecor.station.applied", new Object[]{added, route.stops.size()}), true);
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
         return level.m_8791_(id) instanceof TrainCarEntity car && car.m_6084_() ? car : null;
      }
   }

   public static void openMenu(ServerPlayer player, TrainCarEntity car) {
      for (ItemStack held : new ItemStack[]{player.m_21205_(), player.m_21206_()}) {
         if (held.m_41720_() instanceof TrainRemoteItem && car.m_20148_().equals(linked(held))) {
            applyPending(player, car, held);
         }
      }

      TrainRoute r = car.route();
      List<String> names = new ArrayList<>();

      for (int i = 0; i < r.stops.size(); i++) {
         names.add(r.stops.get(i).label(i));
      }

      ModMessages.sendToPlayer(player, new TrainMenuOpenPacket(car.m_19879_(), r.name, r.on, names));
   }

   public InteractionResultHolder<ItemStack> m_7203_(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.m_21120_(hand);
      if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
         TrainCarEntity car = linkedCar(sl, stack);
         if (car != null) {
            openMenu(sp, car);
         } else {
            player.m_5661_(
               Component.m_237115_(linked(stack) == null ? "message.beautifuldecor.train_remote.unlinked" : "message.beautifuldecor.train_remote.not_loaded"),
               true
            );
         }
      }

      return InteractionResultHolder.m_19092_(stack, level.f_46443_);
   }
}
