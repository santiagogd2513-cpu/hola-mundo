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
      super(Component.m_237115_("gui.beautifuldecor.plan.pick_title"));
      this.parent = parent;
      this.allowAny = allowAny;
      this.onPick = onPick;
   }

   private static List<Block> allBlocks() {
      if (all == null) {
         List<Block> list = new ArrayList<>();

         for (Block b : BuiltInRegistries.f_256975_) {
            if (b != Blocks.f_50016_) {
               list.add(b);
            }
         }

         list.sort(Comparator.comparing(bx -> PlanNames.text(bx).toLowerCase(Locale.ROOT)));
         list.add(0, Blocks.f_50016_);
         all = list;
      }

      return all;
   }

   public boolean m_7043_() {
      return false;
   }

   private int rows() {
      return Math.max(3, (this.f_96544_ - 160) / 20);
   }

   protected void m_7856_() {
      super.m_7856_();
      int left = (this.f_96543_ - 250) / 2;
      this.search = new EditBox(this.f_96547_, left, 18, 250, 16, Component.m_237115_("gui.beautifuldecor.plan.search"));
      this.search.m_94144_(this.filter);
      this.search.m_94151_(s -> {
         this.filter = s.toLowerCase(Locale.ROOT);
         this.page = 0;
         this.refilter();
         this.rebuildList();
      });
      this.m_142416_(this.search);
      this.m_264313_(this.search);
      this.refilter();
      this.rebuildList();
   }

   private void refilter() {
      this.shown = new ArrayList<>();

      for (Block b : allBlocks()) {
         if (this.filter.isEmpty()
            || PlanNames.text(b).toLowerCase(Locale.ROOT).contains(this.filter)
            || BuiltInRegistries.f_256975_.m_7981_(b).toString().contains(this.filter)) {
            this.shown.add(b);
         }
      }
   }

   private <T extends AbstractWidget> T track(T w) {
      this.listWidgets.add(w);
      return (T)this.m_142416_(w);
   }

   private void rebuildList() {
      for (AbstractWidget w : this.listWidgets) {
         this.m_169411_(w);
      }

      this.listWidgets.clear();
      int left = (this.f_96543_ - 250) / 2;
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
            this.track(DarkButton.of(Component.m_237115_("gui.beautifuldecor.plan.any_block"), b -> this.choose(null)).bounds(left, y, 250, 18).build());
         } else {
            Block block = this.shown.get(idx - offset);
            this.track(DarkButton.of(PlanNames.name(block), b -> this.choose(block)).bounds(left, y, 250, 18).build());
         }
      }

      int by = this.f_96544_ - 44;
      int cw = 61;

      for (int i = 0; i < RECENT.size(); i++) {
         Block rb = RECENT.get(i);
         String label = this.f_96547_.m_92834_(PlanNames.text(rb), cw - 6);
         this.track(
               DarkButton.of(Component.m_237113_(label), b -> this.choose(rb))
                  .bounds(left + i % 4 * (cw + 2), this.f_96544_ - 104 + i / 4 * 20, cw, 18)
                  .build()
            )
            .f_93623_ = !this.hasSel || this.sel != rb;
      }

      Component doneLabel = this.hasSel
         ? Component.m_237110_(
            "gui.beautifuldecor.plan.done_with",
            new Object[]{this.sel == null ? Component.m_237115_("gui.beautifuldecor.plan.any_block") : PlanNames.name(this.sel)}
         )
         : Component.m_237115_("gui.beautifuldecor.plan.done");
      this.track(DarkButton.of(doneLabel, b -> this.done()).bounds(left, this.f_96544_ - 64, 250, 18).build()).f_93623_ = this.hasSel;
      this.track(DarkButton.of(Component.m_237113_("<"), b -> {
         this.page--;
         this.rebuildList();
      }).bounds(left, by, 30, 18).build()).f_93623_ = this.page > 0;
      this.track(DarkButton.of(Component.m_237113_(">"), b -> {
         this.page++;
         this.rebuildList();
      }).bounds(left + 250 - 30, by, 30, 18).build()).f_93623_ = this.page < pages - 1;
      this.track(
         DarkButton.of(Component.m_237115_("gui.beautifuldecor.plan.back"), b -> this.f_96541_.m_91152_(this.parent)).bounds(left + 34, by, 182, 18).build()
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
      this.f_96541_.m_91152_(this.parent);
   }

   public void m_88315_(GuiGraphics gui, int mouseX, int mouseY, float partial) {
      int pl = (this.f_96543_ - 250) / 2;
      DarkUi.backdrop(gui, this.f_96543_, this.f_96544_, pl - 10, 2, 270, this.f_96544_ - 4);
      gui.m_280653_(this.f_96547_, this.f_96539_, this.f_96543_ / 2, 6, -13058568);
      super.m_88315_(gui, mouseX, mouseY, partial);
      int left = (this.f_96543_ - 250) / 2;
      int rows = this.rows();
      int offset = this.allowAny ? 1 : 0;

      for (int i = 0; i < rows; i++) {
         int idx = this.page * rows + i - offset;
         if (idx >= 0 && idx < this.shown.size()) {
            Block block = this.shown.get(idx);
            ItemStack stack = new ItemStack(block.m_5456_());
            if (!stack.m_41619_()) {
               gui.m_280480_(stack, left + 250 - 20, 40 + i * 20);
            }
         }
      }

      gui.m_280137_(this.f_96547_, this.shown.size() + " / " + allBlocks().size(), this.f_96543_ / 2, this.f_96544_ - 22, -7563867);
      if (!RECENT.isEmpty()) {
         gui.m_280614_(this.f_96547_, Component.m_237115_("gui.beautifuldecor.plan.recent"), left, this.f_96544_ - 116, -7563867, false);
      }
   }
}
