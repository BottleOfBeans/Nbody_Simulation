import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;

public class BarnesHuttSimulation extends JPanel implements ActionListener {

    /*
     * Written by Romir Tandon
     */

    /*
     * With reference to https://arborjs.org/docs/barnes-hut and various Youtube videos for inspiration
     */

    private final static int WIDTH = 1000;
    private final static int HEIGHT = 1000;

    private final static int treeSize = 1000;

    private final int SCENE = 3; //0 for a cube, 1 for a big bang, 3 for galaxy-thing

    private final int FPS = 60;
    private final float DELTA_TIME = 1.0f / FPS;

    private Timer timer;

    private ArrayList<Particle> particles;
    private int numParts = 1000000;

    private ArrayList<BufferedImage> frames = new ArrayList<>();

    private Branch Quadtree = new Branch(-WIDTH * treeSize, -HEIGHT * treeSize, WIDTH * 2.0f * treeSize, HEIGHT * 2.0f * treeSize);

    // Camera controls
    private float camX = 0;
    private float camY = 0;
    private float zoom = 1.0f;
    private boolean showTree = false;
    private boolean paused = true;

    public BarnesHuttSimulation() {
        
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        requestFocusInWindow();
        
        
        particles = new ArrayList<>();


        if(SCENE == 0){
            for (int i = 0; i < numParts; i++) {
                particles.add(new Particle(
                    (float) (Math.random() * WIDTH/8.0 * treeSize - WIDTH/16 * treeSize),
                    (float) (Math.random() * HEIGHT/8.0 * treeSize - HEIGHT/16 * treeSize),
                    (float) (Math.random() * 100 - 50),
                    (float) (Math.random() * 100 - 50)
                ));
            }
        }

        if(SCENE == 1){
            for (int i = 0; i < numParts; i++) {
                double angle = Math.random() * 2 * Math.PI;
                double radius = Math.sqrt(Math.random()) * 10000; 
                float x = (float) (Math.cos(angle) * radius);
                float y = (float) (Math.sin(angle) * radius);
            
                // Circular velocity approximation
                float velocityMagnitude = (float) Math.sqrt(1.989e20 / (radius + 1)); 
                float vx = (float) (-Math.sin(angle) * velocityMagnitude);
                float vy = (float) (Math.cos(angle) * velocityMagnitude);
            
                particles.add(new Particle(x, y, vx, vy));
            }
        }

        if(SCENE == 2){
            for (int i = 0; i < numParts; i++) {

                double angle = Math.random() * 2 * Math.PI;
                double radius = Math.sqrt(Math.random()) * 80000; 
                float x = (float) (Math.cos(angle) * radius);
                float y = (float) (Math.sin(angle) * radius);
            
                double distance = Math.sqrt(x * x + y * y) + 1;
            
                float velocityMagnitude = (float) Math.sqrt(6.67430* 1.989 * 10e12 / distance); 
                float vx = (float) (-Math.sin(angle) * velocityMagnitude);
                float vy = (float) (Math.cos(angle) * velocityMagnitude);
            
                vx += (Math.random() - 0.5) * 50000;
                vy += (Math.random() - 0.5) * 50000;
            
                particles.add(new Particle(x, y, vx, vy));
            }

            
            Particle center = new Particle(0, 0, 0, 0);
            center.m = 10e24f; 

        }
        
        if(SCENE == 3){

            final int    ARMS  = 5;
            final double TURNS = 1.0;       
            final double RMAX  = 80_000.0;
            final double RMIN  = 1000;  

            for (int i = 0; i < numParts; i++) {
                
                double t = (double) i / (double) numParts;        
                double theta = -t * TURNS * 2.0 * Math.PI + (2.0 * Math.PI * (i % ARMS)) / ARMS; 
                
                            
                double r = Math.max(t * RMAX, RMIN);                               

                float x = (float) (r * Math.cos(theta) + (Math.random() - 0.5) * 10000);
                float y = (float) (r * Math.sin(theta) + (Math.random() - 0.5) * 10000);

                float velocityMagnitude = (float) Math.sqrt(6.67430* 1.989 * 10e12 / r); 

                float vx = (float) (-Math.sin(theta) * velocityMagnitude);
                float vy = (float) (Math.cos(theta) * velocityMagnitude);
            
                vx += (Math.random() - 0.5) * 50000;
                vy += (Math.random() - 0.5) * 50000;


                particles.add(new Particle(x, y, vx, vy));
            }

            Particle center = new Particle(0, 0, 0, 0);
            center.m = 10e24f; // Much larger than other particles
            particles.add(center);

        }

        setupControls();

        timer = new Timer(1000 / FPS, this);
        timer.start();
    }

    private void setupControls() {
        InputMap im = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();

        im.put(KeyStroke.getKeyStroke("W"), "panUp");
        im.put(KeyStroke.getKeyStroke("S"), "panDown");
        im.put(KeyStroke.getKeyStroke("A"), "panLeft");
        im.put(KeyStroke.getKeyStroke("D"), "panRight");
        im.put(KeyStroke.getKeyStroke("EQUALS"), "zoomIn"); // '+' key
        im.put(KeyStroke.getKeyStroke("MINUS"), "zoomOut");
        im.put(KeyStroke.getKeyStroke("SPACE"), "treeToggle");
        im.put(KeyStroke.getKeyStroke("P"), "isPaused");
        im.put(KeyStroke.getKeyStroke("R"), "restart");



        am.put("panUp", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { camY -= 20 / zoom; }
        });
        am.put("panDown", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { camY += 20 / zoom; }
        });
        am.put("panLeft", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { camX -= 20 / zoom; }
        });
        am.put("panRight", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { camX += 20 / zoom; }
        });
        am.put("zoomIn", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { zoom *= 1.1f; }
        });
        am.put("zoomOut", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { zoom /= 1.1f; }
        });
        am.put("treeToggle", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { showTree = !showTree; }
        });
        am.put("isPaused", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { paused = !paused; }
        });
        am.put("restart", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { main(null);  }
        });
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        updateSimulation();
        repaint();
    }

    private void updateSimulation() {
        
        Quadtree = new Branch(-WIDTH * treeSize, -HEIGHT * treeSize, WIDTH * 2.0f * treeSize, HEIGHT * 2.0f * treeSize);

        
        for(Particle p : particles){
            
            if(p.x > -WIDTH/2 && p.x < WIDTH/2){
                if(p.y > -HEIGHT/2 && p.y < HEIGHT/2){
                    
                    Quadtree.addPart(p);
                
                }
            }
        }

        if(!paused){
            for (Particle p : particles) {
                p.ax = 0;
                p.ay = 0;
                Quadtree.calculateForce(p);
                p.update(DELTA_TIME);

            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        
        BufferedImage frame = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);


        super.paintComponent(g);
        Graphics2D graphics = (Graphics2D) g;

        // Apply zoom and translation for particles and tree
        graphics.translate(WIDTH / 2.0, HEIGHT / 2.0);
        graphics.scale(zoom, zoom);
        graphics.translate(-camX, -camY);

        // for (Particle p : particles) {
        //     graphics.setColor(Color.WHITE);
        //     graphics.fillOval((int) p.x - (int) p.radius, (int) p.y -  (int) p.radius,(int) p.radius*2,(int) p.radius*2);
        // }

        // if(showTree){
        //     Quadtree.drawTree(graphics);
        // }

        // Reset transform to draw heatmap in screen space
        graphics.setTransform(new AffineTransform());

        // Draw heatmap
        BufferedImage heatmap = generateHeatmap(500);
        graphics.drawImage(heatmap, 0, 0, WIDTH, HEIGHT, null);

        graphics.dispose();

        frames.add(frame);
    }

    private BufferedImage generateHeatmap(int resolution) {
        int[][] density = new int[resolution][resolution];

        int maxDensity = 1;
    
        for (Particle p : particles) {
            float screenX = (p.x - camX) * zoom + WIDTH / 2.0f;
            float screenY = (p.y - camY) * zoom + HEIGHT / 2.0f;
            int xIdx = (int) (screenX / WIDTH * resolution);
            int yIdx = (int) (screenY / HEIGHT * resolution);
            if (xIdx >= 0 && xIdx < resolution && yIdx >= 0 && yIdx < resolution) {
                
                density[xIdx][yIdx]++;
                                
                maxDensity = Math.max(maxDensity, density[xIdx][yIdx]);
                                
            }
        }
    
        BufferedImage heatmap = new BufferedImage(resolution, resolution, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < resolution; x++) {
            for (int y = 0; y < resolution; y++) {
                float intensity = (float) density[x][y] / maxDensity;

                intensity = (float) Math.min(1, intensity);

                float randomTwinge = 1; //(float) Math.random();

                Color color = new Color(intensity * randomTwinge, intensity * randomTwinge, intensity); // ColorScale
                
                
                heatmap.setRGB(x, y, color.getRGB());
            }
        }
    
        return heatmap;
    }
    
    public static void main(String[] args) {
        JFrame frame = new JFrame("Physics Simulation");
        BarnesHuttSimulation sim = new BarnesHuttSimulation();
        frame.add(sim);
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);
    }

    static class Particle {
        public float x, y;
        public float vx, vy;
        public float ax, ay;

        public float radius = 10.0f;
        public float m = (float) 1.989e12;

        boolean inTree = x < WIDTH && x > -WIDTH && y < HEIGHT && y > -HEIGHT;
        
        public Particle(float x, float y, float vx, float vy) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.ax = 0;
            this.ay = 0;
        }

        public void update(float dt) {

            vx += ax * dt;
            vy += ay * dt;
            x += vx * dt;
            y += vy * dt;

        }
    
    }

    static class Branch {
        
        private float x, y, w, h, cx, cy, m;
        private Branch NW, NE, SW, SE;
        private ArrayList<Particle> parts = new ArrayList<>();

        private boolean divided = false;

        private static int MAXPARTS = 1;

        public Branch(float x, float y, float w, float h){
            
            this.x = x;
            this.y = y;

            this.w = w;
            this.h = h;

            this.cx = x - w/2;
            this.cy = y - h/2;
           
        }

        public void addPart(Particle p) {
    
            updateCOM(p);
            updateM(p);

            if (!divided) {
                parts.add(p);
                if (parts.size() > MAXPARTS) {
                    subDivide();
                }
            } else {
                addToChildren(p);
            }
    
        }

        public void subDivide(){
            float dw = w/2;
            float dh = h/2;

            this.NW = new Branch(x, y, dw, dh);
            this.NE = new Branch(x + dw, y, dw, dh);
            this.SW = new Branch(x, y + dh, dw, dh);
            this.SE = new Branch(x + dh, y + dh, dw, dh);

            for(Particle p : parts){
                addToChildren(p);
            }
            parts.clear();

            divided = true;
        }

        public void addToChildren(Particle p){

            float dw = w/2;
            float dh = h/2;

            boolean W = p.x < x + dw;
            boolean N = p.y < y + dh;

            if(N && !W){NE.addPart(p);}
            if(N && W){NW.addPart(p);}
            if(!N && !W){SE.addPart(p);}
            if(!N && W){SW.addPart(p);}

        }

        public void updateCOM(Particle p){

            float dm = m + p.m;
            this.cx = (cx * m + p.x * p.m)/(dm);
            this.cy = (cy * m + p.y * p.m)/(dm);

        }

        public void updateM(Particle p){
            m += p.m;
        }

        public void drawTree(Graphics2D graphics){

            drawBranch(graphics);

            if(NW != null){
                NW.drawTree(graphics);
                NE.drawTree(graphics);
                SW.drawTree(graphics);
                SE.drawTree(graphics);
            }

        }
    
        public void drawBranch(Graphics2D graphics){
            
            Rectangle2D self = new Rectangle2D.Float(x, y, w, h);

            graphics.setColor(Color.RED);
            graphics.draw(self);

        }

        /*
         * From  https://arborjs.org/docs/barnes-hut
         * 
         *  If the internal node is not sufficiently far from the body, 
         * recursively traverse each of its subtrees. 
         * To determine if a node is sufficiently far away, compute the quotient s / d, where s is the width of the region represented by the internal node, 
         * and d is the distance between the body and the node’s center-of-mass. Then, compare this ratio against a threshold value θ. If s / d < θ, 
         * then the internal node is sufficiently far away. By adjusting the θ parameter, we can change the speed and accuracy of the simulation. 
         */

         public void calculateForce(Particle p) {
            final float G = 6.67430e-11f; // Scaled gravitational constant
            final float theta = 0.5f;    // More lenient approximation
        
            if (m == 0 || (parts.size() == 1 && parts.get(0) == p)) return;
        
            float dx = cx - p.x;
            float dy = cy - p.y;
            float dist = (float) Math.sqrt(dx * dx + dy * dy);
            dist = Math.max(dist, 1.0f); // Prevent division by zero
        
            if (!divided || (w / dist) < theta) {
                float force = G * m * p.m / (dist * dist);
                float fx = force * dx / dist;
                float fy = force * dy / dist;
                p.ax += fx / p.m;
                p.ay += fy / p.m;
            } else {
                if (NW != null) NW.calculateForce(p);
                if (NE != null) NE.calculateForce(p);
                if (SW != null) SW.calculateForce(p);
                if (SE != null) SE.calculateForce(p);
            }
        }
        
        
        
    }

}
