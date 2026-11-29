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
   private Block to = Blocks.f_50069_;
   private int fromY;
   private int toY;
   private int boxLeft;

   public PlanFillScreen(boolean replace) {
      this(replace, null);
   }

   public PlanFillScreen(boolean replace, @Nullable Block presetTo) {
      super(Component.m_237115_(replace ? "gui.beautifuldecor.plan.replace_title" : "gui.beautifuldecor.plan.fill_title"));
      this.replace = replace;
      if (presetTo != null) {
         this.to = presetTo;
      }
   }

   public boolean m_7043_() {
      return false;
   }

   private static Component name(@Nullable Block b) {
      return (Component)(b == null ? Component.m_237115_("gui.beautifuldecor.plan.any_block") : PlanNames.name(b));
   }

   protected void m_7856_() {
      super.m_7856_();
      int left = (this.f_96543_ - 220) / 2;
      int y = Math.max(4, this.f_96544_ / 2 - 62) + 22;
      this.boxLeft = left;
      if (this.replace) {
         this.fromY = y;
         this.m_142416_(
            DarkButton.of(
                  Component.m_237110_("gui.beautifuldecor.plan.replace_from", new Object[]{name(this.from)}),
                  b -> this.f_96541_.m_91152_(new PlanBlockPickerScreen(this, true, blk -> this.from = blk))
               )
               .bounds(left, y, 220, 20)
               .build()
         );
         y += 24;
      }

      this.toY = y;
      this.m_142416_(
         DarkButton.of(
               Component.m_237110_(this.replace ? "gui.beautifuldecor.plan.replace_to" : "gui.beautifuldecor.plan.fill_with", new Object[]{name(this.to)}),
               b -> this.f_96541_.m_91152_(new PlanBlockPickerScreen(this, false, blk -> this.to = blk))
            )
            .bounds(left, y, 220, 20)
            .build()
      );
      y += 30;
      Button apply = (Button)this.m_142416_(DarkButton.of(Component.m_237115_("gui.beautifuldecor.plan.apply"), b -> {
         String toId = BuiltInRegistries.f_256975_.m_7981_(this.to).toString();
         if (this.replace) {
            PlanClient.sendText(PlanServer.Action.REPLACE, this.from == null ? "*" : BuiltInRegistries.f_256975_.m_7981_(this.from).toString(), toId);
         } else {
            PlanClient.sendText(PlanServer.Action.FILL, toId, "");
         }

         this.f_96541_.m_91152_(null);
      }).bounds(left, y, 108, 20).build());
      apply.f_93623_ = PlanClient.hasSelection();
      this.m_142416_(
         DarkButton.of(Component.m_237115_("gui.beautifuldecor.plan.back"), b -> this.f_96541_.m_91152_(new PlanScreen()))
            .bounds(left + 110 + 2, y, 108, 20)
            .build()
      );
   }

   public void m_88315_(GuiGraphics gui, int mouseX, int mouseY, float partial) {
      int top = Math.max(4, this.f_96544_ / 2 - 62);
      DarkUi.backdrop(gui, this.f_96543_, this.f_96544_, this.boxLeft - 10, top - 8, 240, this.replace ? 142 : 118);
      gui.m_280653_(this.f_96547_, this.f_96539_, this.f_96543_ / 2, top, -13058568);
      if (!PlanClient.hasSelection()) {
         gui.m_280653_(this.f_96547_, Component.m_237115_("hud.beautifuldecor.plan.no_selection"), this.f_96543_ / 2, top + 100, -44462);
      }

      super.m_88315_(gui, mouseX, mouseY, partial);
      if (this.replace && this.from != null && this.from != Blocks.f_50016_) {
         gui.m_280480_(new ItemStack(this.from.m_5456_()), this.boxLeft + 220 - 20, this.fromY + 2);
      }

      if (this.to != Blocks.f_50016_) {
         gui.m_280480_(new ItemStack(this.to.m_5456_()), this.boxLeft + 220 - 20, this.toY + 2);
      }
   }
}
