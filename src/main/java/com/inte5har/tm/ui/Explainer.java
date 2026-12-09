package com.inte5har.tm.ui;

import com.inte5har.tm.ProgramParser.RuleLine;
import com.inte5har.tm.TuringMachine;
import com.inte5har.tm.TuringMachine.Direction;
import com.inte5har.tm.TuringMachine.RuleView;
import com.inte5har.tm.ui.SimulationSession.Status;
import com.inte5har.tm.ui.SimulationSession.StepRecord;

import java.util.Set;
import java.util.TreeSet;

public final class Explainer {

    public static final int STEP_LIMIT = 10_000;

    private Explainer() {
    }

    public static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public static String symbol(char c, char blank) {
        return c == blank ? "blank" : "'" + esc(String.valueOf(c)) + "'";
    }

    public static String movePhrase(Direction d, boolean past) {
        switch (d) {
            case LEFT:
                return (past ? "moved" : "move") + " one cell to the left";
            case RIGHT:
                return (past ? "moved" : "move") + " one cell to the right";
            default:
                return (past ? "stayed" : "stay") + " on the same cell";
        }
    }

    public static String directionShort(Direction d) {
        switch (d) {
            case LEFT:
                return "← left";
            case RIGHT:
                return "right →";
            default:
                return "stay";
        }
    }

    private static String writeWords(char read, char write, char blank, boolean past) {
        if (read == write) {
            return past ? "left the cell as it was" : "leave the cell as it is";
        }
        if (write == blank) {
            return (past ? "erased" : "erase") + " the " + symbol(read, blank) + " (leaving the cell blank)";
        }
        return (past ? "replaced " : "replace ") + symbol(read, blank) + " with " + symbol(write, blank);
    }

    private static String stateWords(String before, String after, boolean afterIsHalt, boolean past) {
        String switchVerb = past ? "switched" : "switch";
        if (afterIsHalt) {
            return switchVerb + " to <b>" + esc(after) + "</b>, a halt state, so the machine " + (past ? "stopped" : "stops");
        }
        if (before.equals(after)) {
            return (past ? "stayed" : "stay") + " in state <b>" + esc(after) + "</b>";
        }
        return switchVerb + " to state <b>" + esc(after) + "</b>";
    }

    private static String ruleSentence(SimulationSession s, String state, char read, RuleView rule) {
        TuringMachine m = s.getMachine();
        char blank = m.getBlankSymbol();
        return "it will " + writeWords(read, rule.getWriteSymbol(), blank, false)
                + ", " + movePhrase(rule.getDirection(), false)
                + ", and " + stateWords(state, rule.getNextState(), m.getHaltStates().contains(rule.getNextState()), false) + ".";
    }

    public static String display(char c, char blank) {
        return c == blank ? "blank" : String.valueOf(c);
    }

    public static String render(SimulationSession s) {
        TuringMachine m = s.getMachine();
        char blank = m.getBlankSymbol();
        StringBuilder html = new StringBuilder();
        html.append("<html><body>");

        warnAboutUnknownSymbols(s, html);

        Status status = s.getStatus();
        StepRecord last = s.getLastStep();

        if (s.getStepCount() >= STEP_LIMIT && status == Status.READY) {
            html.append(banner("#FEF3C7", "#92400E", "<b>Paused after " + STEP_LIMIT + " steps.</b> "
                    + "This machine may never stop on its own. (Some Turing machines run forever — that is normal.) "
                    + "Press Reset to start again."));
        } else if (status == Status.HALTED) {
            html.append(banner("#DCFCE7", "#166534", "<b>Finished.</b> The machine reached the halt state <b>"
                    + esc(m.getCurrentState()) + "</b> after " + s.getStepCount() + " step"
                    + (s.getStepCount() == 1 ? "" : "s") + " and stopped.<br>"
                    + "The tape now reads: " + tapeTt(m)));
        } else if (status == Status.STUCK) {
            html.append(banner("#FEE2E2", "#991B1B", "<b>Stuck.</b> The machine is in state <b>" + esc(m.getCurrentState())
                    + "</b> and sees " + symbol(m.readSymbol(), blank) + ", but the rulebook has no rule for that. "
                    + "So it cannot go on. To fix it, add a rule for this situation in the <i>Edit program</i> tab.<br>"
                    + "The tape now reads: " + tapeTt(m)));
        }

        if (status == Status.READY && s.getStepCount() < STEP_LIMIT) {
            RuleView rule = s.getPendingRule();
            RuleLine line = s.getProgram().getRules().get(s.getPendingRuleIndex());
            if (s.getStepCount() == 0) {
                html.append("<p><b>Ready to start.</b> Nothing has happened yet. Press <b>Step</b> to run a single rule, "
                        + "or <b>Run</b> to watch the machine work on its own.</p>");
            }
            html.append("<p><b>What happens next</b><br>The machine is in state <b>")
                    .append(esc(m.getCurrentState())).append("</b>. The head is over cell <b>")
                    .append(m.getHeadPosition()).append("</b>, which holds ")
                    .append(symbol(m.readSymbol(), blank)).append(". The rulebook says:</p>");
            html.append("<p>Sees <b>").append(esc(display(m.readSymbol(), blank))).append("</b> \u2192 writes <b>")
                    .append(esc(display(rule.getWriteSymbol(), blank))).append("</b> \u2192 moves <b>")
                    .append(rule.getDirection().name().toLowerCase()).append("</b> \u2192 new state <b>")
                    .append(esc(rule.getNextState())).append("</b></p>");
            html.append("<p>So ").append(ruleSentence(s, m.getCurrentState(), m.readSymbol(), rule))
                    .append("<br>Rule used: <tt>")
                    .append(esc(ruleText(line))).append("</tt></p>");
        }

        if (last != null) {
            html.append("<p><b>Last step (#").append(last.number).append(")</b><br>");
            html.append("In state <b>").append(esc(last.stateBefore)).append("</b> it saw ")
                    .append(symbol(last.symbolRead, blank)).append(" at cell ").append(last.positionBefore).append(". ");
            html.append(capitalise(writeWords(last.symbolRead, last.rule.getWriteSymbol(), blank, true))).append(", ");
            if (last.hitLeftEdge()) {
                html.append("tried to move left but the tape ends there, so the head stayed put, and ");
            } else {
                html.append(movePhrase(last.rule.getDirection(), true)).append(", and ");
            }
            html.append(stateWords(last.stateBefore, last.stateAfter,
                    m.getHaltStates().contains(last.stateAfter), true)).append(".</p>");
        }

        html.append("</body></html>");
        return html.toString();
    }

    private static void warnAboutUnknownSymbols(SimulationSession s, StringBuilder html) {
        Set<Character> known = s.getProgram().getSymbols();
        Set<Character> unknown = new TreeSet<>();
        for (char c : s.getInput().toCharArray()) {
            if (!known.contains(c)) {
                unknown.add(c);
            }
        }
        if (!unknown.isEmpty()) {
            StringBuilder list = new StringBuilder();
            for (char c : unknown) {
                if (list.length() > 0) {
                    list.append(", ");
                }
                list.append("'").append(esc(String.valueOf(c))).append("'");
            }
            html.append(banner("#FEF3C7", "#92400E", "<b>Heads up:</b> the tape contains " + list
                    + ", which no rule mentions. The machine will get stuck if it ever reads it."));
        }
    }

    private static String banner(String bg, String fg, String body) {
        return "<p>" + body + "</p>";
    }

    private static String tapeTt(TuringMachine m) {
        return "<tt><b>" + esc(m.getTapeSnapshot()) + "</b></tt>";
    }

    private static String capitalise(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    public static String ruleText(RuleLine r) {
        return r.state + " " + r.read + " -> " + r.nextState + " " + r.write + " " + dirLetter(r.direction);
    }

    public static char dirLetter(Direction d) {
        return d == Direction.LEFT ? 'L' : d == Direction.RIGHT ? 'R' : 'S';
    }
}
