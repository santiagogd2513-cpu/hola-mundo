package com.example.beautifuldecor.item;

import com.example.beautifuldecor.init.ModItems;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public class LotteryTicketItem extends Item {
   public LotteryTicketItem() {
      super(new Properties().m_41487_(1));
   }

   public static ItemStack make(int number, int cls, int draw) {
      ItemStack stack = new ItemStack((ItemLike)ModItems.LOTTERY_TICKET.get());
      CompoundTag tag = stack.m_41784_();
      tag.m_128405_("Number", number);
      tag.m_128405_("Class", cls);
      tag.m_128405_("Draw", draw);
      return stack;
   }

   public void m_7373_(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      CompoundTag tag = stack.m_41783_();
      if (tag != null && tag.m_128441_("Number")) {
         tooltip.add(
            Component.m_237110_(
                  "item.beautifuldecor.lottery_ticket.info",
                  new Object[]{String.format("%03d", tag.m_128451_("Number")), String.valueOf((char)(65 + tag.m_128451_("Class"))), tag.m_128451_("Draw")}
               )
               .m_130940_(ChatFormatting.GOLD)
         );
      }
   }
}
