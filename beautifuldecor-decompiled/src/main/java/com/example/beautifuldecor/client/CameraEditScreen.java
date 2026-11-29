package com.example.beautifuldecor.client;

import com.example.beautifuldecor.block.SecurityCameraBlock;
import com.example.beautifuldecor.block.entity.SecurityCameraBlockEntity;
import com.example.beautifuldecor.network.CameraEditPacket;
import com.example.beautifuldecor.network.ModMessages;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public class CameraEditScreen extends Screen {
   private static final int W = 260;
   private static final int H = 168;
   private final BlockPos pos;
   private EditBox nameBox;
   private EditBox descBox;
   private boolean rotate;
   private String nameText = "";
   private String descText = "";
   private boolean loaded;
   private int left;
   private int top;

   public CameraEditScreen(BlockPos pos) {
      super(Component.m_237115_("gui.beautifuldecor.camera.edit_title"));
      this.pos = pos.m_7949_();
   }

   protected void m_7856_() {
      super.m_7856_();
      if (!this.loaded) {
         this.loaded = true;
         if (this.f_96541_ != null && this.f_96541_.f_91073_ != null && this.f_96541_.f_91073_.m_7702_(this.pos) instanceof SecurityCameraBlockEntity cam) {
            this.nameText = cam.getCameraName();
            this.descText = cam.getDescription();
            this.rotate = cam.isRotating();
         }
      } else if (this.nameBox != null) {
         this.nameText = this.nameBox.m_94155_();
         this.descText = this.descBox.m_94155_();
      }

      this.left = (this.f_96543_ - 260) / 2;
      this.top = Math.max(2, (this.f_96544_ - 168) / 2);
      this.nameBox = new EditBox(this.f_96547_, this.left + 12, this.top + 50, 236, 16, Component.m_237115_("gui.beautifuldecor.camera.name"));
      this.nameBox.m_94199_(32);
      this.nameBox.m_94144_(this.nameText);
      this.descBox = new EditBox(this.f_96547_, this.left + 12, this.top + 84, 236, 16, Component.m_237115_("gui.beautifuldecor.camera.description"));
      this.descBox.m_94199_(120);
      this.descBox.m_94144_(this.descText);
      this.m_142416_(this.nameBox);
      this.m_142416_(this.descBox);
      this.m_264313_(this.nameBox);
   }

   public boolean m_7043_() {
      return false;
   }

   public void m_86600_() {
      super.m_86600_();
      LocalPlayer player = this.f_96541_ == null ? null : this.f_96541_.f_91074_;
      if (player != null && player.m_9236_().m_8055_(this.pos).m_60734_() instanceof SecurityCameraBlock && !(player.m_20238_(Vec3.m_82512_(this.pos)) > 100.0)
         )
       {
         this.nameBox.m_94120_();
         this.descBox.m_94120_();
      } else {
         this.m_7379_();
      }
   }

   private int rotateY() {
      return this.top + 108;
   }

   private int buttonsY() {
      return this.top + 168 - 28;
   }

   private void save() {
      ModMessages.sendToServer(new CameraEditPacket(this.pos, this.nameBox.m_94155_(), this.descBox.m_94155_(), this.rotate));
      this.m_7379_();
   }

   public boolean m_6375_(double mx, double my, int button) {
      if (button == 0) {
         if (DarkUi.inside(mx, my, this.left + 12, this.rotateY(), 236, 18)) {
            this.rotate = !this.rotate;
            return true;
         }

         if (DarkUi.inside(mx, my, this.left + 12, this.buttonsY(), 110, 18)) {
            this.save();
            return true;
         }

         if (DarkUi.inside(mx, my, this.left + 260 - 122, this.buttonsY(), 110, 18)) {
            this.m_7379_();
            return true;
         }
      }

      return super.m_6375_(mx, my, button);
   }

   public boolean m_7933_(int keyCode, int scanCode, int modifiers) {
      if (keyCode != 257 && keyCode != 335 || !this.nameBox.m_93696_() && !this.descBox.m_93696_()) {
         return super.m_7933_(keyCode, scanCode, modifiers);
      } else {
         this.save();
         return true;
      }
   }

   public void m_88315_(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
      gui.m_280509_(0, 0, this.f_96543_, this.f_96544_, -1275068416);
      DarkUi.panel(gui, this.left, this.top, 260, 168, 30);
      gui.m_280430_(this.f_96547_, this.f_96539_, this.left + 14, this.top + 8, -13058568);
      CameraClientRegistry.Entry e = CameraClientRegistry.get(this.pos.m_121878_());
      String sub = (e == null ? "" : "#" + e.id() + "  ") + this.pos.m_123341_() + ", " + this.pos.m_123342_() + ", " + this.pos.m_123343_();
      gui.m_280488_(this.f_96547_, sub, this.left + 14, this.top + 19, -7563867);
      gui.m_280488_(this.f_96547_, DarkUi.tr("gui.beautifuldecor.camera.name"), this.left + 12, this.top + 39, -1512720);
      gui.m_280488_(this.f_96547_, DarkUi.tr("gui.beautifuldecor.camera.description"), this.left + 12, this.top + 73, -1512720);
      int ry = this.rotateY();
      DarkUi.button(
         gui,
         this.f_96547_,
         this.left + 12,
         ry,
         236,
         18,
         DarkUi.tr(this.rotate ? "gui.beautifuldecor.camera.rotation_on" : "gui.beautifuldecor.camera.rotation_off"),
         DarkUi.inside(mouseX, mouseY, this.left + 12, ry, 236, 18),
         this.rotate
      );
      gui.m_280488_(this.f_96547_, DarkUi.tr("gui.beautifuldecor.camera.rotation_hint"), this.left + 12, ry + 22, -7563867);
      int by = this.buttonsY();
      DarkUi.button(
         gui,
         this.f_96547_,
         this.left + 12,
         by,
         110,
         18,
         DarkUi.tr("gui.beautifuldecor.camera.save"),
         DarkUi.inside(mouseX, mouseY, this.left + 12, by, 110, 18),
         true
      );
      DarkUi.button(
         gui,
         this.f_96547_,
         this.left + 260 - 122,
         by,
         110,
         18,
         DarkUi.tr("gui.beautifuldecor.camera.cancel"),
         DarkUi.inside(mouseX, mouseY, this.left + 260 - 122, by, 110, 18),
         false
      );
      super.m_88315_(gui, mouseX, mouseY, partialTick);
   }
}
