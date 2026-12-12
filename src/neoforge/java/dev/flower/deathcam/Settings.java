package dev.flower.deathcam;

import java.util.function.BooleanSupplier;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class Settings {
    public enum View { ORBIT, EYES, SHOULDER, VICTIM }

    public static final int MAX_SECONDS = 10;
    private static final ModConfigSpec.Builder CLIENT = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue ENABLED = CLIENT
            .comment("Enable the death camera after death. Kill Replay takes priority when enabled.")
            .translation(DeathCam.ID + ".config.enabled").define("enabled", true);
    public static final ModConfigSpec.IntValue SECONDS = CLIENT
            .comment("Seconds to watch before automatically respawning.")
            .translation(DeathCam.ID + ".config.watchSeconds").defineInRange("watchSeconds", 3, 1, MAX_SECONDS);
    public static final ModConfigSpec.EnumValue<View> VIEW = CLIENT
            .comment("Starting camera view after death.")
            .translation(DeathCam.ID + ".config.startView").defineEnum("startView", View.ORBIT);
    public static final ModConfigSpec.BooleanValue BODY = CLIENT
            .comment("Keep your body visible until you respawn.")
            .translation(DeathCam.ID + ".config.showBody").define("showBody", true);
    public static final ModConfigSpec.BooleanValue IMPACT = CLIENT
            .comment("Use camera and sound effects on the final hit.")
            .translation(DeathCam.ID + ".config.impactEffects").define("impactEffects", true);
    public static final ModConfigSpec.BooleanValue HUD = CLIENT
            .comment("Show the cause of death and respawn countdown.")
            .translation(DeathCam.ID + ".config.showDetails").define("showDetails", true);
    public static final ModConfigSpec.BooleanValue HINTS = CLIENT
            .comment("Show controls while spectating.")
            .translation(DeathCam.ID + ".config.showControls").define("showControls", true);
    public static final ModConfigSpec SPEC = CLIENT.build();

    static BooleanSupplier replayEnabled = () -> false;

    public static boolean active() {
        return ENABLED.get() && !replayEnabled.getAsBoolean();
    }
}
