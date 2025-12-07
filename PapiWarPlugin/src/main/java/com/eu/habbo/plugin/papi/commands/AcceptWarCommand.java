package com.eu.habbo.plugin.papi.commands; // Your package name

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.commands.Command;
import com.eu.habbo.habbohotel.gameclients.GameClient;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.plugin.papi.utils.WarManager;

// ... other necessary imports

public class AcceptWarCommand extends Command {

    public AcceptWarCommand(String permission, String[] keys) {
        super(permission, keys);
    }

    // IMPORTANT: This method signature must match the one required by your Command class
    @Override
    public boolean handle(GameClient client, String[] args) {
        // 1. Get the Habbo object from the GameClient
        Habbo habbo = client.getHabbo();

        if (habbo == null) {
            // Should not happen for a user command, but good for safety
            return false;
        }

        // 2. Delegate to WarManager
        WarManager.getInstance().acceptWar(habbo);

        return true;
    }
}