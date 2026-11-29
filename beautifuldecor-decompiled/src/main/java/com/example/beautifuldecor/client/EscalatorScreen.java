package com.example.beautifuldecor.client;

import com.example.beautifuldecor.block.EscalatorBlock;
import com.example.beautifuldecor.network.EscalatorEditPacket;
import com.example.beautifuldecor.network.ModMessages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

public class EscalatorScreen extends Screen {
   private static final int W = 200;
   private final BlockPos pos;
   private boolean reverse;
   private int speed = 3;
   private Button dirButton;
   private Button minus;
   private Button plus;

   public EscalatorScreen(BlockPos pos) {
      super(Component.m_237115_("gui.beautifuldecor.escalator.title"));
      this.pos = pos;
      if (Minecraft.m_91087_().f_91073_ != null) {
         BlockState s = Minecraft.m_91087_().f_91073_.m_8055_(pos);
         if (s.m_60734_() instanceof EscalatorBlock) {
            this.reverse = (Boolean)s.m_61143_(EscalatorBlock.REVERSE);
            this.speed = (Integer)s.m_61143_(EscalatorBlock.SPEED);
         }
      }
   }

   public boolean m_7043_() {
      return false;
   }

   private Component dirLabel() {
      return Component.m_237110_(
         "gui.beautifuldecor.escalator.direction",
         new Object[]{Component.m_237115_(this.reverse ? "gui.beautifuldecor.escalator.down" : "gui.beautifuldecor.escalator.up")}
      );
   }

   protected void m_7856_() {
      super.m_7856_();
      int left = (this.f_96543_ - 200) / 2;
      int top = Math.max(8, this.f_96544_ / 2 - 55) + 20;
      this.dirButton = (Button)this.m_142416_(DarkButton.of(this.dirLabel(), b -> {
         this.reverse = !this.reverse;
         b.m_93666_(this.dirLabel());
      }).bounds(left, top, 200, 22).build());
      this.minus = (Button)this.m_142416_(DarkButton.of(Component.m_237113_("−"), b -> {
         this.speed = Math.max(1, this.speed - 1);
         this.refresh();
      }).bounds(left, top + 30, 30, 22).build());
      this.plus = (Button)this.m_142416_(DarkButton.of(Component.m_237113_("+"), b -> {
         this.speed = Math.min(5, this.speed + 1);
         this.refresh();
      }).bounds(left + 200 - 30, top + 30, 30, 22).build());
      this.m_142416_(DarkButton.of(Component.m_237115_("gui.beautifuldecor.escalator.apply"), b -> {
         ModMessages.CHANNEL.sendToServer(new EscalatorEditPacket(this.pos, this.reverse, this.speed));
         this.m_7379_();
      }).bounds(left, top + 62, 200, 22).build());
      this.m_142416_(DarkButton.of(Component.m_237115_("gui.beautifuldecor.plan.close"), b -> this.m_7379_()).bounds(left, top + 90, 200, 20).build());
      this.refresh();
   }

   private void refresh() {
      if (this.minus != null) {
         this.minus.f_93623_ = this.speed > 1;
         this.plus.f_93623_ = this.speed < 5;
      }
   }

   public void m_88315_(GuiGraphics gui, int mouseX, int mouseY, float partial) {
      int left = (this.f_96543_ - 200) / 2;
      int top = Math.max(8, this.f_96544_ / 2 - 55);
      DarkUi.backdrop(gui, this.f_96543_, this.f_96544_, left - 10, top - 8, 220, 148);
      gui.m_280653_(this.f_96547_, this.f_96539_, this.f_96543_ / 2, top + 2, -13058568);
      super.m_88315_(gui, mouseX, mouseY, partial);
      int cy = top + 20 + 30 + 7;
      gui.m_280653_(this.f_96547_, Component.m_237110_("gui.beautifuldecor.escalator.speed", new Object[]{this.speed}), this.f_96543_ / 2, cy, -1512720);

      for (int i = 0; i < 5; i++) {
         gui.m_280509_(left + 40 + i * 24, cy + 12, left + 40 + i * 24 + 20, cy + 15, i < this.speed ? -13058568 : -13880772);
      }
   }
}
