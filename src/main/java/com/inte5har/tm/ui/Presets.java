package com.inte5har.tm.ui;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class Presets {

    public static final class Preset {
        public final String name;
        public final String description;
        public final String tape;
        public final String program;

        Preset(String name, String description, String tape, String program) {
            this.name = name;
            this.description = description;
            this.tape = tape;
            this.program = program;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private static final List<Preset> ALL = Collections.unmodifiableList(Arrays.asList(
            new Preset("Flip every bit (easiest)",
                    "Turns every 0 into a 1 and every 1 into a 0, working left to right until it reaches the empty part of the tape.",
                    "10110",
                    "# Flip every bit: 0 becomes 1, 1 becomes 0.\n"
                            + "# Format:  state symbol -> newState newSymbol direction   (L = left, R = right, S = stay)\n"
                            + "start: flip\n"
                            + "halt: done\n"
                            + "\n"
                            + "flip 0 -> flip 1 R   # saw 0: write 1, move right\n"
                            + "flip 1 -> flip 0 R   # saw 1: write 0, move right\n"
                            + "flip _ -> done _ S   # reached the empty end: stop\n"),

            new Preset("Add one (tally marks)",
                    "Numbers are written as tally marks: 111 means three. The machine walks to the end and adds one more mark, making 1111.",
                    "111",
                    "# Unary increment: add one more 1 at the end.\n"
                            + "start: q0\n"
                            + "halt: halt\n"
                            + "\n"
                            + "q0 1 -> q0 1 R      # still on a mark: keep walking right\n"
                            + "q0 _ -> halt 1 S    # found the empty end: write a new mark and stop\n"),

            new Preset("Add one (binary)",
                    "Adds 1 to a binary number, like a car odometer: 1011 (eleven) becomes 1100 (twelve). It walks to the right end, then carries leftwards.",
                    "1011",
                    "# Binary increment.\n"
                            + "start: seek\n"
                            + "halt: halt\n"
                            + "\n"
                            + "# Phase 1: walk to the right-hand end of the number.\n"
                            + "seek 0 -> seek 0 R\n"
                            + "seek 1 -> seek 1 R\n"
                            + "seek _ -> carry _ L   # past the end: turn around\n"
                            + "\n"
                            + "# Phase 2: add one, carrying leftwards.\n"
                            + "carry 1 -> carry 0 L  # 1 + 1 = 0, carry the 1 to the next digit\n"
                            + "carry 0 -> halt 1 S   # 0 + 1 = 1, done\n"
                            + "carry _ -> halt 1 S   # ran out of digits (like 111 -> 1000): add a new leading 1\n"),

            new Preset("Is it a palindrome? (a/b)",
                    "Checks whether a word made of a's and b's reads the same backwards. It crosses off the first and last letters, then repeats. Ends in 'accept' or 'reject'.",
                    "abba",
                    "# Palindrome checker for words made of a and b.\n"
                            + "start: begin\n"
                            + "halt: accept reject\n"
                            + "\n"
                            + "# Take the first letter, remember it, and cross it off.\n"
                            + "begin a -> haveA _ R\n"
                            + "begin b -> haveB _ R\n"
                            + "begin _ -> accept _ S   # nothing left to compare: it is a palindrome\n"
                            + "\n"
                            + "# Remembering 'a': walk to the right end.\n"
                            + "haveA a -> haveA a R\n"
                            + "haveA b -> haveA b R\n"
                            + "haveA _ -> endA _ L\n"
                            + "endA a -> back _ L      # last letter matches: cross it off\n"
                            + "endA b -> reject b S    # mismatch\n"
                            + "endA _ -> accept _ S    # only one letter was left\n"
                            + "\n"
                            + "# Remembering 'b': walk to the right end.\n"
                            + "haveB a -> haveB a R\n"
                            + "haveB b -> haveB b R\n"
                            + "haveB _ -> endB _ L\n"
                            + "endB b -> back _ L\n"
                            + "endB a -> reject a S\n"
                            + "endB _ -> accept _ S\n"
                            + "\n"
                            + "# Walk back to the left end and start over.\n"
                            + "back a -> back a L\n"
                            + "back b -> back b L\n"
                            + "back _ -> begin _ R\n"),

            new Preset("Busy Beaver (3 states, blank tape)",
                    "A famous puzzle machine: starting on a completely blank tape, it writes as many 1s as it can before stopping.",
                    "",
                    "# 3-state Busy Beaver. Starts on a blank tape.\n"
                            + "start: A\n"
                            + "halt: H\n"
                            + "\n"
                            + "A _ -> B 1 R\n"
                            + "A 1 -> H 1 S\n"
                            + "B _ -> B 1 L\n"
                            + "B 1 -> C _ R\n"
                            + "C _ -> C 1 L\n"
                            + "C 1 -> A 1 L\n")
    ));

    private Presets() {
    }

    public static List<Preset> all() {
        return ALL;
    }
}
