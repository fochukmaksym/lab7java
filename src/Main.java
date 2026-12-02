import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

class Lab7 extends JFrame {

    // Завдання 1, варіант 6
    private static final double V = 3.0;
    private static final double R = 40.0;
    private static final int N = 2;

    // Завдання 2
    private final List<SimObject> objects = new ArrayList<>();
    private final Object lock = new Object();
    private final SimulationPanel panel = new SimulationPanel();

    static class SimObject {
        String type;
        double x, y;
        double angle;

        SimObject(String type, double x, double y, double angle) {
            this.type = type;
            this.x = x;
            this.y = y;
            this.angle = angle;
        }
    }

    static abstract class BaseAI extends Thread {
        protected final List<SimObject> sharedObjects;
        protected final Object lock;
        protected final JPanel panel;
        protected final double speed;
        protected volatile boolean running = true;

        BaseAI(String name, List<SimObject> sharedObjects, Object lock, JPanel panel, double speed) {
            super(name);
            this.sharedObjects = sharedObjects;
            this.lock = lock;
            this.panel = panel;
            this.speed = speed;
        }

        protected abstract void moveStep();

        @Override
        public void run() {
            while (running) {
                synchronized (lock) {
                    moveStep();
                }
                panel.repaint();
                try {
                    Thread.sleep(20);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    static class DeveloperAI extends BaseAI {
        private final Random random = new Random();
        private long lastChangeTime = System.currentTimeMillis();

        DeveloperAI(List<SimObject> sharedObjects, Object lock, JPanel panel, double speed) {
            super("DeveloperThread", sharedObjects, lock, panel, speed);
        }

        @Override
        protected void moveStep() {
            long now = System.currentTimeMillis();
            boolean changeDirection = (now - lastChangeTime) >= N * 1000L;
            if (changeDirection) {
                lastChangeTime = now;
            }

            int w = Math.max(panel.getWidth(), 100);
            int h = Math.max(panel.getHeight(), 100);

            for (SimObject obj : sharedObjects) {
                if (!"DEV".equals(obj.type)) continue;

                if (changeDirection) {
                    obj.angle = random.nextDouble() * Math.PI * 2;
                }

                obj.x += Math.cos(obj.angle) * speed;
                obj.y += Math.sin(obj.angle) * speed;

                if (obj.x < 10) {
                    obj.x = 10;
                    obj.angle = random.nextDouble() * Math.PI * 2;
                }
                if (obj.x > w - 20) {
                    obj.x = w - 20;
                    obj.angle = random.nextDouble() * Math.PI * 2;
                }
                if (obj.y < 10) {
                    obj.y = 10;
                    obj.angle = random.nextDouble() * Math.PI * 2;
                }
                if (obj.y > h - 20) {
                    obj.y = h - 20;
                    obj.angle = random.nextDouble() * Math.PI * 2;
                }
            }
        }
    }

    static class ManagerAI extends BaseAI {
        ManagerAI(List<SimObject> sharedObjects, Object lock, JPanel panel, double speed) {
            super("ManagerThread", sharedObjects, lock, panel, speed);
        }

        @Override
        protected void moveStep() {
            double deltaAngle = speed / R;

            for (SimObject obj : sharedObjects) {
                if (!"MGR".equals(obj.type)) continue;

                double centerX = obj.x - R * Math.cos(obj.angle);
                double centerY = obj.y - R * Math.sin(obj.angle);

                obj.angle += deltaAngle;
                obj.x = centerX + R * Math.cos(obj.angle);
                obj.y = centerY + R * Math.sin(obj.angle);
            }
        }
    }

    // Завдання 2: малювання у потоці
    class SimulationPanel extends JPanel {
        SimulationPanel() {
            setBackground(Color.WHITE);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            synchronized (lock) {
                for (SimObject obj : objects) {
                    if ("DEV".equals(obj.type)) {
                        g.setColor(Color.BLUE);
                        g.fillOval((int) obj.x, (int) obj.y, 14, 14);
                        g.drawString("Dev", (int) obj.x, (int) obj.y - 3);
                    } else {
                        g.setColor(Color.RED);
                        g.fillRect((int) obj.x, (int) obj.y, 14, 14);
                        g.drawString("Mgr", (int) obj.x, (int) obj.y - 3);
                    }
                }
            }
        }
    }

    public Lab7() {
        setTitle("ЛР №7");
        setSize(760, 480);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        objects.add(new SimObject("DEV", 150, 150, 0.4));
        objects.add(new SimObject("DEV", 260, 210, 2.1));
        objects.add(new SimObject("MGR", 450, 180, 0.0));
        objects.add(new SimObject("MGR", 540, 260, 1.4));

        add(panel);

        BaseAI devThread = new DeveloperAI(objects, lock, panel, V);
        BaseAI mgrThread = new ManagerAI(objects, lock, panel, V);

        devThread.start();
        mgrThread.start();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Lab7().setVisible(true));
    }
}