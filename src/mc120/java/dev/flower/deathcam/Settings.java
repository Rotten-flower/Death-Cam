package dev.flower.deathcam;

import java.util.function.BooleanSupplier;
import net.minecraftforge.common.ForgeConfigSpec;

public final class Settings {
    public enum View { ORBIT, EYES, SHOULDER, VICTIM }

    public static final int MAX_SECONDS = 10;
    private static final ForgeConfigSpec.Builder CLIENT = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec.BooleanValue ENABLED = CLIENT
            .comment("Enable the death camera after death. Kill Replay takes priority when enabled.")
            .translation(DeathCam.ID + ".config.enabled").define("enabled", true);
    public static final ForgeConfigSpec.IntValue SECONDS = CLIENT
            .comment("Seconds to watch before automatically respawning.")
            .translation(DeathCam.ID + ".config.watchSeconds").defineInRange("watchSeconds", 3, 1, MAX_SECONDS);
    public static final ForgeConfigSpec.EnumValue<View> VIEW = CLIENT
            .comment("Starting camera view after death.")
            .translation(DeathCam.ID + ".config.startView").defineEnum("startView", View.ORBIT);
    public static final ForgeConfigSpec.BooleanValue BODY = CLIENT
            .comment("Keep your body visible until you respawn.")
            .translation(DeathCam.ID + ".config.showBody").define("showBody", true);
    public static final ForgeConfigSpec.BooleanValue IMPACT = CLIENT
            .comment("Use camera and sound effects on the final hit.")
            .translation(DeathCam.ID + ".config.impactEffects").define("impactEffects", true);
    public static final ForgeConfigSpec.BooleanValue HUD = CLIENT
            .comment("Show the cause of death and respawn countdown.")
            .translation(DeathCam.ID + ".config.showDetails").define("showDetails", true);
    public static final ForgeConfigSpec.BooleanValue HINTS = CLIENT
            .comment("Show controls while spectating.")
            .translation(DeathCam.ID + ".config.showControls").define("showControls", true);
    public static final ForgeConfigSpec SPEC = CLIENT.build();

    static BooleanSupplier replayEnabled = () -> false;

    public static boolean active() {
        return ENABLED.get() && !replayEnabled.getAsBoolean();
    }
}
