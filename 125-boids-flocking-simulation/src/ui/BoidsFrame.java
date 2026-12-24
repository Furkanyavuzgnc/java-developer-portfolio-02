// 125-BoidsFrame.java
// Author: Furkan Yavuz Genç
// Description: The window with the sliders.

package ui;

import flock.Flock;
import flock.Settings;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.Random;
import java.util.function.IntConsumer;

public class BoidsFrame extends JFrame {

    public BoidsFrame() {

        super("125 - Boids Flocking Simulation");

        Settings settings = new Settings();
        Flock flock = new Flock(1000, 640, settings, new Random());
        flock.setCount(800);
        FlockPanel panel = new FlockPanel(flock);

        JPanel controls = new JPanel(new GridLayout(2, 6, 12, 0));
        controls.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));

        JCheckBox running = new JCheckBox("Running", true);
        running.addActionListener(_ -> panel.setRunning(running.isSelected()));

        String[] names = {"Separation", "Alignment", "Cohesion", "View radius", "Birds"};
        for (String name : names) {
            controls.add(new JLabel(name, JLabel.CENTER));
        }
        controls.add(new JLabel("Hold the mouse to scare them", JLabel.CENTER));

        controls.add(slider(0, 300, 100, value -> settings.setSeparation(value / 100.0)));
        controls.add(slider(0, 300, 100, value -> settings.setAlignment(value / 100.0)));
        controls.add(slider(0, 300, 100, value -> settings.setCohesion(value / 100.0)));
        controls.add(slider(15, 120, 45, settings::setViewRadius));
        controls.add(slider(10, 5000, 800, flock::setCount));
        controls.add(running);

        add(panel, BorderLayout.CENTER);
        add(controls, BorderLayout.SOUTH);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack();
        setLocationRelativeTo(null);
        panel.setRunning(true);
    }

    private static JSlider slider(int min, int max, int value, IntConsumer action) {
        JSlider slider = new JSlider(min, max, value);
        slider.addChangeListener(_ -> action.accept(slider.getValue()));
        return slider;
    }
}
