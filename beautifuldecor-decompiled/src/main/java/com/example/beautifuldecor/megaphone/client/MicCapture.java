package com.example.beautifuldecor.megaphone.client;

import com.example.beautifuldecor.block.MicrophoneBlock;
import com.example.beautifuldecor.megaphone.ImaAdpcm;
import com.example.beautifuldecor.megaphone.PaDsp;
import com.example.beautifuldecor.network.MicAudioPacket;
import com.example.beautifuldecor.network.MicControlPacket;
import com.example.beautifuldecor.network.ModMessages;
import java.util.concurrent.ConcurrentLinkedQueue;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class MicCapture {
   private static final int SILENT_FRAMES = 75;
   private static volatile MicCapture.Status status = MicCapture.Status.OFF;
   private static volatile String backendName = "";
   private static volatile String error = "";
   private static volatile float level;
   private static volatile boolean gateOpen;
   private static volatile float sensitivity = 0.55F;
   @Nullable
   private static volatile BlockPos micPos;
   @Nullable
   private static volatile MicCapture.Session current;
   private static final ConcurrentLinkedQueue<byte[]> OUT = new ConcurrentLinkedQueue<>();

   private MicCapture() {
   }

   public static MicCapture.Status status() {
      return status;
   }

   public static String backendName() {
      return backendName;
   }

   public static String error() {
      return error;
   }

   public static float level() {
      return level;
   }

   public static boolean gateOpen() {
      return gateOpen;
   }

   public static float sensitivity() {
      return sensitivity;
   }

   public static void setSensitivity(float value) {
      sensitivity = Math.max(0.0F, Math.min(1.0F, value));
   }

   @Nullable
   public static BlockPos micPos() {
      return micPos;
   }

   public static boolean isActive() {
      return micPos != null;
   }

   public static boolean isActiveOn(BlockPos pos) {
      BlockPos active = micPos;
      return active != null && active.equals(pos);
   }

   public static void start(BlockPos pos) {
      stop();
      MicCapture.Session session = new MicCapture.Session();
      current = session;
      micPos = pos.m_7949_();
      status = MicCapture.Status.STARTING;
      error = "";
      backendName = "";
      level = 0.0F;
      gateOpen = false;
      OUT.clear();
      Thread thread = new Thread(() -> run(session), "BeautifulDecor-Mic");
      thread.setDaemon(true);
      thread.start();
   }

   public static void stop() {
      MicCapture.Session session = current;
      current = null;
      if (session != null) {
         session.alive = false;
      }

      micPos = null;
      OUT.clear();
      status = MicCapture.Status.OFF;
      level = 0.0F;
      gateOpen = false;
   }

   private static MicBackend open(MicCapture.Session session) {
      StringBuilder problems = new StringBuilder();

      try {
         MicBackend openAl = new OpenAlMicBackend();
         openAl.open();
         return openAl;
      } catch (Throwable var4) {
         problems.append("OpenAL: ").append(describe(var4));
         if (session.alive) {
            try {
               MicBackend javaSound = new JavaSoundMicBackend();
               javaSound.open();
               return javaSound;
            } catch (Throwable var3) {
               problems.append(" | JavaSound: ").append(describe(var3));
            }
         }

         throw new IllegalStateException(problems.toString());
      }
   }

   private static String describe(Throwable t) {
      String message = t.getMessage();
      return t.getClass().getSimpleName() + (message == null ? "" : " (" + message + ")");
   }

   private static void run(MicCapture.Session session) {
      MicBackend backend = null;

      try {
         backend = open(session);
         if (session.alive) {
            if (current == session) {
               backendName = backend.name();
               status = MicCapture.Status.OK;
            }

            ImaAdpcm.Encoder encoder = new ImaAdpcm.Encoder();
            PaDsp.Gate gate = new PaDsp.Gate();
            PaDsp.Agc agc = new PaDsp.Agc();
            PaDsp.NoiseFloor noise = new PaDsp.NoiseFloor();
            float[] hp = new float[2];
            short[] chunk = new short[2560];
            short[] frame = new short[640];
            int filled = 0;
            int zeroFrames = 0;

            while (session.alive) {
               int n = backend.read(chunk, chunk.length);
               if (n <= 0) {
                  Thread.sleep(8L);
               } else {
                  int at = 0;

                  while (at < n) {
                     int take = Math.min(n - at, 640 - filled);
                     System.arraycopy(chunk, at, frame, filled, take);
                     filled += take;
                     at += take;
                     if (filled >= 640) {
                        filled = 0;
                        boolean allZero = true;

                        for (int i = 0; i < 640; i++) {
                           if (frame[i] != 0) {
                              allZero = false;
                              break;
                           }
                        }

                        zeroFrames = allZero ? zeroFrames + 1 : 0;
                        if (session.alive && current == session) {
                           status = zeroFrames >= 75 ? MicCapture.Status.SILENT : MicCapture.Status.OK;
                        }

                        PaDsp.highPass(frame, 640, hp);
                        float rms = PaDsp.rms(frame, 640);
                        float limit = noise.threshold(PaDsp.threshold(sensitivity));
                        boolean wasOpen = gate.isOpen();
                        boolean send = gate.accept(rms, limit);
                        noise.update(rms, send);
                        if (send && !wasOpen) {
                           encoder.reset();
                           agc.reset();
                        }

                        if (session.alive) {
                           level = Math.max(PaDsp.meter(rms), level * 0.85F);
                           gateOpen = send;
                        }

                        if (send && session.alive) {
                           PaDsp.applyGain(frame, 640, rms >= limit ? agc.update(rms) : agc.gain());
                           OUT.add(encoder.encode(frame, 0, 640));
                        }
                     }
                  }
               }
            }

            return;
         }
      } catch (InterruptedException var30) {
         Thread.currentThread().interrupt();
         return;
      } catch (Throwable var31) {
         if (session.alive && current == session) {
            error = describe(var31);
            status = MicCapture.Status.ERROR;
         }

         return;
      } finally {
         if (backend != null) {
            try {
               backend.close();
            } catch (Throwable var29) {
            }
         }
      }
   }

   public static void tick() {
      BlockPos pos = micPos;
      if (pos != null) {
         Minecraft minecraft = Minecraft.m_91087_();
         if (minecraft.f_91074_ == null || minecraft.f_91073_ == null || !minecraft.f_91074_.m_6084_()) {
            stop();
         } else if (status == MicCapture.Status.ERROR) {
            ModMessages.sendToServer(new MicControlPacket(pos, (byte)1));
            MicCapture.Session session = current;
            current = null;
            if (session != null) {
               session.alive = false;
            }

            micPos = null;
            OUT.clear();
         } else {
            double limit = 15.5;
            Vec3 center = Vec3.m_82512_(pos);
            boolean gone = !(minecraft.f_91073_.m_8055_(pos).m_60734_() instanceof MicrophoneBlock);
            if (!gone && !(minecraft.f_91074_.m_20238_(center) > limit * limit)) {
               int excess = OUT.size() - 12;

               while (excess-- > 0) {
                  OUT.poll();
               }

               byte[] block;
               for (int sent = 0; sent < 6 && (block = OUT.poll()) != null; sent++) {
                  ModMessages.sendToServer(new MicAudioPacket(pos, block));
               }
            } else {
               ModMessages.sendToServer(new MicControlPacket(pos, (byte)1));
               stop();
            }
         }
      }
   }

   private static final class Session {
      volatile boolean alive = true;
   }

   public static enum Status {
      OFF,
      STARTING,
      OK,
      SILENT,
      ERROR;
   }
}
