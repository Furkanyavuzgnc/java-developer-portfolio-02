// 070-LifeFrame.java
// Author: Furkan Yavuz Genç
// Description: The window with the grid, the control buttons, the speed
// slider and the statistics.

package ui;

import life.LifeGrid;
import life.Pattern;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.Random;

public class LifeFrame extends JFrame {

    private static final int ROWS = 60;
    private static final int COLUMNS = 90;
    private static final int MAX_SPEED = 60;
    private static final int START_SPEED = 12;

    private final LifeGrid grid = new LifeGrid(ROWS, COLUMNS);
    private final GridPanel gridPanel = new GridPanel(grid, this::refresh);
    private final JLabel statusLabel = new JLabel();
    private final JButton playButton = new JButton("Start");

    // A Swing timer runs on the event thread, so it can safely change the window.
    private final Timer timer = new Timer(1000 / START_SPEED, _ -> step());

    public LifeFrame() {

        super("070 - Game of Life");

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        add(gridPanel, BorderLayout.CENTER);
        add(createControls(), BorderLayout.SOUTH);

        grid.load(Pattern.GLIDER_GUN);
        refresh();

        setResizable(false);
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel createControls() {

        JButton stepButton = new JButton("Step");
        JButton randomButton = new JButton("Random");
        JButton clearButton = new JButton("Clear");
        JComboBox<Pattern> patterns = new JComboBox<>(Pattern.values());
        JSlider speed = new JSlider(1, MAX_SPEED, START_SPEED);

        patterns.setSelectedItem(Pattern.GLIDER_GUN);

        playButton.addActionListener(_ -> setRunning(!timer.isRunning()));
        stepButton.addActionListener(_ -> {
            setRunning(false);
            step();
        });
        randomButton.addActionListener(_ -> {
            grid.randomize(new Random());
            refresh();
        });
        clearButton.addActionListener(_ -> {
            setRunning(false);
            grid.clear();
            refresh();
        });
        patterns.addActionListener(_ -> {
            grid.load((Pattern) patterns.getSelectedItem());
            refresh();
        });
        speed.addChangeListener(_ -> timer.setDelay(1000 / speed.getValue()));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        controls.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        controls.add(playButton);
        controls.add(stepButton);
        controls.add(randomButton);
        controls.add(clearButton);
        controls.add(patterns);
        controls.add(new JLabel("Speed"));
        controls.add(speed);
        controls.add(statusLabel);
        return controls;
    }

    private void setRunning(boolean running) {

        if (running) {
            timer.start();
        } else {
            timer.stop();
        }

        playButton.setText(running ? "Pause" : "Start");
    }

    private void step() {
        grid.step();
        refresh();
    }

    private void refresh() {
        statusLabel.setText("Generation " + grid.generation() + "   Population " + grid.population());
        gridPanel.repaint();
    }
}
