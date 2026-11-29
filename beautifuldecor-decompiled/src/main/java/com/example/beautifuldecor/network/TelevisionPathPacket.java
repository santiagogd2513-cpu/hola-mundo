package com.example.beautifuldecor.network;

import com.example.beautifuldecor.block.TelevisionBlock;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class TelevisionPathPacket {
   public static final int MAX_PATH = 1024;
   private final BlockPos pos;
   private final String path;
   private final boolean play;

   public TelevisionPathPacket(BlockPos pos, String path, boolean play) {
      this.pos = pos;
      this.path = path == null ? "" : path;
      this.play = play;
   }

   public TelevisionPathPacket(FriendlyByteBuf buf) {
      this.pos = buf.m_130135_();
      this.path = buf.m_130136_(1024);
      this.play = buf.readBoolean();
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130064_(this.pos);
      buf.m_130072_(this.path, 1024);
      buf.writeBoolean(this.play);
   }

   public void handle(Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> {
         ServerPlayer player = ctx.get().getSender();
         if (player != null) {
            if (!(player.m_20275_(this.pos.m_123341_() + 0.5, this.pos.m_123342_() + 0.5, this.pos.m_123343_() + 0.5) > 64.0)) {
               TelevisionBlock.applyPath(player.m_9236_(), this.pos, this.path, this.play);
            }
         }
      });
      ctx.get().setPacketHandled(true);
   }
}
