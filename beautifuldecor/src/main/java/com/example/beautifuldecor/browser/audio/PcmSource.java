package com.example.beautifuldecor.browser.audio;

import java.io.Closeable;
import java.io.IOException;

public interface PcmSource extends Closeable {
   int channels();

   int sampleRate();

   int read(byte[] var1) throws IOException;
}
