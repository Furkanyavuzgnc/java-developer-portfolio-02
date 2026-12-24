// 103-AvlFrame.java
// Author: Furkan Yavuz Genç
// Description: The window with buttons and an automatic playback of the
// steps.

package ui;

import avl.AvlTree;
import avl.AvlTree.Step;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Font;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public class AvlFrame extends JFrame {

    // More levels would not fit into the window.
    private static final int MAX_NODES = 31;

    private final AvlTree tree = new AvlTree();
    private final TreePanel panel = new TreePanel();
    private final JTextField input = new JTextField(6);
    private final JLabel message = new JLabel("Enter a number from 0 to 999.", JLabel.CENTER);
    private final JLabel info = new JLabel();

    private final Deque<Step> waiting = new ArrayDeque<>();
    private final Timer player = new Timer(1100, _ -> showNextStep());
    private final Random random = new Random();

    public AvlFrame() {

        super("103 - AVL Tree Visualizer");

        JButton insert = new JButton("Insert");
        insert.addActionListener(_ -> change(true));
        input.addActionListener(_ -> change(true));

        JButton remove = new JButton("Remove");
        remove.addActionListener(_ -> change(false));

        JButton randomKey = new JButton("Insert random");
        randomKey.addActionListener(_ -> insertRandom());

        JButton example = new JButton("Example: 1 to 10");
        example.addActionListener(_ -> showExample());

        JButton clear = new JButton("Clear");
        clear.addActionListener(_ -> {
            waiting.clear();
            tree.clear();
            play(List.of(new Step(null, 0, "The tree is empty.")));
        });

        JPanel controls = new JPanel();
        controls.add(input);
        controls.add(insert);
        controls.add(remove);
        controls.add(randomKey);
        controls.add(example);
        controls.add(clear);
        controls.add(info);

        message.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));

        add(controls, BorderLayout.NORTH);
        add(panel, BorderLayout.CENTER);
        add(message, BorderLayout.SOUTH);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        updateInfo();
        pack();
        setLocationRelativeTo(null);
    }

    private void change(boolean insert) {

        String text = input.getText().trim();
        input.setText("");

        if (!text.matches("\\d{1,3}")) {
            message.setText("Please enter a number from 0 to 999.");
            return;
        }

        int key = Integer.parseInt(text);

        if (insert && tree.size() >= MAX_NODES && !tree.contains(key)) {
            message.setText("The window has only space for " + MAX_NODES + " nodes.");
            return;
        }

        play(insert ? tree.insert(key) : tree.remove(key));
    }

    private void insertRandom() {

        if (tree.size() >= MAX_NODES) {
            message.setText("The window has only space for " + MAX_NODES + " nodes.");
            return;
        }

        int key;

        do {
            key = random.nextInt(100);
        } while (tree.contains(key));

        play(tree.insert(key));
    }

    // Sorted input is the worst case for a normal search tree. It would become
    // a list with ten levels, the AVL tree needs only four.
    private void showExample() {

        waiting.clear();
        tree.clear();

        for (int key = 1; key <= 10; key++) {
            play(tree.insert(key));
        }
    }

    // The tree itself is already changed. Only the pictures are shown slowly.
    private void play(List<Step> steps) {

        waiting.addAll(steps);
        updateInfo();

        if (!player.isRunning()) {
            showNextStep();
            player.start();
        }
    }

    private void showNextStep() {

        Step step = waiting.poll();

        if (step == null) {
            player.stop();
            return;
        }

        message.setText(step.description());
        panel.show(step.root(), step.highlighted());
    }

    private void updateInfo() {
        info.setText("  Nodes: " + tree.size() + "  Height: " + AvlTree.heightOf(tree.root()));
    }
}
