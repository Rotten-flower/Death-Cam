package dev.flower.deathcam.client.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fml.ModList;

record YsmAccess(Capability<?> key) {
    static boolean supported() {
        return ModList.get().getModContainerById("yes_steve_model")
                .map(mod -> mod.getModInfo().getVersion().toString().split("[-+]", 2)[0].equals("2.6.5"))
                .orElse(false);
    }

    static YsmAccess resolve() throws ReflectiveOperationException {
        Class<?> provider = Class.forName("com.elfmcys.yesstevemodel.O0OooOo0oOOoOoOoOooO000o");
        return new YsmAccess((Capability<?>) provider.getField("Oo0Oo0o00O00Oo0OOoOOoooo").get(null));
    }

    Object get(Player player) {
        return player.getCapability(key).orElse(null);
    }

    static final String DATA = "o0OOO0o0o0OOo000oO00o00O";
    static final String ACTIVE = "o0ooooOo0o000OOo0oO00OoO";
    static final String DISABLED = "o0OooO00ooo0OO000O0OoOoO";
    static final String DISABLE = "o0OOooo0o0OO00OoOOOo0o0O";
    static final String MODEL = "ooooO0o00oO0Oo0OOo0O0O0o";
    static final String TEXTURE = "oOoO0Oo0oO0o00O0oO0ooooo";
    static final String SELECT = "Oo0Oo0o00O00Oo0OOoOOoooo";
}
