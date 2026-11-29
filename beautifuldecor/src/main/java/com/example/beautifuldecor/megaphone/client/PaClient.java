package com.example.beautifuldecor.megaphone.client;

import com.example.beautifuldecor.network.MicControlPacket;
import com.example.beautifuldecor.network.MicStatePacket;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.SpeakerAudioPacket;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class PaClient {
   private static final long MESSAGE_MS = 5000L;
   private static final long ACTIVE_MS = 200L;
   @Nullable
   private static MicStatePacket lastState;
   private static long lastStateMs;
   private static final Map<Long, PaClient.Activity> ACTIVITY = new HashMap<>();
   private static int tickCounter;
   private static int received;
   private static boolean listenSelf = true;

   private PaClient() {
   }

   public static void onMicState(MicStatePacket packet) {
      lastState = packet;
      lastStateMs = System.currentTimeMillis();
      String message = packet.message;
      boolean cut = "message.beautifuldecor.pa.busy".equals(message)
         || "message.beautifuldecor.pa.cut".equals(message)
         || "message.beautifuldecor.pa.too_far".equals(message)
         || "message.beautifuldecor.pa.mic_missing".equals(message);
      if (cut && MicCapture.isActiveOn(packet.pos)) {
         MicCapture.stop();
      }

      Minecraft minecraft = Minecraft.getInstance();
      if (!message.isEmpty() && minecraft.player != null && !(minecraft.screen instanceof MicrophoneScreen)) {
         minecraft.player.displayClientMessage(Component.translatable(message, new Object[]{packet.arg}), true);
      }
   }

   public static void onSpeakerAudio(SpeakerAudioPacket packet) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && minecraft.player != null && packet.speakers.length != 0) {
         received++;
         ACTIVITY.put(packet.mic.asLong(), new PaClient.Activity(System.currentTimeMillis(), packet.speakers));
         if (listenSelf || !MicCapture.isActiveOn(packet.mic)) {
            PaPlayback.play(packet, minecraft.gameRenderer.getMainCamera().getPosition(), PaPlayback.blocksVolume());
         }
      }
   }

   @Nullable
   public static MicStatePacket stateOf(BlockPos pos) {
      MicStatePacket state = lastState;
      return state != null && state.pos.equals(pos) ? state : null;
   }

   @Nullable
   public static Component recentMessage(BlockPos pos) {
      MicStatePacket state = stateOf(pos);
      return state != null && !state.message.isEmpty() && System.currentTimeMillis() - lastStateMs <= 5000L
         ? Component.translatable(state.message, new Object[]{state.arg})
         : null;
   }

   public static int received() {
      return received;
   }

   public static void resetStats() {
      received = 0;
      PaPlayback.resetStats();
   }

   public static boolean listenSelf() {
      return listenSelf;
   }

   public static void setListenSelf(boolean value) {
      listenSelf = value;
   }

   public static void sendControl(BlockPos pos, byte action) {
      ModMessages.sendToServer(new MicControlPacket(pos, action));
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         MicCapture.tick();
         PaPlayback.tick();
         tickNotes();
      }
   }

   @SubscribeEvent
   public static void onLoggingOut(LoggingOut event) {
      MicCapture.stop();
      PaPlayback.shutdown();
      ACTIVITY.clear();
      lastState = null;
      resetStats();
   }

   private static void tickNotes() {
      if (!ACTIVITY.isEmpty()) {
         Minecraft minecraft = Minecraft.getInstance();
         long now = System.currentTimeMillis();
         boolean emit = (++tickCounter & 3) == 0;
         RandomSource random = minecraft.level == null ? null : minecraft.level.random;
         Iterator<PaClient.Activity> it = ACTIVITY.values().iterator();

         while (it.hasNext()) {
            PaClient.Activity activity = it.next();
            long age = now - activity.timeMs();
            if (age > 1000L) {
               it.remove();
            } else if (emit && age < 200L && random != null) {
               int count = Math.min(3, activity.speakers().length);

               for (int i = 0; i < count; i++) {
                  BlockPos speaker = BlockPos.of(activity.speakers()[random.nextInt(activity.speakers().length)]);
                  minecraft.level
                     .addParticle(
                        ParticleTypes.NOTE,
                        speaker.getX() + 0.5,
                        speaker.getY() + 1.1,
                        speaker.getZ() + 0.5,
                        random.nextInt(24) / 24.0,
                        0.0,
                        0.0
                     );
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderGui(Post event) {
      if (MicCapture.isActive()) {
         Minecraft minecraft = Minecraft.getInstance();
         if (!minecraft.options.hideGui) {
            GuiGraphics graphics = event.getGuiGraphics();
            Component text = Component.translatable("hud.beautifuldecor.pa.live");
            int textWidth = minecraft.font.width(text);
            int x = (graphics.guiWidth() - textWidth) / 2;
            int y = 6;
            graphics.fill(x - 14, y - 3, x + textWidth + 6, y + 18, -1728053248);
            boolean blink = System.currentTimeMillis() / 500L % 2L == 0L;
            graphics.fill(x - 10, y + 1, x - 4, y + 7, blink ? -57312 : -8384496);
            graphics.drawString(minecraft.font, text, x, y, -1, false);
            graphics.fill(x, y + 11, x + textWidth, y + 14, -13619152);
            graphics.fill(x, y + 11, x + Math.round(textWidth * MicCapture.level()), y + 14, MicCapture.gateOpen() ? -12525472 : -8355712);
         }
      }
   }

   private record Activity(long timeMs, long[] speakers) {
   }
}
