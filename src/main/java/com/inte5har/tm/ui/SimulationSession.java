package com.inte5har.tm.ui;

import com.inte5har.tm.ProgramParser.Program;
import com.inte5har.tm.ProgramParser.RuleLine;
import com.inte5har.tm.TuringMachine;
import com.inte5har.tm.TuringMachine.RuleView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class SimulationSession {

    public enum Status {
        READY,
        HALTED,
        STUCK
    }

    public static final class StepRecord {
        public final int number;
        public final String stateBefore;
        public final char symbolRead;
        public final int positionBefore;
        public final RuleView rule;
        public final String stateAfter;
        public final int positionAfter;

        StepRecord(int number, String stateBefore, char symbolRead, int positionBefore,
                   RuleView rule, String stateAfter, int positionAfter) {
            this.number = number;
            this.stateBefore = stateBefore;
            this.symbolRead = symbolRead;
            this.positionBefore = positionBefore;
            this.rule = rule;
            this.stateAfter = stateAfter;
            this.positionAfter = positionAfter;
        }

        public boolean tapeChanged() {
            return rule.getWriteSymbol() != symbolRead;
        }

        public boolean hitLeftEdge() {
            return rule.getDirection() == TuringMachine.Direction.LEFT && positionAfter == positionBefore;
        }
    }

    private final Program program;
    private final String input;
    private final TuringMachine.TapeMode mode;
    private final TuringMachine machine;
    private final List<StepRecord> history = new ArrayList<>();

    public SimulationSession(Program program, String input, TuringMachine.TapeMode mode) {
        this.program = program;
        this.input = input;
        this.mode = mode;
        this.machine = program.build(mode);
        this.machine.loadTape(input);
    }

    public Program getProgram() {
        return program;
    }

    public String getInput() {
        return input;
    }

    public TuringMachine.TapeMode getMode() {
        return mode;
    }

    public TuringMachine getMachine() {
        return machine;
    }

    public int getStepCount() {
        return history.size();
    }

    public List<StepRecord> getHistory() {
        return Collections.unmodifiableList(history);
    }

    public StepRecord getLastStep() {
        return history.isEmpty() ? null : history.get(history.size() - 1);
    }

    public RuleView getPendingRule() {
        if (machine.isHalted()) {
            return null;
        }
        return machine.getRule(machine.getCurrentState(), machine.readSymbol());
    }

    public int getPendingRuleIndex() {
        if (getPendingRule() == null) {
            return -1;
        }
        List<RuleLine> rules = program.getRules();
        for (int i = 0; i < rules.size(); i++) {
            RuleLine r = rules.get(i);
            if (r.state.equals(machine.getCurrentState()) && r.read == machine.readSymbol()) {
                return i;
            }
        }
        return -1;
    }

    public Status getStatus() {
        if (machine.isHalted()) {
            return Status.HALTED;
        }
        return getPendingRule() == null ? Status.STUCK : Status.READY;
    }

    public StepRecord step() {
        if (getStatus() != Status.READY) {
            return null;
        }
        String stateBefore = machine.getCurrentState();
        char read = machine.readSymbol();
        int posBefore = machine.getHeadPosition();
        RuleView rule = machine.getRule(stateBefore, read);
        machine.step();
        StepRecord record = new StepRecord(history.size() + 1, stateBefore, read, posBefore, rule,
                machine.getCurrentState(), machine.getHeadPosition());
        history.add(record);
        return record;
    }

    public void rewindTo(int steps) {
        machine.loadTape(input);
        history.clear();
        for (int i = 0; i < steps; i++) {
            if (step() == null) {
                break;
            }
        }
    }

    public void reset() {
        rewindTo(0);
    }
}
