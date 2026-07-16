package net.botwithus.scripts.skeleton;

import net.botwithus.internal.scripts.ScriptDefinition;
import net.botwithus.rs3.script.Execution;
import net.botwithus.rs3.script.LoopingScript;
import net.botwithus.rs3.script.config.ScriptConfig;
import net.botwithus.rs3.util.RandomGenerator;

/**
 * ============================================================
 *  BWU Script Skeleton
 * ============================================================
 *
 *  A minimal starting point for a BotWithUs script using the
 *  image-based GUI system in SkeletonGraphicsContext (nav buttons,
 *  animated particle overlay, Mini UI mode, etc).
 *
 *  This class intentionally has NO game logic in it -- just the
 *  scaffolding every script needs (a running flag, a settings field,
 *  some stat counters, a start time, a humanized delay loop) so you
 *  can see how it all wires together before you add your own.
 *
 *  TO USE THIS AS A TEMPLATE:
 *   1. Rename the class (and this file) to your script's name.
 *   2. Update settings.gradle.kts / build.gradle.kts / script.ini
 *      to match (see the "// TODO: rename" markers in those files).
 *   3. Replace the fields under SETTINGS and the body of onLoop()
 *      with your own.
 *   4. Update SkeletonGraphicsContext's drawSettingsPanel() /
 *      drawStatisticsPanel() to reflect your new fields.
 *   5. Drop your own logo.png / background.png into
 *      src/main/resources/images/ if you want a themed UI --
 *      the loader already looks for them and falls back to a plain
 *      text header / transparent background if they're missing, so
 *      the script runs fine without them too.
 * ============================================================
 */
@SuppressWarnings({"deprecation", "preview"})
public class SkeletonScript extends LoopingScript {

    // =========================================================================
    //  SETTINGS  (bound directly to the UI -- see drawSettingsPanel())
    // =========================================================================
    boolean running = false;

    /** Example setting -- replace with whatever your script actually needs. */
    int exampleThreshold = 10;

    /** Example toggle -- replace with whatever your script actually needs. */
    boolean exampleToggle = false;

    // =========================================================================
    //  RUNTIME STATE  (see drawStatisticsPanel())
    // =========================================================================
    int  totalActions = 0;
    long startTimeMs  = 0;

    // =========================================================================
    //  HUMAN-LIKE DELAYS
    // =========================================================================
    // Flat uniform-random delays are themselves a statistically detectable
    // pattern over enough samples (every value in [min,max] equally likely,
    // which no human reliably produces). If your script clicks things
    // repeatedly, consider a right-skewed variant (fast most of the time,
    // occasional slow outlier) instead of pure humanDelay() -- see the
    // comment on humanDelay() for the simplest way to build one.
    long humanDelay(long minMs, long maxMs) {
        if (maxMs <= minMs) return minMs;
        return minMs + (long) RandomGenerator.nextInt(0, (int) (maxMs - minMs));
    }

    void randomDelay(long minMs, long maxMs) {
        Execution.delay(humanDelay(minMs, maxMs));
    }

    // =========================================================================
    //  CONSTRUCTOR
    // =========================================================================
    public SkeletonScript(String name, ScriptConfig config, ScriptDefinition scriptDefinition) {
        super(name, config, scriptDefinition);
        this.sgc = new SkeletonGraphicsContext(getConsole(), this);
    }

    // =========================================================================
    //  LIFECYCLE
    // =========================================================================
    @Override
    public boolean initialize() {
        super.initialize();
        // Subscribe to any events you need here, e.g.:
        // subscribe(ChatMessageEvent.class, event -> { ... });
        return true;
    }

    @Override
    public void onActivation() {
        println("[Skeleton] Loaded. Press Start in the panel.");
    }

    @Override
    public void onDeactivation() {
        println("[Skeleton] Unloaded. Total actions: " + totalActions);
    }

    // =========================================================================
    //  MAIN LOOP
    // =========================================================================
    @Override
    public void onLoop() {
        if (!running) {
            Execution.delay(humanDelay(200L, 500L));
            return;
        }

        // ---- Replace everything below with your actual script logic. ----
        totalActions++;
        println("[Skeleton] Tick " + totalActions + " (exampleThreshold="
                + exampleThreshold + ", exampleToggle=" + exampleToggle + ")");
        randomDelay(600L, 1_200L);
    }

    // =========================================================================
    //  UTILITIES
    // =========================================================================
    String formatTime(long ms) {
        long s = ms / 1000;
        return String.format("%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
    }
}
