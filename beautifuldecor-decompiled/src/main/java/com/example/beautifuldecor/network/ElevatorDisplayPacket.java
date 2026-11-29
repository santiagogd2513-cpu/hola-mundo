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
      BlockPos displayPos = buf.m_130135_();
      int own = buf.m_130242_() - 1;
      boolean moving = buf.readBoolean();
      int count = buf.m_130242_();
      List<ElevatorDisplayPacket.FloorEntry> floors = new ArrayList<>(count);

      for (int i = 0; i < count; i++) {
         floors.add(new ElevatorDisplayPacket.FloorEntry(buf.m_130135_(), buf.m_130136_(64), buf.readBoolean(), buf.readByte()));
      }

      return new ElevatorDisplayPacket(displayPos, floors, own, moving);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130064_(this.displayPos);
      buf.m_130130_(this.ownFloor + 1);
      buf.writeBoolean(this.moving);
      buf.m_130130_(this.floors.size());

      for (ElevatorDisplayPacket.FloorEntry floor : this.floors) {
         buf.m_130064_(floor.pos());
         buf.m_130072_(floor.name(), 64);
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
