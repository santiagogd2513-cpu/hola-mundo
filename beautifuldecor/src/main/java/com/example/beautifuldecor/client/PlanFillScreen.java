package com.example.beautifuldecor.client;

import com.example.beautifuldecor.plan.PlanServer;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public class PlanFillScreen extends Screen {
   private static final int W = 220;
   private final boolean replace;
   @Nullable
   private Block from;
   private Block to = Blocks.STONE;
   private int fromY;
   private int toY;
   private int boxLeft;

   public PlanFillScreen(boolean replace) {
      this(replace, null);
   }

   public PlanFillScreen(boolean replace, @Nullable Block presetTo) {
      super(Component.translatable(replace ? "gui.beautifuldecor.plan.replace_title" : "gui.beautifuldecor.plan.fill_title"));
      this.replace = replace;
      if (presetTo != null) {
         this.to = presetTo;
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   private static Component name(@Nullable Block b) {
      return (Component)(b == null ? Component.translatable("gui.beautifuldecor.plan.any_block") : PlanNames.name(b));
   }

   protected void init() {
      super.init();
      int left = (this.width - 220) / 2;
      int y = Math.max(4, this.height / 2 - 62) + 22;
      this.boxLeft = left;
      if (this.replace) {
         this.fromY = y;
         this.addRenderableWidget(
            DarkButton.of(
                  Component.translatable("gui.beautifuldecor.plan.replace_from", new Object[]{name(this.from)}),
                  b -> this.minecraft.setScreen(new PlanBlockPickerScreen(this, true, blk -> this.from = blk))
               )
               .bounds(left, y, 220, 20)
               .build()
         );
         y += 24;
      }

      this.toY = y;
      this.addRenderableWidget(
         DarkButton.of(
               Component.translatable(this.replace ? "gui.beautifuldecor.plan.replace_to" : "gui.beautifuldecor.plan.fill_with", new Object[]{name(this.to)}),
               b -> this.minecraft.setScreen(new PlanBlockPickerScreen(this, false, blk -> this.to = blk))
            )
            .bounds(left, y, 220, 20)
            .build()
      );
      y += 30;
      Button apply = (Button)this.addRenderableWidget(DarkButton.of(Component.translatable("gui.beautifuldecor.plan.apply"), b -> {
         String toId = BuiltInRegistries.BLOCK.getKey(this.to).toString();
         if (this.replace) {
            PlanClient.sendText(PlanServer.Action.REPLACE, this.from == null ? "*" : BuiltInRegistries.BLOCK.getKey(this.from).toString(), toId);
         } else {
            PlanClient.sendText(PlanServer.Action.FILL, toId, "");
         }

         this.minecraft.setScreen(null);
      }).bounds(left, y, 108, 20).build());
      apply.active = PlanClient.hasSelection();
      this.addRenderableWidget(
         DarkButton.of(Component.translatable("gui.beautifuldecor.plan.back"), b -> this.minecraft.setScreen(new PlanScreen()))
            .bounds(left + 110 + 2, y, 108, 20)
            .build()
      );
   }

   public void render(GuiGraphics gui, int mouseX, int mouseY, float partial) {
      int top = Math.max(4, this.height / 2 - 62);
      DarkUi.backdrop(gui, this.width, this.height, this.boxLeft - 10, top - 8, 240, this.replace ? 142 : 118);
      gui.drawCenteredString(this.font, this.title, this.width / 2, top, -13058568);
      if (!PlanClient.hasSelection()) {
         gui.drawCenteredString(this.font, Component.translatable("hud.beautifuldecor.plan.no_selection"), this.width / 2, top + 100, -44462);
      }

      super.render(gui, mouseX, mouseY, partial);
      if (this.replace && this.from != null && this.from != Blocks.AIR) {
         gui.renderItem(new ItemStack(this.from.asItem()), this.boxLeft + 220 - 20, this.fromY + 2);
      }

      if (this.to != Blocks.AIR) {
         gui.renderItem(new ItemStack(this.to.asItem()), this.boxLeft + 220 - 20, this.toY + 2);
      }
   }
}
