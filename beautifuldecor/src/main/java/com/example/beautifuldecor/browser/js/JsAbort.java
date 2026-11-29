package com.example.beautifuldecor.browser.js;

public final class JsAbort extends Error {
   private static final long serialVersionUID = 1L;

   public JsAbort(String message) {
      super(message, null, false, false);
   }
}
