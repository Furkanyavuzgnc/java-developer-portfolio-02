// 150-RaftFrame.java
// Author: Furkan Yavuz Genç
// Description: The window with buttons for causing trouble.

package ui;

import raft.Server;
import raft.Simulation;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class RaftFrame extends JFrame {

    private static final int SERVERS = 5;
    private static final int FRAME_MILLIS = 20;

    private final Simulation simulation = new Simulation(SERVERS, System.nanoTime());
    private final ClusterPanel panel = new ClusterPanel(simulation, this::toggle);
    private final JSlider speed = new JSlider(1, 100, 8);
    private final JSlider loss = new JSlider(0, 80, 0);
    private final JCheckBox pause = new JCheckBox("Pause");
    private final JLabel status = new JLabel(" ");
    private double time;
    private int commands;

    public RaftFrame() {

        super("150 - Raft Consensus");

        JPanel buttons = new JPanel();
        buttons.add(button("Send command", this::sendCommand));
        buttons.add(button("Isolate leader", this::isolateLeader));
        buttons.add(button("Split network", this::splitNetwork));
        buttons.add(button("Heal network", simulation::heal));
        buttons.add(pause);
        buttons.add(new JLabel("Speed"));
        buttons.add(speed);
        buttons.add(new JLabel("Lost messages"));
        buttons.add(loss);
        speed.setPreferredSize(new Dimension(95, 24));
        loss.setPreferredSize(new Dimension(95, 24));
        loss.addChangeListener(_ -> simulation.setLossRate(loss.getValue() / 100.0));

        add(buttons, BorderLayout.NORTH);
        add(panel, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);

        // The simulation runs in the thread of Swing. It needs only a few
        // microseconds per event.
        new Timer(FRAME_MILLIS, _ -> nextFrame()).start();
    }

    private static JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(_ -> action.run());
        return button;
    }

    // Speed 100 means real time.
    private void nextFrame() {
        if (!pause.isSelected()) {
            time += FRAME_MILLIS * speed.getValue() / 100.0;
            simulation.runUntil((long) time);
        }
        status.setText(String.format(Locale.ROOT, "  Time: %.1f s     Final entries: %d     Elections won: %d     "
                + "Click a server to crash or restart it.", simulation.now() / 1000.0,
                simulation.finalEntries().size(), simulation.elections()));
        panel.repaint();
    }

    private void toggle(int id) {
        if (simulation.server(id) == null) {
            simulation.restart(id);
        } else {
            simulation.crash(id);
        }
    }

    private void sendCommand() {
        String command = (char) ('a' + commands % 4) + "=" + (commands + 1);
        if (simulation.submit(command)) {
            commands++;
        }
    }

    private void isolateLeader() {
        List<Server> leaders = simulation.leaders();
        if (!leaders.isEmpty()) {
            simulation.split(List.of(leaders.getLast().id()));
        }
    }

    private void splitNetwork() {
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < SERVERS; i++) {
            ids.add(i);
        }
        Collections.shuffle(ids);
        simulation.split(ids.subList(0, SERVERS / 2));
    }
}
