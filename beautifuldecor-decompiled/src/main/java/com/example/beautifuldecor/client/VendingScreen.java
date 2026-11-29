package com.example.beautifuldecor.client;

import com.example.beautifuldecor.block.VendingMachineBlock;
import com.example.beautifuldecor.init.ModItems;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.VendingBuyPacket;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public class VendingScreen extends Screen {
   private static final int W = 210;
   private final BlockPos pos;
   private VendingMachineBlock machine;

   public VendingScreen(BlockPos pos) {
      super(Component.m_237115_("gui.beautifuldecor.vending.title"));
      this.pos = pos;
   }

   public boolean m_7043_() {
      return false;
   }

   private int coins() {
      int n = 0;
      if (this.f_96541_ != null && this.f_96541_.f_91074_ != null) {
         for (ItemStack s : this.f_96541_.f_91074_.m_150109_().f_35974_) {
            if (s.m_150930_((Item)ModItems.COIN.get())) {
               n += s.m_41613_();
            }
         }
      }

      return n;
   }

   protected void m_7856_() {
      super.m_7856_();
      this.machine = this.f_96541_ != null
            && this.f_96541_.f_91073_ != null
            && this.f_96541_.f_91073_.m_8055_(this.pos).m_60734_() instanceof VendingMachineBlock vm
         ? vm
         : null;
      if (this.machine != null) {
         int left = (this.f_96543_ - 210) / 2;
         int top = Math.max(4, this.f_96544_ / 2 - 60);
         List<VendingMachineBlock.Product> products = this.machine.products();

         for (int i = 0; i < products.size(); i++) {
            int idx = i;
            VendingMachineBlock.Product p = products.get(i);
            Component label = Component.m_237115_(p.nameKey())
               .m_130946_(" — ")
               .m_7220_(Component.m_237110_("gui.beautifuldecor.vending.price", new Object[]{p.price()}));
            this.m_142416_(
               DarkButton.of(label, b -> ModMessages.CHANNEL.sendToServer(new VendingBuyPacket(this.pos, idx)))
                  .bounds(left + 24, top + 40 + i * 26, 186, 22)
                  .build()
            );
         }

         this.m_142416_(
            DarkButton.of(Component.m_237115_("gui.beautifuldecor.plan.close"), b -> this.m_7379_())
               .bounds(left, top + 40 + products.size() * 26 + 6, 210, 20)
               .build()
         );
      }
   }

   public void m_88315_(GuiGraphics gui, int mouseX, int mouseY, float partial) {
      gui.m_280509_(0, 0, this.f_96543_, this.f_96544_, -1275068416);
      int left = (this.f_96543_ - 210) / 2;
      int top = Math.max(4, this.f_96544_ / 2 - 60);
      boolean koka = this.machine != null && "koka".equals(this.machine.brand());
      int color = koka ? -1754827 : -12743681;
      DarkUi.panel(gui, left - 4, top - 4, 218, 152, 0);
      gui.m_280509_(left - 4, top - 4, left + 210 + 4, top + 12, color);
      gui.m_280653_(
         this.f_96547_,
         (Component)(this.machine == null
            ? this.f_96539_
            : Component.m_237115_(koka ? "block.beautifuldecor.vending_koka" : "block.beautifuldecor.vending_azulon")),
         this.f_96543_ / 2,
         top,
         -1
      );
      gui.m_280480_(new ItemStack((ItemLike)ModItems.COIN.get()), left, top + 16);
      gui.m_280614_(this.f_96547_, Component.m_237110_("gui.beautifuldecor.vending.coins", new Object[]{this.coins()}), left + 20, top + 21, -10929, true);
      if (this.machine != null) {
         List<VendingMachineBlock.Product> products = this.machine.products();

         for (int i = 0; i < products.size(); i++) {
            gui.m_280480_(new ItemStack((ItemLike)products.get(i).item().get()), left, top + 42 + i * 26);
         }
      }

      super.m_88315_(gui, mouseX, mouseY, partial);
      gui.m_280653_(this.f_96547_, Component.m_237115_("gui.beautifuldecor.vending.hint"), this.f_96543_ / 2, top + 40 + 78 + 18, -7563867);
   }
}
