package com.example.beautifuldecor.browser.js;

public final class JsSyntaxError extends RuntimeException {
   private static final long serialVersionUID = 1L;
   public final int line;

   public JsSyntaxError(String message, int line) {
      super(message, null, false, false);
      this.line = line;
   }
}
