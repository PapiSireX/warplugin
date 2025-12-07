package com.eu.habbo.plugin.papi.utils;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.users.Habbo;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class WarManager {

    // --- Singleton Instance ---
    private static WarManager instance = null;

    /**
     * Singleton accessor method.
     */
    public static WarManager getInstance() {
        if (instance == null) {
            instance = new WarManager();
        }
        return instance;
    }
    
    // ----------------------------------------------------------------------
    // Game State Maps
    // ----------------------------------------------------------------------

    /** * Stores pending challenges. Key: Opponent's Habbo ID, Value: WarGame instance.
     */
    private final Map<Integer, WarGame> warRequests = new HashMap<>(); 

    /** * Stores currently active games. Key: Habbo ID of one player (e.g., P1), Value: WarGame instance.
     */
    private final Map<Integer, WarGame> activeGames = new HashMap<>();

    // Private constructor for Singleton pattern
    private WarManager() {
        // Initialization if needed
    }

    // ----------------------------------------------------------------------
    // Core Logic Methods
    // ----------------------------------------------------------------------

    /**
     * Handles the initial challenge request from the ':war' command.
     */
    public void requestWar(Habbo challenger, Habbo opponent, int bet) {
        // Basic Validation Checks
        if (warRequests.containsKey(opponent.getHabboInfo().getId()) || activeGames.containsKey(opponent.getHabboInfo().getId())) {
            challenger.whisper("ERROR: " + opponent.getHabboInfo().getUsername() + " already has a pending challenge or is in a game.");
            return;
        }

        if (activeGames.containsKey(challenger.getHabboInfo().getId())) {
            challenger.whisper("ERROR: You are already in an active War game.");
            return;
        }

        // 1. Create the game instance
        WarGame newGame = new WarGame(challenger, opponent, bet);
        
        // 2. Store the request using the opponent's ID
        warRequests.put(opponent.getHabboInfo().getId(), newGame);

        // 3. Notify the opponent
        opponent.alert(
            challenger.getHabboInfo().getUsername() + " challenges you to a War game for " + bet + " credits!\n" +
            "Type :acceptwar to begin or :declinewar to refuse."
        );
        
        challenger.whisper("Challenge sent to " + opponent.getHabboInfo().getUsername() + ".");
    }

    /**
     * Handles acceptance from the ':acceptwar' command.
     */
    public void acceptWar(Habbo acceptor) {
        WarGame game = warRequests.remove(acceptor.getHabboInfo().getId());

        if (game == null) {
            acceptor.whisper("ERROR: You have no pending War challenge to accept.");
            return;
        }

        // 1. Validation (re-check credits)
        if (acceptor.getHabboInfo().getCredits() < game.getBetAmount()) { // Assuming you add getBetAmount() to WarGame
            // Refund challenger if deduction failed in WarGame's startGame
            game.refundBets(); 
            game.sendAlert("ERROR: " + acceptor.getHabboInfo().getUsername() + " does not have enough credits to cover the bet. Game cancelled.");
            return;
        }
        
        // 2. Start the game logic (deducts money, shuffles/deals)
        game.startGame();
        
        // 3. Move from requests to active games
        activeGames.put(game.getPlayer1().getHabboInfo().getId(), game);
        activeGames.put(game.getPlayer2().getHabboInfo().getId(), game);

        // 4. Start the continuous game loop (Crucial!)
        startGameLoop(game);
    }

    /**
     * Handles refusal from the ':declinewar' command (must be created).
     */
    public void declineWar(Habbo decliner) {
        WarGame game = warRequests.remove(decliner.getHabboInfo().getId());
        
        if (game != null) {
            Habbo challenger = game.getChallenger(); // Assuming you add getChallenger() to WarGame
            challenger.whisper(decliner.getHabboInfo().getUsername() + " declined your War challenge.");
            decliner.whisper("You declined the War challenge.");
            // Note: No credits to refund here since deduction happens in startGame(), not requestWar().
        } else {
            decliner.whisper("You have no pending War challenge to decline.");
        }
    }
    
    /**
     * Schedules the continuous task for playing the rounds.
     */
    private void startGameLoop(WarGame game) {
        // Creates a runnable task to play a round every few seconds (e.g., 5 seconds)
        // This prevents the server from hanging and allows players to follow the game flow.
        Runnable gameRunnable = new Runnable() {
        @Override
            public void run() {
                if (!game.playRound()) {
                    endGame(game);
                    return; // Stop running the code
                }
            try {
                // **THIS IS THE CRITICAL LINE TO FIND IN YOUR CODEBASE**
                // The method name below is a guess. See the next section for how to search.
                Emulator.getThreading().run(this, 5000); // 5000 milliseconds = 5 seconds
            } catch (Exception e) {
                Emulator.getLogging().logErrorLine("Error rescheduling War Game round: " + e.getMessage());
            }
        }
        };
        Emulator.getThreading().run(gameRunnable, 1000);
    }
    
    /**
     * Cleans up the manager's state after a game is completed or forfeited.
     */
    public void endGame(WarGame game) {
        // Clean up from active games map using the players' IDs
        activeGames.remove(game.getPlayer1().getHabboInfo().getId());
        activeGames.remove(game.getPlayer2().getHabboInfo().getId());
        
        // Final logging or database updates can go here
  //      Emulator.getLogging().logInfo("War Game between " + game.getPlayer1().getUsername() +
    //                                   " and " + game.getPlayer2().getUsername() + " has concluded.");
    }
}