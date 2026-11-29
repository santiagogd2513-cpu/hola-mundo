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
      this.pos = buf.readBlockPos();
      this.path = buf.readUtf(1024);
      this.play = buf.readBoolean();
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.pos);
      buf.writeUtf(this.path, 1024);
      buf.writeBoolean(this.play);
   }

   public void handle(Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> {
         ServerPlayer player = ctx.get().getSender();
         if (player != null) {
            if (!(player.distanceToSqr(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) > 64.0)) {
               TelevisionBlock.applyPath(player.level(), this.pos, this.path, this.play);
            }
         }
      });
      ctx.get().setPacketHandled(true);
   }
}
