package com.eu.habbo.plugin.papi.utils;

public class Card {
    public enum Rank {
        TWO(2), THREE(3), FOUR(4), FIVE(5), SIX(6), SEVEN(7), EIGHT(8), 
        NINE(9), TEN(10), JACK(11), QUEEN(12), KING(13), ACE(14);

        public final int value;
        Rank(int value) {
            this.value = value;
        }
    }

    public enum Suit {
        CLUBS, DIAMONDS, HEARTS, SPADES;
    }

    private final Rank rank;
    private final Suit suit;

    public Card(Rank rank, Suit suit) {
        this.rank = rank;
        this.suit = suit;
    }

    public int getValue() {
        return this.rank.value;
    }
    
    @Override
    public String toString() {
        // Helpful for debugging/messaging players
        return this.rank + " of " + this.suit;
    }
}