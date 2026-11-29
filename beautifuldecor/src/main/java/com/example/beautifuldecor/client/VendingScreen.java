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
      super(Component.translatable("gui.beautifuldecor.vending.title"));
      this.pos = pos;
   }

   public boolean isPauseScreen() {
      return false;
   }

   private int coins() {
      int n = 0;
      if (this.minecraft != null && this.minecraft.player != null) {
         for (ItemStack s : this.minecraft.player.getInventory().items) {
            if (s.is((Item)ModItems.COIN.get())) {
               n += s.getCount();
            }
         }
      }

      return n;
   }

   protected void init() {
      super.init();
      this.machine = this.minecraft != null
            && this.minecraft.level != null
            && this.minecraft.level.getBlockState(this.pos).getBlock() instanceof VendingMachineBlock vm
         ? vm
         : null;
      if (this.machine != null) {
         int left = (this.width - 210) / 2;
         int top = Math.max(4, this.height / 2 - 60);
         List<VendingMachineBlock.Product> products = this.machine.products();

         for (int i = 0; i < products.size(); i++) {
            int idx = i;
            VendingMachineBlock.Product p = products.get(i);
            Component label = Component.translatable(p.nameKey())
               .append(" — ")
               .append(Component.translatable("gui.beautifuldecor.vending.price", new Object[]{p.price()}));
            this.addRenderableWidget(
               DarkButton.of(label, b -> ModMessages.CHANNEL.sendToServer(new VendingBuyPacket(this.pos, idx)))
                  .bounds(left + 24, top + 40 + i * 26, 186, 22)
                  .build()
            );
         }

         this.addRenderableWidget(
            DarkButton.of(Component.translatable("gui.beautifuldecor.plan.close"), b -> this.onClose())
               .bounds(left, top + 40 + products.size() * 26 + 6, 210, 20)
               .build()
         );
      }
   }

   public void render(GuiGraphics gui, int mouseX, int mouseY, float partial) {
      gui.fill(0, 0, this.width, this.height, -1275068416);
      int left = (this.width - 210) / 2;
      int top = Math.max(4, this.height / 2 - 60);
      boolean koka = this.machine != null && "koka".equals(this.machine.brand());
      int color = koka ? -1754827 : -12743681;
      DarkUi.panel(gui, left - 4, top - 4, 218, 152, 0);
      gui.fill(left - 4, top - 4, left + 210 + 4, top + 12, color);
      gui.drawCenteredString(
         this.font,
         (Component)(this.machine == null
            ? this.title
            : Component.translatable(koka ? "block.beautifuldecor.vending_koka" : "block.beautifuldecor.vending_azulon")),
         this.width / 2,
         top,
         -1
      );
      gui.renderItem(new ItemStack((ItemLike)ModItems.COIN.get()), left, top + 16);
      gui.drawString(this.font, Component.translatable("gui.beautifuldecor.vending.coins", new Object[]{this.coins()}), left + 20, top + 21, -10929, true);
      if (this.machine != null) {
         List<VendingMachineBlock.Product> products = this.machine.products();

         for (int i = 0; i < products.size(); i++) {
            gui.renderItem(new ItemStack((ItemLike)products.get(i).item().get()), left, top + 42 + i * 26);
         }
      }

      super.render(gui, mouseX, mouseY, partial);
      gui.drawCenteredString(this.font, Component.translatable("gui.beautifuldecor.vending.hint"), this.width / 2, top + 40 + 78 + 18, -7563867);
   }
}
