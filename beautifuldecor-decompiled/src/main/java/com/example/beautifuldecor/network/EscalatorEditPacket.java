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
      return new EscalatorEditPacket(buf.m_130135_(), buf.readBoolean(), buf.m_130242_());
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130064_(this.pos);
      buf.writeBoolean(this.reverse);
      buf.m_130130_(this.speed);
   }

   public static void handle(EscalatorEditPacket packet, Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(
         () -> {
            ServerPlayer player = context.getSender();
            if (player != null
               && !(player.m_20275_(packet.pos.m_123341_() + 0.5, packet.pos.m_123342_() + 0.5, packet.pos.m_123343_() + 0.5) > 4096.0)
               && player.m_9236_() instanceof ServerLevel level
               && level.m_46749_(packet.pos)
               && (player.m_21205_().m_150930_((Item)ModItems.ESCALATOR_EDITOR.get()) || player.m_21206_().m_150930_((Item)ModItems.ESCALATOR_EDITOR.get()))) {
               Set<BlockPos> chain = EscalatorBlock.chain(level, packet.pos);
               int speed = Mth.m_14045_(packet.speed, 1, 5);

               for (BlockPos p : chain) {
                  BlockState s = level.m_8055_(p);
                  if (s.m_60734_() instanceof EscalatorBlock) {
                     level.m_7731_(p, (BlockState)((BlockState)s.m_61124_(EscalatorBlock.REVERSE, packet.reverse)).m_61124_(EscalatorBlock.SPEED, speed), 3);
                  }
               }

               player.m_5661_(Component.m_237110_("message.beautifuldecor.escalator.applied", new Object[]{chain.size()}), true);
            }
         }
      );
      context.setPacketHandled(true);
   }
}
