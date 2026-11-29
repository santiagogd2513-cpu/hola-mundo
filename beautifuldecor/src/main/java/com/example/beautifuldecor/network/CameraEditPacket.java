package com.example.beautifuldecor.network;

import com.example.beautifuldecor.block.SecurityCameraBlock;
import com.example.beautifuldecor.block.entity.SecurityCameraBlockEntity;
import com.example.beautifuldecor.camera.CameraInfo;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent.Context;

public class CameraEditPacket {
   public static final double REACH = 10.0;
   private final BlockPos pos;
   private final String name;
   private final String description;
   private final boolean rotate;

   public CameraEditPacket(BlockPos pos, String name, String description, boolean rotate) {
      this.pos = pos;
      this.name = CameraInfo.clean(name, 32);
      this.description = CameraInfo.clean(description, 120);
      this.rotate = rotate;
   }

   public static CameraEditPacket decode(FriendlyByteBuf buf) {
      return new CameraEditPacket(buf.readBlockPos(), buf.readUtf(32), buf.readUtf(120), buf.readBoolean());
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.pos);
      buf.writeUtf(this.name, 32);
      buf.writeUtf(this.description, 120);
      buf.writeBoolean(this.rotate);
   }

   public static void handle(CameraEditPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(
         () -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
               ServerLevel level = player.serverLevel();
               if (level.isLoaded(packet.pos) && !(player.distanceToSqr(Vec3.atCenterOf(packet.pos)) > 100.0)) {
                  if (level.getBlockState(packet.pos).getBlock() instanceof SecurityCameraBlock
                     && level.getBlockEntity(packet.pos) instanceof SecurityCameraBlockEntity camera) {
                     camera.applyEdit(level, packet.name, packet.description, packet.rotate);
                  }
               }
            }
         }
      );
      context.setPacketHandled(true);
   }
}
