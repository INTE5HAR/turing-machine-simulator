package com.inte5har.tm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class ProgramParser {

    public static final class ParseException extends Exception {
        private final int line;

        public ParseException(int line, String message) {
            super(line > 0 ? "Line " + line + ": " + message : message);
            this.line = line;
        }

        public int getLine() {
            return line;
        }
    }

    public static final class RuleLine {
        public final String state;
        public final char read;
        public final String nextState;
        public final char write;
        public final TuringMachine.Direction direction;
        public final int sourceLine;

        RuleLine(String state, char read, String nextState, char write,
                 TuringMachine.Direction direction, int sourceLine) {
            this.state = state;
            this.read = read;
            this.nextState = nextState;
            this.write = write;
            this.direction = direction;
            this.sourceLine = sourceLine;
        }
    }

    public static final class Program {
        private final String initialState;
        private final char blank;
        private final List<String> haltStates;
        private final List<RuleLine> rules;

        Program(String initialState, char blank, List<String> haltStates, List<RuleLine> rules) {
            this.initialState = initialState;
            this.blank = blank;
            this.haltStates = Collections.unmodifiableList(haltStates);
            this.rules = Collections.unmodifiableList(rules);
        }

        public String getInitialState() {
            return initialState;
        }

        public char getBlank() {
            return blank;
        }

        public List<String> getHaltStates() {
            return haltStates;
        }

        public List<RuleLine> getRules() {
            return rules;
        }

        public Set<Character> getSymbols() {
            Set<Character> symbols = new LinkedHashSet<>();
            symbols.add(blank);
            for (RuleLine rule : rules) {
                symbols.add(rule.read);
                symbols.add(rule.write);
            }
            return symbols;
        }

        public TuringMachine build(TuringMachine.TapeMode mode) {
            TuringMachine machine = new TuringMachine(initialState, blank);
            for (String halt : haltStates) {
                machine.addHaltState(halt);
            }
            for (RuleLine r : rules) {
                machine.addTransition(r.state, r.read, r.nextState, r.write, r.direction);
            }
            machine.setTapeMode(mode);
            return machine;
        }
    }

    private ProgramParser() {
    }

    public static Program parse(String text) throws ParseException {
        String start = null;
        Character blank = null;
        List<String> halts = new ArrayList<>();
        List<RuleLine> rules = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        String[] lines = text.split("\\r?\\n", -1);
        for (int i = 0; i < lines.length; i++) {
            int lineNo = i + 1;
            String line = lines[i];
            int hash = line.indexOf('#');
            if (hash >= 0) {
                line = line.substring(0, hash);
            }
            line = line.trim();
            if (line.isEmpty()) {
                continue;
            }

            String lower = line.toLowerCase();
            if (lower.startsWith("start:")) {
                String[] t = tokens(line.substring(6));
                if (t.length != 1) {
                    throw new ParseException(lineNo, "'start:' needs exactly one state name, e.g.  start: q0");
                }
                start = t[0];
            } else if (lower.startsWith("blank:")) {
                String[] t = tokens(line.substring(6));
                if (t.length != 1 || t[0].length() != 1) {
                    throw new ParseException(lineNo, "'blank:' needs a single character, e.g.  blank: _");
                }
                blank = t[0].charAt(0);
            } else if (lower.startsWith("halt:")) {
                String[] t = tokens(line.substring(5));
                if (t.length == 0) {
                    throw new ParseException(lineNo, "'halt:' needs at least one state name, e.g.  halt: halt");
                }
                for (String h : t) {
                    if (!halts.contains(h)) {
                        halts.add(h);
                    }
                }
            } else {
                String[] t = tokens(line);
                if (t.length != 6 || !t[2].equals("->")) {
                    throw new ParseException(lineNo,
                            "a rule looks like:  state symbol -> newState newSymbol L/R/S   (e.g.  q0 1 -> q0 1 R)");
                }
                if (t[1].length() != 1) {
                    throw new ParseException(lineNo, "the symbol to read must be one character, but got '" + t[1] + "'");
                }
                if (t[4].length() != 1) {
                    throw new ParseException(lineNo, "the symbol to write must be one character, but got '" + t[4] + "'");
                }
                TuringMachine.Direction dir = direction(t[5]);
                if (dir == null) {
                    throw new ParseException(lineNo, "direction must be L (left), R (right) or S (stay), but got '" + t[5] + "'");
                }
                String key = t[0] + "\u0000" + t[1];
                if (!seen.add(key)) {
                    throw new ParseException(lineNo,
                            "there is already a rule for state '" + t[0] + "' reading '" + t[1] + "'");
                }
                rules.add(new RuleLine(t[0], t[1].charAt(0), t[3], t[4].charAt(0), dir, lineNo));
            }
        }

        if (rules.isEmpty()) {
            throw new ParseException(0, "the program has no rules yet.");
        }
        if (halts.isEmpty()) {
            throw new ParseException(0, "no halt state. Add a line such as  halt: halt  so the machine knows when to stop.");
        }
        if (start == null) {
            start = rules.get(0).state;
        }
        if (halts.contains(start)) {
            throw new ParseException(0, "the start state '" + start + "' is also a halt state, so the machine would stop immediately.");
        }
        return new Program(start, blank == null ? '_' : blank, halts, rules);
    }

    private static String[] tokens(String s) {
        s = s.trim();
        return s.isEmpty() ? new String[0] : s.split("\\s+");
    }

    private static TuringMachine.Direction direction(String s) {
        switch (s.toUpperCase()) {
            case "L":
            case "LEFT":
                return TuringMachine.Direction.LEFT;
            case "R":
            case "RIGHT":
                return TuringMachine.Direction.RIGHT;
            case "S":
            case "N":
            case "STAY":
                return TuringMachine.Direction.STAY;
            default:
                return null;
        }
    }
}
