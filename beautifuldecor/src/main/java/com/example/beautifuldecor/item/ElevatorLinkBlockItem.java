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

public class ElevatorLinkBlockItem extends BlockItem {
   private static final String TAG = "ElevatorController";

   public ElevatorLinkBlockItem(Block block, Properties properties) {
      super(block, properties);
   }

   public static void setLink(ItemStack stack, Level level, BlockPos controller) {
      stack.getOrCreateTag().putLong("ElevatorController", controller.asLong());
   }

   @Nullable
   public static BlockPos getLink(ItemStack stack) {
      return stack.hasTag() && stack.getTag().contains("ElevatorController", 4)
         ? BlockPos.of(stack.getTag().getLong("ElevatorController"))
         : null;
   }

   public boolean isFoil(ItemStack stack) {
      return getLink(stack) != null || super.isFoil(stack);
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      BlockPos link = getLink(stack);
      if (link != null) {
         tooltip.add(Component.translatable("tooltip.beautifuldecor.elevator.linked", new Object[]{link.getX(), link.getY(), link.getZ()}));
      } else {
         tooltip.add(Component.translatable("tooltip.beautifuldecor.elevator.link_hint"));
      }
   }
}
