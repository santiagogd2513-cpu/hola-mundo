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
      super(Component.translatable("gui.beautifuldecor.escalator.title"));
      this.pos = pos;
      if (Minecraft.getInstance().level != null) {
         BlockState s = Minecraft.getInstance().level.getBlockState(pos);
         if (s.getBlock() instanceof EscalatorBlock) {
            this.reverse = (Boolean)s.getValue(EscalatorBlock.REVERSE);
            this.speed = (Integer)s.getValue(EscalatorBlock.SPEED);
         }
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   private Component dirLabel() {
      return Component.translatable(
         "gui.beautifuldecor.escalator.direction",
         new Object[]{Component.translatable(this.reverse ? "gui.beautifuldecor.escalator.down" : "gui.beautifuldecor.escalator.up")}
      );
   }

   protected void init() {
      super.init();
      int left = (this.width - 200) / 2;
      int top = Math.max(8, this.height / 2 - 55) + 20;
      this.dirButton = (Button)this.addRenderableWidget(DarkButton.of(this.dirLabel(), b -> {
         this.reverse = !this.reverse;
         b.setMessage(this.dirLabel());
      }).bounds(left, top, 200, 22).build());
      this.minus = (Button)this.addRenderableWidget(DarkButton.of(Component.literal("−"), b -> {
         this.speed = Math.max(1, this.speed - 1);
         this.refresh();
      }).bounds(left, top + 30, 30, 22).build());
      this.plus = (Button)this.addRenderableWidget(DarkButton.of(Component.literal("+"), b -> {
         this.speed = Math.min(5, this.speed + 1);
         this.refresh();
      }).bounds(left + 200 - 30, top + 30, 30, 22).build());
      this.addRenderableWidget(DarkButton.of(Component.translatable("gui.beautifuldecor.escalator.apply"), b -> {
         ModMessages.CHANNEL.sendToServer(new EscalatorEditPacket(this.pos, this.reverse, this.speed));
         this.onClose();
      }).bounds(left, top + 62, 200, 22).build());
      this.addRenderableWidget(DarkButton.of(Component.translatable("gui.beautifuldecor.plan.close"), b -> this.onClose()).bounds(left, top + 90, 200, 20).build());
      this.refresh();
   }

   private void refresh() {
      if (this.minus != null) {
         this.minus.active = this.speed > 1;
         this.plus.active = this.speed < 5;
      }
   }

   public void render(GuiGraphics gui, int mouseX, int mouseY, float partial) {
      int left = (this.width - 200) / 2;
      int top = Math.max(8, this.height / 2 - 55);
      DarkUi.backdrop(gui, this.width, this.height, left - 10, top - 8, 220, 148);
      gui.drawCenteredString(this.font, this.title, this.width / 2, top + 2, -13058568);
      super.render(gui, mouseX, mouseY, partial);
      int cy = top + 20 + 30 + 7;
      gui.drawCenteredString(this.font, Component.translatable("gui.beautifuldecor.escalator.speed", new Object[]{this.speed}), this.width / 2, cy, -1512720);

      for (int i = 0; i < 5; i++) {
         gui.fill(left + 40 + i * 24, cy + 12, left + 40 + i * 24 + 20, cy + 15, i < this.speed ? -13058568 : -13880772);
      }
   }
}
