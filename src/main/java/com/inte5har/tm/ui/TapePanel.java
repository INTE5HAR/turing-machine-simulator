package com.inte5har.tm.ui;

import com.inte5har.tm.TuringMachine;

import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Polygon;

final class TapePanel extends JPanel {

    private static final int CELL = 50;

    private SimulationSession session;

    TapePanel() {
        setPreferredSize(new Dimension(600, 160));
    }

    void setSession(SimulationSession session) {
        this.session = session;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (session == null) {
            return;
        }
        TuringMachine m = session.getMachine();
        boolean semi = m.getTapeMode() == TuringMachine.TapeMode.SEMI_INFINITE;
        int head = m.getHeadPosition();
        int w = getWidth();
        int top = 60;
        FontMetrics fm = g.getFontMetrics();

        g.drawString("State: " + m.getCurrentState() + "   |   Steps: " + session.getStepCount(), 10, 18);

        int half = w / (2 * CELL) + 2;
        for (int p = head - half; p <= head + half; p++) {
            if (semi && p < 0) {
                continue;
            }
            int x = w / 2 - CELL / 2 + (p - head) * CELL;
            char symbol = m.readSymbolAt(p);
            boolean blank = symbol == m.getBlankSymbol();
            g.drawRect(x, top, CELL, CELL);
            if (!blank) {
                String s = String.valueOf(symbol);
                g.drawString(s, x + (CELL - fm.stringWidth(s)) / 2, top + CELL / 2 + fm.getAscent() / 2 - 2);
            }
            String index = String.valueOf(p);
            g.drawString(index, x + (CELL - fm.stringWidth(index)) / 2, top + CELL + 16);
        }

        int cx = w / 2;
        g.fillPolygon(new Polygon(new int[]{cx - 8, cx + 8, cx}, new int[]{top - 18, top - 18, top - 4}, 3));
        String label = "head";
        g.drawString(label, cx - fm.stringWidth(label) / 2, top - 24);
    }
}
