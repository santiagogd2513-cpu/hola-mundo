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
      return new TrainMenuSavePacket(buf.m_130242_(), buf.m_130136_(32), buf.readByte());
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130130_(this.entityId);
      buf.m_130072_(this.name, 32);
      buf.writeByte(this.action);
   }

   public static void handle(TrainMenuSavePacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            if (player.m_9236_().m_6815_(packet.entityId) instanceof TrainCarEntity car && car.variant().isLoco()) {
               boolean holds = false;

               for (ItemStack s : new ItemStack[]{player.m_21205_(), player.m_21206_()}) {
                  if (s.m_41720_() instanceof TrainRemoteItem && car.m_20148_().equals(TrainRemoteItem.linked(s))) {
                     holds = true;
                  }
               }

               if (holds) {
                  TrainRoute route = car.route();
                  String name = packet.name == null ? "" : packet.name.trim();
                  route.name = name.substring(0, Math.min(name.length(), 24));
                  if (!route.name.isEmpty()) {
                     car.m_6593_(Component.m_237113_(route.name));
                  } else {
                     car.m_6593_(null);
                  }

                  player.m_6330_((SoundEvent)SoundEvents.f_12216_.m_203334_(), SoundSource.PLAYERS, 0.8F, 1.6F);
                  switch (packet.action) {
                     case 1:
                        if (route.stops.isEmpty()) {
                           player.m_5661_(Component.m_237115_("message.beautifuldecor.train_remote.no_route"), true);
                        } else {
                           route.start();
                           player.m_5661_(Component.m_237110_("message.beautifuldecor.train_remote.auto_on", new Object[]{route.name}), true);
                        }
                        break;
                     case 2:
                        route.stop();
                        player.m_5661_(Component.m_237110_("message.beautifuldecor.train_remote.auto_off", new Object[]{route.name}), true);
                        break;
                     case 3:
                        route.clear();
                        player.m_5661_(Component.m_237110_("message.beautifuldecor.train_remote.cleared", new Object[]{route.name}), true);
                        break;
                     default:
                        player.m_5661_(Component.m_237110_("message.beautifuldecor.train_remote.saved", new Object[]{route.name}), true);
                  }
               }
            }
         }
      });
      context.setPacketHandled(true);
   }
}
