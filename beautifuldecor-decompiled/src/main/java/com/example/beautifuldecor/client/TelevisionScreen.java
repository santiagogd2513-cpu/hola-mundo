package com.example.beautifuldecor.client;

import com.example.beautifuldecor.block.entity.TelevisionBlockEntity;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.TelevisionPathPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public class TelevisionScreen extends Screen {
   private final BlockPos pos;
   private EditBox pathBox;
   private String status = "";

   public TelevisionScreen(BlockPos pos) {
      super(Component.m_237115_("block.beautifuldecor.television"));
      this.pos = pos;
   }

   protected void m_7856_() {
      super.m_7856_();
      int cx = this.f_96543_ / 2;
      int cy = this.f_96544_ / 2;
      String existing = "";
      if (this.f_96541_ != null && this.f_96541_.f_91073_ != null && this.f_96541_.f_91073_.m_7702_(this.pos) instanceof TelevisionBlockEntity tv) {
         existing = tv.getVideoPath();
         if (existing == null) {
            existing = "";
         }
      }

      this.pathBox = new EditBox(this.f_96547_, cx - 150, cy - 10, 300, 20, Component.m_237113_("path"));
      this.pathBox.m_94199_(1024);
      this.pathBox.m_94144_(existing);
      this.pathBox.m_94182_(true);
      this.pathBox.m_94186_(true);
      this.m_142416_(this.pathBox);
      this.m_264313_(this.pathBox);
      this.m_142416_(Button.m_253074_(Component.m_237113_("Reproducir"), btn -> {
         String path = this.pathBox.m_94155_().trim();
         if (path.isEmpty()) {
            this.status = "Pega un enlace o escribe una ruta.";
         } else {
            ModMessages.sendToServer(new TelevisionPathPacket(this.pos, path, true));
            this.status = "Reproduciendo: " + fileName(path);
         }
      }).m_252987_(cx - 150, cy + 20, 95, 20).m_253136_());
      this.m_142416_(Button.m_253074_(Component.m_237113_("Detener"), btn -> {
         ModMessages.sendToServer(new TelevisionPathPacket(this.pos, this.pathBox.m_94155_().trim(), false));
         this.status = "Detenido.";
      }).m_252987_(cx - 45, cy + 20, 90, 20).m_253136_());
      this.m_142416_(Button.m_253074_(Component.m_237113_("Cerrar"), btn -> this.m_7379_()).m_252987_(cx + 55, cy + 20, 95, 20).m_253136_());
   }

   private static String fileName(String path) {
      int a = path.lastIndexOf(47);
      int b = path.lastIndexOf(92);
      int i = Math.max(a, b);
      return i >= 0 ? path.substring(i + 1) : path;
   }

   public void m_88315_(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
      this.m_280273_(gui);
      gui.m_280137_(this.f_96547_, "Televisor - Enlace del video (MP4)", this.f_96543_ / 2, this.f_96544_ / 2 - 67, 16777215);
      gui.m_280137_(this.f_96547_, "Pega el enlace directo de un .mp4: https://sitio.com/video.mp4", this.f_96543_ / 2, this.f_96544_ / 2 - 52, 10526880);
      gui.m_280137_(this.f_96547_, "o la ruta de un archivo de este equipo:", this.f_96543_ / 2, this.f_96544_ / 2 - 40, 10526880);
      gui.m_280137_(this.f_96547_, "/storage/emulated/0/Movies/video.mp4  (Android)", this.f_96543_ / 2, this.f_96544_ / 2 - 28, 8421504);
      gui.m_280137_(
         this.f_96547_, "Solo MP4 con H.264 y sonido AAC, hasta 1280x720 (igual que en el navegador HS)", this.f_96543_ / 2, this.f_96544_ / 2 + 68, 8421504
      );
      if (this.status != null && !this.status.isEmpty()) {
         gui.m_280137_(this.f_96547_, this.status, this.f_96543_ / 2, this.f_96544_ / 2 + 50, 5635925);
      }

      super.m_88315_(gui, mouseX, mouseY, partialTick);
   }

   public boolean m_7043_() {
      return false;
   }

   public boolean m_7933_(int keyCode, int scanCode, int modifiers) {
      return this.pathBox != null && this.pathBox.m_7933_(keyCode, scanCode, modifiers) ? true : super.m_7933_(keyCode, scanCode, modifiers);
   }
}
