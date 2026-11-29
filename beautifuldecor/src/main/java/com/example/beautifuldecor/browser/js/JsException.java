package com.example.beautifuldecor.browser.js;

public final class JsException extends RuntimeException {
   private static final long serialVersionUID = 1L;
   public final transient Object value;

   public JsException(Object value) {
      super(null, null, false, false);
      this.value = value;
   }

   @Override
   public String getMessage() {
      try {
         return Js.describeError(this.value);
      } catch (RuntimeException ignored) {
         return "error de JavaScript";
      }
   }
}
