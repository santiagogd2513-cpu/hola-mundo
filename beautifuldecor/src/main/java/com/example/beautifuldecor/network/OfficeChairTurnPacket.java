package com.example.beautifuldecor.network;

import com.example.beautifuldecor.block.ModBlock;
import com.example.beautifuldecor.entity.SeatEntity;
import com.example.beautifuldecor.init.ModBlocks;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkEvent.Context;

public class OfficeChairTurnPacket {
   private final int turn;

   public OfficeChairTurnPacket(int turn) {
      this.turn = turn < 0 ? -1 : 1;
   }

   public static OfficeChairTurnPacket decode(FriendlyByteBuf buffer) {
      return new OfficeChairTurnPacket(buffer.readInt());
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeInt(this.turn);
   }

   public static void handle(OfficeChairTurnPacket packet, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null && player.getVehicle() instanceof SeatEntity seat) {
            BlockPos anchor = seat.getAnchorPos();
            if (anchor != null) {
               BlockState state = player.serverLevel().getBlockState(anchor);
               if (state.is((Block)ModBlocks.OFFICE_CHAIR.get())) {
                  Direction facing = (Direction)state.getValue(ModBlock.FACING);
                  Direction next = packet.turn < 0 ? facing.getCounterClockWise() : facing.getClockWise();
                  player.serverLevel().setBlock(anchor, (BlockState)state.setValue(ModBlock.FACING, next), 3);
               }
            }
         }
      });
      context.setPacketHandled(true);
   }
}
