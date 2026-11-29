package com.example.beautifuldecor.client;

import com.example.beautifuldecor.block.HsComputers;
import com.example.beautifuldecor.browser.BrowserSession;
import com.example.beautifuldecor.browser.Css;
import com.example.beautifuldecor.browser.Downloads;
import com.example.beautifuldecor.browser.HtmlParser;
import com.example.beautifuldecor.browser.InternalPages;
import com.example.beautifuldecor.browser.Layout;
import com.example.beautifuldecor.browser.Node;
import com.example.beautifuldecor.browser.Page;
import com.example.beautifuldecor.browser.PageRuntime;
import com.example.beautifuldecor.browser.ScrollAnchor;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public class HsBrowserScreen extends Screen {
   private static final int PAD = 6;
   private static final int HEADER_H = 13;
   private static final int TOOL_H = 20;
   private static final int STATUS_H = 11;
   private static final int AUDIO_H = 17;
   private static final int BAR_W = 7;
   private static final int[] ZOOMS = new int[]{50, 60, 70, 80, 90, 100, 110, 125, 150, 175, 200};
   private static final int BG = -15724010;
   private static final int C_TEXT = -2630944;
   private static final int C_HEADING = -986378;
   private static final int C_LINK = -9652481;
   private static final int C_LINK_HOVER = -5713153;
   private static final int C_MUTED = -7498333;
   private static final int C_CODE = -6301528;
   private static final int C_MARK = -1720197;
   private static final int C_ERROR = -495247;
   private static final int C_CODE_BG = -15263200;
   private static final int C_QUOTE = -12959408;
   private static final int C_FIELD = -16052976;
   private static final int C_EDGE = -12959408;
   private static final int B_BACK = 0;
   private static final int B_FORWARD = 1;
   private static final int B_RELOAD = 2;
   private static final int B_HOME = 3;
   private static final int B_DOWNLOADS = 4;
   private static final int B_ZOOM_OUT = 5;
   private static final int B_ZOOM_IN = 6;
   private static final int B_CLOSE = 7;
   private static BrowserSession session;
   private static int zoom = 100;
   private static volatile BlockPos anchorPos;
   private static volatile ResourceKey<Level> anchorDim;
   private static final BrowserSession.Audio HOST = new BrowserSession.Audio() {
      @Override
      public void playUrl(String url, String title) {
         HsBrowserScreen.stopVideo();
         HsAudioPlayer.get().play(url, null, title, HsBrowserScreen.anchorPos, HsBrowserScreen.anchorDim);
      }

      @Override
      public void playFile(Path file) {
         HsBrowserScreen.stopVideo();
         HsAudioPlayer.get().play(null, file, file.getFileName().toString(), HsBrowserScreen.anchorPos, HsBrowserScreen.anchorDim);
      }

      @Override
      public void playVideoUrl(String url, String title) {
         HsVideoPlayer.get().play(url, null, title, HsBrowserScreen.anchorPos, HsBrowserScreen.anchorDim);
      }

      @Override
      public void playVideoFile(Path file) {
         HsVideoPlayer.get().play(null, file, file.getFileName().toString(), HsBrowserScreen.anchorPos, HsBrowserScreen.anchorDim);
      }
   };
   private final BlockPos computer;
   private final PageImages images = new PageImages();
   private final List<HsBrowserScreen.Btn> buttons = new ArrayList<>();
   private EditBox address;
   private int addrX;
   private int addrY;
   private int addrW;
   private int addrH;
   private int zoomLabelX = -1;
   private Page page;
   private int layoutVersion = -1;
   private int layoutWidth = -1;
   private int layoutZoom = -1;
   private int layoutImages = -1;
   private long lastLayoutMs;
   private long lastLayoutCost;
   private long stickUntil;
   private int lastNav = -1;
   private float scroll;
   private String pendingAnchor;
   private String hoverHref;
   private String lastShownUrl = "";
   private boolean pressed;
   private boolean dragged;
   private double pressX;
   private double pressY;
   private float pressScroll;
   private int barGrab = -1;
   private boolean volumeDrag;
   private PageRuntime.SelectInfo popup;
   private int popupX;
   private int popupY;
   private int popupW;
   private int popupFirst;
   private Node focusNode;
   private boolean focusText;
   private int lastMoveX = -2147483648;
   private int lastMoveY = -2147483648;
   private int lastVpW = -1;
   private int lastVpH = -1;
   private int lastVpY = -1;
   private final Layout.Metrics metrics = new Layout.Metrics() {
      @Override
      public int width(String text, int flags, int scale) {
         int w = flags == 0 ? HsBrowserScreen.this.f_96547_.m_92895_(text) : HsBrowserScreen.this.f_96547_.m_92852_(HsBrowserScreen.styled(text, flags));
         return Math.max(0, Math.round(w * scale / 100.0F));
      }

      @Override
      public int lineHeight(int scale) {
         return Math.round(9 * scale / 100.0F) + 2;
      }
   };
   private static final int POPUP_ROW = 12;
   private static final int POPUP_ROWS = 10;

   private static void stopVideo() {
      if (HsVideoPlayer.get().active()) {
         HsVideoPlayer.get().stop();
      }
   }

   public HsBrowserScreen(BlockPos computer) {
      super(Component.m_237115_("gui.beautifuldecor.browser.title"));
      this.computer = computer;
   }

   public static void open(Minecraft minecraft, BlockPos computer) {
      Downloads.init(minecraft.f_91069_.toPath());
      InternalPages.spanish = "es".equals(Component.m_237115_("gui.beautifuldecor.browser.lang").getString());
      anchorPos = computer;
      anchorDim = minecraft.f_91073_.m_46472_();
      if (session == null) {
         session = new BrowserSession(HOST);
      }

      minecraft.m_91152_(new HsBrowserScreen(computer));
   }

   public static void reset() {
      if (session != null) {
         session.stop();
         session = null;
      }

      HsVideoPlayer.get().stop();
      HsVideoPlayer.get().update();
      HsAudioPlayer.get().stop();
      anchorPos = null;
      anchorDim = null;
   }

   private static Component styled(String text, int flags) {
      Style s = Style.f_131099_;
      if ((flags & 1) != 0) {
         s = s.m_131136_(true);
      }

      if ((flags & 2) != 0) {
         s = s.m_131155_(true);
      }

      if ((flags & 4) != 0) {
         s = s.m_131162_(true);
      }

      if ((flags & 8) != 0) {
         s = s.m_178522_(true);
      }

      return Component.m_237113_(text).m_6270_(s);
   }

   private int left() {
      return 6;
   }

   private int top() {
      return 6;
   }

   private int panelW() {
      return this.f_96543_ - 12;
   }

   private int panelH() {
      return this.f_96544_ - 12;
   }

   private int toolY() {
      return this.top() + 13 + 1;
   }

   private int viewTop() {
      return this.toolY() + 20 + 1;
   }

   private int audioHeight() {
      return HsAudioPlayer.get().state() != 0 ? 17 : 0;
   }

   private int statusY() {
      return this.top() + this.panelH() - 11;
   }

   private int audioY() {
      return this.statusY() - this.audioHeight();
   }

   private int viewHeight() {
      return Math.max(20, this.audioY() - this.viewTop());
   }

   private int viewWidth() {
      return this.panelW() - 7;
   }

   private int pageHeight() {
      return this.page == null ? 0 : this.page.height;
   }

   private float maxScroll() {
      return Math.max(0, this.pageHeight() - this.viewHeight());
   }

   private void clampScroll() {
      this.scroll = Math.max(0.0F, Math.min(this.maxScroll(), this.scroll));
   }

   protected void m_7856_() {
      super.m_7856_();
      session.setPaused(false);
      this.buttons.clear();
      int x = this.left() + 4;
      int y = this.toolY() + 2;
      int bh = 16;
      this.addButton(0, x, y, 16, bh, "←", "back");
      x += 18;
      this.addButton(1, x, y, 16, bh, "→", "forward");
      x += 18;
      this.addButton(2, x, y, 16, bh, "↻", "reload");
      x += 18;
      this.addButton(3, x, y, 16, bh, "⌂", "home");
      x += 18;
      int rx = this.left() + this.panelW() - 4;
      rx -= 16;
      this.addButton(4, rx, y, 16, bh, "↓", "downloads");
      this.zoomLabelX = -1;
      if (this.panelW() >= 330) {
         int var11 = rx - 18;
         this.addButton(6, var11, y, 16, bh, "+", "zoom_in");
         int var12 = var11 - 30;
         this.zoomLabelX = var12;
         rx = var12 - 18;
         this.addButton(5, rx, y, 16, bh, "-", "zoom_out");
      }

      this.addButton(7, this.left() + this.panelW() - 14, this.top() + 1, 12, 11, "x", "close");
      this.addrX = x + 2;
      this.addrY = y;
      this.addrW = Math.max(60, rx - 4 - this.addrX);
      this.addrH = bh;
      String keep = this.address == null ? null : this.address.m_94155_();
      this.address = new EditBox(this.f_96547_, this.addrX + 4, this.addrY + 4, this.addrW - 8, 10, Component.m_237119_());
      this.address.m_94199_(2048);
      this.address.m_94182_(false);
      this.address.m_94202_(-1512720);
      this.address.m_94144_(keep != null ? keep : shownUrl());
      this.m_142416_(this.address);
      this.layoutWidth = -1;
   }

   private void addButton(int id, int x, int y, int w, int h, String label, String tipKey) {
      this.buttons.add(new HsBrowserScreen.Btn(id, x, y, w, h, label, "gui.beautifuldecor.browser." + tipKey));
   }

   private static String shownUrl() {
      String u = session == null ? "" : session.url();
      return "hs:home".equals(u) ? "" : u;
   }

   public boolean m_7043_() {
      return false;
   }

   public void m_86600_() {
      super.m_86600_();
      session.tick();
      Minecraft mc = this.f_96541_;
      if (mc != null && mc.f_91073_ != null && mc.f_91074_ != null) {
         if (!HsComputers.isOn(mc.f_91073_.m_8055_(this.computer)) || mc.f_91074_.m_20238_(Vec3.m_82512_(this.computer)) > 100.0) {
            this.m_7379_();
         }
      }
   }

   public void m_7861_() {
      HsVideoPlayer.get().stop();
      HsVideoPlayer.get().update();
      session.setPaused(true);
      this.images.close();
      super.m_7861_();
   }

   private void relayout(int width, boolean keepFraction, boolean anchor) {
      float frac = keepFraction && this.page != null && this.page.height > 0 ? this.scroll / this.page.height : -1.0F;
      ScrollAnchor keep = anchor && frac < 0.0F ? ScrollAnchor.capture(this.page, this.scroll) : null;
      this.layoutVersion = session.version();
      int domVersion = Node.mutations();
      Node doc = session.doc();
      this.layoutWidth = width;
      this.layoutZoom = zoom;
      this.layoutImages = this.images.version();
      long t0 = System.currentTimeMillis();
      this.lastLayoutMs = t0;

      Page np;
      try {
         np = Layout.layout(doc, session.baseUrl(), session.sheet(), width, this.metrics, this.images, zoom);
      } catch (Throwable var12) {
         np = this.fallbackPage(width);
      }

      this.lastLayoutCost = System.currentTimeMillis() - t0;
      np.domVersion = domVersion;
      this.page = np;
      session.publishLayout(np);
      this.images.request(np.imageSrcs, session.baseUrl());
      if (frac >= 0.0F) {
         this.scroll = frac * np.height;
      } else if (keep != null) {
         float restored = keep.restore(np);
         if (restored >= 0.0F) {
            this.scroll = restored;
         }
      }

      this.clampScroll();
      if (anchor && System.currentTimeMillis() < this.stickUntil) {
         this.scroll = this.maxScroll();
      }
   }

   private Page fallbackPage(int width) {
      try {
         Node d = HtmlParser.parse(InternalPages.error(session.url(), Component.m_237115_("gui.beautifuldecor.browser.render_error").getString()));
         return Layout.layout(d, "hs:home", new Css.Sheet(), width, this.metrics, this.images, zoom);
      } catch (Throwable var3) {
         return new Page();
      }
   }

   private PageRuntime live() {
      PageRuntime r = session.runtime();
      return r != null && !r.closed() ? r : null;
   }

   private void syncPage() {
      PageRuntime r = this.live();
      if (r != null) {
         if (!r.tryLock()) {
            this.syncView(r);
            return;
         }

         try {
            this.syncLocked();
         } finally {
            r.unlock();
         }
      } else {
         this.syncLocked();
      }

      this.syncView(r);
   }

   private void syncView(PageRuntime r) {
      int vw = this.viewWidth();
      int vh = this.viewHeight();
      int sy = (int)this.scroll;
      if (vw != this.lastVpW || vh != this.lastVpH || sy != this.lastVpY) {
         this.lastVpW = vw;
         this.lastVpH = vh;
         this.lastVpY = sy;
         session.setViewport(vw, vh, 0, sy);
      }

      int req = session.takeScrollRequest();
      if (req >= 0) {
         this.stickUntil = req > 0 && req >= this.maxScroll() - 1.0F ? System.currentTimeMillis() + 1000L : 0L;
         this.scroll = req;
         this.clampScroll();
      }

      this.focusNode = r == null ? null : r.focusedNode();
      this.focusText = r != null && r.textFocused();
   }

   private void syncLocked() {
      int width = this.viewWidth();
      int nav = session.navigation();
      boolean navigated = nav != this.lastNav;
      if (navigated) {
         this.lastNav = nav;
         this.images.clear();
         this.popup = null;
         if (!session.url().startsWith("hs:video")) {
            stopVideo();
         }

         int target = session.takeScrollTarget();
         this.stickUntil = 0L;
         this.relayout(width, false, false);
         this.scroll = Math.max(0, target);
         this.clampScroll();
         this.updateAddress();
         this.lastShownUrl = session.url();
      } else {
         long now = System.currentTimeMillis();
         boolean imagesChanged = this.images.version() != this.layoutImages && now - this.lastLayoutMs > 250L;
         boolean sizeChanged = width != this.layoutWidth || zoom != this.layoutZoom;
         boolean versionChanged = session.version() != this.layoutVersion;
         long gap = Math.max(40L, 3L * this.lastLayoutCost);
         if (versionChanged && session.runtime() != null && now - this.lastLayoutMs < gap && !sizeChanged) {
            versionChanged = false;
         }

         if (this.page == null || versionChanged || sizeChanged || imagesChanged) {
            boolean keepFraction = sizeChanged && !imagesChanged && session.version() == this.layoutVersion;
            this.relayout(width, keepFraction, !keepFraction && this.page != null);
         }

         if (!session.url().equals(this.lastShownUrl)) {
            this.lastShownUrl = session.url();
            this.updateAddress();
         }
      }

      String anchor = session.takeAnchor();
      if (anchor != null) {
         this.pendingAnchor = anchor;
      }

      if (this.pendingAnchor != null) {
         if (this.page != null) {
            Integer y = this.page.anchors.get(this.pendingAnchor);
            if (y != null) {
               this.stickUntil = 0L;
               this.scroll = y.intValue();
               this.clampScroll();
            }
         }

         this.pendingAnchor = null;
      }
   }

   private void updateAddress() {
      if (this.address != null && !this.address.m_93696_()) {
         this.address.m_94144_(shownUrl());
         this.address.m_94198_();
      }
   }

   public void m_88315_(GuiGraphics gui, int mx, int my, float partial) {
      HsVideoPlayer.get().update();
      this.syncPage();
      HsAudioPlayer audio = HsAudioPlayer.get();
      this.pumpImagesAndHover(mx, my);
      gui.m_280509_(0, 0, this.f_96543_, this.f_96544_, -1275068416);
      DarkUi.panel(gui, this.left(), this.top(), this.panelW(), this.panelH(), 0);
      gui.m_280509_(this.left(), this.top(), this.left() + this.panelW(), this.top() + 13, -14999770);
      gui.m_280509_(this.left(), this.top() + 13, this.left() + this.panelW(), this.top() + 13 + 1, -13880772);
      String title = session.title();
      if (title == null || title.isEmpty()) {
         title = "HS Browser";
      }

      gui.m_280056_(this.f_96547_, this.f_96547_.m_92834_(title + "  —  HS Browser", this.panelW() - 36), this.left() + 5, this.top() + 3, -1512720, false);
      gui.m_280509_(this.left(), this.toolY(), this.left() + this.panelW(), this.toolY() + 20, -15460580);
      gui.m_280509_(this.left(), this.toolY() + 20, this.left() + this.panelW(), this.toolY() + 20 + 1, -13880772);
      String tip = null;

      for (HsBrowserScreen.Btn b : this.buttons) {
         boolean hover = DarkUi.inside(mx, my, b.x(), b.y(), b.w(), b.h());
         boolean enabled = this.enabled(b.id());
         String label = b.id() == 2 && session.loading() ? "✕" : b.label();
         if (enabled) {
            DarkUi.button(gui, this.f_96547_, b.x(), b.y(), b.w(), b.h(), label, hover, false);
         } else {
            gui.m_280509_(b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), -13880772);
            gui.m_280509_(b.x() + 1, b.y() + 1, b.x() + b.w() - 1, b.y() + b.h() - 1, -15460580);
            gui.m_280056_(this.f_96547_, label, b.x() + (b.w() - this.f_96547_.m_92895_(label)) / 2, b.y() + (b.h() - 8) / 2 + 1, -11906722, false);
         }

         if (hover && enabled) {
            tip = b.id() == 2 && session.loading() ? "gui.beautifuldecor.browser.stop" : b.tip();
         }
      }

      if (this.zoomLabelX >= 0) {
         String z = zoom + "%";
         gui.m_280056_(this.f_96547_, z, this.zoomLabelX + (28 - this.f_96547_.m_92895_(z)) / 2, this.toolY() + 7, -7563867, false);
      }

      gui.m_280509_(
         this.addrX - 1,
         this.addrY - 1,
         this.addrX + this.addrW + 1,
         this.addrY + this.addrH + 1,
         this.address != null && this.address.m_93696_() ? -13058568 : -13880772
      );
      gui.m_280509_(this.addrX, this.addrY, this.addrX + this.addrW, this.addrY + this.addrH, -16052976);
      if (this.address != null && this.address.m_94155_().isEmpty() && !this.address.m_93696_()) {
         gui.m_280056_(
            this.f_96547_,
            this.f_96547_.m_92834_(DarkUi.tr("gui.beautifuldecor.browser.address"), this.addrW - 10),
            this.addrX + 5,
            this.addrY + 5,
            -7563867,
            false
         );
      }

      if (session.loading()) {
         int barW = 60;
         int bx = this.left() + (int)(System.currentTimeMillis() / 5L % (this.panelW() + barW)) - barW;
         int x0 = Math.max(this.left(), bx);
         int x1 = Math.min(this.left() + this.panelW(), bx + barW);
         if (x1 > x0) {
            gui.m_280509_(x0, this.toolY() + 20 - 1, x1, this.toolY() + 20 + 1, -13058568);
         }
      }

      this.drawContent(gui);
      this.drawPopup(gui, mx, my);
      if (this.audioHeight() > 0) {
         this.drawAudioBar(gui, mx, my, audio);
      }

      this.drawStatus(gui);
      super.m_88315_(gui, mx, my, partial);
      if (tip != null) {
         gui.m_280557_(this.f_96547_, Component.m_237115_(tip), mx, my);
      }
   }

   private boolean enabled(int id) {
      return switch (id) {
         case 0 -> session.canBack();
         case 1 -> session.canForward();
         default -> true;
      };
   }

   private void pumpImagesAndHover(int mx, int my) {
      this.images.pump();
      Page.Item hit = null;
      if (this.inContent(mx, my) && this.barGrab < 0) {
         hit = this.itemAt(mx - this.left(), my - this.viewTop() + (int)this.scroll);
      }

      this.hoverHref = hit == null ? null : hit.href;
      PageRuntime r = this.live();
      if (r != null && r.wantsMoves() && this.page != null && this.popup == null) {
         int px = mx - this.left();
         int cy = my - this.viewTop();
         if (this.inContent(mx, my) && (px != this.lastMoveX || cy != this.lastMoveY)) {
            this.lastMoveX = px;
            this.lastMoveY = cy;
            r.mouseMove(this.page.nodeAt(px, cy + (int)this.scroll), px, cy, 0);
         }
      }
   }

   private boolean inContent(double mx, double my) {
      return DarkUi.inside(mx, my, this.left(), this.viewTop(), this.viewWidth(), this.viewHeight());
   }

   private Page.Item itemAt(int px, int py) {
      if (this.page == null) {
         return null;
      } else {
         List<Page.Item> items = this.page.items;

         for (int i = items.size() - 1; i >= 0; i--) {
            Page.Item it = items.get(i);
            if (it.href != null && it.kind != 1 && it.contains(px, py)) {
               return it;
            }
         }

         return null;
      }
   }

   private static int colorOf(int role, boolean hover) {
      return switch (role) {
         case 1 -> -986378;
         case 2 -> hover ? -5713153 : -9652481;
         case 3 -> -7498333;
         case 4 -> -6301528;
         case 5 -> -1720197;
         default -> -2630944;
      };
   }

   private void drawContent(GuiGraphics gui) {
      int vx = this.left();
      int vy = this.viewTop();
      int vw = this.viewWidth();
      int vh = this.viewHeight();
      gui.m_280509_(vx, vy, vx + this.panelW(), vy + vh, -15724010);
      if (this.videoShown()) {
         this.drawVideo(gui, vx, vy, vw, vh);
      } else if (this.page != null) {
         int sy = (int)this.scroll;
         gui.m_280588_(vx, vy, vx + vw, vy + vh);

         try {
            for (Page.Item it : this.page.items) {
               if (it.y + it.h >= sy && it.y <= sy + vh && it.x + it.w >= 0 && it.x <= vw) {
                  int x = vx + it.x;
                  int y = vy + it.y - sy;
                  boolean hover = it.href != null && it.href.equals(this.hoverHref);
                  switch (it.kind) {
                     case 0:
                        this.drawText(gui, it, x, y, hover);
                        break;
                     case 1:
                        this.drawRect(gui, it, x, y);
                        break;
                     case 2:
                        this.drawImage(gui, it, x, y, hover);
                        break;
                     case 3:
                        this.drawControl(gui, it, x, y, hover);
                  }
               }
            }
         } catch (RuntimeException var15) {
            this.page = this.fallbackPage(vw);
         } finally {
            gui.m_280618_();
         }

         int bx = vx + vw;
         gui.m_280509_(bx, vy, bx + 7, vy + vh, -15460580);
         gui.m_280509_(bx, vy, bx + 1, vy + vh, -13880772);
         float max = this.maxScroll();
         if (max > 0.0F) {
            int[] thumb = this.thumb();
            gui.m_280509_(bx + 2, thumb[0], bx + 7 - 1, thumb[0] + thumb[1], this.barGrab >= 0 ? -13058568 : -11906206);
         }
      }
   }

   private boolean videoShown() {
      return HsVideoPlayer.get().state() != 0 && session.url().startsWith("hs:video");
   }

   private void drawVideo(GuiGraphics gui, int vx, int vy, int vw, int vh) {
      HsVideoPlayer video = HsVideoPlayer.get();
      gui.m_280509_(vx, vy, vx + vw, vy + vh, -16777216);
      if (video.state() != 4 && video.draw(gui, vx, vy, vw, vh)) {
         this.drawVideoNotice(gui, video.notice(), vx, vy, vw, vh);
      } else {
         int color = -1512720;
         String text;
         switch (video.state()) {
            case 1:
               float p = video.loadProgress();
               text = DarkUi.tr("gui.beautifuldecor.browser.video.loading") + (p >= 0.0F ? " " + Math.round(p * 100.0F) + "%" : "");
               break;
            case 4:
               text = video.message();
               color = -2071460;
               break;
            default:
               text = DarkUi.tr("gui.beautifuldecor.browser.video.opening");
         }

         List<String> lines = new ArrayList<>();
         String rest = text == null ? "" : text;

         while (!rest.isEmpty() && lines.size() < 8) {
            String line = this.f_96547_.m_92834_(rest, Math.max(40, vw - 24));
            if (line.isEmpty()) {
               break;
            }

            lines.add(line);
            rest = rest.substring(line.length()).stripLeading();
         }

         int y = vy + (vh - lines.size() * 11) / 2;

         for (String line : lines) {
            gui.m_280056_(this.f_96547_, line, vx + (vw - this.f_96547_.m_92895_(line)) / 2, y, color, false);
            y += 11;
         }
      }
   }

   private void drawVideoNotice(GuiGraphics gui, String notice, int vx, int vy, int vw, int vh) {
      if (notice != null && !notice.isEmpty()) {
         List<String> lines = new ArrayList<>();
         String rest = notice;

         while (!rest.isEmpty() && lines.size() < 3) {
            String line = this.f_96547_.m_92834_(rest, Math.max(40, vw - 16));
            if (line.isEmpty()) {
               break;
            }

            lines.add(line);
            rest = rest.substring(line.length()).stripLeading();
         }

         int h = lines.size() * 11 + 6;
         gui.m_280509_(vx, vy + vh - h, vx + vw, vy + vh, -1073741824);
         int y = vy + vh - h + 3;

         for (String line : lines) {
            gui.m_280056_(this.f_96547_, line, vx + 8, y, -2051236, false);
            y += 11;
         }
      }
   }

   private int[] thumb() {
      int vh = this.viewHeight();
      int h = Math.max(16, (int)((long)vh * vh / Math.max(vh, this.pageHeight())));
      float max = this.maxScroll();
      int travel = vh - h;
      int top = this.viewTop() + (max <= 0.0F ? 0 : Math.round(travel * (this.scroll / max)));
      return new int[]{top, h};
   }

   private void drawText(GuiGraphics gui, Page.Item it, int x, int y, boolean hover) {
      if (it.text != null && !it.text.isEmpty()) {
         Component[] cached = it.cache instanceof Component[] c ? c : null;
         if (cached == null) {
            cached = new Component[]{styled(it.text, it.flags), styled(it.text, it.flags | 4)};
            it.cache = cached;
         }

         Component cx = hover ? cached[1] : cached[0];
         int color = colorOf(it.role, hover);
         if (it.scale == 100) {
            gui.m_280614_(this.f_96547_, cx, x, y + 1, color, false);
         } else {
            PoseStack pose = gui.m_280168_();
            pose.m_85836_();
            pose.m_252880_(x, y + 1, 0.0F);
            float s = it.scale / 100.0F;
            pose.m_85841_(s, s, 1.0F);
            gui.m_280614_(this.f_96547_, cx, 0, 0, color, false);
            pose.m_85849_();
         }
      }
   }

   private void drawRect(GuiGraphics gui, Page.Item it, int x, int y) {
      int color = switch (it.fill) {
         case 0 -> -15263200;
         case 1 -> -12959408;
         case 2 -> -12959408;
         case 3 -> -13880772;
         default -> -15263200;
      };
      if ((it.flags & 16) != 0) {
         gui.m_280509_(x, y, x + it.w, y + 1, color);
         gui.m_280509_(x, y + it.h - 1, x + it.w, y + it.h, color);
         gui.m_280509_(x, y, x + 1, y + it.h, color);
         gui.m_280509_(x + it.w - 1, y, x + it.w, y + it.h, color);
      } else {
         gui.m_280509_(x, y, x + it.w, y + it.h, color);
      }
   }

   private void drawImage(GuiGraphics gui, Page.Item it, int x, int y, boolean hover) {
      if (it.src != null && this.images.draw(gui, it.src, x, y, it.w, it.h)) {
         if (hover) {
            outline(gui, x, y, it.w, it.h, -13058568);
         }
      } else {
         gui.m_280509_(x, y, x + it.w, y + it.h, -15263200);
         outline(gui, x, y, it.w, it.h, -12959408);
         if (it.w > 14 && it.h > 10) {
            gui.m_280056_(this.f_96547_, "…", x + it.w / 2 - 3, y + it.h / 2 - 4, -7498333, false);
         }
      }
   }

   private static void outline(GuiGraphics gui, int x, int y, int w, int h, int color) {
      gui.m_280509_(x, y, x + w, y + 1, color);
      gui.m_280509_(x, y + h - 1, x + w, y + h, color);
      gui.m_280509_(x, y, x + 1, y + h, color);
      gui.m_280509_(x + w - 1, y, x + w, y + h, color);
   }

   private void drawControl(GuiGraphics gui, Page.Item it, int x, int y, boolean hover) {
      String kind = it.src == null ? "field" : it.src;
      boolean button = kind.equals("button");
      boolean focused = it.node != null && it.node == this.focusNode;
      if (!kind.startsWith("checkbox") && !kind.startsWith("radio")) {
         gui.m_280509_(x, y, x + it.w, y + it.h, button ? (hover ? -13683134 : -14473168) : -16052976);
         outline(gui, x, y, it.w, it.h, !focused && (!hover || !button) ? -12959408 : -13058568);
         if (!focused || !this.focusText || !kind.equals("field") && !kind.equals("field-hint") && !kind.equals("textarea")) {
            if (it.text != null && !it.text.isEmpty()) {
               float s = it.scale / 100.0F;
               int maxW = Math.max(4, (int)((it.w - 8) / s));
               String label = this.f_96547_.m_92834_(it.text, maxW);
               int color = kind.equals("field-hint") ? -7498333 : (button ? -2038549 : -2630944);
               int tw = Math.round(this.f_96547_.m_92895_(label) * s);
               int tx = button ? x + (it.w - tw) / 2 : x + 4;
               int ty = y + Math.max(0, (it.h - Math.round(8.0F * s)) / 2);
               PoseStack pose = gui.m_280168_();
               pose.m_85836_();
               pose.m_252880_(tx, ty, 0.0F);
               pose.m_85841_(s, s, 1.0F);
               gui.m_280056_(this.f_96547_, label, 0, 0, color, false);
               pose.m_85849_();
            }
         } else {
            this.drawEditing(gui, it, x, y);
         }
      } else {
         gui.m_280509_(x, y, x + it.w, y + it.h, -16052976);
         outline(gui, x, y, it.w, it.h, focused ? -13058568 : -12959408);
         if (kind.endsWith("-on")) {
            gui.m_280509_(x + 3, y + 3, x + it.w - 3, y + it.h - 3, -13058568);
         }
      }
   }

   private void drawEditing(GuiGraphics gui, Page.Item it, int x, int y) {
      Node n = it.node;
      String v = n.currentValue();
      boolean area = n.is("textarea");
      String type = n.attr("type");
      if (!area && type != null && type.equalsIgnoreCase("password")) {
         v = "•".repeat(v.length());
      }

      int len = v.length();
      int caret = n.caret < 0 ? len : Math.min(n.caret, len);
      int anchor = n.selAnchor < 0 ? caret : Math.min(n.selAnchor, len);
      int lo = Math.min(caret, anchor);
      int hi = Math.max(caret, anchor);
      float s = it.scale / 100.0F;
      int maxW = Math.max(4, (int)((it.w - 8) / s));
      String[] lines = area ? v.replace("\r", "").split("\n", -1) : new String[]{v};
      int caretLine = 0;
      int caretCol = caret;
      int off = 0;

      for (int i = 0; i < lines.length; i++) {
         if (caret <= off + lines[i].length()) {
            caretLine = i;
            caretCol = caret - off;
            break;
         }

         off += lines[i].length() + 1;
      }

      int rows = area ? 3 : 1;
      int first = Math.max(0, caretLine - rows + 1);
      boolean blink = System.currentTimeMillis() / 500L % 2L == 0L;
      PoseStack pose = gui.m_280168_();
      pose.m_85836_();
      pose.m_252880_(x + 4, y + (area ? 3 : Math.max(0, (it.h - Math.round(8.0F * s)) / 2)), 0.0F);
      pose.m_85841_(s, s, 1.0F);
      off = 0;

      for (int i = 0; i < first; i++) {
         off += lines[i].length() + 1;
      }

      for (int i = first; i < lines.length && i < first + rows; i++) {
         String line = lines[i];
         int start = 0;
         if (i == caretLine) {
            while (start < caretCol && this.f_96547_.m_92895_(line.substring(start, caretCol)) > maxW - 2) {
               start++;
            }
         }

         String vis = this.f_96547_.m_92834_(line.substring(start), maxW);
         int ly = (i - first) * 9;
         int a = Math.max(start, lo - off);
         int b = Math.min(start + vis.length(), hi - off);
         if (b > a) {
            int sx = this.f_96547_.m_92895_(line.substring(start, a));
            int ex = this.f_96547_.m_92895_(line.substring(start, b));
            gui.m_280509_(sx, ly - 1, ex, ly + 9, -13672546);
         }

         gui.m_280056_(this.f_96547_, vis, 0, ly, -2630944, false);
         if (i == caretLine && blink && caretCol - start <= vis.length()) {
            int cx = this.f_96547_.m_92895_(line.substring(start, caretCol));
            gui.m_280509_(cx, ly - 1, cx + 1, ly + 9, -2038549);
         }

         off += line.length() + 1;
      }

      pose.m_85849_();
   }

   private void openPopup(Node select, PageRuntime r) {
      PageRuntime.SelectInfo info = r.selectInfo(select);
      if (info != null && info.labels.length != 0) {
         Page.Item at = null;
         if (this.page != null) {
            for (Page.Item it : this.page.items) {
               if (it.node == select && it.kind == 3) {
                  at = it;
                  break;
               }
            }
         }

         int w = at == null ? 120 : at.w;

         for (String label : info.labels) {
            w = Math.max(w, this.f_96547_.m_92895_(label) + 16);
         }

         w = Math.min(w, this.panelW() - 12);
         int rows = Math.min(info.labels.length, 10);
         int px = this.left() + (at == null ? 10 : at.x);
         int py = this.viewTop() + (at == null ? 10 : at.y - (int)this.scroll + at.h);
         if (py + rows * 12 + 2 > this.viewTop() + this.viewHeight()) {
            py = Math.max(this.viewTop(), py - (at == null ? 0 : at.h) - rows * 12 - 2);
         }

         px = Math.max(this.left() + 2, Math.min(px, this.left() + this.panelW() - w - 2));
         this.popup = info;
         this.popupX = px;
         this.popupY = py;
         this.popupW = w;
         this.popupFirst = 0;

         for (int i = 0; i < info.selected.length; i++) {
            if (info.selected[i]) {
               this.popupFirst = Math.max(0, Math.min(i - 2, info.labels.length - rows));
               break;
            }
         }
      }
   }

   private int popupRows() {
      return this.popup == null ? 0 : Math.min(this.popup.labels.length, 10);
   }

   private void drawPopup(GuiGraphics gui, int mx, int my) {
      PageRuntime.SelectInfo p = this.popup;
      if (p != null) {
         int rows = this.popupRows();
         int h = rows * 12 + 2;
         gui.m_280509_(this.popupX - 1, this.popupY - 1, this.popupX + this.popupW + 1, this.popupY + h + 1, -13058568);
         gui.m_280509_(this.popupX, this.popupY, this.popupX + this.popupW, this.popupY + h, -16052976);

         for (int r = 0; r < rows; r++) {
            int i = this.popupFirst + r;
            if (i >= p.labels.length) {
               break;
            }

            int ry = this.popupY + 1 + r * 12;
            boolean hover = DarkUi.inside(mx, my, this.popupX, ry, this.popupW, 12) && !p.disabled[i];
            if (hover) {
               gui.m_280509_(this.popupX + 1, ry, this.popupX + this.popupW - 1, ry + 12, -13683134);
            } else if (p.selected[i]) {
               gui.m_280509_(this.popupX + 1, ry, this.popupX + this.popupW - 1, ry + 12, -14473168);
            }

            String label = (p.multiple ? (p.selected[i] ? "☑ " : "☐ ") : "") + p.labels[i];
            gui.m_280056_(this.f_96547_, this.f_96547_.m_92834_(label, this.popupW - 10), this.popupX + 5, ry + 2, p.disabled[i] ? -11906722 : -2630944, false);
         }

         if (p.labels.length > rows) {
            int bh = Math.max(8, h * rows / p.labels.length);
            int by = this.popupY + (h - bh) * this.popupFirst / Math.max(1, p.labels.length - rows);
            gui.m_280509_(this.popupX + this.popupW - 3, by, this.popupX + this.popupW - 1, by + bh, -11906206);
         }
      }
   }

   private boolean popupClick(double mx, double my) {
      PageRuntime.SelectInfo p = this.popup;
      int rows = this.popupRows();
      if (DarkUi.inside(mx, my, this.popupX, this.popupY, this.popupW, rows * 12 + 2)) {
         int i = this.popupFirst + ((int)my - this.popupY - 1) / 12;
         PageRuntime r = this.live();
         if (r != null && i >= 0 && i < p.labels.length && !p.disabled[i]) {
            r.chooseOption(p.select, i);
            if (p.multiple) {
               p.selected[i] = !p.selected[i];
            } else {
               this.popup = null;
            }
         }
      } else {
         this.popup = null;
      }

      return true;
   }

   private int[] audioGeometry() {
      int y = this.audioY();
      int sliderW = Math.min(60, this.panelW() / 4);
      int sliderX = this.left() + this.panelW() - 6 - sliderW;
      return new int[]{y, this.left() + 4, this.left() + 22, sliderX, sliderW};
   }

   private void drawAudioBar(GuiGraphics gui, int mx, int my, HsAudioPlayer audio) {
      int[] g = this.audioGeometry();
      int y = g[0];
      gui.m_280509_(this.left(), y, this.left() + this.panelW(), y + 17, -14999770);
      gui.m_280509_(this.left(), y, this.left() + this.panelW(), y + 1, -13880772);
      int st = audio.state();
      boolean canPause = st == 2 || st == 3;
      String pauseLabel = st == 3 ? "▶" : "||";
      if (canPause) {
         DarkUi.button(gui, this.f_96547_, g[1], y + 2, 16, 13, pauseLabel, DarkUi.inside(mx, my, g[1], y + 2, 16, 13), false);
      } else {
         outline(gui, g[1], y + 2, 16, 13, -13880772);
      }

      DarkUi.button(gui, this.f_96547_, g[2], y + 2, 16, 13, "■", DarkUi.inside(mx, my, g[2], y + 2, 16, 13), false);
      int color = -1512720;
      String text;
      switch (st) {
         case 1:
            float p = audio.loadProgress();
            text = DarkUi.tr("gui.beautifuldecor.browser.audio.loading") + (p >= 0.0F ? " " + Math.round(p * 100.0F) + "%" : "") + "  " + audio.title();
            color = -7563867;
            break;
         case 4:
            text = audio.message();
            color = -495247;
            break;
         default:
            long s = audio.elapsedMs() / 1000L;
            text = audio.live()
               ? "● " + DarkUi.tr("gui.beautifuldecor.browser.audio.live") + "  " + audio.title()
               : "♪ " + audio.title() + "  " + s / 60L + ":" + (s % 60L < 10L ? "0" : "") + s % 60L;
      }

      int textX = g[2] + 22;
      gui.m_280056_(this.f_96547_, this.f_96547_.m_92834_(text, Math.max(10, g[3] - 8 - textX)), textX, y + 5, color, false);
      int sx = g[3];
      int sw = g[4];
      gui.m_280509_(sx, y + 7, sx + sw, y + 10, -13880772);
      int filled = Math.round(sw * audio.volume());
      gui.m_280509_(sx, y + 7, sx + filled, y + 10, -13058568);
      gui.m_280509_(sx + filled - 1, y + 4, sx + filled + 1, y + 13, -1512720);
   }

   private void drawStatus(GuiGraphics gui) {
      int y = this.statusY();
      gui.m_280509_(this.left(), y, this.left() + this.panelW(), y + 11, -14999770);
      gui.m_280509_(this.left(), y, this.left() + this.panelW(), y + 1, -13880772);
      String right = Downloads.anyRunning() ? "↓ " + DarkUi.tr("gui.beautifuldecor.browser.downloading") : "";
      int rightW = right.isEmpty() ? 0 : this.f_96547_.m_92895_(right) + 8;
      String text = this.hoverHref != null ? this.hoverHref : session.status();
      if (text == null) {
         text = "";
      }

      int color = this.hoverHref != null ? -9652481 : -7563867;
      gui.m_280056_(this.f_96547_, this.f_96547_.m_92834_(text, this.panelW() - 12 - rightW), this.left() + 5, y + 2, color, false);
      if (!right.isEmpty()) {
         gui.m_280056_(this.f_96547_, right, this.left() + this.panelW() - 5 - this.f_96547_.m_92895_(right), y + 2, -278748, false);
      }
   }

   private void nav(Runnable action) {
      if (!session.loading()) {
         session.setScroll((int)this.scroll);
      }

      action.run();
   }

   private void press(int id) {
      switch (id) {
         case 0:
            this.nav(session::back);
            break;
         case 1:
            this.nav(session::forward);
            break;
         case 2:
            if (session.loading()) {
               session.stop();
            } else {
               this.nav(session::reload);
            }
            break;
         case 3:
            this.nav(() -> session.go("hs:home"));
            break;
         case 4:
            this.nav(() -> session.go("hs:downloads"));
            break;
         case 5:
            this.stepZoom(-1);
            break;
         case 6:
            this.stepZoom(1);
            break;
         case 7:
            this.m_7379_();
      }
   }

   private void stepZoom(int dir) {
      int i = 0;

      for (int k = 0; k < ZOOMS.length; k++) {
         if (ZOOMS[k] <= zoom) {
            i = k;
         }
      }

      zoom = ZOOMS[Math.max(0, Math.min(ZOOMS.length - 1, i + dir))];
   }

   private void submitAddress() {
      String text = this.address.m_94155_();
      this.address.m_93692_(false);
      this.m_7522_(null);
      this.nav(() -> session.go(text));
   }

   private void focusAddress() {
      this.m_7522_(this.address);
      this.address.m_93692_(true);
      this.address.m_94201_();
      this.address.m_94208_(0);
   }

   private void scrollBy(float dy) {
      this.stickUntil = 0L;
      this.scroll += dy;
      this.clampScroll();
   }

   public boolean m_6375_(double mx, double my, int button) {
      if (this.popup != null) {
         return this.popupClick(mx, my);
      } else if (button != 0) {
         return super.m_6375_(mx, my, button);
      } else {
         for (HsBrowserScreen.Btn b : this.buttons) {
            if (this.enabled(b.id()) && DarkUi.inside(mx, my, b.x(), b.y(), b.w(), b.h())) {
               this.press(b.id());
               return true;
            }
         }

         if (this.zoomLabelX >= 0 && DarkUi.inside(mx, my, this.zoomLabelX, this.toolY() + 2, 28, 16)) {
            zoom = 100;
            return true;
         } else {
            if (this.audioHeight() > 0) {
               int[] g = this.audioGeometry();
               HsAudioPlayer audio = HsAudioPlayer.get();
               if (DarkUi.inside(mx, my, g[1], g[0] + 2, 16, 13)) {
                  audio.togglePause();
                  return true;
               }

               if (DarkUi.inside(mx, my, g[2], g[0] + 2, 16, 13)) {
                  HsVideoPlayer.get().stop();
                  audio.stop();
                  return true;
               }

               if (DarkUi.inside(mx, my, g[3] - 3, g[0], g[4] + 6, 17)) {
                  this.volumeDrag = true;
                  audio.setVolume((float)(mx - g[3]) / g[4]);
                  return true;
               }
            }

            int barX = this.left() + this.viewWidth();
            if (DarkUi.inside(mx, my, barX, this.viewTop(), 7, this.viewHeight()) && this.maxScroll() > 0.0F) {
               int[] t = this.thumb();
               if (my >= t[0] && my < t[0] + t[1]) {
                  this.barGrab = (int)my - t[0];
               } else {
                  this.scrollBy(my < t[0] ? -this.viewHeight() + 20 : this.viewHeight() - 20);
               }

               return true;
            } else if (this.inContent(mx, my) && this.videoShown()) {
               this.address.m_93692_(false);
               this.m_7522_(null);
               HsVideoPlayer.get().togglePause();
               return true;
            } else if (this.inContent(mx, my)) {
               this.address.m_93692_(false);
               this.m_7522_(null);
               this.pressed = true;
               this.dragged = false;
               this.pressX = mx;
               this.pressY = my;
               this.pressScroll = this.scroll;
               return true;
            } else {
               if (!DarkUi.inside(mx, my, this.addrX, this.addrY, this.addrW, this.addrH)) {
                  this.address.m_93692_(false);
               } else {
                  PageRuntime r = this.live();
                  if (r != null && r.focusedNode() != null) {
                     r.blurFocus();
                  }
               }

               return super.m_6375_(mx, my, button);
            }
         }
      }
   }

   public boolean m_7979_(double mx, double my, int button, double dx, double dy) {
      if (this.volumeDrag) {
         int[] g = this.audioGeometry();
         HsAudioPlayer.get().setVolume((float)(mx - g[3]) / g[4]);
         return true;
      } else if (this.barGrab >= 0) {
         int vh = this.viewHeight();
         int[] t = this.thumb();
         int travel = Math.max(1, vh - t[1]);
         float frac = (float)((my - this.barGrab - this.viewTop()) / travel);
         this.stickUntil = 0L;
         this.scroll = Math.max(0.0F, Math.min(1.0F, frac)) * this.maxScroll();
         return true;
      } else if (!this.pressed) {
         return super.m_7979_(mx, my, button, dx, dy);
      } else {
         if (!this.dragged && (Math.abs(mx - this.pressX) > 5.0 || Math.abs(my - this.pressY) > 5.0)) {
            this.dragged = true;
         }

         if (this.dragged) {
            this.stickUntil = 0L;
            this.scroll = this.pressScroll - (float)(my - this.pressY);
            this.clampScroll();
         }

         return true;
      }
   }

   public boolean m_6348_(double mx, double my, int button) {
      boolean wasPressed = this.pressed;
      boolean wasDragged = this.dragged;
      this.pressed = false;
      this.dragged = false;
      this.barGrab = -1;
      this.volumeDrag = false;
      if (button == 0 && wasPressed && !wasDragged && this.inContent(mx, my)) {
         int px = (int)mx - this.left();
         int py = (int)my - this.viewTop() + (int)this.scroll;
         Page.Item it = this.itemAt(px, py);
         PageRuntime r = this.live();
         if (it == null || it.href == null || r != null && !it.href.startsWith("hs:")) {
            if (r != null && this.page != null) {
               Node target = this.page.nodeAt(px, py);
               Node select = selectOf(target);
               if (select != null && !select.hasAttr("disabled")) {
                  this.openPopup(select, r);
                  return true;
               }

               if (!session.loading()) {
                  session.setScroll((int)this.scroll);
               }

               r.click(target, px, (int)my - this.viewTop(), 0, domMods(0));
            }

            return true;
         } else {
            String href = it.href;
            this.nav(() -> session.open(href));
            return true;
         }
      } else {
         return super.m_6348_(mx, my, button);
      }
   }

   public boolean m_6050_(double mx, double my, double delta) {
      if (this.popup != null) {
         int max = Math.max(0, this.popup.labels.length - this.popupRows());
         this.popupFirst = Math.max(0, Math.min(max, this.popupFirst - (int)Math.signum(delta) * 2));
         return true;
      } else {
         this.scrollBy((float)(-delta * 28.0));
         return true;
      }
   }

   private static Node selectOf(Node n) {
      int i = 0;

      while (n != null && i < 4) {
         if (n.is("select")) {
            return n;
         }

         i++;
         n = n.parent;
      }

      return null;
   }

   private static int domMods(int glfw) {
      int m = 0;
      if ((glfw & 2) != 0 || Screen.m_96637_()) {
         m |= 1;
      }

      if ((glfw & 1) != 0 || Screen.m_96638_()) {
         m |= 2;
      }

      if ((glfw & 4) != 0 || Screen.m_96639_()) {
         m |= 4;
      }

      if ((glfw & 8) != 0) {
         m |= 8;
      }

      return m;
   }

   private static String domKey(int key, int scan, boolean shift) {
      switch (key) {
         case 32:
            return " ";
         case 256:
            return "Escape";
         case 257:
         case 335:
            return "Enter";
         case 258:
            return "Tab";
         case 259:
            return "Backspace";
         case 260:
            return "Insert";
         case 261:
            return "Delete";
         case 262:
            return "ArrowRight";
         case 263:
            return "ArrowLeft";
         case 264:
            return "ArrowDown";
         case 265:
            return "ArrowUp";
         case 266:
            return "PageUp";
         case 267:
            return "PageDown";
         case 268:
            return "Home";
         case 269:
            return "End";
         default:
            if (key >= 290 && key <= 301) {
               return "F" + (key - 290 + 1);
            } else {
               String name = GLFW.glfwGetKeyName(key, scan);
               if (name != null && !name.isEmpty()) {
                  return shift ? name.toUpperCase(Locale.ROOT) : name;
               } else {
                  return null;
               }
            }
      }
   }

   private static String domCode(int key) {
      if (key >= 65 && key <= 90) {
         return "Key" + (char)key;
      } else if (key >= 48 && key <= 57) {
         return "Digit" + (char)key;
      } else if (key >= 290 && key <= 301) {
         return "F" + (key - 290 + 1);
      } else {
         return switch (key) {
            case 32 -> "Space";
            case 256 -> "Escape";
            case 257 -> "Enter";
            case 258 -> "Tab";
            case 259 -> "Backspace";
            case 260 -> "Insert";
            case 261 -> "Delete";
            case 262 -> "ArrowRight";
            case 263 -> "ArrowLeft";
            case 264 -> "ArrowDown";
            case 265 -> "ArrowUp";
            case 266 -> "PageUp";
            case 267 -> "PageDown";
            case 268 -> "Home";
            case 269 -> "End";
            case 335 -> "NumpadEnter";
            default -> "";
         };
      }
   }

   private static int domKeyCode(int key) {
      if ((key < 65 || key > 90) && (key < 48 || key > 57)) {
         if (key >= 290 && key <= 301) {
            return 112 + key - 290;
         } else {
            return switch (key) {
               case 32 -> 32;
               case 256 -> 27;
               case 257, 335 -> 13;
               case 258 -> 9;
               case 259 -> 8;
               case 260 -> 45;
               case 261 -> 46;
               case 262 -> 39;
               case 263 -> 37;
               case 264 -> 40;
               case 265 -> 38;
               case 266 -> 33;
               case 267 -> 34;
               case 268 -> 36;
               case 269 -> 35;
               default -> 0;
            };
         }
      } else {
         return key;
      }
   }

   private String clipboard() {
      Minecraft mc = this.f_96541_;
      String c = mc == null ? "" : mc.f_91068_.m_90876_();
      return c == null ? "" : c;
   }

   private void copyToClipboard(String text) {
      Minecraft mc = this.f_96541_;
      if (mc != null) {
         mc.f_91068_.m_90911_(text);
      }
   }

   private boolean routeKey(PageRuntime r, int key, int scan, int mods) {
      boolean text = r.textFocused();
      if (!text && !r.wantsKeys() && r.focusedNode() == null && key != 258) {
         return false;
      } else {
         boolean ctrl = (mods & 2) != 0;
         if (text && ctrl) {
            if (key == 86) {
               String clip = this.clipboard();
               if (!clip.isEmpty()) {
                  r.paste(clip);
               }

               return true;
            }

            if (key == 67 || key == 88) {
               String sel = r.selectedText();
               if (sel != null && !sel.isEmpty()) {
                  this.copyToClipboard(sel);
                  if (key == 88) {
                     r.keyDown("Backspace", "Backspace", 8, 0, false);
                  }
               }

               return true;
            }
         }

         String name = domKey(key, scan, (mods & 1) != 0);
         if (name == null) {
            return text;
         } else {
            boolean used = r.keyDown(name, domCode(key), domKeyCode(key), domMods(mods), false);
            if (key == 256 && text && !used) {
               r.blurFocus();
               used = true;
            }

            return used || text;
         }
      }
   }

   public boolean m_5534_(char c, int mods) {
      if (this.popup != null) {
         return true;
      } else {
         if (!this.address.m_93696_()) {
            PageRuntime r = this.live();
            if (r != null && r.textFocused()) {
               if (c >= ' ' && c != 127) {
                  r.typeText(String.valueOf(c), domMods(0));
               }

               return true;
            }
         }

         return super.m_5534_(c, mods);
      }
   }

   public boolean m_7920_(int key, int scan, int mods) {
      PageRuntime r = this.live();
      if (r != null && this.popup == null && !this.address.m_93696_() && (r.textFocused() || r.wantsKeys())) {
         String name = domKey(key, scan, (mods & 1) != 0);
         if (name != null) {
            r.keyUp(name, domCode(key), domKeyCode(key), domMods(mods));
            return true;
         }
      }

      return super.m_7920_(key, scan, mods);
   }

   public boolean m_7933_(int key, int scan, int mods) {
      boolean ctrl = (mods & 2) != 0;
      boolean alt = (mods & 4) != 0;
      boolean shift = (mods & 1) != 0;
      if (this.popup != null) {
         if (key == 256 || key == 257 || key == 335) {
            this.popup = null;
         }

         return true;
      } else if (ctrl && key == 76) {
         this.focusAddress();
         return true;
      } else if (ctrl && key == 74) {
         boolean on = BrowserSession.toggleScripting();
         session.setStatus(InternalPages.t(on ? "Scripts activados" : "Scripts desactivados", on ? "Scripts on" : "Scripts off"));
         this.nav(session::reload);
         return true;
      } else if (ctrl && key == 75) {
         this.nav(() -> session.go("hs:console"));
         return true;
      } else if (this.address.m_93696_()) {
         if (key == 256) {
            this.address.m_93692_(false);
            this.m_7522_(null);
            this.updateAddress();
            return true;
         } else if (key != 257 && key != 335) {
            return super.m_7933_(key, scan, mods);
         } else {
            this.submitAddress();
            return true;
         }
      } else if (key != 294 && (!ctrl || key != 82)) {
         if (alt && key == 263) {
            this.nav(session::back);
            return true;
         } else if (alt && key == 262) {
            this.nav(session::forward);
            return true;
         } else if (!ctrl || key != 61 && key != 334) {
            if (!ctrl || key != 45 && key != 333) {
               if (!ctrl || key != 48 && key != 320) {
                  PageRuntime live = this.live();
                  if (live != null && this.routeKey(live, key, scan, mods)) {
                     return true;
                  } else if (key == 72 && !ctrl && !alt) {
                     this.m_7379_();
                     return true;
                  } else {
                     switch (key) {
                        case 32:
                           this.scrollBy(shift ? -(this.viewHeight() - 20) : this.viewHeight() - 20);
                           break;
                        case 264:
                           this.scrollBy(20.0F);
                           break;
                        case 265:
                           this.scrollBy(-20.0F);
                           break;
                        case 266:
                           this.scrollBy(-(this.viewHeight() - 20));
                           break;
                        case 267:
                           this.scrollBy(this.viewHeight() - 20);
                           break;
                        case 268:
                           this.stickUntil = 0L;
                           this.scroll = 0.0F;
                           break;
                        case 269:
                           this.stickUntil = 0L;
                           this.scroll = this.maxScroll();
                           break;
                        default:
                           return super.m_7933_(key, scan, mods);
                     }

                     return true;
                  }
               } else {
                  zoom = 100;
                  return true;
               }
            } else {
               this.stepZoom(-1);
               return true;
            }
         } else {
            this.stepZoom(1);
            return true;
         }
      } else {
         this.nav(session::reload);
         return true;
      }
   }

   private record Btn(int id, int x, int y, int w, int h, String label, String tip) {
   }
}
