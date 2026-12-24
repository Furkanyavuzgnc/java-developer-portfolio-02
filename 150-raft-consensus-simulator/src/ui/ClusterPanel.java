// 150-ClusterPanel.java
// Author: Furkan Yavuz Genç
// Description: Draws the servers, the messages between them and their logs.

package ui;

import raft.Entry;
import raft.Message;
import raft.Server;
import raft.Simulation;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.IntConsumer;

class ClusterPanel extends JPanel {

    private static final int WIDTH = 900;
    private static final int CIRCLE_HEIGHT = 400;
    private static final int ROW = 40;
    private static final int RADIUS = 34;
    private static final int CELL = 62;

    private static final Color FOLLOWER = new Color(120, 150, 180);
    private static final Color CANDIDATE = new Color(225, 165, 60);
    private static final Color LEADER = new Color(85, 160, 95);
    private static final Color CRASHED = new Color(200, 200, 200);

    // Different terms are easy to distinguish in the log.
    private static final Color[] TERMS = {new Color(190, 215, 240), new Color(245, 215, 170),
            new Color(195, 230, 190), new Color(240, 195, 205), new Color(215, 200, 240), new Color(235, 235, 170)};

    private final Simulation simulation;

    ClusterPanel(Simulation simulation, IntConsumer serverClicked) {
        this.simulation = simulation;
        setPreferredSize(new Dimension(WIDTH, CIRCLE_HEIGHT + simulation.serverCount() * ROW + 40));
        setBackground(Color.WHITE);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                for (int id = 0; id < simulation.serverCount(); id++) {
                    if (event.getPoint().distance(center(id)) <= RADIUS) {
                        serverClicked.accept(id);
                    }
                }
            }
        });
    }

    private Point center(int id) {
        double angle = 2 * Math.PI * id / simulation.serverCount() - Math.PI / 2;
        return new Point((int) (WIDTH / 2.0 + 230 * Math.cos(angle)), (int) (CIRCLE_HEIGHT / 2.0 + 145 * Math.sin(angle)));
    }

    @Override
    protected void paintComponent(Graphics graphics) {

        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        drawConnections(g);
        simulation.deliveries().forEach(delivery -> drawMessage(g, delivery));
        for (int id = 0; id < simulation.serverCount(); id++) {
            drawServer(g, id);
        }
        drawLogs(g);
        drawLegend(g);
    }

    private void drawConnections(Graphics2D g) {
        g.setStroke(new BasicStroke(1));
        g.setColor(new Color(225, 225, 225));
        for (int a = 0; a < simulation.serverCount(); a++) {
            for (int b = a + 1; b < simulation.serverCount(); b++) {
                if (simulation.isConnected(a, b)) {
                    g.drawLine(center(a).x, center(a).y, center(b).x, center(b).y);
                }
            }
        }
    }

    private void drawMessage(Graphics2D g, Simulation.Delivery delivery) {

        Message message = delivery.message();
        double progress = (double) (simulation.now() - delivery.sent()) / (delivery.arrives() - delivery.sent());
        Point from = center(message.from());
        Point to = center(message.to());
        int x = (int) (from.x + (to.x - from.x) * progress);
        int y = (int) (from.y + (to.y - from.y) * progress);

        boolean large = message instanceof Message.Append append && !append.entries().isEmpty();
        int size = large ? 14 : 8;
        g.setColor(switch (message) {
            case Message.VoteRequest _, Message.Vote _ -> CANDIDATE;
            case Message.Append _ -> LEADER;
            case Message.AppendReply _ -> FOLLOWER;
        });
        g.fillOval(x - size / 2, y - size / 2, size, size);
    }

    private static Color color(Server server) {
        return server == null ? CRASHED : switch (server.role()) {
            case FOLLOWER -> FOLLOWER;
            case CANDIDATE -> CANDIDATE;
            case LEADER -> LEADER;
        };
    }

    private void drawServer(Graphics2D g, int id) {
        Server server = simulation.server(id);
        Point center = center(id);
        g.setColor(color(server));
        g.fillOval(center.x - RADIUS, center.y - RADIUS, 2 * RADIUS, 2 * RADIUS);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        drawCentered(g, "S" + (id + 1), center.x, center.y - 2);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        drawCentered(g, server == null ? "crashed" : "term " + server.term(), center.x, center.y + 16);
    }

    private static void drawCentered(Graphics2D g, String text, int x, int y) {
        g.drawString(text, x - g.getFontMetrics().stringWidth(text) / 2, y);
    }

    // The end of all logs. Final entries have a thick border.
    private void drawLogs(Graphics2D g) {

        int longest = 0;
        for (int id = 0; id < simulation.serverCount(); id++) {
            longest = Math.max(longest, simulation.log(id).size());
        }

        int visible = (WIDTH - 60) / CELL;
        int first = Math.max(0, longest - visible);

        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        g.setColor(Color.GRAY);
        for (int i = first; i < Math.min(longest, first + visible); i++) {
            drawCentered(g, String.valueOf(i + 1), 50 + (i - first) * CELL + CELL / 2, CIRCLE_HEIGHT + 12);
        }

        for (int id = 0; id < simulation.serverCount(); id++) {

            Server server = simulation.server(id);
            List<Entry> log = simulation.log(id);
            int y = CIRCLE_HEIGHT + 18 + id * ROW;
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            g.setColor(color(server));
            g.drawString("S" + (id + 1), 14, y + 21);

            for (int i = first; i < log.size(); i++) {
                Entry entry = log.get(i);
                int x = 50 + (i - first) * CELL;
                boolean committed = server != null && i < server.committed();
                g.setColor(TERMS[entry.term() % TERMS.length]);
                g.fillRect(x, y, CELL - 5, ROW - 10);
                g.setColor(committed ? Color.DARK_GRAY : Color.LIGHT_GRAY);
                g.setStroke(new BasicStroke(committed ? 2 : 1));
                g.drawRect(x, y, CELL - 5, ROW - 10);
                g.setColor(Color.BLACK);
                g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
                drawCentered(g, entry.command().isEmpty() ? "start" : entry.command(), x + CELL / 2 - 2, y + 14);
                g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 9));
                drawCentered(g, "term " + entry.term(), x + CELL / 2 - 2, y + 26);
            }
        }
    }

    private static void drawLegend(Graphics2D g) {
        Color[] colors = {LEADER, CANDIDATE, FOLLOWER, CRASHED};
        String[] texts = {"Leader and its messages", "Candidate and votes", "Follower and answers", "Crashed"};
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        for (int i = 0; i < colors.length; i++) {
            g.setColor(colors[i]);
            g.fillOval(14, 14 + i * 20, 12, 12);
            g.setColor(Color.DARK_GRAY);
            g.drawString(texts[i], 32, 25 + i * 20);
        }
    }
}
