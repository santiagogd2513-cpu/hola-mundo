package com.example.beautifuldecor.megaphone.client;

import com.example.beautifuldecor.client.SoundPhysics;
import com.example.beautifuldecor.megaphone.ImaAdpcm;
import com.example.beautifuldecor.megaphone.PaDsp;
import com.example.beautifuldecor.network.SpeakerAudioPacket;
import java.nio.ShortBuffer;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;

public final class PaPlayback {
   private static final int BUFFERS = 16;
   private static final int PREBUFFER = 3;
   private static final int MAX_QUEUED = 10;
   private static final long IDLE_MS = 2500L;
   private static final Map<Long, PaPlayback.Stream> STREAMS = new HashMap<>();
   private static ShortBuffer scratch = BufferUtils.createShortBuffer(1280);
   private static int played;
   private static String problem;

   private PaPlayback() {
   }

   public static int played() {
      return played;
   }

   public static String problem() {
      return problem;
   }

   public static void resetStats() {
      played = 0;
      problem = null;
   }

   public static void play(SpeakerAudioPacket packet, Vec3 listenerPos, float volume) {
      if (!(volume <= 0.0F)) {
         long context = ALC10.alcGetCurrentContext();
         if (context == 0L) {
            problem = "el juego no tiene audio activo (¿sonido apagado?)";
         } else {
            BlockPos nearest = null;
            double best = 1.7976931348623157E308;

            for (long encoded : packet.speakers) {
               BlockPos speaker = BlockPos.m_122022_(encoded);
               double distance = listenerPos.m_82554_(Vec3.m_82512_(speaker));
               if (distance < best) {
                  best = distance;
                  nearest = speaker;
               }
            }

            if (nearest != null) {
               float gain = PaDsp.distanceGain(best) * volume;
               if (!(gain <= 0.002F)) {
                  short[] pcm = ImaAdpcm.decode(packet.data);
                  if (pcm.length != 0) {
                     PaPlayback.Stream stream = streamFor(packet.mic.m_121878_(), context);
                     if (stream != null) {
                        recycle(stream);
                        stream.lastAudioMs = System.currentTimeMillis();
                        if (stream.queued < 10 && !stream.free.isEmpty()) {
                           boolean fresh = stream.faded || stream.queued == 0 && AL10.alGetSourcei(stream.source, 4112) != 4114;
                           if (fresh) {
                              stream.lp1 = 0.0F;
                              stream.lp2 = 0.0F;
                           }

                           float a = 0.83F;

                           for (int i = 0; i < pcm.length; i++) {
                              stream.lp1 = stream.lp1 + 0.83F * (pcm[i] - stream.lp1);
                              stream.lp2 = stream.lp2 + 0.83F * (stream.lp1 - stream.lp2);
                              float v = stream.lp2;
                              if (fresh && i < 240) {
                                 v *= i / 240.0F;
                              }

                              pcm[i] = (short)Math.max(-32768.0F, Math.min(32767.0F, v));
                           }

                           stream.lastSample = pcm[pcm.length - 1];
                           stream.faded = false;
                           if (scratch.capacity() < pcm.length) {
                              scratch = BufferUtils.createShortBuffer(pcm.length);
                           }

                           scratch.clear();
                           scratch.put(pcm);
                           scratch.flip();
                           int buffer = stream.free.pollFirst();
                           AL10.alGetError();
                           AL10.alBufferData(buffer, 4353, scratch, 16000);
                           AL10.alSourceQueueBuffers(stream.source, buffer);
                           stream.queued++;
                           int error = AL10.alGetError();
                           if (error != 0) {
                              problem = "OpenAL no aceptó el audio (error " + error + ")";
                           } else {
                              problem = null;
                              played++;
                           }

                           Vec3 at = Vec3.m_82512_(nearest);
                           stream.physics.update(Minecraft.m_91087_(), at.f_82479_, at.f_82480_, at.f_82481_);
                           stream.physics.apply(stream.source);
                           if (stream.physics.hasVirt) {
                              at = new Vec3(stream.physics.vx, stream.physics.vy, stream.physics.vz);
                           }

                           AL10.alSource3f(stream.source, 4100, (float)at.f_82479_, (float)at.f_82480_, (float)at.f_82481_);
                           AL10.alSourcef(stream.source, 4106, Math.min(1.0F, gain));
                           if (AL10.alGetSourcei(stream.source, 4112) != 4114 && stream.queued >= 3) {
                              AL10.alSourcePlay(stream.source);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static float blocksVolume() {
      return Minecraft.m_91087_().f_91066_.m_92147_(SoundSource.BLOCKS);
   }

   private static PaPlayback.Stream streamFor(long key, long context) {
      PaPlayback.Stream stream = STREAMS.get(key);
      if (stream != null && stream.context != context) {
         STREAMS.remove(key);
         stream = null;
      }

      if (stream != null) {
         return stream;
      } else {
         AL10.alGetError();
         int source = AL10.alGenSources();
         int genError = AL10.alGetError();
         if (source != 0 && genError == 0) {
            int[] buffers = new int[16];

            for (int i = 0; i < 16; i++) {
               buffers[i] = AL10.alGenBuffers();
               if (buffers[i] == 0 || AL10.alGetError() != 0) {
                  for (int j = 0; j < i; j++) {
                     AL10.alDeleteBuffers(buffers[j]);
                  }

                  AL10.alDeleteSources(source);
                  problem = "no se pudieron crear los buffers de audio";
                  return null;
               }
            }

            AL10.alSourcef(source, 4129, 0.0F);
            AL10.alSourcei(source, 514, 0);
            AL10.alSourcef(source, 4099, 1.0F);
            stream = new PaPlayback.Stream(context, source, buffers);
            STREAMS.put(key, stream);
            return stream;
         } else {
            problem = "no se pudo crear la fuente de audio (OpenAL error " + genError + ")";
            return null;
         }
      }
   }

   private static void recycle(PaPlayback.Stream stream) {
      for (int processed = AL10.alGetSourcei(stream.source, 4118); processed-- > 0; stream.queued = Math.max(0, stream.queued - 1)) {
         int buffer = AL10.alSourceUnqueueBuffers(stream.source);
         stream.free.addLast(buffer);
      }
   }

   private static void release(PaPlayback.Stream stream) {
      stream.physics.release();
      if (stream.context == ALC10.alcGetCurrentContext()) {
         AL10.alSourceStop(stream.source);
         AL10.alSourcei(stream.source, 4105, 0);
         AL10.alDeleteSources(stream.source);

         for (int buffer : stream.buffers) {
            AL10.alDeleteBuffers(buffer);
         }
      }
   }

   public static void tick() {
      if (!STREAMS.isEmpty()) {
         long now = System.currentTimeMillis();
         long context = ALC10.alcGetCurrentContext();
         Iterator<PaPlayback.Stream> it = STREAMS.values().iterator();

         while (it.hasNext()) {
            PaPlayback.Stream stream = it.next();
            if (stream.context != context) {
               it.remove();
            } else {
               recycle(stream);
               if (!stream.faded && now - stream.lastAudioMs > 110L) {
                  fadeOut(stream);
               }

               if (now - stream.lastAudioMs > 2500L && AL10.alGetSourcei(stream.source, 4112) != 4114) {
                  release(stream);
                  it.remove();
               }
            }
         }
      }
   }

   private static void fadeOut(PaPlayback.Stream stream) {
      stream.faded = true;
      if (!stream.free.isEmpty() && !(Math.abs(stream.lastSample) < 2.0F) && AL10.alGetSourcei(stream.source, 4112) == 4114) {
         int n = 320;
         if (scratch.capacity() < n) {
            scratch = BufferUtils.createShortBuffer(n);
         }

         scratch.clear();

         for (int i = 0; i < n; i++) {
            double k = 0.5 + 0.5 * Math.cos(3.141592653589793 * i / n);
            scratch.put((short)(stream.lastSample * k));
         }

         scratch.flip();
         int buffer = stream.free.pollFirst();
         AL10.alGetError();
         AL10.alBufferData(buffer, 4353, scratch, 16000);
         AL10.alSourceQueueBuffers(stream.source, buffer);
         stream.queued++;
         AL10.alGetError();
      }
   }

   public static void shutdown() {
      for (PaPlayback.Stream stream : STREAMS.values()) {
         release(stream);
      }

      STREAMS.clear();
   }

   private static final class Stream {
      final long context;
      final int source;
      final int[] buffers;
      final ArrayDeque<Integer> free = new ArrayDeque<>();
      int queued;
      long lastAudioMs;
      float lastSample;
      boolean faded = true;
      float lp1;
      float lp2;
      final SoundPhysics.External physics = new SoundPhysics.External();

      Stream(long context, int source, int[] buffers) {
         this.context = context;
         this.source = source;
         this.buffers = buffers;

         for (int buffer : buffers) {
            this.free.add(buffer);
         }
      }
   }
}
