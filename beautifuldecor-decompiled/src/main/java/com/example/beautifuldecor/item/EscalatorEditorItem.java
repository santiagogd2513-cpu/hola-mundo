package com.example.beautifuldecor.item;

import com.example.beautifuldecor.block.EscalatorBlock;
import com.example.beautifuldecor.client.ClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class EscalatorEditorItem extends Item {
   public EscalatorEditorItem(Properties properties) {
      super(properties);
   }

   public InteractionResult m_6225_(UseOnContext ctx) {
      BlockPos pos = ctx.m_8083_();
      if (!(ctx.m_43725_().m_8055_(pos).m_60734_() instanceof EscalatorBlock)) {
         return InteractionResult.PASS;
      } else {
         if (ctx.m_43725_().f_46443_) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openEscalatorScreen(pos));
         }

         return InteractionResult.m_19078_(ctx.m_43725_().f_46443_);
      }
   }
}
