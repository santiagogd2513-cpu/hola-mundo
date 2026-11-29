package com.example.beautifuldecor.megaphone.client;

interface MicBackend {
   String name();

   void open() throws Exception;

   int read(short[] var1, int var2) throws Exception;

   void close();
}
