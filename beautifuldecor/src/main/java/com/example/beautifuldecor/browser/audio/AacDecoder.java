package com.example.beautifuldecor.browser.audio;

import java.util.Arrays;

public final class AacDecoder {
   private static final int ONLY_LONG = 0;
   private static final int LONG_START = 1;
   private static final int EIGHT_SHORT = 2;
   private static final int LONG_STOP = 3;
   private static final int ZERO_HCB = 0;
   private static final int NOISE_HCB = 13;
   private static final int INTENSITY_HCB2 = 14;
   private static final int INTENSITY_HCB = 15;
   private static final int[] SAMPLE_RATES = new int[]{96000, 88200, 64000, 48000, 44100, 32000, 24000, 22050, 16000, 12000, 11025, 8000, 7350};
   private static final AacDecoder.Huff[] SPEC = new AacDecoder.Huff[12];
   private static final AacDecoder.Huff SF_HUFF;
   private static final int[] SPEC_COUNT = new int[]{0, 81, 81, 81, 81, 81, 81, 64, 64, 169, 169, 289};
   private static final float[] POW43 = new float[8192];
   private static final float[] POW2SF = new float[320];
   private static final float[] SINE_LONG = new float[1024];
   private static final float[] SINE_SHORT = new float[128];
   private static final float[] KBD_LONG = new float[1024];
   private static final float[] KBD_SHORT = new float[128];
   private final int sfIndex;
   private final int sampleRate;
   private final int outChannels;
   private final int channelConfig;
   private boolean sbrSeen;
   private final AacDecoder.Ics ics0 = new AacDecoder.Ics();
   private final AacDecoder.Ics ics1 = new AacDecoder.Ics();
   private final AacDecoder.ChanState[] states = new AacDecoder.ChanState[16];
   private final float[][] chanOut = new float[16][1024];
   private final int[] chanRole = new int[16];
   private int chanCount;
   private int noiseSeed = 523124044;
   private final boolean[][] msUsed = new boolean[8][64];
   private int msPresent;
   private final double[] fftRe = new double[512];
   private final double[] fftIm = new double[512];
   private final double[] dct = new double[1024];
   private final float[] blk = new float[2048];
   private final float[] shortBuf = new float[256];
   private final double[][] twRe = new double[2][];
   private final double[][] twIm = new double[2][];
   private final double[][] tpRe = new double[2][];
   private final double[][] tpIm = new double[2][];

   private static int[] unhex(String s, int width) {
      int n = s.length() / width;
      int[] r = new int[n];

      for (int i = 0; i < n; i++) {
         r[i] = Integer.parseInt(s.substring(i * width, (i + 1) * width), 16);
      }

      return r;
   }

   private static double bessel0(double x) {
      double sum = 1.0;
      double term = 1.0;
      double h = x / 2.0;

      for (int k = 1; k < 60; k++) {
         term *= h / k * (h / k);
         sum += term;
         if (term < 1.0E-20 * sum) {
            break;
         }
      }

      return sum;
   }

   private static void kbd(float[] out, double alpha) {
      int m = out.length;
      double[] w = new double[m + 1];
      double total = 0.0;

      for (int p = 0; p <= m; p++) {
         double r = 2.0 * p / m - 1.0;
         w[p] = bessel0(3.141592653589793 * alpha * Math.sqrt(Math.max(0.0, 1.0 - r * r)));
         total += w[p];
      }

      double acc = 0.0;

      for (int n = 0; n < m; n++) {
         acc += w[n];
         out[n] = (float)Math.sqrt(acc / total);
      }
   }

   public AacDecoder(byte[] asc) {
      AacDecoder.Bits b = new AacDecoder.Bits(asc);
      int aot = audioObjectType(b);
      int sfi = b.get(4);
      int rate;
      if (sfi == 15) {
         rate = b.get(24);
         sfi = nearestIndex(rate);
      } else {
         if (sfi >= SAMPLE_RATES.length) {
            throw new AacDecoder.Unsupported("frecuencia AAC no válida");
         }

         rate = SAMPLE_RATES[sfi];
      }

      int cfg = b.get(4);
      if (aot == 5 || aot == 29) {
         int esfi = b.get(4);
         if (esfi == 15) {
            b.get(24);
         }

         aot = audioObjectType(b);
         this.sbrSeen = true;
      }

      if (aot != 2 && aot != 1) {
         throw new AacDecoder.Unsupported("AAC de tipo " + aot + " (solo AAC-LC)");
      } else if (b.get1() != 0) {
         throw new AacDecoder.Unsupported("AAC con 960 muestras por bloque");
      } else {
         if (b.get1() != 0) {
            b.get(14);
         }

         if (cfg >= 1 && cfg <= 7) {
            this.sfIndex = sfi;
            this.sampleRate = rate;
            this.channelConfig = cfg;
            this.outChannels = cfg == 1 ? 1 : 2;
         } else {
            throw new AacDecoder.Unsupported("AAC con configuración de canales " + cfg);
         }
      }
   }

   private static int audioObjectType(AacDecoder.Bits b) {
      int t = b.get(5);
      if (t == 31) {
         t = 32 + b.get(6);
      }

      return t;
   }

   private static int nearestIndex(int rate) {
      int best = 0;

      for (int i = 0; i < 12; i++) {
         if (Math.abs(SAMPLE_RATES[i] - rate) < Math.abs(SAMPLE_RATES[best] - rate)) {
            best = i;
         }
      }

      return best;
   }

   public int sampleRate() {
      return this.sampleRate;
   }

   public int channels() {
      return this.outChannels;
   }

   public boolean sbrDeclared() {
      return this.sbrSeen;
   }

   public short[] decode(byte[] au) {
      AacDecoder.Bits b = new AacDecoder.Bits(au);
      this.chanCount = 0;
      int sce = 0;
      int cpe = 0;

      while (!b.overrun()) {
         int id = b.get(3);
         if (id == 7) {
            return this.mix();
         }

         switch (id) {
            case 0:
            case 3:
               b.get(4);
               this.parseIcs(b, this.ics0, false, null);
               this.reconstructPair(this.ics0, null, false);
               this.chanRole[this.chanCount - 1] = id == 3 ? 5 : (sce++ == 0 ? 0 : 6);
               break;
            case 1:
               b.get(4);
               boolean common = b.get1() != 0;
               if (common) {
                  this.parseIcsInfo(b, this.ics0);
                  copyInfo(this.ics0, this.ics1);
                  this.msPresent = b.get(2);
                  if (this.msPresent == 3) {
                     throw new IllegalStateException("ms_mask_present inválido");
                  }

                  if (this.msPresent != 1) {
                     if (this.msPresent == 2) {
                        for (int g = 0; g < this.ics0.numGroups; g++) {
                           Arrays.fill(this.msUsed[g], true);
                        }
                     }
                  } else {
                     for (int g = 0; g < this.ics0.numGroups; g++) {
                        for (int s = 0; s < this.ics0.maxSfb; s++) {
                           this.msUsed[g][s] = b.get1() != 0;
                        }
                     }
                  }

                  this.parseIcsBody(b, this.ics0);
                  this.parseIcsBody(b, this.ics1);
               } else {
                  this.msPresent = 0;
                  this.parseIcs(b, this.ics0, false, null);
                  this.parseIcs(b, this.ics1, false, null);
               }

               this.reconstructPair(this.ics0, this.ics1, common);
               int role = cpe++;
               this.chanRole[this.chanCount - 2] = 10 + role * 2;
               this.chanRole[this.chanCount - 1] = 11 + role * 2;
               break;
            case 2:
               throw new AacDecoder.Unsupported("AAC con canal de acoplamiento");
            case 4:
               this.skipDse(b);
               break;
            case 5:
               throw new AacDecoder.Unsupported("AAC con PCE");
            case 6:
               this.skipFil(b);
               break;
            default:
               throw new IllegalStateException("elemento AAC");
         }
      }

      throw new IllegalStateException("unidad AAC truncada");
   }

   private void skipDse(AacDecoder.Bits b) {
      b.get(4);
      boolean align = b.get1() != 0;
      int count = b.get(8);
      if (count == 255) {
         count += b.get(8);
      }

      if (align) {
         b.align();
      }

      b.pos += count * 8;
   }

   private void skipFil(AacDecoder.Bits b) {
      int count = b.get(4);
      if (count == 15) {
         count += b.get(8) - 1;
      }

      if (count > 0) {
         int type = b.get(4);
         if (type == 13 || type == 14) {
            this.sbrSeen = true;
         }

         b.pos += count * 8 - 4;
      }
   }

   private static void copyInfo(AacDecoder.Ics a, AacDecoder.Ics c) {
      c.windowSequence = a.windowSequence;
      c.windowShape = a.windowShape;
      c.maxSfb = a.maxSfb;
      c.numGroups = a.numGroups;
      c.numWindows = a.numWindows;
      System.arraycopy(a.groupLen, 0, c.groupLen, 0, 8);
      c.swb = a.swb;
      c.numSwb = a.numSwb;
   }

   private void parseIcsInfo(AacDecoder.Bits b, AacDecoder.Ics ics) {
      b.get1();
      ics.windowSequence = b.get(2);
      ics.windowShape = b.get1();
      if (ics.windowSequence == 2) {
         ics.maxSfb = b.get(4);
         int grouping = b.get(7);
         ics.numWindows = 8;
         ics.numGroups = 1;
         ics.groupLen[0] = 1;

         for (int i = 0; i < 7; i++) {
            if ((grouping >> 6 - i & 1) == 0) {
               ics.groupLen[ics.numGroups++] = 1;
            } else {
               ics.groupLen[ics.numGroups - 1]++;
            }
         }

         ics.swb = AacTables.SWB_SHORT[this.sfIndex];
      } else {
         ics.maxSfb = b.get(6);
         if (b.get1() != 0) {
            throw new AacDecoder.Unsupported("AAC con predicción (perfil Main)");
         }

         ics.numWindows = 1;
         ics.numGroups = 1;
         ics.groupLen[0] = 1;
         ics.swb = AacTables.SWB_LONG[this.sfIndex];
      }

      ics.numSwb = ics.swb.length - 1;
      if (ics.maxSfb > ics.numSwb) {
         throw new IllegalStateException("max_sfb fuera de rango");
      }
   }

   private void parseIcs(AacDecoder.Bits b, AacDecoder.Ics ics, boolean common, AacDecoder.Ics info) {
      ics.globalGain = 0;
      int gain = b.get(8);
      this.parseIcsInfo(b, ics);
      ics.globalGain = gain;
      this.parseIcsData(b, ics);
   }

   private void parseIcsBody(AacDecoder.Bits b, AacDecoder.Ics ics) {
      ics.globalGain = b.get(8);
      this.parseIcsData(b, ics);
   }

   private void parseIcsData(AacDecoder.Bits b, AacDecoder.Ics ics) {
      this.parseSections(b, ics);
      this.parseScaleFactors(b, ics);
      ics.pulsePresent = b.get1() != 0;
      if (ics.pulsePresent) {
         if (ics.windowSequence == 2) {
            throw new IllegalStateException("pulsos en ventana corta");
         }

         ics.numPulse = b.get(2) + 1;
         ics.pulseStartSfb = b.get(6);
         if (ics.pulseStartSfb > ics.numSwb) {
            throw new IllegalStateException("pulse_start_sfb");
         }

         for (int i = 0; i < ics.numPulse; i++) {
            ics.pulseOff[i] = b.get(5);
            ics.pulseAmp[i] = b.get(4);
         }
      }

      ics.tnsPresent = b.get1() != 0;
      if (ics.tnsPresent) {
         this.parseTns(b, ics);
      }

      if (b.get1() != 0) {
         throw new AacDecoder.Unsupported("AAC con control de ganancia (SSR)");
      } else {
         this.parseSpectrum(b, ics);
      }
   }

   private void parseSections(AacDecoder.Bits b, AacDecoder.Ics ics) {
      boolean shortWin = ics.windowSequence == 2;
      int bitsIncr = shortWin ? 3 : 5;
      int esc = shortWin ? 7 : 31;
      ics.hasIntensity = false;
      ics.hasNoise = false;

      for (int g = 0; g < ics.numGroups; g++) {
         int k = 0;

         while (k < ics.maxSfb) {
            int cb = b.get(4);
            if (cb == 12) {
               throw new IllegalStateException("libro de códigos reservado");
            }

            int len = 0;

            int incr;
            while ((incr = b.get(bitsIncr)) == esc) {
               len += esc;
               if (b.overrun()) {
                  throw new IllegalStateException("sect_len");
               }
            }

            len += incr;
            if (len == 0 || k + len > ics.maxSfb) {
               throw new IllegalStateException("sect_len fuera de rango");
            }

            if (cb == 13) {
               ics.hasNoise = true;
            } else if (cb >= 14) {
               ics.hasIntensity = true;
            }

            for (int i = k; i < k + len; i++) {
               ics.cb[g][i] = cb;
            }

            k += len;
         }
      }
   }

   private void parseScaleFactors(AacDecoder.Bits b, AacDecoder.Ics ics) {
      int sf = ics.globalGain;
      int noise = ics.globalGain - 90;
      int isPos = 0;
      boolean firstNoise = true;

      for (int g = 0; g < ics.numGroups; g++) {
         for (int s = 0; s < ics.maxSfb; s++) {
            int cb = ics.cb[g][s];
            if (cb == 0) {
               ics.sf[g][s] = 0;
            } else if (cb >= 14) {
               isPos += SF_HUFF.read(b) - 60;
               if (isPos < -155 || isPos > 100) {
                  isPos = Math.max(-155, Math.min(100, isPos));
               }

               ics.sf[g][s] = isPos;
            } else if (cb == 13) {
               if (firstNoise) {
                  noise += b.get(9) - 256;
                  firstNoise = false;
               } else {
                  noise += SF_HUFF.read(b) - 60;
               }

               ics.sf[g][s] = noise;
            } else {
               sf += SF_HUFF.read(b) - 60;
               if (sf < 0 || sf > 255) {
                  throw new IllegalStateException("factor de escala fuera de rango");
               }

               ics.sf[g][s] = sf;
            }
         }
      }
   }

   private void parseTns(AacDecoder.Bits b, AacDecoder.Ics ics) {
      boolean shortWin = ics.windowSequence == 2;
      int nBitsFilt = shortWin ? 1 : 2;
      int nBitsLen = shortWin ? 4 : 6;
      int nBitsOrder = shortWin ? 3 : 5;
      int maxOrder = shortWin ? 7 : 12;

      for (int w = 0; w < ics.numWindows; w++) {
         ics.tnsFilt[w] = b.get(nBitsFilt);
         if (ics.tnsFilt[w] != 0) {
            int res = b.get1();
            ics.tnsRes[w] = res;
            int bits = res + 3;

            for (int f = 0; f < ics.tnsFilt[w]; f++) {
               ics.tnsLen[w][f] = b.get(nBitsLen);
               int order = b.get(nBitsOrder);
               if (order > maxOrder && order > 20) {
                  throw new IllegalStateException("orden TNS");
               }

               if (order > 20) {
                  throw new IllegalStateException("orden TNS");
               }

               ics.tnsOrder[w][f] = order;
               if (order > 0) {
                  ics.tnsDir[w][f] = b.get1();
                  int compress = b.get1();
                  int len = bits - compress;
                  float iqfac = (float)(((1 << bits - 1) - 0.5) / 1.5707963267948966);
                  float iqfacM = (float)(((1 << bits - 1) + 0.5) / 1.5707963267948966);

                  for (int i = 0; i < order; i++) {
                     int code = b.get(len);
                     int s = (code & 1 << len - 1) != 0 ? code - (1 << len) : code;
                     ics.tnsCoef[w][f][i] = (float)Math.sin(s / (s >= 0 ? iqfac : iqfacM));
                  }
               }
            }
         }
      }
   }

   private void parseSpectrum(AacDecoder.Bits b, AacDecoder.Ics ics) {
      int[] q = ics.quant;
      Arrays.fill(q, 0);
      int[] swb = ics.swb;
      int win0 = 0;

      for (int g = 0; g < ics.numGroups; g++) {
         int glen = ics.groupLen[g];

         for (int s = 0; s < ics.maxSfb; s++) {
            int cb = ics.cb[g][s];
            int start = swb[s];
            int width = swb[s + 1] - start;
            if (cb != 0 && cb < 13) {
               for (int w = 0; w < glen; w++) {
                  int base = (win0 + w) * 128 + start;
                  if (ics.windowSequence != 2) {
                     base = start;
                  }

                  this.readBand(b, cb, q, base, width);
               }
            }
         }

         win0 += glen;
      }

      if (b.overrun()) {
         throw new IllegalStateException("datos espectrales truncados");
      } else {
         if (ics.pulsePresent) {
            int pos = swb[ics.pulseStartSfb];

            for (int i = 0; i < ics.numPulse; i++) {
               pos += ics.pulseOff[i];
               if (pos >= 1024) {
                  throw new IllegalStateException("pulso fuera de rango");
               }

               if (q[pos] > 0) {
                  q[pos] += ics.pulseAmp[i];
               } else {
                  q[pos] -= ics.pulseAmp[i];
               }
            }
         }
      }
   }

   private void readBand(AacDecoder.Bits b, int cb, int[] q, int base, int width) {
      AacDecoder.Huff h = SPEC[cb];
      if (cb <= 4) {
         for (int k = 0; k < width; k += 4) {
            int sym = h.read(b);
            int w0 = sym / 27;
            int x0 = sym / 9 % 3;
            int y0 = sym / 3 % 3;
            int z0 = sym % 3;
            if (cb <= 2) {
               q[base + k] = w0 - 1;
               q[base + k + 1] = x0 - 1;
               q[base + k + 2] = y0 - 1;
               q[base + k + 3] = z0 - 1;
            } else {
               q[base + k] = w0 != 0 && b.get1() != 0 ? -w0 : w0;
               q[base + k + 1] = x0 != 0 && b.get1() != 0 ? -x0 : x0;
               q[base + k + 2] = y0 != 0 && b.get1() != 0 ? -y0 : y0;
               q[base + k + 3] = z0 != 0 && b.get1() != 0 ? -z0 : z0;
            }
         }
      } else {
         int mod = cb <= 6 ? 9 : (cb <= 8 ? 8 : (cb <= 10 ? 13 : 17));

         for (int kx = 0; kx < width; kx += 2) {
            int sym = h.read(b);
            int a = sym / mod;
            int c = sym % mod;
            if (cb <= 6) {
               q[base + kx] = a - 4;
               q[base + kx + 1] = c - 4;
            } else {
               int sa = a != 0 && b.get1() != 0 ? -1 : 1;
               int sc = c != 0 && b.get1() != 0 ? -1 : 1;
               if (cb == 11) {
                  if (a == 16) {
                     a = escape(b);
                  }

                  if (c == 16) {
                     c = escape(b);
                  }
               }

               q[base + kx] = sa * a;
               q[base + kx + 1] = sc * c;
            }
         }
      }
   }

   private static int escape(AacDecoder.Bits b) {
      int n = 4;

      while (b.get1() != 0) {
         if (++n > 12) {
            throw new IllegalStateException("escape AAC demasiado largo");
         }
      }

      return (1 << n) + b.get(n);
   }

   private void dequant(AacDecoder.Ics ics) {
      float[] spec = ics.spec;
      int[] q = ics.quant;
      Arrays.fill(spec, 0.0F);
      int[] swb = ics.swb;
      int win0 = 0;
      boolean shortWin = ics.windowSequence == 2;

      for (int g = 0; g < ics.numGroups; g++) {
         int glen = ics.groupLen[g];

         for (int s = 0; s < ics.maxSfb; s++) {
            int cb = ics.cb[g][s];
            int start = swb[s];
            int end = swb[s + 1];
            if (cb != 0 && cb <= 13) {
               for (int w = 0; w < glen; w++) {
                  int base = shortWin ? (win0 + w) * 128 : 0;
                  if (cb == 13) {
                     this.noise(spec, base + start, end - start, ics.sf[g][s]);
                  } else {
                     float gain = POW2SF[ics.sf[g][s]];

                     for (int k = start; k < end; k++) {
                        int v = q[base + k];
                        if (v != 0) {
                           int a = v < 0 ? -v : v;
                           if (a >= POW43.length) {
                              throw new IllegalStateException("valor cuantizado demasiado grande");
                           }

                           float f = POW43[a] * gain;
                           spec[base + k] = v < 0 ? -f : f;
                        }
                     }
                  }
               }
            }
         }

         win0 += glen;
      }
   }

   private void noise(float[] spec, int off, int n, int nrg) {
      double energy = 0.0;

      for (int i = 0; i < n; i++) {
         this.noiseSeed = this.noiseSeed * 1664525 + 1013904223;
         float v = this.noiseSeed;
         spec[off + i] = v;
         energy += (double)v * v;
      }

      if (!(energy <= 0.0)) {
         double target = Math.pow(2.0, nrg / 4.0);
         float scale = (float)(target / Math.sqrt(energy));

         for (int i = 0; i < n; i++) {
            spec[off + i] = spec[off + i] * scale;
         }
      }
   }

   private void midSide(AacDecoder.Ics l, AacDecoder.Ics r) {
      int win0 = 0;
      boolean shortWin = l.windowSequence == 2;

      for (int g = 0; g < l.numGroups; g++) {
         int glen = l.groupLen[g];

         for (int s = 0; s < l.maxSfb; s++) {
            if (this.msUsed[g][s] && l.cb[g][s] < 13 && r.cb[g][s] < 13) {
               for (int w = 0; w < glen; w++) {
                  int base = shortWin ? (win0 + w) * 128 : 0;

                  for (int k = l.swb[s]; k < l.swb[s + 1]; k++) {
                     float m = l.spec[base + k];
                     float sd = r.spec[base + k];
                     l.spec[base + k] = m + sd;
                     r.spec[base + k] = m - sd;
                  }
               }
            }
         }

         win0 += glen;
      }
   }

   private void intensity(AacDecoder.Ics l, AacDecoder.Ics r) {
      int win0 = 0;
      boolean shortWin = l.windowSequence == 2;

      for (int g = 0; g < l.numGroups; g++) {
         int glen = l.groupLen[g];

         for (int s = 0; s < r.maxSfb; s++) {
            int cb = r.cb[g][s];
            if (cb == 15 || cb == 14) {
               float c = cb == 15 ? 1.0F : -1.0F;
               if (this.msPresent != 0 && this.msUsed[g][s]) {
                  c = -c;
               }

               float scale = c * (float)Math.pow(0.5, 0.25 * r.sf[g][s]);

               for (int w = 0; w < glen; w++) {
                  int base = shortWin ? (win0 + w) * 128 : 0;

                  for (int k = l.swb[s]; k < l.swb[s + 1]; k++) {
                     r.spec[base + k] = l.spec[base + k] * scale;
                  }
               }
            }
         }

         win0 += glen;
      }
   }

   private void applyTns(AacDecoder.Ics ics) {
      boolean shortWin = ics.windowSequence == 2;
      int tnsMax = shortWin ? AacTables.TNS_MAX_BANDS_SHORT[this.sfIndex] : AacTables.TNS_MAX_BANDS_LONG[this.sfIndex];
      int mmm = Math.min(tnsMax, ics.maxSfb);
      float[] lpc = new float[21];
      float[] tmp = new float[21];

      for (int w = 0; w < ics.numWindows; w++) {
         int bottom = ics.numSwb;

         for (int f = 0; f < ics.tnsFilt[w]; f++) {
            int top = bottom;
            bottom = Math.max(0, bottom - ics.tnsLen[w][f]);
            int order = ics.tnsOrder[w][f];
            if (order != 0) {
               float[] k = ics.tnsCoef[w][f];
               lpc[0] = 1.0F;

               for (int m = 1; m <= order; m++) {
                  float km = k[m - 1];
                  System.arraycopy(lpc, 0, tmp, 0, m);

                  for (int i = 1; i < m; i++) {
                     lpc[i] = tmp[i] + km * tmp[m - i];
                  }

                  lpc[m] = km;
               }

               int start = ics.swb[Math.min(bottom, mmm)];
               int end = ics.swb[Math.min(top, mmm)];
               int size = end - start;
               if (size > 0) {
                  int inc = 1;
                  int pos = start;
                  if (ics.tnsDir[w][f] != 0) {
                     inc = -1;
                     pos = end - 1;
                  }

                  pos += w * 128;
                  float[] sp = ics.spec;

                  for (int m = 0; m < size; pos += inc) {
                     int lim = Math.min(m, order);
                     float acc = 0.0F;

                     for (int i = 1; i <= lim; i++) {
                        acc += sp[pos - i * inc] * lpc[i];
                     }

                     sp[pos] -= acc;
                     m++;
                  }
               }
            }
         }
      }
   }

   private void reconstructPair(AacDecoder.Ics a, AacDecoder.Ics c, boolean common) {
      this.dequant(a);
      if (c != null) {
         this.dequant(c);
         if (common && this.msPresent != 0) {
            this.midSide(a, c);
         }

         if (c.hasIntensity) {
            this.intensity(a, c);
         }
      }

      this.synth(a, this.chanCount++);
      if (c != null) {
         this.synth(c, this.chanCount++);
      }
   }

   private void synth(AacDecoder.Ics ics, int ch) {
      if (ch >= this.states.length) {
         throw new AacDecoder.Unsupported("demasiados canales AAC");
      } else {
         AacDecoder.ChanState cs = this.states[ch];
         if (cs == null) {
            cs = new AacDecoder.ChanState();
            this.states[ch] = cs;
         }

         if (ics.tnsPresent) {
            this.applyTns(ics);
         }

         float[] blk = this.blk;
         float[] longPrev = cs.prevShape == 1 ? KBD_LONG : SINE_LONG;
         float[] longCur = ics.windowShape == 1 ? KBD_LONG : SINE_LONG;
         float[] shortPrev = cs.prevShape == 1 ? KBD_SHORT : SINE_SHORT;
         float[] shortCur = ics.windowShape == 1 ? KBD_SHORT : SINE_SHORT;
         switch (ics.windowSequence) {
            case 2:
               Arrays.fill(blk, 0.0F);

               for (int w = 0; w < 8; w++) {
                  this.imdct(ics.spec, w * 128, 128, this.shortBuf);
                  float[] rise = w == 0 ? shortPrev : shortCur;
                  int o = 448 + w * 128;

                  for (int n = 0; n < 128; n++) {
                     blk[o + n] = blk[o + n] + this.shortBuf[n] * rise[n];
                  }

                  for (int n = 0; n < 128; n++) {
                     blk[o + 128 + n] = blk[o + 128 + n] + this.shortBuf[128 + n] * shortCur[127 - n];
                  }
               }
               break;
            default:
               this.imdct(ics.spec, 0, 1024, blk);
               switch (ics.windowSequence) {
                  case 0:
                     for (int n = 0; n < 1024; n++) {
                        blk[n] *= longPrev[n];
                        blk[1024 + n] = blk[1024 + n] * longCur[1023 - n];
                     }
                     break;
                  case 1:
                     for (int n = 0; n < 1024; n++) {
                        blk[n] *= longPrev[n];
                     }

                     for (int n = 1024; n < 1472; n++) {
                        blk[n] *= 1.0F;
                     }

                     for (int n = 0; n < 128; n++) {
                        blk[1472 + n] = blk[1472 + n] * shortCur[127 - n];
                     }

                     Arrays.fill(blk, 1600, 2048, 0.0F);
                     break;
                  default:
                     Arrays.fill(blk, 0, 448, 0.0F);

                     for (int n = 0; n < 128; n++) {
                        blk[448 + n] = blk[448 + n] * shortPrev[n];
                     }

                     for (int n = 0; n < 1024; n++) {
                        blk[1024 + n] = blk[1024 + n] * longCur[1023 - n];
                     }
               }
         }

         float[] out = this.chanOut[ch];
         float[] ov = cs.overlap;

         for (int n = 0; n < 1024; n++) {
            out[n] = ov[n] + blk[n];
            ov[n] = blk[1024 + n];
         }

         cs.prevShape = ics.windowShape;
      }
   }

   private void ensureTwiddles(int m) {
      int idx = m == 1024 ? 0 : 1;
      if (this.twRe[idx] == null) {
         int h = m / 2;
         double[] re = new double[h];
         double[] im = new double[h];
         double[] pre = new double[h];
         double[] pim = new double[h];

         for (int n = 0; n < h; n++) {
            double a = -3.141592653589793 * (n + 0.25) / m;
            re[n] = Math.cos(a);
            im[n] = Math.sin(a);
            double c = -3.141592653589793 * n / m;
            pre[n] = Math.cos(c);
            pim[n] = Math.sin(c);
         }

         this.twRe[idx] = re;
         this.twIm[idx] = im;
         this.tpRe[idx] = pre;
         this.tpIm[idx] = pim;
      }
   }

   private void imdct(float[] spec, int off, int m, float[] out) {
      this.ensureTwiddles(m);
      int idx = m == 1024 ? 0 : 1;
      double[] twr = this.twRe[idx];
      double[] twi = this.twIm[idx];
      double[] tpr = this.tpRe[idx];
      double[] tpi = this.tpIm[idx];
      int h = m / 2;
      double[] re = this.fftRe;
      double[] im = this.fftIm;

      for (int n = 0; n < h; n++) {
         double a = spec[off + 2 * n];
         double b = spec[off + m - 1 - 2 * n];
         re[n] = a * twr[n] - b * twi[n];
         im[n] = a * twi[n] + b * twr[n];
      }

      fft(re, im, h);
      double[] y = this.dct;

      for (int n = 0; n < h; n++) {
         double r = re[n] * tpr[n] - im[n] * tpi[n];
         double i = re[n] * tpi[n] + im[n] * tpr[n];
         y[2 * n] = r;
         y[m - 1 - 2 * n] = -i;
      }

      double sc = 2.0 / (2 * m);
      int h2 = m / 2;

      for (int n = 0; n < h2; n++) {
         out[n] = (float)(y[n + h2] * sc);
      }

      for (int n = h2; n < h2 + m; n++) {
         out[n] = (float)(-y[3 * h2 - 1 - n] * sc);
      }

      for (int n = h2 + m; n < 2 * m; n++) {
         out[n] = (float)(-y[n - 3 * h2] * sc);
      }
   }

   private static void fft(double[] re, double[] im, int n) {
      int j = 0;

      for (int i = 1; i < n; i++) {
         int bit;
         for (bit = n >> 1; (j & bit) != 0; bit >>= 1) {
            j ^= bit;
         }

         j ^= bit;
         if (i < j) {
            double t = re[i];
            re[i] = re[j];
            re[j] = t;
            t = im[i];
            im[i] = im[j];
            im[j] = t;
         }
      }

      for (int len = 2; len <= n; len <<= 1) {
         double ang = -6.283185307179586 / len;
         double wr = Math.cos(ang);
         double wi = Math.sin(ang);

         for (int i = 0; i < n; i += len) {
            double cr = 1.0;
            double ci = 0.0;

            for (int k = 0; k < len / 2; k++) {
               int a = i + k;
               int b = a + len / 2;
               double xr = re[b] * cr - im[b] * ci;
               double xi = re[b] * ci + im[b] * cr;
               re[b] = re[a] - xr;
               im[b] = im[a] - xi;
               re[a] += xr;
               im[a] += xi;
               double t = cr * wr - ci * wi;
               ci = cr * wi + ci * wr;
               cr = t;
            }
         }
      }
   }

   private short[] mix() {
      int n = this.chanCount;
      if (n == 0) {
         throw new IllegalStateException("unidad AAC sin canales");
      } else {
         short[] pcm = new short[1024 * this.outChannels];
         if (this.outChannels == 1) {
            float[] c = this.chanOut[0];

            for (int i = 0; i < 1024; i++) {
               pcm[i] = toShort(c[i]);
            }

            return pcm;
         } else if (n == 1) {
            float[] c = this.chanOut[0];

            for (int i = 0; i < 1024; i++) {
               short v = toShort(c[i]);
               pcm[2 * i] = v;
               pcm[2 * i + 1] = v;
            }

            return pcm;
         } else if (n == 2 && this.chanRole[0] == 10) {
            float[] l = this.chanOut[0];
            float[] r = this.chanOut[1];

            for (int i = 0; i < 1024; i++) {
               pcm[2 * i] = toShort(l[i]);
               pcm[2 * i + 1] = toShort(r[i]);
            }

            return pcm;
         } else {
            float[] left = new float[1024];
            float[] right = new float[1024];
            float norm = 0.4142159F;

            for (int ch = 0; ch < n; ch++) {
               int role = this.chanRole[ch];
               float[] c = this.chanOut[ch];
               float lw = 0.0F;
               float rw = 0.0F;
               if (role == 0) {
                  lw = 0.7071F;
                  rw = 0.7071F;
               } else if (role == 10) {
                  lw = 1.0F;
               } else if (role == 11) {
                  rw = 1.0F;
               } else if (role == 12 || role == 14) {
                  lw = role == 12 ? 0.7071F : 0.5F;
               } else if (role == 13 || role == 15) {
                  rw = role == 13 ? 0.7071F : 0.5F;
               }

               if (lw != 0.0F || rw != 0.0F) {
                  for (int i = 0; i < 1024; i++) {
                     left[i] += c[i] * lw;
                     right[i] += c[i] * rw;
                  }
               }
            }

            for (int i = 0; i < 1024; i++) {
               pcm[2 * i] = toShort(left[i] * norm);
               pcm[2 * i + 1] = toShort(right[i] * norm);
            }

            return pcm;
         }
      }
   }

   private static short toShort(float v) {
      int x = (int)Math.floor(v + 0.5F);
      return (short)(x < -32768 ? -32768 : Math.min(x, 32767));
   }

   static {
      for (int cb = 1; cb <= 11; cb++) {
         int[] lens = unhex(AacTables.SPEC_LEN_HEX[cb - 1], 2);
         int[] codes = unhex(AacTables.SPEC_CODE_HEX[cb - 1], 4);
         SPEC[cb] = new AacDecoder.Huff(lens, codes, SPEC_COUNT[cb]);
      }

      SF_HUFF = new AacDecoder.Huff(
         unhex(
            "1212121213131313131313131313131313131312131211111011101010100f0f0e0e0e0e0e0e0d0d0c0c0c0b0c0b0a0a0a09090808080706060504030104040506060707080809090a0a0a0b0b0b0b0c0c0d0d0d0e0e100f100f12131313131313131313131313131313131313131313131313131313131313",
            2
         ),
         unhex(
            "03ffe803ffe603ffe703ffe507fff507fff107ffed07fff607ffee07ffef07fff007fffc07fffd07ffff07fffe07fff707fff807fffb07fff903ffe407fffa03ffe301ffef01fff000fff501ffee00fff200fff300fff400fff1007ff6007ff7003ff9003ff5003ff7003ff3003ff6003ff2001ff7001ff5000ff9000ff7000ff60007f9000ff40007f80003f90003f70003f50001f80001f70000fa0000f80000f600007900003a00003800001a00000b00000400000000000a00000c00001b00003900003b00007800007a0000f70000f90001f60001f90003f40003f60003f80007f50007f40007f60007f7000ff5000ff8001ff4001ff6001ff8003ff8003ff400fff0007ff400fff6007ff503ffe207ffd907ffda07ffdb07ffdc07ffdd07ffde07ffd807ffd207ffd307ffd407ffd507ffd607fff207ffdf07ffe707ffe807ffe907ffea07ffeb07ffe607ffe007ffe107ffe207ffe307ffe407ffe507ffd707ffec07fff407fff3",
            6
         ),
         121
      );

      for (int i = 0; i < POW43.length; i++) {
         POW43[i] = (float)Math.pow(i, 1.3333333333333333);
      }

      for (int i = 0; i < POW2SF.length; i++) {
         POW2SF[i] = (float)Math.pow(2.0, (i - 100) / 4.0);
      }

      for (int i = 0; i < 1024; i++) {
         SINE_LONG[i] = (float)Math.sin(0.0015339807878856412 * (i + 0.5));
      }

      for (int i = 0; i < 128; i++) {
         SINE_SHORT[i] = (float)Math.sin(0.01227184630308513 * (i + 0.5));
      }

      kbd(KBD_LONG, 4.0);
      kbd(KBD_SHORT, 6.0);
   }

   private static final class Bits {
      final byte[] d;
      int pos;
      final int end;

      Bits(byte[] data) {
         this.d = data;
         this.end = data.length * 8;
      }

      int get1() {
         int p = this.pos++;
         int i = p >> 3;
         return i >= this.d.length ? 0 : this.d[i] >> 7 - (p & 7) & 1;
      }

      int get(int n) {
         int v = 0;

         while (n > 0) {
            int p = this.pos;
            int i = p >> 3;
            int avail = 8 - (p & 7);
            int take = Math.min(avail, n);
            int cur = i < this.d.length ? this.d[i] & 255 : 0;
            v = v << take | cur >> avail - take & (1 << take) - 1;
            this.pos += take;
            n -= take;
         }

         return v;
      }

      void align() {
         this.pos = this.pos + 7 & -8;
      }

      boolean overrun() {
         return this.pos > this.end;
      }
   }

   private static final class ChanState {
      final float[] overlap = new float[1024];
      int prevShape;
   }

   private static final class Huff {
      final int[] t;

      Huff(int[] lens, int[] codes, int n) {
         int[] tree = new int[2 * (n + 2) * 2];
         int nodes = 1;

         for (int s = 0; s < n; s++) {
            int len = lens[s];
            if (len != 0) {
               int node = 0;

               for (int b = len - 1; b >= 0; b--) {
                  int bit = codes[s] >> b & 1;
                  int idx = node * 2 + bit;
                  if (b == 0) {
                     tree[idx] = -(s + 1);
                  } else {
                     if (tree[idx] == 0) {
                        tree[idx] = nodes++;
                     }

                     node = tree[idx];
                  }
               }
            }
         }

         this.t = Arrays.copyOf(tree, nodes * 2);
      }

      int read(AacDecoder.Bits b) {
         int node = 0;

         for (int i = 0; i < 24; i++) {
            int v = this.t[node * 2 + b.get1()];
            if (v < 0) {
               return -v - 1;
            }

            if (v == 0) {
               break;
            }

            node = v;
         }

         throw new IllegalStateException("código Huffman inválido");
      }
   }

   private static final class Ics {
      int windowSequence;
      int windowShape;
      int maxSfb;
      int numGroups;
      int numWindows;
      final int[] groupLen = new int[8];
      int[] swb;
      int numSwb;
      final int[][] cb = new int[8][64];
      final int[][] sf = new int[8][64];
      int globalGain;
      boolean pulsePresent;
      int numPulse;
      int pulseStartSfb;
      final int[] pulseOff = new int[4];
      final int[] pulseAmp = new int[4];
      boolean tnsPresent;
      final int[] tnsFilt = new int[8];
      final int[] tnsRes = new int[8];
      final int[][] tnsLen = new int[8][3];
      final int[][] tnsOrder = new int[8][3];
      final int[][] tnsDir = new int[8][3];
      final float[][][] tnsCoef = new float[8][3][20];
      final float[] spec = new float[1024];
      final int[] quant = new int[1024];
      boolean hasIntensity;
      boolean hasNoise;
   }

   public static final class Unsupported extends RuntimeException {
      private static final long serialVersionUID = 1L;

      public Unsupported(String what) {
         super(what);
      }
   }
}
