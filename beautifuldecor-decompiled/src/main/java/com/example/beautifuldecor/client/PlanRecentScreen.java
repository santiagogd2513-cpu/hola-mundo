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
      super(Component.m_237115_("gui.beautifuldecor.plan.recent_list"));
      this.parent = parent;
      this.onPick = onPick;
   }

   public boolean m_7043_() {
      return false;
   }

   protected void m_7856_() {
      super.m_7856_();
      List<Block> recent = PlanBlockPickerScreen.recentList();
      int left = (this.f_96543_ - 220) / 2;
      int top = Math.max(20, this.f_96544_ / 2 - (recent.size() * 20 + 30) / 2);

      for (int i = 0; i < recent.size(); i++) {
         Block block = recent.get(i);
         int y = top + i * 20;
         this.m_142416_(DarkButton.of(PlanNames.name(block), b -> this.onPick.accept(block)).bounds(left, y, 220, 18).build());
      }

      int backY = top + recent.size() * 20 + 6;
      this.m_142416_(
         DarkButton.of(Component.m_237115_("gui.beautifuldecor.plan.back"), b -> this.f_96541_.m_91152_(this.parent)).bounds(left, backY, 220, 18).build()
      );
   }

   public void m_88315_(GuiGraphics gui, int mouseX, int mouseY, float partial) {
      List<Block> recent = PlanBlockPickerScreen.recentList();
      int left = (this.f_96543_ - 220) / 2;
      int top = Math.max(20, this.f_96544_ / 2 - (recent.size() * 20 + 30) / 2);
      DarkUi.backdrop(gui, this.f_96543_, this.f_96544_, left - 10, top - 26, 240, recent.size() * 20 + 56);
      gui.m_280653_(this.f_96547_, this.f_96539_, this.f_96543_ / 2, top - 18, -13058568);
      if (recent.isEmpty()) {
         gui.m_280653_(this.f_96547_, Component.m_237115_("gui.beautifuldecor.plan.recent_empty"), this.f_96543_ / 2, top + 6, -7563867);
      }

      super.m_88315_(gui, mouseX, mouseY, partial);

      for (int i = 0; i < recent.size(); i++) {
         Block block = recent.get(i);
         ItemStack stack = new ItemStack(block.m_5456_());
         if (!stack.m_41619_()) {
            gui.m_280480_(stack, left + 220 - 20, top + i * 20);
         }
      }
   }
}
