import java.io.*;
import java.net.Socket;
import java.util.*;

public class Client extends GameState {
    private Integer clientNumber;
    public int getClientNumber(){
        return this.clientNumber;
    }

    protected Socket socket;
    public final Object lock = new Object();
    public final Object inputLock = new Object();
    private ObjectOutputStream oos;
    private String serverAddress;
    public boolean ready = false;
    public Integer value;
    public volatile boolean messageFromServerReceived = false;
    private int whoWin = -1;
    protected void setWhoWin(int who){
        this.whoWin = who;
    }
    public int getWhoWin() {
        return whoWin;
    }
    public Client(String adr){
        serverAddress = adr;
    }
    @SuppressWarnings("unchecked")
    public void runClient() throws IOException, ClassNotFoundException {
        final int port = 2000;
        socket = new Socket(this.serverAddress, port);
        oos = new ObjectOutputStream(socket.getOutputStream());
        oos.writeObject(this.getPlayerNumber());
        oos.flush();
        ObjectInputStream ois = new ObjectInputStream(socket.getInputStream());
        synchronized (lock) {
            Integer plNum = (Integer) ois.readObject();
            if (plNum == null) {
                return;
            }
            this.clientNumber = plNum; //przydziela numer gracza
            System.out.println("Otrzymano liczbe graczy " + this.getPlayerNumber());
            System.out.println("Otrzymano numer gracza " + this.clientNumber);
            this.ready = true;
            lock.notifyAll();
        }

// 2. Odbierz karty
        Object myCardSet = ois.readObject();
        if (myCardSet instanceof List<?>) {
            this.setCardSet((List<Set<Integer>>)myCardSet);
            System.out.println("Otrzymano zestaw kart");
        } else {
            System.out.println("Nieoczekiwany typ danych: " + myCardSet);
        }

        //wysłać do serwera swoją karte
        Set<Integer> card = this.getOneCard(0);
        this.setMyCard(card);
        if (card != null) {
            sendToServer(card);
            System.out.println("wysłano obiekt: " + card);
        }

        //odebrać karty startowe od innych graczy
        this.setOnStack((Set<Integer>) ois.readObject());
        if (this.getOnStack() != null) {
            System.out.println("Otrzymano kartę startową na stosie");
        } else {
            System.out.println("Nieoczekiwany typ danych: " + myCardSet);
        }

        Object another =  ois.readObject();
        if (another instanceof HashMap<?,?>) {
            this.setAnotherPlayerCards((HashMap<Integer, Set<Integer>>) another);
            System.out.println("Otrzymano zestaw kart graczy na stosach");
        } else {
            System.out.println("Nieoczekiwany typ danych: " + myCardSet);
        }

        Thread thread = new MessageListener(ois, oos, this);
        thread.start();
        System.out.println("wątek nasluchujący wystartował");
}
    public void sendToServer(Object message) throws IOException, ClassNotFoundException {
        this.oos.writeObject(message);
        oos.flush();
    }
}
class GameState {
    private Integer playerNumber; //ile jest graczy
    public void setPlayerNumber(Integer n){
        this.playerNumber = n;
    }
    protected Integer getPlayerNumber(){
        return this.playerNumber;
    }

    private List<Set<Integer>> cardSet;
    protected void setCardSet(List<Set<Integer>> s){
        cardSet = s;
    }
    protected Set<Integer> getOneCard(int i){
        return this.cardSet.get(i);
    }
    private HashMap<Integer, Set<Integer>> anotherPlayerCards;
    protected void setAnotherPlayerCards(HashMap<Integer, Set<Integer>> x){
        this.anotherPlayerCards = x;
    }
    protected HashMap<Integer, Set<Integer>> getAnotherPlayerCards(){
        return this.anotherPlayerCards;
    }
    protected void addPlayerCardToSet(Integer num, Set<Integer> card){
        this.anotherPlayerCards.put(num, card);
    }
    private Set<Integer> myCard;
    protected  void setMyCard(Set<Integer> y){
        this.myCard = y;
    }
    protected Set<Integer> getMyCard(){
        return this.myCard;
    }
    private Set<Integer> onStack;
    protected void setOnStack(Set<Integer> z){
        this.onStack = z;
    }
    protected Set<Integer> getOnStack(){
        return this.onStack;
    }
    public GameState(){
        this.playerNumber = 0;
        this.cardSet = null;
        this.myCard = null;
        this.onStack = null;
        this.anotherPlayerCards = new HashMap<>();
    }

}

class MessageListener extends Thread {
    private final ObjectInputStream ois;
    private final ObjectOutputStream oos;
    private Integer counter = 0;
    private final Client client;

    public MessageListener(ObjectInputStream ois, ObjectOutputStream oos, Client client) {
        this.ois = ois;
        this.oos = oos;
        this.client = client;
    }

    @SuppressWarnings("unchecked")
    @Override
    public void run() {
        try {
            while (true) {
                Object message = ois.readObject();
                if (Objects.equals(message, true)) {
                    counter++;
                    Set<Integer> newStack = this.client.getMyCard();
                    client.setMyCard(client.getOneCard(counter)); //zmienia karte na stosie gracza
                    client.setOnStack(newStack); //ustawia karte na stosie na obecną gracza ktory dostał punkt
                    oos.writeObject(newStack);
                    oos.flush();
                    System.out.println("wysylam moją kartę zaktualizowaną: " + client.getMyCard());
                    oos.writeObject(client.getMyCard());
                    oos.flush();
                    System.out.println("Klient wysyłąjący");
                    System.out.println("Nowa karta na stosie: " + newStack);
                    synchronized (client.inputLock){
                        this.client.messageFromServerReceived = true;
                        this.client.inputLock.notifyAll();
                    }
                } else if (Objects.equals(message, false)) {
                    System.out.println("numer nie znajduje sie na Karcie na stosie, poczekaj 5 sekund i spróbuj ponownie ");
                }else if (message instanceof Integer playerNum){
                    if(message == (Integer) this.client.getClientNumber()){
                        continue;
                    }
                    System.out.println("Klient odbierający");
                    client.setOnStack((Set<Integer>) ois.readObject());
                    Set<Integer> playerCard = (Set<Integer>) ois.readObject();
                    client.addPlayerCardToSet(playerNum, playerCard);
                    System.out.println("odebrałem karte innego gracza kartę zaktualizowaną: " + playerCard);
                    System.out.println("Nowa karta na stosie: " + client.getOnStack());
                    synchronized (client.inputLock){
                        this.client.messageFromServerReceived = true;
                        this.client.inputLock.notifyAll();
                    }
                } else if(Objects.equals(message, "fin")){
                    String str = (String) ois.readObject();
                    System.out.println(str);
                    this.client.setWhoWin((Integer) ois.readObject());
                    this.client.socket.close();
                    break;
                }else{
                    System.out.println("czekam na ruch następnego gracza");
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            e.printStackTrace();
        }
    }
}

