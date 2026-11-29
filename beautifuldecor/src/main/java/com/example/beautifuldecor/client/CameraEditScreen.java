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
      super(Component.translatable("gui.beautifuldecor.camera.edit_title"));
      this.pos = pos.immutable();
   }

   protected void init() {
      super.init();
      if (!this.loaded) {
         this.loaded = true;
         if (this.minecraft != null && this.minecraft.level != null && this.minecraft.level.getBlockEntity(this.pos) instanceof SecurityCameraBlockEntity cam) {
            this.nameText = cam.getCameraName();
            this.descText = cam.getDescription();
            this.rotate = cam.isRotating();
         }
      } else if (this.nameBox != null) {
         this.nameText = this.nameBox.getValue();
         this.descText = this.descBox.getValue();
      }

      this.left = (this.width - 260) / 2;
      this.top = Math.max(2, (this.height - 168) / 2);
      this.nameBox = new EditBox(this.font, this.left + 12, this.top + 50, 236, 16, Component.translatable("gui.beautifuldecor.camera.name"));
      this.nameBox.setMaxLength(32);
      this.nameBox.setValue(this.nameText);
      this.descBox = new EditBox(this.font, this.left + 12, this.top + 84, 236, 16, Component.translatable("gui.beautifuldecor.camera.description"));
      this.descBox.setMaxLength(120);
      this.descBox.setValue(this.descText);
      this.addRenderableWidget(this.nameBox);
      this.addRenderableWidget(this.descBox);
      this.setInitialFocus(this.nameBox);
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void tick() {
      super.tick();
      LocalPlayer player = this.minecraft == null ? null : this.minecraft.player;
      if (player != null && player.level().getBlockState(this.pos).getBlock() instanceof SecurityCameraBlock && !(player.distanceToSqr(Vec3.atCenterOf(this.pos)) > 100.0)
         )
       {
         this.nameBox.tick();
         this.descBox.tick();
      } else {
         this.onClose();
      }
   }

   private int rotateY() {
      return this.top + 108;
   }

   private int buttonsY() {
      return this.top + 168 - 28;
   }

   private void save() {
      ModMessages.sendToServer(new CameraEditPacket(this.pos, this.nameBox.getValue(), this.descBox.getValue(), this.rotate));
      this.onClose();
   }

   public boolean mouseClicked(double mx, double my, int button) {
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
            this.onClose();
            return true;
         }
      }

      return super.mouseClicked(mx, my, button);
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (keyCode != 257 && keyCode != 335 || !this.nameBox.isFocused() && !this.descBox.isFocused()) {
         return super.keyPressed(keyCode, scanCode, modifiers);
      } else {
         this.save();
         return true;
      }
   }

   public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
      gui.fill(0, 0, this.width, this.height, -1275068416);
      DarkUi.panel(gui, this.left, this.top, 260, 168, 30);
      gui.drawString(this.font, this.title, this.left + 14, this.top + 8, -13058568);
      CameraClientRegistry.Entry e = CameraClientRegistry.get(this.pos.asLong());
      String sub = (e == null ? "" : "#" + e.id() + "  ") + this.pos.getX() + ", " + this.pos.getY() + ", " + this.pos.getZ();
      gui.drawString(this.font, sub, this.left + 14, this.top + 19, -7563867);
      gui.drawString(this.font, DarkUi.tr("gui.beautifuldecor.camera.name"), this.left + 12, this.top + 39, -1512720);
      gui.drawString(this.font, DarkUi.tr("gui.beautifuldecor.camera.description"), this.left + 12, this.top + 73, -1512720);
      int ry = this.rotateY();
      DarkUi.button(
         gui,
         this.font,
         this.left + 12,
         ry,
         236,
         18,
         DarkUi.tr(this.rotate ? "gui.beautifuldecor.camera.rotation_on" : "gui.beautifuldecor.camera.rotation_off"),
         DarkUi.inside(mouseX, mouseY, this.left + 12, ry, 236, 18),
         this.rotate
      );
      gui.drawString(this.font, DarkUi.tr("gui.beautifuldecor.camera.rotation_hint"), this.left + 12, ry + 22, -7563867);
      int by = this.buttonsY();
      DarkUi.button(
         gui,
         this.font,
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
         this.font,
         this.left + 260 - 122,
         by,
         110,
         18,
         DarkUi.tr("gui.beautifuldecor.camera.cancel"),
         DarkUi.inside(mouseX, mouseY, this.left + 260 - 122, by, 110, 18),
         false
      );
      super.render(gui, mouseX, mouseY, partialTick);
   }
}
