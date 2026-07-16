package net.botwithus.scripts.skeleton;

import net.botwithus.rs3.imgui.ImGui;
import net.botwithus.rs3.imgui.ImGuiWindowFlag;
import net.botwithus.rs3.script.ScriptConsole;
import net.botwithus.rs3.script.ScriptGraphicsContext;

import java.io.InputStream;

/**
 * Reusable image-based GUI scaffolding: a background image, image-based
 * nav buttons (normal/highlight texture pairs), an animated ambient
 * particle overlay (dust/motes/twinkles/runesparks + a looping fire), a
 * Mini UI mode, and a texture-loading pattern (prepareImage() from
 * classpath resources, cached once) that falls back to plain ImGui
 * widgets if any image is missing -- so this still runs fine even if
 * you strip the art out entirely.
 *
 * Included: a full art set under src/main/resources/images/ -- logo,
 * background, particles, fire, and nav buttons -- sized to their real
 * pixel dimensions (WINDOW_W/H roughly match background.png's native
 * 525x640; LOGO_W/H match logo.png's real 3:2 aspect ratio; FIRE_X/Y
 * is positioned on the candle stand visible in that background art).
 * Swap any of these out for your own and update the matching
 * constants below to fit -- guessing at a size instead of matching
 * the real image dimensions is what makes art look stretched or
 * cropped.
 *
 * Style-stack safety rule: if you add ImGui.PushStyleColor/Var calls,
 * make sure every one has a matching Pop in the same method scope,
 * including on every early-return branch -- an unbalanced push/pop
 * stack is what causes a script's UI to bleed into BotWithUs' own
 * chrome.
 */
@SuppressWarnings({"deprecation", "preview"})
class SkeletonGraphicsContext extends ScriptGraphicsContext {

    private final SkeletonScript script;
    private final ScriptConsole  console;

    // ── Layout ────────────────────────────────────────────────────────────
    // These are sized for the bundled particle/fire assets and a generic
    // logo aspect ratio -- adjust to taste, or better, to your own art's
    // actual pixel dimensions once you add a logo/background.
    private static final float WINDOW_W     = 480f;
    private static final float WINDOW_H     = 640f;  // close to background.png's native 525x640 -- avoids stretching it
    private static final float LOGO_W       = 300f;
    private static final float LOGO_H       = 200f;  // matches logo.png's actual 3:2 aspect ratio
    private static final float LOGO_Y       = 4f;
    private static final float TOPBAR_Y     = LOGO_Y + LOGO_H + 6f;
    private static final float BODY_START_Y = TOPBAR_Y + 40f;
    private static final float SIDEBAR_W    = 120f;
    private static final float BODY_H       = WINDOW_H - BODY_START_Y - 10f;
    private static final float CONTENT_W    = WINDOW_W - SIDEBAR_W - 24f;
    private static final float BTN_W        = 92f;
    private static final float BTN_H        = 32f;
    private static final float MINI_W       = 90f;
    private static final float MINI_H       = 30f;
    private static final float NAV_W        = 104f;
    private static final float NAV_H        = 34f;
    private static final float DIV_W        = 320f;
    private static final float DIV_H        = 4f;
    private static final float FIRE_X       = 4f;
    private static final float FIRE_Y       = 373f; // matches the candle stand in background.png
    private static final float FIRE_W       = 59f;
    private static final float FIRE_H       = 78f;
    private static final int   FIRE_FRAMES  = 8;
    private static final long  FIRE_MS      = 100L;
    private static final int   P_FRAMES     = 8;
    private static final long  DUST_MS      = 150L;
    private static final long  MOTE_MS      = 120L;
    private static final long  TWINKLE_MS   = 90L;
    private static final long  RUNE_MS      = 200L;

    // ── Nav ───────────────────────────────────────────────────────────────
    private static final int NAV_SETTINGS   = 0;
    private static final int NAV_STATISTICS = 1;
    private static final int NAV_CONSOLE    = 2;
    private int activeNav = NAV_SETTINGS;
    private boolean miniUi = false;

    // ── Texture IDs (-1L = not loaded / missing) ─────────────────────────
    private long bgID = -1L;
    private long logoID = -1L;
    private long btnSetN = -1L, btnSetH = -1L;
    private long btnStatN = -1L, btnStatH = -1L;
    private long btnConN = -1L, btnConH = -1L;
    private long btnStartID = -1L, btnStopID = -1L;
    private long btnMiniID = -1L, dividerID = -1L;

    private final long[] fireIDs    = new long[FIRE_FRAMES];
    private final long[] dustIDs    = new long[P_FRAMES];
    private final long[] moteIDs    = new long[P_FRAMES];
    private final long[] twinkleIDs = new long[P_FRAMES];
    private final long[] runeIDs    = new long[P_FRAMES];

    private boolean fireReady, dustReady, moteReady, twinkleReady, runeReady, staggered;
    private int fireFrame, dustFrame, moteFrame, twinkleFrame, runeFrame;
    private long fireTick, dustTick, moteTick, twinkleTick, runeTick;

    SkeletonGraphicsContext(ScriptConsole console, SkeletonScript script) {
        super(console);
        this.script  = script;
        this.console = console;
        java.util.Arrays.fill(fireIDs, -1L);
        java.util.Arrays.fill(dustIDs, -1L);
        java.util.Arrays.fill(moteIDs, -1L);
        java.util.Arrays.fill(twinkleIDs, -1L);
        java.util.Arrays.fill(runeIDs, -1L);
    }

    // =========================================================================
    //  MAIN DRAW
    // =========================================================================
    @Override
    public void drawSettings() {
        if (miniUi) {
            drawMiniUi();
            return;
        }
        loadTextures();

        int flags = ImGuiWindowFlag.NoScrollbar.getValue()
                | ImGuiWindowFlag.NoScrollWithMouse.getValue()
                | ImGuiWindowFlag.NoTitleBar.getValue();

        if (ImGui.Begin("##SkeletonScript", flags)) {
            ImGui.SetWindowSize(WINDOW_W, WINDOW_H);

            drawBackground();
            drawDust();
            drawMotes();
            drawTwinkles();
            drawRunes();
            drawFire();
            drawHeader();
            drawTopBar();
            drawBody();
        }
        ImGui.End();
    }

    // ── Background ───────────────────────────────────────────────────────
    private void drawBackground() {
        if (bgID != -1L) {
            ImGui.SetCursorPos(0f, 0f);
            ImGui.Image(bgID, WINDOW_W, WINDOW_H);
            ImGui.SetCursorPos(0f, 0f);
        }
    }

    // ── Header ───────────────────────────────────────────────────────────
    private void drawHeader() {
        if (logoID != -1L) {
            ImGui.SetCursorPos((WINDOW_W - LOGO_W) / 2f, LOGO_Y);
            ImGui.Image(logoID, LOGO_W, LOGO_H);
        } else {
            ImGui.SetCursorPos((WINDOW_W - 200f) / 2f, LOGO_Y);
            ImGui.Text("~ SCRIPT SKELETON ~"); // replace with your script's display name
        }
    }

    // ── Top bar ──────────────────────────────────────────────────────────
    private void drawTopBar() {
        boolean running = script.running;

        ImGui.SetCursorPos(8f, TOPBAR_Y - 18f);
        ImGui.Text(running ? "Running" : "Stopped");

        ImGui.SetCursorPos(8f, TOPBAR_Y);
        if (btnMiniID != -1L) {
            ImGui.Image(btnMiniID, MINI_W, MINI_H);
            var min = ImGui.GetItemRectMin();
            if (ImGui.IsMouseHoveringRect(min.getX(), min.getY(), min.getX() + MINI_W, min.getY() + MINI_H, true)
                    && ImGui.IsMouseClicked(0, false)) {
                miniUi = true;
            }
        } else {
            if (ImGui.Button("Mini UI##top")) miniUi = true;
        }

        ImGui.SetCursorPos(WINDOW_W - BTN_W - 8f, TOPBAR_Y);
        long ssTex = running ? btnStopID : btnStartID;
        if (ssTex != -1L) {
            ImGui.Image(ssTex, BTN_W, BTN_H);
            var min = ImGui.GetItemRectMin();
            if (ImGui.IsMouseHoveringRect(min.getX(), min.getY(), min.getX() + BTN_W, min.getY() + BTN_H, true)
                    && ImGui.IsMouseClicked(0, false)) {
                handleStartStop(running);
            }
        } else {
            if (ImGui.Button(running ? "Stop##ss" : "Start##ss")) handleStartStop(running);
        }
    }

    private void handleStartStop(boolean running) {
        if (running) {
            script.running = false;
            script.println("[Skeleton] Stopped.");
            return;
        }
        // ---- Replace with whatever your script needs to reset/capture on start. ----
        script.startTimeMs  = System.currentTimeMillis();
        script.totalActions = 0;
        script.running      = true;
        script.println("[Skeleton] Started.");
    }

    // ── Body ─────────────────────────────────────────────────────────────
    private void drawBody() {
        ImGui.SetCursorPos(0f, BODY_START_Y);

        ImGui.BeginChild("##sidebar", SIDEBAR_W, BODY_H, false, ImGuiWindowFlag.None.getValue());
        ImGui.Text("");
        navBtn(btnSetN,  btnSetH,  "Settings",   NAV_SETTINGS);
        navBtn(btnStatN, btnStatH, "Statistics", NAV_STATISTICS);
        navBtn(btnConN,  btnConH,  "Console",    NAV_CONSOLE);
        ImGui.EndChild();

        ImGui.SameLine();

        // Content lives in its own scrollable child so overflowing settings
        // (or a long console log) scroll and clip inside this region
        // instead of spilling out past the window's edge.
        ImGui.BeginChild("##content", CONTENT_W, BODY_H, false,
                ImGuiWindowFlag.AlwaysVerticalScrollbar.getValue());
        switch (activeNav) {
            case NAV_STATISTICS -> drawStatisticsPanel();
            case NAV_CONSOLE    -> drawConsolePanel();
            default             -> drawSettingsPanel();
        }
        ImGui.EndChild();
    }

    // ── Settings panel -- REPLACE with your script's actual settings ───────
    private void drawSettingsPanel() {
        ImGui.Text("");
        sectionHeader("Example Settings");
        ImGui.Text("");

        ImGui.Text("  Example threshold:");
        script.exampleThreshold = ImGui.InputInt("##exampleThreshold", script.exampleThreshold);
        if (script.exampleThreshold < 0) script.exampleThreshold = 0;

        script.exampleToggle = ImGui.Checkbox("Example toggle##exampleToggle", script.exampleToggle);
        ImGui.Text("  (Replace these with your script's real settings --");
        ImGui.Text("   see drawSettingsPanel() in this file.)");
    }

    // ── Statistics panel -- REPLACE with your script's actual stats ────────
    private void drawStatisticsPanel() {
        long   elapsed = script.startTimeMs > 0 ? System.currentTimeMillis() - script.startTimeMs : 0;
        double hrs     = elapsed / 3_600_000.0;

        ImGui.Text("");
        sectionHeader("Session");
        ImGui.Text("");
        statRow("Runtime", script.formatTime(elapsed));
        statRow("Total actions", String.format("%,d", script.totalActions));
        if (hrs > 0) statRow("Actions/hr", String.format("%,d", (int) (script.totalActions / hrs)));
    }

    // ── Console panel ────────────────────────────────────────────────────
    private void drawConsolePanel() {
        ImGui.Text("");
        sectionHeader("Console Log");
        ImGui.Text("");
        String[] lines = console.getConsoleLines();
        if (lines != null) {
            int start = Math.max(0, lines.length - 200);
            for (int i = start; i < lines.length; i++) {
                if (lines[i] != null && !lines[i].isEmpty()) ImGui.Text(lines[i]);
            }
        }
        ImGui.SetScrollHereY(1f);
    }

    // ── Mini UI ──────────────────────────────────────────────────────────
    private void drawMiniUi() {
        loadTextures();
        int flags = ImGuiWindowFlag.NoScrollbar.getValue() | ImGuiWindowFlag.NoTitleBar.getValue();
        if (ImGui.Begin("##SkeletonScriptMini", flags)) {
            ImGui.SetWindowSize(240f, 160f);
            ImGui.Text("Script Skeleton");
            ImGui.Text("");
            long elapsed = script.startTimeMs > 0 ? System.currentTimeMillis() - script.startTimeMs : 0;
            statRow("State", script.running ? "Running" : "Stopped");
            statRow("Runtime", script.formatTime(elapsed));
            statRow("Actions", String.format("%,d", script.totalActions));
            ImGui.Text("");
            if (ImGui.Button("Full UI")) miniUi = false;
            ImGui.SameLine();
            if (ImGui.Button("Stop##mini")) {
                script.running = false;
                script.println("[Skeleton] Stopped.");
            }
        }
        ImGui.End();
    }

    // ── Nav button ───────────────────────────────────────────────────────
    private void navBtn(long normTex, long selTex, String label, int id) {
        boolean active = activeNav == id;
        long tex = active && selTex != -1L ? selTex : (normTex != -1L ? normTex : -1L);
        if (tex != -1L) {
            ImGui.Image(tex, NAV_W, NAV_H);
            var min = ImGui.GetItemRectMin();
            if (ImGui.IsMouseHoveringRect(min.getX(), min.getY(), min.getX() + NAV_W, min.getY() + NAV_H, true)
                    && ImGui.IsMouseClicked(0, false)) {
                activeNav = id;
            }
            ImGui.Spacing(0f, 4f);
        } else {
            if (ImGui.Button(label + "##nav" + id)) activeNav = id;
            ImGui.Spacing(0f, 4f);
        }
    }

    // ── Section header ───────────────────────────────────────────────────
    private void sectionHeader(String title) {
        ImGui.Text(title);
        if (dividerID != -1L) ImGui.Image(dividerID, DIV_W, DIV_H);
        else ImGui.Separator();
    }

    // ── Stat row ─────────────────────────────────────────────────────────
    private void statRow(String label, String value) {
        ImGui.Columns(2, "##sr_" + label, false);
        ImGui.SetColumnWidth(0, 150f);
        ImGui.Text("  " + label + ":");
        ImGui.NextColumn();
        ImGui.Text(value);
        ImGui.NextColumn();
        ImGui.Columns(1, "##sre_" + label, false);
    }

    // ── Fire / particles ─────────────────────────────────────────────────
    private void drawFire() {
        long now = System.currentTimeMillis();
        if (now - fireTick >= FIRE_MS) {
            fireFrame = (fireFrame + 1) % FIRE_FRAMES;
            fireTick = now;
        }
        if (fireReady && fireIDs[fireFrame] != -1L) {
            ImGui.SetCursorPos(FIRE_X, FIRE_Y);
            ImGui.Image(fireIDs[fireFrame], FIRE_W, FIRE_H);
            ImGui.SetCursorPos(0f, 0f);
        }
    }

    private void drawDust() {
        long now = System.currentTimeMillis();
        if (now - dustTick >= DUST_MS) {
            dustFrame = (dustFrame + 1) % P_FRAMES;
            dustTick = now;
        }
        if (dustReady && dustIDs[dustFrame] != -1L) {
            ImGui.SetCursorPos(0f, 0f);
            ImGui.Image(dustIDs[dustFrame], WINDOW_W, WINDOW_H);
            ImGui.SetCursorPos(0f, 0f);
        }
    }

    private void drawMotes() {
        long now = System.currentTimeMillis();
        if (now - moteTick >= MOTE_MS) {
            moteFrame = (moteFrame + 1) % P_FRAMES;
            moteTick = now;
        }
        if (moteReady && moteIDs[moteFrame] != -1L) {
            ImGui.SetCursorPos(0f, 0f);
            ImGui.Image(moteIDs[moteFrame], WINDOW_W, WINDOW_H);
            ImGui.SetCursorPos(0f, 0f);
        }
    }

    private void drawTwinkles() {
        long now = System.currentTimeMillis();
        if (now - twinkleTick >= TWINKLE_MS) {
            twinkleFrame = (twinkleFrame + 1) % P_FRAMES;
            twinkleTick = now;
        }
        if (twinkleReady && twinkleIDs[twinkleFrame] != -1L) {
            ImGui.SetCursorPos(0f, 0f);
            ImGui.Image(twinkleIDs[twinkleFrame], WINDOW_W, WINDOW_H);
            ImGui.SetCursorPos(0f, 0f);
        }
    }

    private void drawRunes() {
        long now = System.currentTimeMillis();
        if (now - runeTick >= RUNE_MS) {
            runeFrame = (runeFrame + 1) % P_FRAMES;
            runeTick = now;
        }
        if (runeReady && runeIDs[runeFrame] != -1L) {
            ImGui.SetCursorPos(0f, 0f);
            ImGui.Image(runeIDs[runeFrame], WINDOW_W, WINDOW_H);
            ImGui.SetCursorPos(0f, 0f);
        }
    }

    // ── Texture loading ──────────────────────────────────────────────────
    private void loadTextures() {
        if (bgID       == -1L) bgID       = img("background.png");
        if (logoID     == -1L) logoID     = img("logo.png");
        if (btnSetN    == -1L) btnSetN    = img("buttons/nav_settings_normal.png");
        if (btnSetH    == -1L) btnSetH    = img("buttons/nav_settings_highlight.png");
        if (btnStatN   == -1L) btnStatN   = img("buttons/nav_statistics_normal.png");
        if (btnStatH   == -1L) btnStatH   = img("buttons/nav_statistics_highlight.png");
        if (btnConN    == -1L) btnConN    = img("buttons/nav_console_normal.png");
        if (btnConH    == -1L) btnConH    = img("buttons/nav_console_highlight.png");
        if (btnStartID == -1L) btnStartID = img("buttons/top_start.png");
        if (btnStopID  == -1L) btnStopID  = img("buttons/top_stop.png");
        if (btnMiniID  == -1L) btnMiniID  = img("buttons/top_mini_ui.png");
        if (dividerID  == -1L) dividerID  = img("buttons/section_divider.png");

        if (!fireReady) {
            boolean ok = true;
            for (int i = 0; i < FIRE_FRAMES; i++) {
                fireIDs[i] = img(String.format("fire/blue_fire_frame_%02d.png", i + 1));
                if (fireIDs[i] == -1L) ok = false;
            }
            fireReady = ok;
        }
        if (!dustReady)    dustReady    = loadLayer(dustIDs,    "particles/dust_%02d.png");
        if (!moteReady)    moteReady    = loadLayer(moteIDs,    "particles/motes_%02d.png");
        if (!twinkleReady) twinkleReady = loadLayer(twinkleIDs, "particles/twinkles_%02d.png");
        if (!runeReady)    runeReady    = loadLayer(runeIDs,    "particles/runesparks_%02d.png");

        if (!staggered && dustReady && moteReady && twinkleReady && runeReady) {
            dustFrame = 0;
            moteFrame = 2;
            twinkleFrame = 4;
            runeFrame = 6;
            staggered = true;
        }
    }

    private boolean loadLayer(long[] ids, String pattern) {
        boolean ok = true;
        for (int i = 0; i < P_FRAMES; i++) {
            ids[i] = img(String.format(pattern, i + 1));
            if (ids[i] == -1L) ok = false;
        }
        return ok;
    }

    private long img(String path) {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("images/" + path)) {
            if (stream == null) {
                // Expected for logo.png/background.png until you add your own --
                // everything else falls back to plain ImGui widgets, so this
                // isn't fatal, just a "missing asset" notice.
                return -1L;
            }
            return prepareImage(stream.readAllBytes());
        } catch (Exception e) {
            script.println("[UI] Load error " + path + ": " + e.getMessage());
            return -1L;
        }
    }

    @Override
    public void drawOverlay() {
        super.drawOverlay();
    }
}
