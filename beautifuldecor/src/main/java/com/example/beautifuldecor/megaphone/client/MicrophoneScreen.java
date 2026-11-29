package com.example.beautifuldecor.megaphone.client;

import com.example.beautifuldecor.megaphone.PaDsp;
import com.example.beautifuldecor.network.MicStatePacket;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public class MicrophoneScreen extends Screen {
   private static final int WIDTH = 200;
   private final BlockPos pos;
   private Button talkButton;
   private int ticks;

   public MicrophoneScreen(BlockPos pos) {
      super(Component.translatable("screen.beautifuldecor.microphone.title"));
      this.pos = pos;
      PaClient.sendControl(pos, (byte)4);
   }

   protected void init() {
      int cx = this.width / 2;
      int left = cx - 100;
      int top = Math.max(6, this.height / 2 - 98);
      this.addRenderableWidget(new MicrophoneScreen.SensitivitySlider(left, top + 64, 200, 20));
      this.talkButton = (Button)this.addRenderableWidget(Button.builder(this.talkLabel(), button -> this.toggleTalk()).bounds(left, top + 90, 200, 20).build());
      this.addRenderableWidget(
         Button.builder(Component.translatable("screen.beautifuldecor.microphone.link"), button -> PaClient.sendControl(this.pos, (byte)2))
            .bounds(left, top + 114, 98, 20)
            .build()
      );
      this.addRenderableWidget(
         Button.builder(Component.translatable("screen.beautifuldecor.microphone.unlink"), button -> PaClient.sendControl(this.pos, (byte)3))
            .bounds(left + 100 + 2, top + 114, 98, 20)
            .build()
      );
      this.addRenderableWidget(Button.builder(this.listenLabel(), button -> {
         PaClient.setListenSelf(!PaClient.listenSelf());
         button.setMessage(this.listenLabel());
      }).bounds(left, top + 138, 200, 20).build());
      this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.onClose()).bounds(left, top + 162, 200, 20).build());
   }

   private Component talkLabel() {
      return Component.translatable(MicCapture.isActiveOn(this.pos) ? "screen.beautifuldecor.microphone.stop_talk" : "screen.beautifuldecor.microphone.talk");
   }

   private Component listenLabel() {
      return Component.translatable(
         "screen.beautifuldecor.microphone.listen_self", new Object[]{Component.translatable(PaClient.listenSelf() ? "options.on" : "options.off")}
      );
   }

   private void toggleTalk() {
      if (MicCapture.isActiveOn(this.pos)) {
         MicCapture.stop();
         PaClient.sendControl(this.pos, (byte)1);
      } else {
         PaClient.resetStats();
         MicCapture.start(this.pos);
         PaClient.sendControl(this.pos, (byte)0);
      }

      this.talkButton.setMessage(this.talkLabel());
   }

   public void tick() {
      super.tick();
      if (++this.ticks % 40 == 0) {
         PaClient.sendControl(this.pos, (byte)4);
      }

      this.talkButton.setMessage(this.talkLabel());
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(graphics);
      int cx = this.width / 2;
      int left = cx - 100;
      int top = Math.max(6, this.height / 2 - 98);
      graphics.drawCenteredString(this.font, this.title, cx, top, -1);
      MicStatePacket state = PaClient.stateOf(this.pos);
      Component speakers = state == null
         ? Component.translatable("screen.beautifuldecor.microphone.speakers_unknown")
         : Component.translatable("screen.beautifuldecor.microphone.speakers", new Object[]{state.speakers, state.maxSpeakers});
      graphics.drawCenteredString(this.font, speakers, cx, top + 14, -3618616);
      graphics.drawCenteredString(this.font, this.statusLine(state), cx, top + 27, this.statusColor(state));
      Component notice = PaClient.recentMessage(this.pos);
      if (notice != null) {
         graphics.drawCenteredString(this.font, notice, cx, top + 39, -12192);
      } else if (MicCapture.isActiveOn(this.pos) && MicCapture.status() == MicCapture.Status.OK) {
         int lineColor = -6643544;
         Component line;
         if (PaPlayback.problem() != null) {
            line = Component.translatable("screen.beautifuldecor.microphone.playback_problem", new Object[]{PaPlayback.problem()});
            lineColor = -24512;
         } else if (!PaClient.listenSelf()) {
            line = Component.translatable("screen.beautifuldecor.microphone.hint_self");
         } else if (PaClient.received() == 0) {
            line = Component.translatable("screen.beautifuldecor.microphone.playback_none");
         } else {
            line = Component.translatable("screen.beautifuldecor.microphone.playback_ok", new Object[]{PaClient.received(), PaPlayback.played()});
            lineColor = -10428304;
         }

         graphics.drawCenteredString(this.font, line, cx, top + 39, lineColor);
      }

      int barTop = top + 52;
      graphics.fill(left, barTop, left + 200, barTop + 8, -14671840);
      int filled = Math.round(200.0F * MicCapture.level());
      int color = MicCapture.level() > 0.85F ? -2080704 : (MicCapture.level() > 0.65F ? -2047936 : -12529568);
      graphics.fill(left, barTop, left + filled, barTop + 8, MicCapture.gateOpen() ? color : -9408400);
      int mark = left + Math.round(200.0F * PaDsp.meter(PaDsp.threshold(MicCapture.sensitivity())));
      graphics.fill(mark, barTop - 1, mark + 1, barTop + 9, -1);
      super.render(graphics, mouseX, mouseY, partialTick);
   }

   private Component statusLine(@Nullable MicStatePacket state) {
      if (state != null && !state.talkerName.isEmpty() && !state.youTalking && !MicCapture.isActiveOn(this.pos)) {
         return Component.translatable("screen.beautifuldecor.microphone.talker_other", new Object[]{state.talkerName});
      } else if (!MicCapture.isActiveOn(this.pos)) {
         return MicCapture.status() == MicCapture.Status.ERROR
            ? Component.translatable("screen.beautifuldecor.microphone.status_error", new Object[]{MicCapture.error()})
            : Component.translatable("screen.beautifuldecor.microphone.status_off");
      } else {
         return switch (MicCapture.status()) {
            case STARTING -> Component.translatable("screen.beautifuldecor.microphone.status_starting");
            case SILENT -> Component.translatable("screen.beautifuldecor.microphone.status_silent");
            case ERROR -> Component.translatable("screen.beautifuldecor.microphone.status_error", new Object[]{MicCapture.error()});
            default -> Component.translatable("screen.beautifuldecor.microphone.status_live", new Object[]{MicCapture.backendName()});
         };
      }
   }

   private int statusColor(@Nullable MicStatePacket state) {
      if (MicCapture.isActiveOn(this.pos)) {
         return switch (MicCapture.status()) {
            case STARTING -> -3618616;
            case SILENT -> -24512;
            case ERROR -> -40864;
            default -> -10428304;
         };
      } else {
         return MicCapture.status() == MicCapture.Status.ERROR
            ? -40864
            : (state != null && !state.talkerName.isEmpty() && !state.youTalking ? -12192 : -6643544);
      }
   }

   private static final class SensitivitySlider extends AbstractSliderButton {
      SensitivitySlider(int x, int y, int width, int height) {
         super(x, y, width, height, Component.empty(), MicCapture.sensitivity());
         this.updateMessage();
      }

      protected void updateMessage() {
         this.setMessage(Component.translatable("screen.beautifuldecor.microphone.sensitivity", new Object[]{Math.round(this.value * 100.0)}));
      }

      protected void applyValue() {
         MicCapture.setSensitivity((float)this.value);
      }
   }
}
