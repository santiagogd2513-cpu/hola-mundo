package com.example.beautifuldecor.network;

import com.example.beautifuldecor.entity.CraneEntity;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class CraneButtonPacket {
   public final int action;

   public CraneButtonPacket(int action) {
      this.action = action;
   }

   public static void encode(CraneButtonPacket p, FriendlyByteBuf buf) {
      buf.writeVarInt(p.action);
   }

   public static CraneButtonPacket decode(FriendlyByteBuf buf) {
      return new CraneButtonPacket(buf.readVarInt());
   }

   public static void handle(CraneButtonPacket p, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null && player.getVehicle() instanceof CraneEntity crane) {
            crane.pressButton(player, p.action);
         }
      });
      context.setPacketHandled(true);
   }
}
