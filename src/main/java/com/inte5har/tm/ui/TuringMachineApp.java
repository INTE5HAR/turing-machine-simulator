package com.inte5har.tm.ui;

import com.inte5har.tm.ProgramParser;
import com.inte5har.tm.ProgramParser.Program;
import com.inte5har.tm.ProgramParser.RuleLine;
import com.inte5har.tm.TuringMachine;
import com.inte5har.tm.ui.SimulationSession.Status;
import com.inte5har.tm.ui.SimulationSession.StepRecord;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JEditorPane;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.BadLocationException;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Rectangle;

public final class TuringMachineApp extends JFrame {

    private static final int[] DELAYS_MS = {1000, 700, 450, 300, 200, 130, 80, 50, 30, 15};

    private SimulationSession session;

    private final TapePanel tapePanel = new TapePanel();
    private final JEditorPane explanation = htmlPane();
    private final JComboBox<Presets.Preset> presetBox = new JComboBox<>();
    private final JLabel presetDescription = new JLabel();
    private final JTextField tapeField = new JTextField(14);
    private final JButton backButton = new JButton("Back");
    private final JButton stepButton = new JButton("Step");
    private final JButton runButton = new JButton("Run");
    private final JButton resetButton = new JButton("Reset");
    private final JSlider speedSlider = new JSlider(1, 10, 5);
    private final JLabel statusLabel = new JLabel(" ");

    private final DefaultTableModel rulesModel = new DefaultTableModel(
            new Object[]{"", "In state", "and sees", "write", "move", "new state"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable rulesTable = new JTable(rulesModel);

    private final DefaultTableModel historyModel = new DefaultTableModel(
            new Object[]{"#", "State", "Saw", "Wrote", "Moved", "New state"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable historyTable = new JTable(historyModel);

    private final JTextArea programArea = new JTextArea();
    private final JLabel errorLabel = new JLabel(" ");
    private final JCheckBox semiBox = new JCheckBox("Tape has a left end (head can't go left of cell 0)");
    private final JTabbedPane tabs = new JTabbedPane();

    private final Timer runTimer = new Timer(DELAYS_MS[4], e -> onRunTick());
    private boolean loading;

    public TuringMachineApp() {
        super("Turing Machine Simulator");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        buildLayout();
        wireActions();

        loading = true;
        for (Presets.Preset p : Presets.all()) {
            presetBox.addItem(p);
        }
        loading = false;
        loadPreset(Presets.all().get(0));

        setMinimumSize(new Dimension(1020, 660));
        setSize(1280, 780);
        setLocationRelativeTo(null);
    }


    private void buildLayout() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        setContentPane(root);

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        header.add(new JLabel("A Turing machine is a tape, a head that reads one cell at a time, and a rulebook. "
                + "Press Step to watch it work."));
        root.add(header, BorderLayout.NORTH);

        JPanel centre = new JPanel(new BorderLayout());
        centre.add(tapePanel, BorderLayout.NORTH);
        JScrollPane explainScroll = new JScrollPane(explanation);
        explainScroll.setBorder(BorderFactory.createEmptyBorder());
        JPanel explainWrap = new JPanel(new BorderLayout());
        JLabel explainTitle = new JLabel("What is happening");
        explainTitle.setBorder(BorderFactory.createEmptyBorder(10, 14, 0, 14));
        explainWrap.add(explainTitle, BorderLayout.NORTH);
        explainWrap.add(explainScroll, BorderLayout.CENTER);
        centre.add(explainWrap, BorderLayout.CENTER);
        root.add(centre, BorderLayout.CENTER);

        tabs.setPreferredSize(new Dimension(470, 400));
        tabs.addTab("Rulebook", buildRulebookTab());
        tabs.addTab("Edit program", buildEditTab());
        tabs.addTab("History", new JScrollPane(styleTable(historyTable)));
        tabs.addTab("How it works", buildGuideTab());
        root.add(tabs, BorderLayout.EAST);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(buildControls(), BorderLayout.CENTER);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 14, 8, 14));
        bottom.add(statusLabel, BorderLayout.SOUTH);
        root.add(bottom, BorderLayout.SOUTH);
    }

    private JComponent buildControls() {
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        row1.add(new JLabel("Example:"));
        presetBox.setPrototypeDisplayValue(new Presets.Preset("Busy Beaver (3 states, blank tape)", "", "", ""));
        row1.add(presetBox);
        row1.add(Box.createHorizontalStrut(8));
        row1.add(new JLabel("Tape contents:"));
        tapeField.setToolTipText("Type the symbols the tape starts with (e.g. 10110), then press Enter or Reset. Leave empty for a blank tape.");
        row1.add(tapeField);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        for (JButton b : new JButton[]{backButton, stepButton, runButton, resetButton}) {
            row2.add(b);
        }
        backButton.setToolTipText("Undo the last step");
        stepButton.setToolTipText("Run exactly one rule");
        runButton.setToolTipText("Keep stepping automatically");
        resetButton.setToolTipText("Put the tape back to how it started");
        row2.add(Box.createHorizontalStrut(16));
        row2.add(new JLabel("Slow"));
        speedSlider.setPreferredSize(new Dimension(150, 28));
        row2.add(speedSlider);
        row2.add(new JLabel("Fast"));

        presetDescription.setBorder(BorderFactory.createEmptyBorder(0, 14, 2, 14));

        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        row1.setAlignmentX(Component.LEFT_ALIGNMENT);
        row2.setAlignmentX(Component.LEFT_ALIGNMENT);
        presetDescription.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.add(row1);
        box.add(presetDescription);
        box.add(row2);
        return box;
    }

    private JComponent buildRulebookTab() {
        JPanel p = new JPanel(new BorderLayout());
        JLabel hint = new JLabel("<html>The rulebook is everything the machine knows. Each step it finds the row matching its "
                + "state and the symbol under the head. The selected row is the rule it will use next.</html>");
        hint.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        p.add(hint, BorderLayout.NORTH);
        styleTable(rulesTable);
        int[] widths = {26, 70, 80, 70, 90, 130};
        for (int i = 0; i < widths.length; i++) {
            rulesTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        rulesTable.getColumnModel().getColumn(0).setMaxWidth(26);
        rulesTable.getColumnModel().getColumn(0).setMinWidth(26);
        p.add(new JScrollPane(rulesTable), BorderLayout.CENTER);
        return p;
    }

    private JComponent buildEditTab() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JLabel hint = new JLabel("<html>Write your own machine. One rule per line:<br><tt>state symbol -&gt; newState newSymbol L/R/S</tt><br>"
                + "Use <tt>halt:</tt> to name the stopping state(s). <tt>_</tt> is the blank. Lines starting with <tt>#</tt> are notes. "
                + "See <i>How it works</i> for details.</html>");
        p.add(hint, BorderLayout.NORTH);
        programArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        programArea.setTabSize(4);
        p.add(new JScrollPane(programArea), BorderLayout.CENTER);

        JPanel south = new JPanel();
        south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        semiBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton apply = new JButton("Apply program");
        apply.setAlignmentX(Component.LEFT_ALIGNMENT);
        apply.addActionListener(e -> applyProgram());
        south.add(semiBox);
        south.add(Box.createVerticalStrut(4));
        south.add(apply);
        south.add(Box.createVerticalStrut(4));
        south.add(errorLabel);
        p.add(south, BorderLayout.SOUTH);
        return p;
    }

    private JComponent buildGuideTab() {
        JEditorPane guide = htmlPane();
        guide.setText("<html><body>"
                + "<h3>What is a Turing machine?</h3>"
                + "<p>It is the simplest possible model of a computer, invented by Alan Turing in 1936. "
                + "Despite being so simple, anything a modern computer can calculate, a Turing machine can too (just very slowly).</p>"
                + "<h3>The four parts</h3>"
                + "<ul>"
                + "<li><b>Tape</b> – an endless row of cells, each holding one symbol or left blank. It is the machine's memory.</li>"
                + "<li><b>Head</b> – the orange arrow. It can only see the single cell it is over.</li>"
                + "<li><b>State</b> – the coloured pill. A short label for 'what mode am I in?', like <tt>seek</tt> or <tt>carry</tt>.</li>"
                + "<li><b>Rulebook</b> – a list of rules. No thinking is involved; the machine just follows it.</li>"
                + "</ul>"
                + "<h3>What one step does</h3>"
                + "<ol>"
                + "<li>Look at its <b>state</b> and the <b>symbol</b> under the head.</li>"
                + "<li>Find the matching rule in the rulebook.</li>"
                + "<li><b>Write</b> a symbol into that cell (possibly the same one).</li>"
                + "<li><b>Move</b> the head one cell left or right (or stay).</li>"
                + "<li>Switch to the rule's <b>new state</b>.</li>"
                + "</ol>"
                + "<h3>When does it stop?</h3>"
                + "<ul>"
                + "<li><b>Halted</b> (green) – it entered a halt state. That is a successful finish.</li>"
                + "<li><b>Stuck</b> (red) – no rule matches. Usually a missing rule or a symbol on the tape the rules don't know.</li>"
                + "<li>It may also run forever – this window pauses it after " + Explainer.STEP_LIMIT + " steps.</li>"
                + "</ul>"
                + "<h3>Writing your own program</h3>"
                + "<p><tt>start: q0</tt> – where it begins (defaults to the first rule's state)<br>"
                + "<tt>halt: done</tt> – stopping state(s), separated by spaces<br>"
                + "<tt>blank: _</tt> – the symbol for an empty cell (default <tt>_</tt>)<br>"
                + "<tt>q0 1 -&gt; q0 0 R</tt> – in state <tt>q0</tt> seeing <tt>1</tt>: write <tt>0</tt>, move right, stay in <tt>q0</tt>.<br>"
                + "Directions: <tt>L</tt> left, <tt>R</tt> right, <tt>S</tt> stay. Every symbol is one character; <tt>#</tt> starts a comment.</p>"
                + "<h3>About this window</h3>"
                + "<p>Everything shown here is computed by the real <tt>TuringMachine</tt> class in this project – "
                + "the window only reads what the engine does and describes it in words.</p>"
                + "</body></html>");
        guide.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(guide);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        return scroll;
    }

    private static JEditorPane htmlPane() {
        JEditorPane pane = new JEditorPane();
        pane.setContentType("text/html");
        pane.setEditable(false);
        return pane;
    }

    private JTable styleTable(JTable table) {
        table.getTableHeader().setReorderingAllowed(false);
        table.setFillsViewportHeight(true);
        table.setRowSelectionAllowed(true);
        table.setFocusable(false);
        return table;
    }


    private void wireActions() {
        presetBox.addActionListener(e -> {
            if (!loading && presetBox.getSelectedItem() != null) {
                loadPreset((Presets.Preset) presetBox.getSelectedItem());
            }
        });
        tapeField.addActionListener(e -> resetTape());
        resetButton.addActionListener(e -> resetTape());
        stepButton.addActionListener(e -> {
            pause();
            doStep();
        });
        backButton.addActionListener(e -> {
            pause();
            session.rewindTo(Math.max(0, session.getStepCount() - 1));
            rebuildHistory();
            refresh(null);
        });
        runButton.addActionListener(e -> {
            if (runTimer.isRunning()) {
                pause();
            } else {
                startRun();
            }
        });
        speedSlider.addChangeListener(e -> runTimer.setDelay(DELAYS_MS[speedSlider.getValue() - 1]));
    }

    private void loadPreset(Presets.Preset p) {
        pause();
        programArea.setText(p.program);
        programArea.setCaretPosition(0);
        tapeField.setText(p.tape);
        presetDescription.setText("<html>" + Explainer.esc(p.description) + "</html>");
        applyProgram();
    }

    private void applyProgram() {
        pause();
        Program program;
        try {
            program = ProgramParser.parse(programArea.getText());
        } catch (ProgramParser.ParseException ex) {
            errorLabel.setText("<html>" + Explainer.esc(ex.getMessage()) + "</html>");
            tabs.setSelectedIndex(1);
            highlightLine(ex.getLine());
            return;
        }
        errorLabel.setText(" ");
        TuringMachine.TapeMode mode = semiBox.isSelected()
                ? TuringMachine.TapeMode.SEMI_INFINITE : TuringMachine.TapeMode.DOUBLY_INFINITE;
        session = new SimulationSession(program, cleanInput(), mode);

        rulesModel.setRowCount(0);
        for (RuleLine r : program.getRules()) {
            char blank = program.getBlank();
            rulesModel.addRow(new Object[]{
                    "",
                    r.state,
                    Explainer.display(r.read, blank),
                    Explainer.display(r.write, blank),
                    Explainer.directionShort(r.direction),
                    r.nextState + (program.getHaltStates().contains(r.nextState) ? "  (halt)" : "")});
        }
        tapePanel.setSession(session);
        rebuildHistory();
        refresh(null);
    }

    private void resetTape() {
        pause();
        if (session == null) {
            return;
        }
        TuringMachine.TapeMode mode = session.getMode();
        session = new SimulationSession(session.getProgram(), cleanInput(), mode);
        tapePanel.setSession(session);
        rebuildHistory();
        refresh(null);
    }

    private String cleanInput() {
        return tapeField.getText().replaceAll("\\s+", "");
    }

    private void doStep() {
        StepRecord record = session.step();
        if (record == null) {
            pause();
            refresh(null);
            return;
        }
        addHistoryRow(record);
        refresh(record.positionBefore);
    }

    private void startRun() {
        if (session.getStatus() != Status.READY || session.getStepCount() >= Explainer.STEP_LIMIT) {
            resetTape();
        }
        if (session.getStatus() != Status.READY) {
            return;
        }
        runTimer.setDelay(DELAYS_MS[speedSlider.getValue() - 1]);
        runTimer.start();
        updateButtons();
    }

    private void onRunTick() {
        if (session.getStatus() != Status.READY || session.getStepCount() >= Explainer.STEP_LIMIT) {
            pause();
            refresh(null);
            return;
        }
        doStep();
    }

    private void pause() {
        if (runTimer.isRunning()) {
            runTimer.stop();
        }
        updateButtons();
    }

    private void highlightLine(int line) {
        if (line <= 0) {
            return;
        }
        try {
            int start = programArea.getLineStartOffset(line - 1);
            int end = programArea.getLineEndOffset(line - 1);
            programArea.requestFocusInWindow();
            programArea.select(start, end);
        } catch (BadLocationException ignored) {
        }
    }


    private void rebuildHistory() {
        historyModel.setRowCount(0);
        for (StepRecord r : session.getHistory()) {
            addHistoryRow(r);
        }
    }

    private void addHistoryRow(StepRecord r) {
        char blank = session.getMachine().getBlankSymbol();
        historyModel.addRow(new Object[]{
                r.number,
                r.stateBefore,
                Explainer.display(r.symbolRead, blank),
                Explainer.display(r.rule.getWriteSymbol(), blank),
                Explainer.directionShort(r.rule.getDirection()),
                r.stateAfter});
        int last = historyModel.getRowCount() - 1;
        historyTable.scrollRectToVisible(historyTable.getCellRect(last, 0, true));
    }

    private void refresh(Integer writtenPosition) {
        tapePanel.repaint();
        explanation.setText(Explainer.render(session));
        explanation.setCaretPosition(0);

        int pending = session.getPendingRuleIndex();
        if (pending >= 0) {
            Rectangle r = rulesTable.getCellRect(pending, 0, true);
            rulesTable.scrollRectToVisible(r);
        }
        if (pending >= 0) {
            rulesTable.setRowSelectionInterval(pending, pending);
        } else {
            rulesTable.clearSelection();
        }

        TuringMachine m = session.getMachine();
        String status = session.getStatus() == Status.READY ? "ready"
                : session.getStatus() == Status.HALTED ? "halted" : "stuck";
        statusLabel.setText("Step " + session.getStepCount() + "   ·   state " + m.getCurrentState()
                + "   ·   head at cell " + m.getHeadPosition() + "   ·   " + status);
        updateButtons();
    }

    private void updateButtons() {
        if (session == null) {
            return;
        }
        boolean canStep = session.getStatus() == Status.READY && session.getStepCount() < Explainer.STEP_LIMIT;
        boolean running = runTimer.isRunning();
        stepButton.setEnabled(canStep && !running);
        backButton.setEnabled(session.getStepCount() > 0 && !running);
        runButton.setText(running ? "Pause" : "Run");
    }


    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            new TuringMachineApp().setVisible(true);
        });
    }
}
