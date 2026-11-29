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
      return new ElevatorCallPacket(buf.m_130135_(), buf.m_130135_());
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130064_(this.displayPos);
      buf.m_130064_(this.target);
   }

   public static void handle(ElevatorCallPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(
         () -> {
            ServerPlayer player = context.getSender();
            if (player != null && player.m_9236_() instanceof ServerLevel level) {
               BlockPos var8 = packet.displayPos;
               if (level.m_46749_(var8) && !(player.m_20275_(var8.m_123341_() + 0.5, var8.m_123342_() + 0.5, var8.m_123343_() + 0.5) > 100.0)) {
                  if (level.m_7702_(var8) instanceof ElevatorDisplayBlockEntity be && be.getController() != null) {
                     BlockPos controller = be.getController();
                     int axis = ElevatorShaft.lineAxis(controller, packet.target);
                     if (axis != -1
                        && ElevatorLines.inRange(axis, controller.m_123341_(), controller.m_123343_(), packet.target.m_123341_(), packet.target.m_123343_())) {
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
