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
      return new VendingBuyPacket(buf.m_130135_(), buf.m_130242_());
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130064_(this.pos);
      buf.m_130130_(this.index);
   }

   public static void handle(VendingBuyPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(
         () -> {
            ServerPlayer sender = context.getSender();
            if (sender != null
               && sender.m_20275_(packet.pos.m_123341_() + 0.5, packet.pos.m_123342_() + 1.0, packet.pos.m_123343_() + 0.5) <= 64.0
               && sender.m_9236_().m_46749_(packet.pos)
               && sender.m_9236_().m_7702_(packet.pos) instanceof VendingMachineBlockEntity be) {
               be.buy(sender, packet.index);
            }
         }
      );
      context.setPacketHandled(true);
   }
}
