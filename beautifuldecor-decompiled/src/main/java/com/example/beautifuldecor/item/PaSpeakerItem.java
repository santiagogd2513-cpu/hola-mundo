package com.example.beautifuldecor.item;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public class PaSpeakerItem extends BlockItem {
   private static final String TAG = "Microphone";

   public PaSpeakerItem(Block block, Properties properties) {
      super(block, properties);
   }

   public static void setLink(ItemStack stack, BlockPos microphone) {
      stack.m_41784_().m_128356_("Microphone", microphone.m_121878_());
   }

   @Nullable
   public static BlockPos getLink(ItemStack stack) {
      return stack.m_41782_() && stack.m_41783_().m_128425_("Microphone", 4) ? BlockPos.m_122022_(stack.m_41783_().m_128454_("Microphone")) : null;
   }

   public boolean m_5812_(ItemStack stack) {
      return getLink(stack) != null || super.m_5812_(stack);
   }

   public void m_7373_(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      BlockPos link = getLink(stack);
      if (link != null) {
         tooltip.add(Component.m_237110_("tooltip.beautifuldecor.pa.speaker_linked", new Object[]{link.m_123341_(), link.m_123342_(), link.m_123343_()}));
      } else {
         tooltip.add(Component.m_237115_("tooltip.beautifuldecor.pa.speaker_hint"));
      }
   }
}
