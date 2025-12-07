package com.eu.habbo.plugin.papi.commands;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.commands.Command;
import com.eu.habbo.habbohotel.gameclients.GameClient;
import com.eu.habbo.habbohotel.items.interactions.InteractionDice;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomChatMessageBubbles;
import com.eu.habbo.habbohotel.rooms.RoomTile;
import com.eu.habbo.habbohotel.users.HabboItem;
import gnu.trove.iterator.hash.TObjectHashIterator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PokerCommand extends Command {
    private static final int REQUIRED_DICE = 5;
    private static final int RESULT_READ_DELAY = 2500;

    public PokerCommand(String permission, String[] keys) {
        super(permission, keys);
    }

    public boolean handle(GameClient gameClient, String[] strings) throws Exception {
        Room room = gameClient.getHabbo().getHabboInfo().getCurrentRoom();
        if (room == null) {
            return true;
        }

        List<HabboItem> diceToRoll = new ArrayList<>();

        for (RoomTile tile : gameClient.getHabbo()
                .getHabboInfo()
                .getCurrentRoom()
                .getLayout()
                .getTilesAround(gameClient.getHabbo().getRoomUnit().getCurrentLocation())) {
            TObjectHashIterator var7 = room.getItemsAt(tile).iterator();

            while (var7.hasNext()) {
                HabboItem item = (HabboItem)var7.next();
                if (item instanceof InteractionDice && item.getExtradata().equalsIgnoreCase("0")) {
                    diceToRoll.add(item);
                }
            }
        }

        if (diceToRoll.size() != REQUIRED_DICE) {
            gameClient.getHabbo().whisper(
                    Emulator.getTexts().getValue("dice.cmd_poker.not_enough_dice"),
                    RoomChatMessageBubbles.ALERT
            );
            return true;
        }

        for (int i = 0; i < REQUIRED_DICE; i++) {
            final HabboItem dice = diceToRoll.get(i);
            Emulator.getThreading().run(() -> {
                try {
                    dice.onClick(gameClient, room, new Object[0]);
                } catch (Exception var4x) {
                }
            }, i * 100);
        }

        Emulator.getThreading().run(() -> {
            try {

                List<Integer> results = new ArrayList<>();
                for (HabboItem dice : diceToRoll) {
                    HabboItem updatedDice = room.getHabboItem(dice.getId());
                    if (updatedDice != null) {
                        String extradata = updatedDice.getExtradata();
                        int roll = Integer.parseInt(extradata);
                        results.add(roll);
                    }
                }

                if (results.size() != REQUIRED_DICE) {
                    gameClient.getHabbo().whisper("Failed to read all 5 dice results. Try again.", RoomChatMessageBubbles.ALERT);
                    return;
                }

                String hand = determinePokerHand(results);
                String resultString = formatDiceResults(results);

                gameClient.getHabbo().shout(
                        resultString + " - " + hand + " -",
                        RoomChatMessageBubbles.BOT
                );

            } catch (Exception e) {
                gameClient.getHabbo().whisper("An internal error occurred while processing dice results.", RoomChatMessageBubbles.ALERT);
                Emulator.getLogging().logErrorLine("[Dice] PokerCommand error reading or processing results: " + e.getMessage());
            }

        }, REQUIRED_DICE * 100 + RESULT_READ_DELAY);

        return true;
    }

    private String formatDiceResults(List<Integer> results) {

        Collections.sort(results);

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < results.size(); i++) {
            sb.append("[").append(results.get(i)).append("]");
            if (i < results.size() - 1) {
                sb.append("-");
            }
        }
        return sb.toString();
    }

    private String determinePokerHand(List<Integer> results) {

        List<Integer> sortedResults = new ArrayList<>(results);
        Collections.sort(sortedResults);

        Map<Integer, Integer> counts = new HashMap<>();
        for (int result : sortedResults) {
            counts.put(result, counts.getOrDefault(result, 0) + 1);
        }

        boolean isLowStraight = sortedResults.get(0) == 1 && sortedResults.get(1) == 2 && sortedResults.get(2) == 3 && sortedResults.get(3) == 4 && sortedResults.get(4) == 5;
        boolean isHighStraight = sortedResults.get(0) == 2 && sortedResults.get(1) == 3 && sortedResults.get(2) == 4 && sortedResults.get(3) == 5 && sortedResults.get(4) == 6;

        if (isLowStraight) {
            return "Low Straight";
        }
        if (isHighStraight) {
            return "High Straight";
        }

        int maxCount = 0;
        int pairCount = 0;
        for (int count : counts.values()) {
            maxCount = Math.max(maxCount, count);
            if (count == 2) {
                pairCount++;
            }
        }

        if (maxCount == 5) {
            return "5 of a Kind";
        } else if (maxCount == 4) {
            return "Quads";
        } else if (maxCount == 3 && pairCount == 1) {
            return "Full House";
        } else if (maxCount == 3) {
            return "Trips";
        } else if (pairCount == 2) {
            return "Two Pair";
        } else if (pairCount == 1) {
            return "Pair";
        } else {
            int highCard = sortedResults.get(4);
            return "High Card [" + highCard + "]";
        }
    }
}