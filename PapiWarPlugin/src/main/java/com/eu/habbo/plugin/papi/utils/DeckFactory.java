package com.eu.habbo.plugin.papi.utils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DeckFactory {

    public static List<Card> createShuffledDeck() {
        List<Card> deck = new ArrayList<>();
        
        // Iterate through all ranks and suits to create 52 cards
        for (Card.Suit suit : Card.Suit.values()) {
            for (Card.Rank rank : Card.Rank.values()) {
                deck.add(new Card(rank, suit));
            }
        }
        
        // Shuffle the deck using Java's utility
        Collections.shuffle(deck);
        
        return deck;
    }
}