package com.crowclient.module.impl.server;

import com.crowclient.module.ModuleCategory;
import com.crowclient.module.ModuleManager;

public final class ServerModules {
    private ServerModules() {}

    public static void register(ModuleManager mgr) {
        mgr.register("waypoints", "Waypoints", "Mark locations with 2D horizon distance tags.", ModuleCategory.SERVER, false, true, 0, 0);
        mgr.register("auto_reconnect", "Auto Reconnect", "Rejoins smoothly after brief kicks.", ModuleCategory.SERVER, false, true, 0, 0);
        mgr.register("streamer_mode", "Streamer Mode", "Masks server IP on HUD.", ModuleCategory.SERVER, false, false, 0, 0);
    }
}
