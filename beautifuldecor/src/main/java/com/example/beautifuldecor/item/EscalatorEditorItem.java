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

   public InteractionResult useOn(UseOnContext ctx) {
      BlockPos pos = ctx.getClickedPos();
      if (!(ctx.getLevel().getBlockState(pos).getBlock() instanceof EscalatorBlock)) {
         return InteractionResult.PASS;
      } else {
         if (ctx.getLevel().isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openEscalatorScreen(pos));
         }

         return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
      }
   }
}
