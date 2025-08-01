import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.Collections;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Server {
    public CountDownLatch startLatch;
    public CountDownLatch cardsLatch;
    public Game game;
    public List<Socket> clients;
    public List<Thread> threads;
    public ExecutorService executor;
    public Map<Integer, ObjectOutputStream> outputStreams = new HashMap<>();
    public Map<Integer, ObjectInputStream> inputStreams = new HashMap<>();

    public Server() {
        this.clients = new ArrayList<>();
        this.threads = new ArrayList<>();
    }

    public void runServer() throws IOException {
        final int PORT = 2000;
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Serwer nasłuchuje na porcie " + PORT);
            Socket clientSocket = serverSocket.accept(); //łączymy 1 klienta i on ustala liczbe graczy
            System.out.println("Klient 1 połączony " + clientSocket);
            this.clients.add(clientSocket);
            ObjectInputStream ois = new ObjectInputStream(clientSocket.getInputStream());
            this.inputStreams.put(0, ois);
            Integer playerNumber = (Integer) ois.readObject();
            this.startLatch = new CountDownLatch(playerNumber);
            this.cardsLatch = new CountDownLatch(playerNumber);
            System.out.println("playerNumber = " + playerNumber);
            this.game = new Game(playerNumber, serverSocket);
            for (int i = 0; i < playerNumber - 1; i++) { //akceptacja pozostalych graczy
                Socket socket = serverSocket.accept();
                System.out.println("Klient " + (i+2) + " połączony " + socket);
                this.clients.add(socket);
            }
            this.executor = Executors.newFixedThreadPool(this.game.playerNumber);
            for (int i = 0; i < this.game.playerNumber; i++) {
                System.out.println("try to execute");
                executor.execute(new Handler(this.clients.get(i), i, this));
            }
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }
    public void sendToAll(Object obj) throws IOException {
        for(int i=0; i < this.game.playerNumber; i++) {
            ObjectOutputStream oos = outputStreams.get(i);
            if (oos != null) {
                oos.writeObject(obj);
                oos.flush();
            }
        }
    }
    public void sendToClient(int n, Object obj) throws IOException {
        ObjectOutputStream oos = outputStreams.get(n);
        if (oos != null) {
            oos.writeObject(obj);
            oos.flush();
        }
    }

    class Handler implements Runnable {
        //List<Set<Integer>> othersCard;
        private final Socket socket;
        private final int i;
        private final Server serv;
        private ObjectInputStream ois;
        ObjectOutputStream oos;

        public Handler(Socket client, int i, Server serv) throws IOException {
            this.socket = client;
            this.i = i;
            this.serv = serv;
            oos = new ObjectOutputStream(client.getOutputStream());
            serv.outputStreams.put(i, oos);
            if(serv.inputStreams.get(i) == null) {
                this.ois = new ObjectInputStream(client.getInputStream());
                serv.inputStreams.put(i, ois);
            } else {
                this.ois = serv.inputStreams.get(i);
            }

        }

        @Override
        public void run() {
            System.out.println("Startuję wątek");
            serv.startLatch.countDown();
            try {
                serv.startLatch.await(); //czekaj na pozostaluch graczy
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            try {
                serv.sendToClient(i, i); //wysyła informacje mozliwosci rozpoczecia gry
                System.out.println("Wysłano id klienta");
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            try {
                setPrimaryState(); //wysyła karty (zestaw) graczowi i
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            //odebrać karte od klienta i

            //wysłać karty startowe wszystkich graczy
            try {
                pickThisPlayerCard();
            } catch (IOException | ClassNotFoundException e) {
                throw new RuntimeException(e);
            }
            serv.cardsLatch.countDown();
            //wysłać karte startową na stosie
            try {
                serv.cardsLatch.await();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            try {
                setAllCardsOnTable();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }

            this.serv.game.initializePlayer(this.i);  //dodaje gracza i

//teraz musi przeprowadzac pętle z logiką gry
            try {
                getInput();   //jeżeli klient i wysle kartę to serwer musi rozróżniac czy to karta z
            } catch (IOException | ClassNotFoundException e) {
                throw new RuntimeException(e);
            }
        }

        public void setAllCardsOnTable() throws IOException {
            oos.writeObject(serv.game.onStack);
            oos.flush();
            oos.writeObject(serv.game.playersCardActive);
            oos.flush();
        }
        @SuppressWarnings("unchecked")
        public void pickThisPlayerCard() throws IOException, ClassNotFoundException {
            //ois = this.serv.inputStreams.get(i);
            while(true) {
                Object obj = ois.readObject();
                if (obj instanceof Set<?>) {
                    Set<Integer> card = (Set<Integer>) obj;
                    this.serv.game.playersCardActive.put(i, card);
                    System.out.println("odebrano karte gracza" + obj);
                    return;
                } else {
                    System.out.println("obiekt jets inną instancją" + obj);
                }
            }

        }

        public void setPrimaryState() throws IOException {
            oos.writeObject(this.serv.game.playersCards.get(this.i));
            oos.flush();
        }
        @SuppressWarnings("unchecked")
        public void getInput() throws IOException, ClassNotFoundException {
            int counter = 0;
            int maxpoints = 30/this.serv.game.playerNumber;
            while (true) {
                Object message = ois.readObject();  //odbiera wiadomość o liczbie wpisanej przez klienta
                if (message instanceof Integer) {
                    synchronized (this.serv) {
                        System.out.println("odebrano liczbę " + message);
                        Set<Integer> card = this.serv.game.onStack;
                         //gracz musi wysłać swoją nową karte
                        if (card.contains(message)) { //sprawdza czy zbior karty zawiera ten numer
                            counter++;
                            this.serv.game.addPoint(i);
                            if(counter == maxpoints){
                                System.out.println("player " + i + " win");
                                sendToAll("fin"); //info o zakonczeniu gry
                                oos.flush();
                                sendToAll("player " + i + " win");
                                oos.flush();
                                sendToAll(i);
                                oos.flush();
                            }

                            this.oos.writeObject(true); //wysyła true kiedy ruch jest poprawny
                            oos.flush();

                            Object message2 = ois.readObject();
                            this.serv.game.onStack = (Set<Integer>) message2;
                            Object message3 = ois.readObject(); //wysalc akrte nową gracza dla innych graczy
                            this.serv.game.playersCardActive.put(i,(Set<Integer>) message3);

                            if(message2 != null){
                                sendToAll(i);
                                sendToAll(this.serv.game.onStack);
                                sendToAll(message3);
                            }
                            //this.serv.game.onStack = (Set<Integer>) ois.readObject(); //ustawia karte gracza na stosie
                        }else{
                            this.oos.writeObject(false); //wysyła true kiedy ruch jest poprawny
                            oos.flush();
                        }
                    }
                } else if (message.equals("actualize")) {
                    synchronized (this.serv) {
                        Set<Integer> card = (Set<Integer>) ois.readObject();
                        this.serv.game.playersCardActive.put(i,card);
                        sendToAll(this.serv.game.playersCardActive);
                    }
                }
            }
        }
    }

        class Game {
            HashMap<Integer, Set<Integer>> playersCardActive;
            Integer playerNumber;
            List<Set<Integer>> cardSet;
            List<List<Set<Integer>>> playersCards;
            Set<Integer> onStack;
            HashMap<Integer, Integer> playersAndPoints;

            public Game(Integer number, ServerSocket socket) throws IOException {
                this.playersAndPoints = new HashMap<>();
                this.playersCardActive = new HashMap<>();
                this.playerNumber = number;
                this.cardSet = new ArrayList<>(List.of(
                        Set.of(0, 21, 22, 23, 24, 25),
                        Set.of(3, 10, 12, 19, 21, 28),
                        Set.of(5, 9, 13, 17, 21, 30),
                        Set.of(1, 6, 11, 16, 21, 26),
                        Set.of(5, 7, 11, 20, 24, 28),
                        Set.of(0, 11, 12, 13, 14, 15),
                        Set.of(3, 6, 13, 20, 22, 29),
                        Set.of(4, 9, 12, 20, 23, 26),
                        Set.of(1, 9, 14, 19, 24, 29),
                        Set.of(4, 8, 11, 19, 22, 30),
                        Set.of(1, 10, 15, 20, 25, 30),
                        Set.of(0, 16, 17, 18, 19, 20),
                        Set.of(3, 7, 14, 16, 23, 30),
                        Set.of(5, 6, 15, 19, 23, 27),
                        Set.of(4, 10, 13, 16, 24, 27),
                        Set.of(1, 8, 13, 18, 23, 28),
                        Set.of(5, 8, 12, 16, 25, 29),
                        Set.of(4, 7, 15, 18, 21, 29),
                        Set.of(5, 10, 14, 18, 22, 26),
                        Set.of(0, 1, 2, 3, 4, 5),
                        Set.of(1, 7, 12, 17, 22, 27),
                        Set.of(2, 8, 14, 20, 21, 27),
                        Set.of(2, 7, 13, 19, 25, 26),
                        Set.of(3, 8, 15, 17, 24, 26),
                        Set.of(0, 6, 7, 8, 9, 10),
                        Set.of(2, 10, 11, 17, 23, 29),
                        Set.of(3, 9, 11, 18, 25, 27),
                        Set.of(2, 9, 15, 16, 22, 28),
                        Set.of(2, 6, 12, 18, 24, 30),
                        Set.of(0, 26, 27, 28, 29, 30),
                        Set.of(4, 6, 14, 17, 25, 28)
                ));
                Random rand = new Random();
                int num = rand.nextInt(31);
                this.onStack = cardSet.get(num);
                cardSet.remove(num);
                this.playersCards = SetDivider.divideRandomly(cardSet, playerNumber);
            }

            public void initializePlayer(int i) {
                this.playersAndPoints.put(i, 0);
            }

            public void addPoint(int i) {
                this.playersAndPoints.put(i, playersAndPoints.get(i) + 1);
            }
        }

        static class SetDivider {
            public static List<List<Set<Integer>>> divideRandomly(List<Set<Integer>> original, int n) {
                // Skopiuj i przetasuj listę kart
                List<Set<Integer>> shuffled = new ArrayList<>(original);
                Collections.shuffle(shuffled);

                // Przygotuj wynik – n pustych list
                List<List<Set<Integer>>> result = new ArrayList<>();
                for (int i = 0; i < n; i++) {
                    result.add(new ArrayList<>());
                }

                // Rozdziel karty równomiernie
                int index = 0;
                for (Set<Integer> card : shuffled) {
                    result.get(index % n).add(card);
                    index++;
                }

                return result;
            }
        }
        public static void main(String[] args) throws IOException {
        Server server = new Server();
        server.runServer();
        }
    }




