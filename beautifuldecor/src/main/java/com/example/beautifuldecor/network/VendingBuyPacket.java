package com.example.beautifuldecor.network;

import com.example.beautifuldecor.block.entity.VendingMachineBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class VendingBuyPacket {
   private final BlockPos pos;
   private final int index;

   public VendingBuyPacket(BlockPos pos, int index) {
      this.pos = pos;
      this.index = index;
   }

   public static VendingBuyPacket decode(FriendlyByteBuf buf) {
      return new VendingBuyPacket(buf.readBlockPos(), buf.readVarInt());
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.pos);
      buf.writeVarInt(this.index);
   }

   public static void handle(VendingBuyPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(
         () -> {
            ServerPlayer sender = context.getSender();
            if (sender != null
               && sender.distanceToSqr(packet.pos.getX() + 0.5, packet.pos.getY() + 1.0, packet.pos.getZ() + 0.5) <= 64.0
               && sender.level().isLoaded(packet.pos)
               && sender.level().getBlockEntity(packet.pos) instanceof VendingMachineBlockEntity be) {
               be.buy(sender, packet.index);
            }
         }
      );
      context.setPacketHandled(true);
   }
}
