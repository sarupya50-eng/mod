package com.crowclient.module.impl.mechanic;

import com.crowclient.module.ModuleCategory;
import com.crowclient.module.ModuleManager;

public final class MechanicModules {
    private MechanicModules() {}

    public static void register(ModuleManager mgr) {
        mgr.register("no_pumpkin", "No Pumpkin Blur", "Clears pumpkin helmet overlay.", ModuleCategory.MECHANIC, false, true, 0, 0);
        mgr.register("zoom_scroll", "Zoom Scroll Step", "Scroll wheel adjusts Zoom smoothly.", ModuleCategory.MECHANIC, false, true, 0, 0);
    }
}
