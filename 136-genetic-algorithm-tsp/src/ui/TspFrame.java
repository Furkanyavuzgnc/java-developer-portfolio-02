// 136-TspFrame.java
// Author: Furkan Yavuz Genç
// Description: The window with all buttons.

package ui;

import tsp.City;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class TspFrame extends JFrame {

    private static final int MAX_CITIES = 200;

    private final EvolutionRunner runner = new EvolutionRunner();
    private final Random random = new Random();
    private List<City> cities = new ArrayList<>();

    public TspFrame() {

        super("136 - Traveling Salesman with a Genetic Algorithm");

        MapPanel map = new MapPanel(runner);
        map.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                if (event.getY() < MapPanel.MAP_HEIGHT && cities.size() < MAX_CITIES) {
                    cities.add(new City(event.getX(), event.getY()));
                    runner.setCities(cities);
                }
            }
        });

        JComboBox<Integer> count = new JComboBox<>(new Integer[]{10, 25, 50, 100, 200});
        count.setSelectedItem(50);
        JButton randomCities = new JButton("Random cities");
        randomCities.addActionListener(_ -> createRandom((Integer) count.getSelectedItem()));
        JButton circle = new JButton("Circle");
        circle.addActionListener(_ -> createCircle((Integer) count.getSelectedItem()));
        JButton clear = new JButton("Clear");
        clear.addActionListener(_ -> {
            cities = new ArrayList<>();
            runner.setCities(cities);
        });

        JCheckBox pause = new JCheckBox("Pause");
        pause.addActionListener(_ -> runner.setPaused(pause.isSelected()));

        JSlider mutation = new JSlider(0, 100, 40);
        JLabel mutationText = new JLabel("Mutation 40%");
        mutation.addChangeListener(_ -> {
            mutationText.setText("Mutation " + mutation.getValue() + "%");
            runner.setMutationRate(mutation.getValue() / 100.0);
        });

        JPanel controls = new JPanel();
        controls.add(count);
        controls.add(randomCities);
        controls.add(circle);
        controls.add(clear);
        controls.add(pause);
        controls.add(mutationText);
        controls.add(mutation);

        add(map, BorderLayout.CENTER);
        add(controls, BorderLayout.SOUTH);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);

        createRandom(50);
        runner.start();

        // The evolution is much faster than the display, 30 pictures per
        // second are enough.
        new Timer(33, _ -> map.repaint()).start();
    }

    private void createRandom(int count) {
        cities = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cities.add(new City(30 + random.nextInt(MapPanel.MAP_WIDTH - 60),
                    40 + random.nextInt(MapPanel.MAP_HEIGHT - 70)));
        }
        runner.setCities(cities);
    }

    // Here everybody knows the best solution.
    private void createCircle(int count) {
        cities = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double angle = 2 * Math.PI * i / count;
            cities.add(new City(MapPanel.MAP_WIDTH / 2.0 + 235 * Math.cos(angle),
                    MapPanel.MAP_HEIGHT / 2.0 + 8 + 235 * Math.sin(angle)));
        }
        runner.setCities(cities);
    }
}
