package com.example.beautifuldecor.browser.js;

public abstract class IterRec {
   public static final Object DONE = new Object();

   public abstract Object next();

   public void close() {
   }
}
