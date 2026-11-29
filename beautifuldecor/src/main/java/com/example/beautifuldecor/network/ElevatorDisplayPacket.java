package com.example.beautifuldecor.network;

import com.example.beautifuldecor.client.ClientHooks;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class ElevatorDisplayPacket {
   public final BlockPos displayPos;
   public final List<ElevatorDisplayPacket.FloorEntry> floors;
   public final int ownFloor;
   public final boolean moving;

   public ElevatorDisplayPacket(BlockPos displayPos, List<ElevatorDisplayPacket.FloorEntry> floors, int ownFloor, boolean moving) {
      this.displayPos = displayPos;
      this.floors = floors;
      this.ownFloor = ownFloor;
      this.moving = moving;
   }

   public static ElevatorDisplayPacket decode(FriendlyByteBuf buf) {
      BlockPos displayPos = buf.readBlockPos();
      int own = buf.readVarInt() - 1;
      boolean moving = buf.readBoolean();
      int count = buf.readVarInt();
      List<ElevatorDisplayPacket.FloorEntry> floors = new ArrayList<>(count);

      for (int i = 0; i < count; i++) {
         floors.add(new ElevatorDisplayPacket.FloorEntry(buf.readBlockPos(), buf.readUtf(64), buf.readBoolean(), buf.readByte()));
      }

      return new ElevatorDisplayPacket(displayPos, floors, own, moving);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.displayPos);
      buf.writeVarInt(this.ownFloor + 1);
      buf.writeBoolean(this.moving);
      buf.writeVarInt(this.floors.size());

      for (ElevatorDisplayPacket.FloorEntry floor : this.floors) {
         buf.writeBlockPos(floor.pos());
         buf.writeUtf(floor.name(), 64);
         buf.writeBoolean(floor.cabinHere());
         buf.writeByte(floor.axis());
      }
   }

   public static void handle(ElevatorDisplayPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openElevatorDisplay(packet)));
      context.setPacketHandled(true);
   }

   public record FloorEntry(BlockPos pos, String name, boolean cabinHere, int axis) {
      public FloorEntry(BlockPos pos, String name, boolean cabinHere) {
         this(pos, name, cabinHere, 1);
      }
   }
}
