package com.eu.habbo.plugin.papi.commands;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.commands.Command;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.gameclients.GameClient;
import com.eu.habbo.habbohotel.items.interactions.InteractionDice;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomChatMessageBubbles;
import com.eu.habbo.habbohotel.rooms.RoomTile;
import com.eu.habbo.habbohotel.users.HabboItem;
import com.eu.habbo.plugin.papi.utils.WarManager;
import gnu.trove.iterator.hash.TObjectHashIterator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WarCommand extends Command {
    public WarCommand(String permission, String[] keys) {
        super(permission, keys);
    }

    @Override
    public boolean handle(GameClient client, String[] args) {
        Habbo habbo = client.getHabbo();

        if (habbo == null) {
            return false;
        }

        if (args.length < 3) {
            habbo.whisper("Usage: :war <username> <amount>");
            return true;
        }
        // 1. Parse opponent username and bet amount.
        String opponentName = args[1];

        int betAmount;
        try {
            betAmount = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            habbo.whisper("ERROR: Invalid bet amount. Please use a whole number.");
            return true;
        }

        // 2. Find opponent.
        Habbo opponent = Emulator.getGameEnvironment().getHabboManager().getHabbo(opponentName);
        if (opponent == null || opponent == habbo) {
            habbo.whisper("ERROR: Opponent not found or you cannot challenge yourself.");
            return true;
        }

        // 3. Validate bet.
        if (betAmount <= 0) {
            habbo.whisper("ERROR: Bet amount must be positive.");
            return true;
        }

        // This check is duplicated in WarManager, but a quick check here improves UX.
        if (betAmount > habbo.getHabboInfo().getCredits()) {
            habbo.whisper("ERROR: Insufficient credits to cover the bet of " + betAmount + ".");
            return true;
        }

        // 4. Delegate to Manager.
        WarManager.getInstance().requestWar(habbo, opponent, betAmount);

        return true;
    }
}