package dev.flower.deathcam.client.compat;

import net.minecraft.world.entity.player.Player;
import java.lang.reflect.Method;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;

record YsmAccess(Object key, Method getData) {
    static boolean supported() {
        return FabricLoader.getInstance().getModContainer("yes_steve_model")
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString().split("[-+]", 2)[0].equals("2.6.5"))
                .orElse(false);
    }

    static YsmAccess resolve() throws ReflectiveOperationException {
        Class<?> provider = Class.forName("com.elfmcys.yesstevemodel.O0Oo000000o0OO0OOoooOoo0");
        var key = provider.getField("OoOo0OooO0OOO0Oo00000o00");
        return new YsmAccess(key.get(null), Player.class.getMethod(key.getName(), key.getType()));
    }

    Object get(Player player) throws ReflectiveOperationException {
        return ((Optional<?>) getData.invoke(player, key)).orElse(null);
    }

    static final String DATA = "ooO0OOoo0o0OoO00oOO0o0o0";
    static final String ACTIVE = "O0ooOOO0O0o0OO0OOo0Ooo0O";
    static final String DISABLED = "oO0O0oO0OOOo0oOO0OO0o0O0";
    static final String DISABLE = "OoooO000OO0OoO0o0o0ooooO";
    static final String MODEL = "oOo0Oo00Ooo00oo0o0O00000";
    static final String TEXTURE = "OOOOo00O0OOOOooO0o00OooO";
    static final String SELECT = "OoOo0OooO0OOO0Oo00000o00";
}
