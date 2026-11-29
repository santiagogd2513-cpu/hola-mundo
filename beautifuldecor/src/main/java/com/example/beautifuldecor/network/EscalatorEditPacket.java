package com.example.beautifuldecor.network;

import com.example.beautifuldecor.block.EscalatorBlock;
import com.example.beautifuldecor.init.ModItems;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkEvent.Context;

public class EscalatorEditPacket {
   private final BlockPos pos;
   private final boolean reverse;
   private final int speed;

   public EscalatorEditPacket(BlockPos pos, boolean reverse, int speed) {
      this.pos = pos;
      this.reverse = reverse;
      this.speed = speed;
   }

   public static EscalatorEditPacket decode(FriendlyByteBuf buf) {
      return new EscalatorEditPacket(buf.readBlockPos(), buf.readBoolean(), buf.readVarInt());
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.pos);
      buf.writeBoolean(this.reverse);
      buf.writeVarInt(this.speed);
   }

   public static void handle(EscalatorEditPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(
         () -> {
            ServerPlayer player = context.getSender();
            if (player != null
               && !(player.distanceToSqr(packet.pos.getX() + 0.5, packet.pos.getY() + 0.5, packet.pos.getZ() + 0.5) > 4096.0)
               && player.level() instanceof ServerLevel level
               && level.isLoaded(packet.pos)
               && (player.getMainHandItem().is((Item)ModItems.ESCALATOR_EDITOR.get()) || player.getOffhandItem().is((Item)ModItems.ESCALATOR_EDITOR.get()))) {
               Set<BlockPos> chain = EscalatorBlock.chain(level, packet.pos);
               int speed = Mth.clamp(packet.speed, 1, 5);

               for (BlockPos p : chain) {
                  BlockState s = level.getBlockState(p);
                  if (s.getBlock() instanceof EscalatorBlock) {
                     level.setBlock(p, (BlockState)((BlockState)s.setValue(EscalatorBlock.REVERSE, packet.reverse)).setValue(EscalatorBlock.SPEED, speed), 3);
                  }
               }

               player.displayClientMessage(Component.translatable("message.beautifuldecor.escalator.applied", new Object[]{chain.size()}), true);
            }
         }
      );
      context.setPacketHandled(true);
   }
}
