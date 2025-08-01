import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.AffineTransform;
import java.net.URL;
import java.util.*;
import java.util.List;
import java.util.ArrayList;
import com.formdev.flatlaf.FlatDarkLaf;
import java.awt.image.BufferedImage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

class StartPanel extends JPanel {
    private int playerNumber;

    public StartPanel(MainWindow window) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(20, 50, 20, 50));

        JLabel playerLabel = new JLabel("Liczba graczy:");
        playerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        JTextField setPlayerNumber = new JTextField(15);
        Dimension d = setPlayerNumber.getPreferredSize();
        setPlayerNumber.setPreferredSize(new Dimension(15, 40));
        setPlayerNumber.setMaximumSize(new Dimension(200, 50));
        setPlayerNumber.setAlignmentX(Component.CENTER_ALIGNMENT);

       /* JLabel serverLabel = new JLabel("Adres serwera:");
        serverLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        JTextField setServer = new JTextField(10);
        Dimension d2 = setPlayerNumber.getPreferredSize();
        setServer.setPreferredSize(new Dimension(15, 40));
        setServer.setMaximumSize(new Dimension(200, 50));
        setServer.setAlignmentX(Component.CENTER_ALIGNMENT); */

        JButton startButton = new JButton("Start Game");

        // Centrowanie przycisku
        startButton.setAlignmentX(Component.CENTER_ALIGNMENT);

        startButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    synchronized (window.lock) {
                        playerNumber = Integer.parseInt(setPlayerNumber.getText());
                        window.playerNumber = playerNumber;
                        // window.serverAddress = setServer.getText();
                        window.ready = true;
                        window.showCard("wait");
                        window.lock.notify();
                    }
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(StartPanel.this, "Podaj poprawną liczbę graczy.");
                }
            }
        });

        add(playerLabel);
        add(setPlayerNumber);
        add(Box.createRigidArea(new Dimension(20, 30)));
        //add(serverLabel);
        //add(setServer);
        add(Box.createRigidArea(new Dimension(100, 30)));
        add(startButton);
    }
}
class WaitingPanel extends JPanel {
    public WaitingPanel(MainWindow window) {
        setLayout(new BorderLayout());

        JLabel waitingLabel = new JLabel("Oczekiwanie na dołączenie innych graczy....");
        waitingLabel.setHorizontalAlignment(SwingConstants.CENTER);
        waitingLabel.setVerticalAlignment(SwingConstants.CENTER);
        waitingLabel.setFont(new Font("SansSerif", Font.PLAIN, 18)); // Opcjonalnie większa czcionka

        add(waitingLabel, BorderLayout.CENTER);
    }

}
class GamePanel extends JPanel {
    private final MainWindow parent;
    public GamePanel(MainWindow window) {
        this.parent = window;
        setLayout(new BoxLayout(this, BoxLayout.X_AXIS));  // ważne!
        JPanel leftPanel = new JPanel(new GridLayout());

        int leftPanelWidth = 400; // przykładowa szerokość
        leftPanel.setMaximumSize(new Dimension(leftPanelWidth, Integer.MAX_VALUE));
        leftPanel.setPreferredSize(new Dimension(leftPanelWidth, 600)); // wysokość może być dowolna
        leftPanel.setMinimumSize(new Dimension(leftPanelWidth, 200));
        leftPanel.setLayout(new BoxLayout(leftPanel, BoxLayout.Y_AXIS));
        leftPanel.setBackground(Color.RED);
        leftPanel.setOpaque(true);
        for(int j=0; j<window.playerNumber; j++){
            if(j == window.myPlayerNumber){
                continue;
            }
            RoundPanel playerPanel = new RoundPanel();

            JPanel centerWrapper = new JPanel(new FlowLayout(FlowLayout.LEFT)); // <-- tu ustawiamy centrowanie
            centerWrapper.add(new JLabel("Gracz " + (j+1) + ": "));
            centerWrapper.add(playerPanel);
            window.othersPanel.put(j, playerPanel);
            leftPanel.add(centerWrapper);
        }

        this.add(leftPanel);

        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        int centerPanelWidth = 400; // przykładowa szerokość
        //centerPanel.setMaximumSize(new Dimension(centerPanelWidth, Integer.MAX_VALUE));
        centerPanel.setPreferredSize(new Dimension(centerPanelWidth, 400)); // wysokość może być dowolna
        centerPanel.setMinimumSize(new Dimension(centerPanelWidth, 200));

        this.add(centerPanel);

        window.stackPanel = new RoundPanel();
        JPanel centerWrapper0 = new JPanel(new FlowLayout(FlowLayout.CENTER)); // <-- tu ustawiamy centrowanie
        centerWrapper0.add(new JLabel("Stos : "));
        centerWrapper0.setOpaque(false);
        centerWrapper0.add(window.stackPanel);
        centerPanel.add(centerWrapper0);

        RoundPanel roundPanel = new RoundPanel();
        JPanel centerWrapper = new JPanel(new FlowLayout(FlowLayout.CENTER)); // <-- tu ustawiamy centrowanie
        window.playerPanel = roundPanel;
        centerWrapper.add(window.playerPanel);
        centerPanel.add(centerWrapper);

        JPanel BP = new JPanel(new GridLayout());
        BP.setLayout(new BoxLayout(BP, BoxLayout.Y_AXIS));
        window.setButtonPanel(BP);
        this.add(BP);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        SwingUtilities.invokeLater(parent::rearangeCards);
    }
}


class EndGamePanel extends JPanel {
    public EndGamePanel(MainWindow window) {
        setLayout(new BorderLayout());

        JLabel waitingLabel = new JLabel("Koniec gry, gracz " + window.getWinner() + " wygrał.");
        waitingLabel.setHorizontalAlignment(SwingConstants.CENTER);
        waitingLabel.setVerticalAlignment(SwingConstants.CENTER);
        waitingLabel.setFont(new Font("SansSerif", Font.PLAIN, 18)); // Opcjonalnie większa czcionka

        add(waitingLabel, BorderLayout.CENTER);
    }
}

class RoundPanel extends JPanel {
    private final double angleRadians = Math.toRadians(45); // dowolny kąt w radianach
    public int width;
    public int height;

    public RoundPanel() {
        width = 350;
        height = 350;
        setOpaque(false);
        setLayout(null); // ręczne pozycjonowanie
        setPreferredSize(new Dimension(width, height));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int diameter = Math.min(getWidth(), getHeight());

        int x = (getWidth() - diameter) / 2;
        int y = (getHeight() - diameter) / 2;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int cx = getWidth() / 2;
        int cy = getHeight() / 2;

        g2.rotate(angleRadians, cx, cy);

        g2.setColor(Color.WHITE);
        g2.fillOval(x, y, diameter, diameter);

        Color borderColor = Color.black;
        g2.setColor(borderColor);
        float borderThickness = 1;
        g2.setStroke(new BasicStroke(borderThickness));
        g2.drawOval(x, y, diameter, diameter);
        g2.dispose();
    }


    @Override
    public boolean contains(int x, int y) {
        // Sprawdzenie, czy punkt leży w okręgu
        int radius = Math.min(getWidth(), getHeight()) / 2;
        int centerX = getWidth() / 2;
        int centerY = getHeight() / 2;
        return Math.pow(x - centerX, 2) + Math.pow(y - centerY, 2) <= radius * radius;
    }

}

public class MainWindow extends JFrame {
    RoundPanel playerPanel;
    RoundPanel stackPanel;
    HashMap<Integer,RoundPanel> othersPanel = new HashMap<>();
    private JPanel buttonPanel;
    public void setButtonPanel(JPanel x){
        this.buttonPanel = x;
    }
    private GamePanel gamePanel;
    private final Map<Integer, String> numberToName = new HashMap<>() {{
        put(0, "Ecco Cavallo Virtuoso");
        put(1, "Frigo Camello");
        put(2, "Ballerina Cappucina");
        put(3, "Boneca Ambalabu");
        put(4, "Giraffa Celeste Viaggio Agreste");
        put(5, "Bobrito Bandito");
        put(6, "Bombardiro Crocodillo");
        put(7, "Bombombini Gussini");
        put(8, "Bri Bri Bicus Dicus de Bicus de Dicus");
        put(9, "Cappucino Assasino");
        put(10, "Trulimero Trulicina");
        put(11, "Chimpanzini Bananini");
        put(12, "La Esok Sekolah");
        put(13, "Espressona Signora");
        put(14, "Glorbo Fruttodrillo");
        put(15, "Il Sacro Cabrospaghetti Mistico");
        put(16, "Gangster Footera");
        put(17, "Garamararam raraman mararaman");
        put(18, "La Vacca Saturno Saturnita");
        put(19, "Lirili Larila");
        put(20, "Matteo");
        put(21, "Orangutini Ananasini");
        put(22, "Crocodilo Poatino");
        put(23, "Frulli Frula");
        put(24, "Spijuniro Golubiro");
        put(25, "Tric Trac Baraboom");
        put(26, "Trppi Troppi Troppa Trippa");
        put(27, "Tung Tung Tung Tung Tung Tung Tung Tung Tung Sahur");
        put(28, "Udindindindun Madindindindun");
        put(29, "Tralalero Tralala");
        put(30, "Burbaloni Luliloli");
    }};;
    private final ConcurrentHashMap<Integer, ImageIcon> imageMap = new ConcurrentHashMap<>();
    private int whoWin = -1;
    public void setWinner(int player){
        this.whoWin = player;
    }
    protected int getWinner(){
        return this.whoWin;
    }
    private Integer windowNumber; //unikalny numer okna równoważny z id gracza
    public Integer value;
    public HashMap<Integer, Set<Integer>> othersCard; //karty innych graczy na szczycie stosu
    public Set<Integer> myCard; //obecna karta gracza
    public Set<Integer> onStack; //karta na stosie
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    public Integer playerNumber;
    // String serverAddress;
    boolean ready = false;
    public final Object lock = new Object();
    public final Object inputLock = new Object();
    public boolean clicked = false;
    public int myPlayerNumber = -1;


    public MainWindow() {

        try {
            UIManager.setLookAndFeel(new FlatDarkLaf());
        } catch (Exception e) {
            System.err.println("Nie udało się ustawić stylu FlatLaf");
        }

        loadImages();

        setTitle("Dobble Brainrot");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1400, 1000);
        playerNumber = 0;

        StartPanel startPanel = new StartPanel(this);
        WaitingPanel waitingPanel = new WaitingPanel(this);
        cards.add(startPanel, "start");
        cards.add(waitingPanel, "wait");
        add(cards);
        setVisible(true);
    }

    private void arrangeCards(RoundPanel roundPanel, Set<Integer> myCard, Map<Integer, ImageIcon> imageMap) {

        roundPanel.removeAll();

        int panelWidth = roundPanel.getWidth();
        int panelHeight = roundPanel.getHeight();
        int centerX = panelWidth / 2;
        int centerY = panelHeight / 2;
        int k = 120;

        int imageSize = 150;

        JLabel j1;

        List<Integer> test2 = new ArrayList<>(myCard);

        int x1 = centerX - 80;
        int y1 = centerY - 80;
        int random = ThreadLocalRandom.current().nextInt(30, 80);
        int randomAngle = ThreadLocalRandom.current().nextInt(0, 360);

        ImageIcon defaultIcon = new ImageIcon(Objects.requireNonNull(getClass().getResource("/images/default.png")));

        ImageIcon i1 = imageMap.get(test2.get(0));
        if (i1 == null) {
            System.err.println("⚠ Brak ikony dla " + test2.get(0) + ", używam domyślnej");
            i1 = defaultIcon;
        }

        ImageIcon ic = MainWindow.rotateIcon(i1, randomAngle);
        ImageIcon icon2 = MainWindow.scaleIconHighQuality(ic, random, random);
        j1 = new JLabel(icon2);
        j1.setBounds(x1, y1, imageSize, imageSize);
        roundPanel.add(j1);

        double angleStep = 2 * Math.PI / 5;

        for (int i = 1; i < 6; i++) {
            double an = i * angleStep;
            random = ThreadLocalRandom.current().nextInt(40, 80);
            randomAngle = ThreadLocalRandom.current().nextInt(0, 180);
            int x = centerX + (int) (k * Math.cos(an)) - imageSize / 2;
            int y = centerY + (int) (k * Math.sin(an)) - imageSize / 2;
            ImageIcon i2 = imageMap.get(test2.get(i));
            if (i2 == null) {
                System.err.println("⚠ Brak ikony dla " + test2.get(i) + ", używam domyślnej");
                i2 = defaultIcon;
            }
            ImageIcon ic2 = MainWindow.rotateIcon(i2, randomAngle);
            ImageIcon icon3 = MainWindow.scaleIconHighQuality(ic2, random, random);
            JLabel label = new JLabel(icon3);
            label.setBounds(x, y, imageSize, imageSize);
            roundPanel.add(label);
        }
        roundPanel.revalidate();
        roundPanel.repaint();
    }

    public void showCard(String name) {
        cardLayout.show(cards, name);
    }

    public void startGame() {
        this.gamePanel = new GamePanel(this);
        cards.add(gamePanel, "game");
        this.showCard("game");

        gamePanel.revalidate();
        gamePanel.repaint();
    }

    public void gameFinish() {
        EndGamePanel egp = new EndGamePanel(this);
        cards.add(egp, "finish");
        this.showCard("finish");
    }

    public void setMyPlayerNumber(Integer i) {
        this.windowNumber = i;
    }
    public void updateCards(Set<Integer> newCard, HashMap<Integer, Set<Integer>> newOthersCard, Set<Integer> newStackCard) {
        this.myCard = newCard;
        this.othersCard = newOthersCard;
        this.onStack = newStackCard;
    }

    public void rearangeCards(){

        for (Integer i : othersPanel.keySet()) {
            if (Objects.equals(i, windowNumber)) {
                continue;
            }

            RoundPanel panel = othersPanel.get(i);
            if (panel == null) {
                System.err.println("rearangeCards(): othersPanel.get(" + i + ") == null");
                continue;
            }

            Set<Integer> playerCard = this.othersCard.get(i);
            arrangeCards(panel, playerCard, imageMap);
        }

        arrangeCards(this.playerPanel, myCard, imageMap);
        arrangeCards(this.stackPanel, onStack, imageMap);
        Dimension buttonSize = new Dimension(250, 40);
        this.buttonPanel.removeAll();
        for (Integer symbolNumber : myCard) {
            String name = this.numberToName.get(symbolNumber);
            JButton button = new JButton(name);
            button.setVerticalTextPosition(SwingConstants.BOTTOM);
            button.setHorizontalTextPosition(SwingConstants.CENTER);
            button.setMinimumSize(buttonSize);
            button.setMaximumSize(buttonSize);
            button.setPreferredSize(buttonSize);
            button.addActionListener(e -> {
                synchronized (this.inputLock) {
                    this.clicked = true;
                    this.value = symbolNumber;
                    this.inputLock.notifyAll();
                }
            });
            this.buttonPanel.add(button);
        }
        this.gamePanel.repaint();
        this.gamePanel.revalidate();
    }

    public void loadImages() {

        for (int i = 0; i <= 30; i++) {
            String path = "/images/" + (i+1) + ".png";
            URL resource = getClass().getResource(path);
            if (resource == null) {
                System.err.println("Nie znaleziono pliku: " + path);
            } else {
                imageMap.put(i, new ImageIcon(resource));
                System.out.println("Załadowano ikonę " + i);
            }
        }
        System.out.println("Załadowano łącznie " + imageMap.size() + " ikon");
    }

    public static ImageIcon scaleIconHighQuality(ImageIcon icon, int width, int height) {
        Image img = icon.getImage();
        BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = scaled.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.drawImage(img, 0, 0, width, height, null);
        g2d.dispose();
        return new ImageIcon(scaled);
    }

    public static ImageIcon rotateIcon(ImageIcon icon, double angleDegrees) {
        int w = icon.getIconWidth();
        int h = icon.getIconHeight();
        BufferedImage original = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        Graphics2D g2d = original.createGraphics();
        icon.paintIcon(null, g2d, 0, 0);
        g2d.dispose();

        BufferedImage rotated = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = rotated.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        // Punkt obrotu – środek obrazka
        AffineTransform transform = new AffineTransform();
        transform.rotate(Math.toRadians(angleDegrees), w / 2.0, h / 2.0);
        g.setTransform(transform);

        g.drawImage(original, 0, 0, null);
        g.dispose();

        return new ImageIcon(rotated);
    }
}

