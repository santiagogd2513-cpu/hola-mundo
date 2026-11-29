package com.example.beautifuldecor.client;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public class PlanRecentScreen extends Screen {
   private static final int W = 220;
   private static final int ROW = 20;
   private final Screen parent;
   private final Consumer<Block> onPick;

   public PlanRecentScreen(Screen parent, Consumer<Block> onPick) {
      super(Component.translatable("gui.beautifuldecor.plan.recent_list"));
      this.parent = parent;
      this.onPick = onPick;
   }

   public boolean isPauseScreen() {
      return false;
   }

   protected void init() {
      super.init();
      List<Block> recent = PlanBlockPickerScreen.recentList();
      int left = (this.width - 220) / 2;
      int top = Math.max(20, this.height / 2 - (recent.size() * 20 + 30) / 2);

      for (int i = 0; i < recent.size(); i++) {
         Block block = recent.get(i);
         int y = top + i * 20;
         this.addRenderableWidget(DarkButton.of(PlanNames.name(block), b -> this.onPick.accept(block)).bounds(left, y, 220, 18).build());
      }

      int backY = top + recent.size() * 20 + 6;
      this.addRenderableWidget(
         DarkButton.of(Component.translatable("gui.beautifuldecor.plan.back"), b -> this.minecraft.setScreen(this.parent)).bounds(left, backY, 220, 18).build()
      );
   }

   public void render(GuiGraphics gui, int mouseX, int mouseY, float partial) {
      List<Block> recent = PlanBlockPickerScreen.recentList();
      int left = (this.width - 220) / 2;
      int top = Math.max(20, this.height / 2 - (recent.size() * 20 + 30) / 2);
      DarkUi.backdrop(gui, this.width, this.height, left - 10, top - 26, 240, recent.size() * 20 + 56);
      gui.drawCenteredString(this.font, this.title, this.width / 2, top - 18, -13058568);
      if (recent.isEmpty()) {
         gui.drawCenteredString(this.font, Component.translatable("gui.beautifuldecor.plan.recent_empty"), this.width / 2, top + 6, -7563867);
      }

      super.render(gui, mouseX, mouseY, partial);

      for (int i = 0; i < recent.size(); i++) {
         Block block = recent.get(i);
         ItemStack stack = new ItemStack(block.asItem());
         if (!stack.isEmpty()) {
            gui.renderItem(stack, left + 220 - 20, top + i * 20);
         }
      }
   }
}
