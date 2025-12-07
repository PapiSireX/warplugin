package com.eu.habbo.plugin.papi.utils;

import com.eu.habbo.habbohotel.rooms.RoomChatMessageBubbles;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.plugin.papi.utils.Card;

import java.util.*;

public class WarGame {

    private final Habbo player1; // Challenger (P1)
    private final Habbo player2; // Opponent (P2)
    private final int betAmount;
    
    // Use Queues for efficient drawing (poll) and collecting (offer)
    private final Queue<Card> player1Hand = new LinkedList<>();
    private final Queue<Card> player2Hand = new LinkedList<>();

    // State for the game. We'll track the winner here.
    private Habbo winner = null;

    /**
     * Constructor: Initializes the game state.
     */
    public WarGame(Habbo player1, Habbo player2, int betAmount) {
        this.player1 = player1;
        this.player2 = player2;
        this.betAmount = betAmount;
    }

    public Habbo getChallenger() {
        return player1;
    }

    public Habbo getPlayer1() {
        return player1;
    }

    public Habbo getPlayer2() {
        return player2;
    }

    public int getBetAmount() {
        return betAmount;
    }

    /**
     * Initializes the game: locks credits, shuffles, and deals cards.
     */
    public void startGame() {
        // 1. Lock/Deduct Credits (Crucial Step: Do this first!)
        if (!deductBets()) {
            this.sendAlert("ERROR: Failed to deduct bets. Cancelling game.");
            // Notify WarManager to remove this game instance.
            return; 
        }

        // 2. Prepare the Deck
        List<Card> deck = DeckFactory.createShuffledDeck();

        // 3. Deal the hands (26 cards each)
        for (int i = 0; i < 52; i++) {
            if (i % 2 == 0) {
                player1Hand.offer(deck.get(i)); // Add to P1's bottom
            } else {
                player2Hand.offer(deck.get(i)); // Add to P2's bottom
            }
        }
        
        this.sendAlert("The War has begun! Total pot: " + (betAmount * 2) + " credits.");
        
        // Start the game loop (This should typically run in a separate scheduled task/thread 
        // managed by the WarManager to prevent freezing the server)
        // For simplicity, we assume the WarManager will call playRound() repeatedly.
    }
    
    /**
     * Plays a single round of War.
     * @return true if the game is still active, false if the game is over.
     */
    public boolean playRound() {
        if (winner != null) return false;

        if (player1Hand.isEmpty() || player2Hand.isEmpty()) {
            this.determineWinner();
            return false;
        }

        // 1. Draw Cards
        Card p1Card = player1Hand.poll();
        Card p2Card = player2Hand.poll();
        
        // Cards collected in this round (starting with the two drawn)
        List<Card> collectedCards = new ArrayList<>(Arrays.asList(p1Card, p2Card));

        // 2. Compare Values
        if (p1Card.getValue() > p2Card.getValue()) {
            collectCards(player1, player1Hand, collectedCards);
        } else if (p2Card.getValue() > p1Card.getValue()) {
            collectCards(player2, player2Hand, collectedCards);
        } else {
            // It's a TIE! Initiate War!
            this.sendAlert("WAR! " + p1Card.toString() + " vs " + p2Card.toString());
            handleWar(p1Card, p2Card, collectedCards);
        }

        // 3. Check for Game End
        if (player1Hand.isEmpty() || player2Hand.isEmpty()) {
            this.determineWinner();
            return false;
        }
        
        return true;
    }
    
    /**
     * Handles the complex War scenario (tie-breaker).
     * This method recursively calls itself if the face-up cards tie again.
     */
    private void handleWar(Card p1FaceUp, Card p2FaceUp, List<Card> collected) {
        // Check for necessary cards (minimum 4 cards needed for a face-down/face-up sequence)
        if (player1Hand.size() < 4 || player2Hand.size() < 4) {
            // Not enough cards for full war: Game ends immediately, remaining cards win.
            // Simplified: The player with more cards remaining wins.
            this.sendAlert("WAR aborted due to insufficient cards. Winner is determined by remaining cards.");
            this.determineWinner();
            return;
        }

        // 1. Place 3 cards face down, and 1 face up.
        for (int i = 0; i < 3; i++) {
            collected.add(player1Hand.poll()); // 3 face down cards
            collected.add(player2Hand.poll()); // 3 face down cards
        }

        Card p1WarCard = player1Hand.poll(); // P1's final face up card
        Card p2WarCard = player2Hand.poll(); // P2's final face up card
        collected.add(p1WarCard);
        collected.add(p2WarCard);
        
        this.sendAlert(
            "Final War Cards: P1 drew " + p1WarCard.toString() + " | P2 drew " + p2WarCard.toString()
        );

        if (p1WarCard.getValue() > p2WarCard.getValue()) {
            collectCards(player1, player1Hand, collected);
        } else if (p2WarCard.getValue() > p1WarCard.getValue()) {
            collectCards(player2, player2Hand, collected);
        } else {
            // War tied again! Recursive call.
            this.sendAlert("WAR TIE! Repeating the War process...");
            handleWar(p1WarCard, p2WarCard, collected);
        }
    }
    
    /**
     * Adds collected cards to the bottom of the winner's hand.
     */
    private void collectCards(Habbo winner, Queue<Card> winningHand, List<Card> collected) {
        // Shuffle the collected pile before adding to the bottom (community best practice)
        Collections.shuffle(collected);
        winningHand.addAll(collected);

        // Send round result message
        this.sendWhisper(winner, "You won the round and collected " + collected.size() + " cards! Hand size: " + winningHand.size());
        
        Habbo loser = (winner == player1) ? player2 : player1;
        this.sendWhisper(loser, "You lost the round. Hand size: " + ((loser == player1) ? player1Hand.size() : player2Hand.size()));
    }

    /**
     * Determines the final winner when a hand is empty and handles the payout.
     */
    private void determineWinner() {
        if (player1Hand.isEmpty() && player2Hand.isEmpty()) {
            // Very rare case: both hands empty simultaneously (e.g., final War tie)
            this.sendAlert("The game ended in a draw! Credits refunded.");
            refundBets();
            this.winner = null; 
        } else if (player1Hand.isEmpty()) {
            this.winner = player2;
            payout(player2);
        } else { // player2Hand.isEmpty()
            this.winner = player1;
            payout(player1);
        }
        
        if (this.winner != null) {
            this.sendAlert("GAME OVER! " + winner.getHabboInfo().getUsername() + " won " + (betAmount * 2) + " credits!");
        }
        
        // Notify WarManager to clean up this game instance.
    }
    
    // ----------------------------------------------------------------------
    // HABBO ECONOMY & COMMUNICATION METHODS
    // ----------------------------------------------------------------------

    /**
     * Deducts the bet from both players.
     */
    private boolean deductBets() {
        // Ensure you use the correct methods to deduct credits in your Arcturus version
        
        // P1 Transaction
        if (player1.getHabboInfo().getCredits() < betAmount) return false;
        player1.getHabboInfo().setCredits(player1.getHabboInfo().getCredits() - betAmount);
        player1.getHabboInfo().run(); // Save/Update credits in database (Essential)

        // P2 Transaction
        if (player2.getHabboInfo().getCredits() < betAmount) {
            // Refund P1 if P2 fails the deduction
            player1.getHabboInfo().setCredits(player1.getHabboInfo().getCredits() + betAmount);
            player1.getHabboInfo().run();
            return false;
        }
        player2.getHabboInfo().setCredits(player2.getHabboInfo().getCredits() - betAmount);
        player2.getHabboInfo().run();

        return true;
    }

    /**
     * Awards the total pot to the winner.
     */
    private void payout(Habbo winner) {
        int totalPot = betAmount * 2;
        winner.getHabboInfo().setCredits(winner.getHabboInfo().getCredits() + totalPot);
        winner.getHabboInfo().run(); // Save/Update credits in database
    }
    
    /**
     * Refunds the bets in case of a draw/cancellation.
     */
    public void refundBets() {
        player1.getHabboInfo().setCredits(player1.getHabboInfo().getCredits() + betAmount);
        player1.getHabboInfo().run();
        player2.getHabboInfo().setCredits(player2.getHabboInfo().getCredits() + betAmount);
        player2.getHabboInfo().run();
    }

    /**
     * Sends a public alert to both players in the room.
     */
    public void sendAlert(String message) {
        // Use Habbo.alert(message) or equivalent for public notification
        player1.whisper(message, RoomChatMessageBubbles.BOT_GUIDE); // 30 is a common alert color ID
        player2.whisper(message, RoomChatMessageBubbles.BOT_GUIDE);
    }
    
    /**
     * Sends a private whisper to a single player.
     */
    private void sendWhisper(Habbo target, String message) {
        target.whisper("[War] " + message);
    }
}