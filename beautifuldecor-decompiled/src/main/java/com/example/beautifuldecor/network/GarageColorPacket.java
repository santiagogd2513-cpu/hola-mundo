package com.example.beautifuldecor.network;

import com.example.beautifuldecor.block.GarageDoorBlock;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class GarageColorPacket {
   private final BlockPos pos;
   private final int[] colors;

   public GarageColorPacket(BlockPos pos, int[] colors) {
      this.pos = pos;
      this.colors = (int[])colors.clone();
   }

   public static GarageColorPacket decode(FriendlyByteBuf buf) {
      BlockPos pos = buf.m_130135_();
      int[] colors = new int[8];

      for (int i = 0; i < colors.length; i++) {
         colors[i] = buf.readInt() & 16777215;
      }

      return new GarageColorPacket(pos, colors);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130064_(this.pos);

      for (int color : this.colors) {
         buf.writeInt(color);
      }
   }

   public static void handle(GarageColorPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(
         () -> {
            ServerPlayer player = context.getSender();
            if (player != null && player.m_9236_() instanceof ServerLevel level) {
               if (level.m_46749_(packet.pos)
                  && !(player.m_20275_(packet.pos.m_123341_() + 0.5, packet.pos.m_123342_() + 0.5, packet.pos.m_123343_() + 0.5) > 400.0)) {
                  GarageDoorBlock.applyColors(level, packet.pos, packet.colors);
               }
            }
         }
      );
      context.setPacketHandled(true);
   }
}
