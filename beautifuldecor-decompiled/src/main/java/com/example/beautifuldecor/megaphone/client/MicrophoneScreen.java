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
      super(Component.m_237115_("screen.beautifuldecor.microphone.title"));
      this.pos = pos;
      PaClient.sendControl(pos, (byte)4);
   }

   protected void m_7856_() {
      int cx = this.f_96543_ / 2;
      int left = cx - 100;
      int top = Math.max(6, this.f_96544_ / 2 - 98);
      this.m_142416_(new MicrophoneScreen.SensitivitySlider(left, top + 64, 200, 20));
      this.talkButton = (Button)this.m_142416_(Button.m_253074_(this.talkLabel(), button -> this.toggleTalk()).m_252987_(left, top + 90, 200, 20).m_253136_());
      this.m_142416_(
         Button.m_253074_(Component.m_237115_("screen.beautifuldecor.microphone.link"), button -> PaClient.sendControl(this.pos, (byte)2))
            .m_252987_(left, top + 114, 98, 20)
            .m_253136_()
      );
      this.m_142416_(
         Button.m_253074_(Component.m_237115_("screen.beautifuldecor.microphone.unlink"), button -> PaClient.sendControl(this.pos, (byte)3))
            .m_252987_(left + 100 + 2, top + 114, 98, 20)
            .m_253136_()
      );
      this.m_142416_(Button.m_253074_(this.listenLabel(), button -> {
         PaClient.setListenSelf(!PaClient.listenSelf());
         button.m_93666_(this.listenLabel());
      }).m_252987_(left, top + 138, 200, 20).m_253136_());
      this.m_142416_(Button.m_253074_(Component.m_237115_("gui.done"), button -> this.m_7379_()).m_252987_(left, top + 162, 200, 20).m_253136_());
   }

   private Component talkLabel() {
      return Component.m_237115_(MicCapture.isActiveOn(this.pos) ? "screen.beautifuldecor.microphone.stop_talk" : "screen.beautifuldecor.microphone.talk");
   }

   private Component listenLabel() {
      return Component.m_237110_(
         "screen.beautifuldecor.microphone.listen_self", new Object[]{Component.m_237115_(PaClient.listenSelf() ? "options.on" : "options.off")}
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

      this.talkButton.m_93666_(this.talkLabel());
   }

   public void m_86600_() {
      super.m_86600_();
      if (++this.ticks % 40 == 0) {
         PaClient.sendControl(this.pos, (byte)4);
      }

      this.talkButton.m_93666_(this.talkLabel());
   }

   public boolean m_7043_() {
      return false;
   }

   public void m_88315_(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      this.m_280273_(graphics);
      int cx = this.f_96543_ / 2;
      int left = cx - 100;
      int top = Math.max(6, this.f_96544_ / 2 - 98);
      graphics.m_280653_(this.f_96547_, this.f_96539_, cx, top, -1);
      MicStatePacket state = PaClient.stateOf(this.pos);
      Component speakers = state == null
         ? Component.m_237115_("screen.beautifuldecor.microphone.speakers_unknown")
         : Component.m_237110_("screen.beautifuldecor.microphone.speakers", new Object[]{state.speakers, state.maxSpeakers});
      graphics.m_280653_(this.f_96547_, speakers, cx, top + 14, -3618616);
      graphics.m_280653_(this.f_96547_, this.statusLine(state), cx, top + 27, this.statusColor(state));
      Component notice = PaClient.recentMessage(this.pos);
      if (notice != null) {
         graphics.m_280653_(this.f_96547_, notice, cx, top + 39, -12192);
      } else if (MicCapture.isActiveOn(this.pos) && MicCapture.status() == MicCapture.Status.OK) {
         int lineColor = -6643544;
         Component line;
         if (PaPlayback.problem() != null) {
            line = Component.m_237110_("screen.beautifuldecor.microphone.playback_problem", new Object[]{PaPlayback.problem()});
            lineColor = -24512;
         } else if (!PaClient.listenSelf()) {
            line = Component.m_237115_("screen.beautifuldecor.microphone.hint_self");
         } else if (PaClient.received() == 0) {
            line = Component.m_237115_("screen.beautifuldecor.microphone.playback_none");
         } else {
            line = Component.m_237110_("screen.beautifuldecor.microphone.playback_ok", new Object[]{PaClient.received(), PaPlayback.played()});
            lineColor = -10428304;
         }

         graphics.m_280653_(this.f_96547_, line, cx, top + 39, lineColor);
      }

      int barTop = top + 52;
      graphics.m_280509_(left, barTop, left + 200, barTop + 8, -14671840);
      int filled = Math.round(200.0F * MicCapture.level());
      int color = MicCapture.level() > 0.85F ? -2080704 : (MicCapture.level() > 0.65F ? -2047936 : -12529568);
      graphics.m_280509_(left, barTop, left + filled, barTop + 8, MicCapture.gateOpen() ? color : -9408400);
      int mark = left + Math.round(200.0F * PaDsp.meter(PaDsp.threshold(MicCapture.sensitivity())));
      graphics.m_280509_(mark, barTop - 1, mark + 1, barTop + 9, -1);
      super.m_88315_(graphics, mouseX, mouseY, partialTick);
   }

   private Component statusLine(@Nullable MicStatePacket state) {
      if (state != null && !state.talkerName.isEmpty() && !state.youTalking && !MicCapture.isActiveOn(this.pos)) {
         return Component.m_237110_("screen.beautifuldecor.microphone.talker_other", new Object[]{state.talkerName});
      } else if (!MicCapture.isActiveOn(this.pos)) {
         return MicCapture.status() == MicCapture.Status.ERROR
            ? Component.m_237110_("screen.beautifuldecor.microphone.status_error", new Object[]{MicCapture.error()})
            : Component.m_237115_("screen.beautifuldecor.microphone.status_off");
      } else {
         return switch (MicCapture.status()) {
            case STARTING -> Component.m_237115_("screen.beautifuldecor.microphone.status_starting");
            case SILENT -> Component.m_237115_("screen.beautifuldecor.microphone.status_silent");
            case ERROR -> Component.m_237110_("screen.beautifuldecor.microphone.status_error", new Object[]{MicCapture.error()});
            default -> Component.m_237110_("screen.beautifuldecor.microphone.status_live", new Object[]{MicCapture.backendName()});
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
         super(x, y, width, height, Component.m_237119_(), MicCapture.sensitivity());
         this.m_5695_();
      }

      protected void m_5695_() {
         this.m_93666_(Component.m_237110_("screen.beautifuldecor.microphone.sensitivity", new Object[]{Math.round(this.f_93577_ * 100.0)}));
      }

      protected void m_5697_() {
         MicCapture.setSensitivity((float)this.f_93577_);
      }
   }
}
