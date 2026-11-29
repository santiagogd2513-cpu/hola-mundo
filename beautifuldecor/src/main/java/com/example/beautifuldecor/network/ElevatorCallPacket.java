package com.example.beautifuldecor.network;

import com.example.beautifuldecor.block.entity.ElevatorDisplayBlockEntity;
import com.example.beautifuldecor.elevator.ElevatorLines;
import com.example.beautifuldecor.elevator.ElevatorShaft;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class ElevatorCallPacket {
   private final BlockPos displayPos;
   private final BlockPos target;

   public ElevatorCallPacket(BlockPos displayPos, BlockPos target) {
      this.displayPos = displayPos;
      this.target = target;
   }

   public static ElevatorCallPacket decode(FriendlyByteBuf buf) {
      return new ElevatorCallPacket(buf.readBlockPos(), buf.readBlockPos());
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.displayPos);
      buf.writeBlockPos(this.target);
   }

   public static void handle(ElevatorCallPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(
         () -> {
            ServerPlayer player = context.getSender();
            if (player != null && player.level() instanceof ServerLevel level) {
               BlockPos var8 = packet.displayPos;
               if (level.isLoaded(var8) && !(player.distanceToSqr(var8.getX() + 0.5, var8.getY() + 0.5, var8.getZ() + 0.5) > 100.0)) {
                  if (level.getBlockEntity(var8) instanceof ElevatorDisplayBlockEntity be && be.getController() != null) {
                     BlockPos controller = be.getController();
                     int axis = ElevatorShaft.lineAxis(controller, packet.target);
                     if (axis != -1
                        && ElevatorLines.inRange(axis, controller.getX(), controller.getZ(), packet.target.getX(), packet.target.getZ())) {
                        ElevatorShaft.requestTrip(level, packet.target, controller, player);
                     }
                  }
               }
            }
         }
      );
      context.setPacketHandled(true);
   }
}
