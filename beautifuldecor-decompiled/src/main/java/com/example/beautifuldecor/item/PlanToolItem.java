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
      super(new Properties().m_41487_(1));
   }

   public InteractionResult m_6225_(UseOnContext context) {
      Level level = context.m_43725_();
      if (!level.f_46443_ && context.m_43723_() instanceof ServerPlayer player) {
         BlockPos pos = context.m_8083_();
         PlanServer.clickCorner(player, pos);
      }

      return InteractionResult.m_19078_(level.f_46443_);
   }

   public InteractionResultHolder<ItemStack> m_7203_(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.m_21120_(hand);
      if (level.f_46443_) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openPlanScreen());
      }

      return InteractionResultHolder.m_19092_(stack, level.f_46443_);
   }

   public boolean m_6777_(BlockState state, Level level, BlockPos pos, Player player) {
      return false;
   }

   public void m_7373_(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.m_237115_("item.beautifuldecor.plan_tool.tip1"));
      tooltip.add(Component.m_237115_("item.beautifuldecor.plan_tool.tip2"));
      tooltip.add(Component.m_237115_("item.beautifuldecor.plan_tool.tip3"));
   }
}
