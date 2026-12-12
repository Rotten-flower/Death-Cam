package dev.flower.deathcam.client.compat;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.player.Player;

/** Optional appearance bridge for YSM 2.6.5. Animation state stays with the original player. */
public final class YsmAppearance {
    private static final String PREFIX = "com.elfmcys.yesstevemodel.";
    private static Binding binding;
    private static boolean resolved;
    private static boolean warned;

    private YsmAppearance() {}

    public static void copy(Player source, RemotePlayer target) {
        if (!resolved) {
            resolved = true;
            if (YsmAccess.supported()) {
                try {
                    binding = Binding.resolve();
                } catch (ReflectiveOperationException | LinkageError exception) {
                    LogUtils.getLogger().warn("YSM appearance is unavailable for the death scene", exception);
                }
            }
        }
        if (binding == null) return;
        try {
            binding.copy(source, target);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            if (!warned) {
                warned = true;
                LogUtils.getLogger().warn("Could not copy YSM appearance to the death scene", exception);
            }
        }
    }

    private record Binding(YsmAccess appearance, Method available, Method active, Method disabled, Method disable, Method model,
                           Method texture, Method select) {
        static Binding resolve() throws ReflectiveOperationException {
            Class<?> data = Class.forName(PREFIX + YsmAccess.DATA);
            return new Binding(YsmAccess.resolve(),
                    Class.forName(PREFIX + "YesSteveModel").getMethod("isAvailable"),
                    data.getMethod(YsmAccess.ACTIVE), data.getMethod(YsmAccess.DISABLED),
                    data.getMethod(YsmAccess.DISABLE, boolean.class), data.getMethod(YsmAccess.MODEL),
                    data.getMethod(YsmAccess.TEXTURE),
                    data.getMethod(YsmAccess.SELECT, String.class, String.class));
        }

        void copy(Player source, RemotePlayer target) throws ReflectiveOperationException {
            if (!Boolean.TRUE.equals(available.invoke(null))) return;
            Object original = appearance.get(source);
            if (original == null) return;
            Object replica = appearance.get(target);
            if (replica == null) return;
            if (Boolean.TRUE.equals(disabled.invoke(original))) {
                disable.invoke(replica, true);
                return;
            }
            if (!Boolean.TRUE.equals(active.invoke(original))) return;
            Object modelId = model.invoke(original);
            if (!(modelId instanceof String name) || name.isBlank()) return;
            select.invoke(replica, name, texture.invoke(original));
        }
    }
}
