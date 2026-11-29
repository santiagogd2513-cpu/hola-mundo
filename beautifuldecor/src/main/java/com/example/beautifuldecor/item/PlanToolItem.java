package com.example.beautifuldecor.item;

import com.example.beautifuldecor.client.ClientHooks;
import com.example.beautifuldecor.plan.PlanServer;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class PlanToolItem extends Item {
   public PlanToolItem() {
      super(new Properties().stacksTo(1));
   }

   public InteractionResult useOn(UseOnContext context) {
      Level level = context.getLevel();
      if (!level.isClientSide && context.getPlayer() instanceof ServerPlayer player) {
         BlockPos pos = context.getClickedPos();
         PlanServer.clickCorner(player, pos);
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openPlanScreen());
      }

      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
   }

   public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
      return false;
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("item.beautifuldecor.plan_tool.tip1"));
      tooltip.add(Component.translatable("item.beautifuldecor.plan_tool.tip2"));
      tooltip.add(Component.translatable("item.beautifuldecor.plan_tool.tip3"));
   }
}
