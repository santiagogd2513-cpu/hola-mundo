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
      super(new Properties().stacksTo(1));
   }

   public static ItemStack make(int number, int cls, int draw) {
      ItemStack stack = new ItemStack((ItemLike)ModItems.LOTTERY_TICKET.get());
      CompoundTag tag = stack.getOrCreateTag();
      tag.putInt("Number", number);
      tag.putInt("Class", cls);
      tag.putInt("Draw", draw);
      return stack;
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      CompoundTag tag = stack.getTag();
      if (tag != null && tag.contains("Number")) {
         tooltip.add(
            Component.translatable(
                  "item.beautifuldecor.lottery_ticket.info",
                  new Object[]{String.format("%03d", tag.getInt("Number")), String.valueOf((char)(65 + tag.getInt("Class"))), tag.getInt("Draw")}
               )
               .withStyle(ChatFormatting.GOLD)
         );
      }
   }
}
