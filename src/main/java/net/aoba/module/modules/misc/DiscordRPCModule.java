/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.module.modules.misc;

import com.mojang.logging.LogUtils;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.utils.discord.RPCManager;

public class DiscordRPCModule extends Module {

    private RPCManager manager;

    RPCManager createManager() {
        return new RPCManager();
    }

    public DiscordRPCModule() {
        super("DiscordRPC");

        setCategory(Category.of("Misc"));
        setDescription("Toggles Discord RPC On and Off");
    }

    @Override
    public void onDisable() {
        if (manager != null) {
            manager.stopRpc();
            manager = null;
        }
    }

    @Override
    public void onEnable() {
        try {
            RPCManager candidate = createManager();
            candidate.startRpc();
            manager = candidate;
        } catch (LinkageError error) {
            LogUtils.getLogger().warn("Discord RPC is unavailable on this platform, disabling the module", error);
            state.setValue(false);
        }
    }

    @Override
    public void onToggle() {
    }
}
