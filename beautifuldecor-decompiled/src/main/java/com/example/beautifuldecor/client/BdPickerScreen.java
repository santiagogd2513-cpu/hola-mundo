package com.example.beautifuldecor.client;

import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class BdPickerScreen extends Screen {
   private final List<BdPickerScreen.Option> options;
   private final Screen parent;

   public BdPickerScreen(Component title, List<BdPickerScreen.Option> options, Screen parent) {
      super(title);
      this.options = options;
      this.parent = parent;
   }

   protected void m_7856_() {
      int y = this.f_96544_ / 2 - this.options.size() * 12;
      int w = 160;

      for (BdPickerScreen.Option opt : this.options) {
         this.m_142416_(Button.m_253074_(opt.label(), b -> this.choose(opt)).m_252987_(this.f_96543_ / 2 - w / 2, y, w, 20).m_253136_());
         y += 22;
      }

      this.m_142416_(
         Button.m_253074_(Component.m_237115_("gui.cancel"), b -> this.f_96541_.m_91152_(this.parent))
            .m_252987_(this.f_96543_ / 2 - w / 2, y + 6, w, 20)
            .m_253136_()
      );
   }

   private void choose(BdPickerScreen.Option opt) {
      if (this.f_96541_ != null && this.f_96541_.f_91074_ != null) {
         this.f_96541_.f_91074_.f_108617_.m_246623_(opt.command());
      }

      this.f_96541_.m_91152_(null);
   }

   public boolean m_7043_() {
      return false;
   }

   public record Option(Component label, String command) {
   }
}
