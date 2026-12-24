// 089-MazeFrame.java
// Author: Furkan Yavuz Genç
// Description: The window with the selection of the algorithms and a
// comparison of the results.

package ui;

import maze.Maze;
import maze.MazeGenerator;
import maze.MazeSolver;
import maze.Solution;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.util.Random;

public class MazeFrame extends JFrame {

    private static final int COLUMNS = 44;
    private static final int ROWS = 28;

    private final JComboBox<MazeGenerator> generatorBox = new JComboBox<>(MazeGenerator.values());
    private final JComboBox<MazeSolver> solverBox = new JComboBox<>(MazeSolver.values());
    private final JCheckBox severalWays = new JCheckBox("Several ways", true);
    private final JLabel status = new JLabel("Choose a solver and press Solve.", JLabel.CENTER);

    private Maze maze = createMaze();
    private final MazePanel panel = new MazePanel(maze, 20);

    public MazeFrame() {

        super("089 - Maze Generator and Solver");

        JButton newMaze = new JButton("New maze");
        newMaze.addActionListener(_ -> showNewMaze());
        generatorBox.addActionListener(_ -> showNewMaze());
        severalWays.addActionListener(_ -> showNewMaze());

        JButton solve = new JButton("Solve");
        solve.addActionListener(_ -> solve());

        JPanel controls = new JPanel();
        controls.add(generatorBox);
        controls.add(severalWays);
        controls.add(newMaze);
        controls.add(solverBox);
        controls.add(solve);

        add(controls, BorderLayout.NORTH);
        add(panel, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);
    }

    private Maze createMaze() {
        MazeGenerator generator = (MazeGenerator) generatorBox.getSelectedItem();
        return generator.generate(COLUMNS, ROWS, severalWays.isSelected() ? 90 : 0, new Random());
    }

    private void showNewMaze() {
        maze = createMaze();
        panel.setMaze(maze);
        status.setText("Choose a solver and press Solve.");
    }

    private void solve() {

        MazeSolver solver = (MazeSolver) solverBox.getSelectedItem();
        Solution solution = solver.solve(maze);

        status.setText(solver + " is searching...");
        panel.animate(solution, () -> status.setText(solver + ": a path with " + solution.steps()
                + " steps, " + solution.visited().size() + " of " + COLUMNS * ROWS + " cells visited"));
    }
}
