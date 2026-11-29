package com.example.beautifuldecor.network;

import com.example.beautifuldecor.block.SecurityMonitorBlock;
import com.example.beautifuldecor.block.entity.SecurityMonitorBlockEntity;
import com.example.beautifuldecor.camera.SecurityCameraHub;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent.Context;

public class MonitorSelectPacket {
   private final BlockPos monitor;
   private final boolean hasCamera;
   private final BlockPos camera;

   private MonitorSelectPacket(BlockPos monitor, boolean hasCamera, BlockPos camera) {
      this.monitor = monitor;
      this.hasCamera = hasCamera;
      this.camera = camera;
   }

   public static MonitorSelectPacket show(BlockPos monitor, BlockPos camera) {
      return new MonitorSelectPacket(monitor, true, camera);
   }

   public static MonitorSelectPacket off(BlockPos monitor) {
      return new MonitorSelectPacket(monitor, false, BlockPos.f_121853_);
   }

   public static MonitorSelectPacket decode(FriendlyByteBuf buf) {
      BlockPos monitor = buf.m_130135_();
      boolean has = buf.readBoolean();
      return new MonitorSelectPacket(monitor, has, has ? buf.m_130135_() : BlockPos.f_121853_);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130064_(this.monitor);
      buf.writeBoolean(this.hasCamera);
      if (this.hasCamera) {
         buf.m_130064_(this.camera);
      }
   }

   public static void handle(MonitorSelectPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            ServerLevel level = player.m_284548_();
            BlockPos pos = packet.monitor;
            if (level.m_46749_(pos) && !(player.m_20238_(Vec3.m_82512_(pos)) > 100.0)) {
               if (level.m_8055_(pos).m_60734_() instanceof SecurityMonitorBlock && level.m_7702_(pos) instanceof SecurityMonitorBlockEntity monitor) {
                  if (!packet.hasCamera) {
                     monitor.setCamera(null);
                  } else if (SecurityCameraHub.get(level).contains(packet.camera)) {
                     monitor.setCamera(packet.camera);
                  }
               }
            }
         }
      });
      context.setPacketHandled(true);
   }
}
