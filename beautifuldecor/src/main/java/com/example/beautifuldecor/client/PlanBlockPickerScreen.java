package com.example.beautifuldecor.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public class PlanBlockPickerScreen extends Screen {
   private static final int W = 250;
   private static final int ROW = 20;
   private static List<Block> all;
   private static final List<Block> RECENT = new ArrayList<>();
   private static final int RECENT_MAX = 10;
   private final Screen parent;
   private final boolean allowAny;
   private final Consumer<Block> onPick;
   private EditBox search;
   private String filter = "";
   private int page;
   private boolean hasSel;
   @Nullable
   private Block sel;
   private List<Block> shown = new ArrayList<>();
   private final List<AbstractWidget> listWidgets = new ArrayList<>();

   public static List<Block> recentList() {
      return new ArrayList<>(RECENT);
   }

   public PlanBlockPickerScreen(Screen parent, boolean allowAny, Consumer<Block> onPick) {
      super(Component.translatable("gui.beautifuldecor.plan.pick_title"));
      this.parent = parent;
      this.allowAny = allowAny;
      this.onPick = onPick;
   }

   private static List<Block> allBlocks() {
      if (all == null) {
         List<Block> list = new ArrayList<>();

         for (Block b : BuiltInRegistries.BLOCK) {
            if (b != Blocks.AIR) {
               list.add(b);
            }
         }

         list.sort(Comparator.comparing(bx -> PlanNames.text(bx).toLowerCase(Locale.ROOT)));
         list.add(0, Blocks.AIR);
         all = list;
      }

      return all;
   }

   public boolean isPauseScreen() {
      return false;
   }

   private int rows() {
      return Math.max(3, (this.height - 160) / 20);
   }

   protected void init() {
      super.init();
      int left = (this.width - 250) / 2;
      this.search = new EditBox(this.font, left, 18, 250, 16, Component.translatable("gui.beautifuldecor.plan.search"));
      this.search.setValue(this.filter);
      this.search.setResponder(s -> {
         this.filter = s.toLowerCase(Locale.ROOT);
         this.page = 0;
         this.refilter();
         this.rebuildList();
      });
      this.addRenderableWidget(this.search);
      this.setInitialFocus(this.search);
      this.refilter();
      this.rebuildList();
   }

   private void refilter() {
      this.shown = new ArrayList<>();

      for (Block b : allBlocks()) {
         if (this.filter.isEmpty()
            || PlanNames.text(b).toLowerCase(Locale.ROOT).contains(this.filter)
            || BuiltInRegistries.BLOCK.getKey(b).toString().contains(this.filter)) {
            this.shown.add(b);
         }
      }
   }

   private <T extends AbstractWidget> T track(T w) {
      this.listWidgets.add(w);
      return (T)this.addRenderableWidget(w);
   }

   private void rebuildList() {
      for (AbstractWidget w : this.listWidgets) {
         this.removeWidget(w);
      }

      this.listWidgets.clear();
      int left = (this.width - 250) / 2;
      int rows = this.rows();
      int offset = this.allowAny ? 1 : 0;
      int total = this.shown.size() + offset;
      int pages = Math.max(1, (total + rows - 1) / rows);
      this.page = Math.max(0, Math.min(this.page, pages - 1));

      for (int i = 0; i < rows; i++) {
         int idx = this.page * rows + i;
         if (idx >= total) {
            break;
         }

         int y = 40 + i * 20;
         if (this.allowAny && idx == 0) {
            this.track(DarkButton.of(Component.translatable("gui.beautifuldecor.plan.any_block"), b -> this.choose(null)).bounds(left, y, 250, 18).build());
         } else {
            Block block = this.shown.get(idx - offset);
            this.track(DarkButton.of(PlanNames.name(block), b -> this.choose(block)).bounds(left, y, 250, 18).build());
         }
      }

      int by = this.height - 44;
      int cw = 61;

      for (int i = 0; i < RECENT.size(); i++) {
         Block rb = RECENT.get(i);
         String label = this.font.plainSubstrByWidth(PlanNames.text(rb), cw - 6);
         this.track(
               DarkButton.of(Component.literal(label), b -> this.choose(rb))
                  .bounds(left + i % 4 * (cw + 2), this.height - 104 + i / 4 * 20, cw, 18)
                  .build()
            )
            .active = !this.hasSel || this.sel != rb;
      }

      Component doneLabel = this.hasSel
         ? Component.translatable(
            "gui.beautifuldecor.plan.done_with",
            new Object[]{this.sel == null ? Component.translatable("gui.beautifuldecor.plan.any_block") : PlanNames.name(this.sel)}
         )
         : Component.translatable("gui.beautifuldecor.plan.done");
      this.track(DarkButton.of(doneLabel, b -> this.done()).bounds(left, this.height - 64, 250, 18).build()).active = this.hasSel;
      this.track(DarkButton.of(Component.literal("<"), b -> {
         this.page--;
         this.rebuildList();
      }).bounds(left, by, 30, 18).build()).active = this.page > 0;
      this.track(DarkButton.of(Component.literal(">"), b -> {
         this.page++;
         this.rebuildList();
      }).bounds(left + 250 - 30, by, 30, 18).build()).active = this.page < pages - 1;
      this.track(
         DarkButton.of(Component.translatable("gui.beautifuldecor.plan.back"), b -> this.minecraft.setScreen(this.parent)).bounds(left + 34, by, 182, 18).build()
      );
   }

   private void choose(@Nullable Block block) {
      this.hasSel = true;
      this.sel = block;
      if (block != null) {
         RECENT.remove(block);
         RECENT.add(0, block);

         while (RECENT.size() > 10) {
            RECENT.remove(RECENT.size() - 1);
         }
      }

      this.rebuildList();
   }

   private void done() {
      this.onPick.accept(this.sel);
      this.minecraft.setScreen(this.parent);
   }

   public void render(GuiGraphics gui, int mouseX, int mouseY, float partial) {
      int pl = (this.width - 250) / 2;
      DarkUi.backdrop(gui, this.width, this.height, pl - 10, 2, 270, this.height - 4);
      gui.drawCenteredString(this.font, this.title, this.width / 2, 6, -13058568);
      super.render(gui, mouseX, mouseY, partial);
      int left = (this.width - 250) / 2;
      int rows = this.rows();
      int offset = this.allowAny ? 1 : 0;

      for (int i = 0; i < rows; i++) {
         int idx = this.page * rows + i - offset;
         if (idx >= 0 && idx < this.shown.size()) {
            Block block = this.shown.get(idx);
            ItemStack stack = new ItemStack(block.asItem());
            if (!stack.isEmpty()) {
               gui.renderItem(stack, left + 250 - 20, 40 + i * 20);
            }
         }
      }

      gui.drawCenteredString(this.font, this.shown.size() + " / " + allBlocks().size(), this.width / 2, this.height - 22, -7563867);
      if (!RECENT.isEmpty()) {
         gui.drawString(this.font, Component.translatable("gui.beautifuldecor.plan.recent"), left, this.height - 116, -7563867, false);
      }
   }
}
