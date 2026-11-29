package com.example.beautifuldecor.item;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public class RadioSpeakerItem extends BlockItem {
   private static final String TAG_POS = "Radio";
   private static final String TAG_DIM = "RadioDim";

   public RadioSpeakerItem(Block block, Properties properties) {
      super(block, properties);
   }

   public static void setLink(ItemStack stack, BlockPos radio, ResourceLocation dimension) {
      stack.getOrCreateTag().putLong("Radio", radio.asLong());
      stack.getOrCreateTag().putString("RadioDim", dimension.toString());
   }

   @Nullable
   public static BlockPos getLink(ItemStack stack) {
      return stack.hasTag() && stack.getTag().contains("Radio", 4) ? BlockPos.of(stack.getTag().getLong("Radio")) : null;
   }

   @Nullable
   public static ResourceLocation getLinkDimension(ItemStack stack) {
      return stack.hasTag() && stack.getTag().contains("RadioDim", 8) ? ResourceLocation.tryParse(stack.getTag().getString("RadioDim")) : null;
   }

   public boolean isFoil(ItemStack stack) {
      return getLink(stack) != null || super.isFoil(stack);
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      BlockPos link = getLink(stack);
      if (link != null) {
         tooltip.add(Component.translatable("tooltip.beautifuldecor.radio.speaker_linked", new Object[]{link.getX(), link.getY(), link.getZ()}));
      } else {
         tooltip.add(Component.translatable("tooltip.beautifuldecor.radio.speaker_hint"));
      }
   }
}
