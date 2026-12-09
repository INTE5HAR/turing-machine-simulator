package com.inte5har.tm.ui;

import com.inte5har.tm.ProgramParser;
import com.inte5har.tm.TuringMachine;
import com.inte5har.tm.ui.SimulationSession.Status;

public class SimulationSessionTest {
    private static void assertEquals(Object expected, Object actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + " Expected: " + expected + ", Actual: " + actual);
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static SimulationSession session(Presets.Preset preset, String tape) throws Exception {
        return new SimulationSession(ProgramParser.parse(preset.program), tape, TuringMachine.TapeMode.DOUBLY_INFINITE);
    }

    private static SimulationSession runToEnd(SimulationSession s) {
        int guard = 0;
        while (s.step() != null && guard++ < 100_000) {
        }
        return s;
    }

    private static Presets.Preset preset(int index) {
        return Presets.all().get(index);
    }

    public static void main(String[] args) throws Exception {
        testFlipBits();
        testUnaryIncrement();
        testBinaryIncrement();
        testPalindrome();
        testBusyBeaver();
        testRewind();
        testStuckAndUnknownSymbol();
        testParserErrors();
        testExplainerRenders();
        System.out.println("All session tests passed.");
    }

    private static void testFlipBits() throws Exception {
        SimulationSession s = runToEnd(session(preset(0), "10110"));
        assertEquals(Status.HALTED, s.getStatus(), "flip: should halt");
        assertEquals("01001", s.getMachine().getTapeSnapshot(), "flip: tape");
        assertEquals(6, s.getStepCount(), "flip: steps (5 flips + the final stop rule)");
    }

    private static void testUnaryIncrement() throws Exception {
        SimulationSession s = runToEnd(session(preset(1), "111"));
        assertEquals("1111", s.getMachine().getTapeSnapshot(), "unary: tape");
        assertEquals(Status.HALTED, s.getStatus(), "unary: halted");
    }

    private static void testBinaryIncrement() throws Exception {
        assertEquals("1100", runToEnd(session(preset(2), "1011")).getMachine().getTapeSnapshot(), "binary 1011");
        assertEquals("1000", runToEnd(session(preset(2), "111")).getMachine().getTapeSnapshot(), "binary 111 carries into new digit");
        assertEquals("1", runToEnd(session(preset(2), "0")).getMachine().getTapeSnapshot(), "binary 0");
        assertEquals("10", runToEnd(session(preset(2), "1")).getMachine().getTapeSnapshot(), "binary 1");
    }

    private static void testPalindrome() throws Exception {
        String[] yes = {"", "a", "b", "aa", "abba", "aba", "abbba", "babab"};
        String[] no = {"ab", "ba", "abb", "aab", "abab", "abca".replace('c', 'b') + "a"};
        for (String w : yes) {
            SimulationSession s = runToEnd(session(preset(3), w));
            assertEquals("accept", s.getMachine().getCurrentState(), "palindrome should accept '" + w + "'");
        }
        for (String w : no) {
            SimulationSession s = runToEnd(session(preset(3), w));
            assertEquals("reject", s.getMachine().getCurrentState(), "palindrome should reject '" + w + "'");
        }
    }

    private static void testBusyBeaver() throws Exception {
        SimulationSession s = runToEnd(session(preset(4), ""));
        assertEquals(Status.HALTED, s.getStatus(), "busy beaver halts");
        int ones = 0;
        for (char c : s.getMachine().getTapeSnapshot().toCharArray()) {
            if (c == '1') {
                ones++;
            }
        }
        assertEquals(21, s.getStepCount(), "busy beaver steps");
        assertEquals(5, ones, "busy beaver ones");
    }

    private static void testRewind() throws Exception {
        SimulationSession s = session(preset(0), "10110");
        for (int i = 0; i < 3; i++) {
            s.step();
        }
        String after3 = s.getMachine().getTapeSnapshot();
        s.step();
        s.rewindTo(3);
        assertEquals(3, s.getStepCount(), "rewind: count");
        assertEquals(after3, s.getMachine().getTapeSnapshot(), "rewind: tape restored");
        assertEquals(3, s.getMachine().getHeadPosition(), "rewind: head restored");
        s.reset();
        assertEquals(0, s.getStepCount(), "reset: count");
        assertEquals("10110", s.getMachine().getTapeSnapshot(), "reset: tape");
    }

    private static void testStuckAndUnknownSymbol() throws Exception {
        SimulationSession s = runToEnd(session(preset(0), "10x"));
        assertEquals(Status.STUCK, s.getStatus(), "unknown symbol leaves machine stuck");
        assertTrue(Explainer.render(s).contains("Stuck"), "stuck message shown");
        assertTrue(Explainer.render(s).contains("no rule mentions"), "unknown symbol warning shown");
    }

    private static void testParserErrors() {
        String[] bad = {
            "",
            "q0 1 -> q0 1 R",
            "halt: h\nq0 1 -> q0 1",
            "halt: h\nq0 1 -> q0 1 X",
            "halt: h\nq0 11 -> q0 1 R",
            "halt: h\nq0 1 -> q0 1 R\nq0 1 -> q0 0 R",
            "halt: q0\nq0 1 -> q0 1 R",
        };
        for (String text : bad) {
            try {
                ProgramParser.parse(text);
                throw new AssertionError("Expected a parse error for: " + text);
            } catch (ProgramParser.ParseException expected) {
                assertTrue(expected.getMessage().length() > 10, "error message should be descriptive");
            }
        }
        try {
            ProgramParser.parse("halt: h\nq0 1 -> q0 1 X");
        } catch (ProgramParser.ParseException e) {
            assertEquals(2, e.getLine(), "error reports the offending line");
        }
    }

    private static void testExplainerRenders() throws Exception {
        for (Presets.Preset p : Presets.all()) {
            SimulationSession s = session(p, p.tape);
            String html = Explainer.render(s);
            assertTrue(html.contains("Ready to start"), "intro for " + p.name);
            s.step();
            assertTrue(html.length() > 100 && Explainer.render(s).contains("Last step"), "last step for " + p.name);
        }
    }
}
