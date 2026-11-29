package com.example.beautifuldecor.network;

import com.example.beautifuldecor.entity.TrainCarEntity;
import com.example.beautifuldecor.entity.TrainRoute;
import com.example.beautifuldecor.item.TrainRemoteItem;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent.Context;

public class TrainMenuSavePacket {
   private final int entityId;
   private final String name;
   private final int action;

   public TrainMenuSavePacket(int entityId, String name, int action) {
      this.entityId = entityId;
      this.name = name;
      this.action = action;
   }

   public static TrainMenuSavePacket decode(FriendlyByteBuf buf) {
      return new TrainMenuSavePacket(buf.readVarInt(), buf.readUtf(32), buf.readByte());
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.entityId);
      buf.writeUtf(this.name, 32);
      buf.writeByte(this.action);
   }

   public static void handle(TrainMenuSavePacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            if (player.level().getEntity(packet.entityId) instanceof TrainCarEntity car && car.variant().isLoco()) {
               boolean holds = false;

               for (ItemStack s : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) {
                  if (s.getItem() instanceof TrainRemoteItem && car.getUUID().equals(TrainRemoteItem.linked(s))) {
                     holds = true;
                  }
               }

               if (holds) {
                  TrainRoute route = car.route();
                  String name = packet.name == null ? "" : packet.name.trim();
                  route.name = name.substring(0, Math.min(name.length(), 24));
                  if (!route.name.isEmpty()) {
                     car.setCustomName(Component.literal(route.name));
                  } else {
                     car.setCustomName(null);
                  }

                  player.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.8F, 1.6F);
                  switch (packet.action) {
                     case 1:
                        if (route.stops.isEmpty()) {
                           player.displayClientMessage(Component.translatable("message.beautifuldecor.train_remote.no_route"), true);
                        } else {
                           route.start();
                           player.displayClientMessage(Component.translatable("message.beautifuldecor.train_remote.auto_on", new Object[]{route.name}), true);
                        }
                        break;
                     case 2:
                        route.stop();
                        player.displayClientMessage(Component.translatable("message.beautifuldecor.train_remote.auto_off", new Object[]{route.name}), true);
                        break;
                     case 3:
                        route.clear();
                        player.displayClientMessage(Component.translatable("message.beautifuldecor.train_remote.cleared", new Object[]{route.name}), true);
                        break;
                     default:
                        player.displayClientMessage(Component.translatable("message.beautifuldecor.train_remote.saved", new Object[]{route.name}), true);
                  }
               }
            }
         }
      });
      context.setPacketHandled(true);
   }
}
