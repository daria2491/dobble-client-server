import javax.swing.*;
import java.io.IOException;

import static java.lang.Thread.sleep;

public class ClientController {

    public ClientController() throws InterruptedException, IOException, ClassNotFoundException {
        MainWindow theWindow = new MainWindow();
        synchronized (theWindow.lock) {
            while (!theWindow.ready) {
                theWindow.lock.wait(); // czekamy, aż użytkownik kliknie przycisk rozpoczęcia gry
            }
        }
        Client theClient = new Client("localhost");
        theClient.setPlayerNumber(theWindow.playerNumber);
        theClient.runClient();
        synchronized (theClient.lock) {
            while (!theClient.ready) {
                theClient.lock.wait();
            }
        }
        System.out.println("przycisk klikniety");
        sleep(100);

        theWindow.myPlayerNumber = theClient.getClientNumber();

        System.out.println(theWindow.othersCard);
        theWindow.setMyPlayerNumber(theClient.getClientNumber());
        System.out.println("dane startowe ustawione");
        theWindow.updateCards(theClient.getMyCard(), theClient.getAnotherPlayerCards(), theClient.getOnStack());

        SwingUtilities.invokeLater(theWindow::startGame);
        SwingUtilities.invokeLater(theWindow::rearangeCards);

        while (true) {
            synchronized (theWindow.inputLock) {
                while (!theWindow.clicked) {
                    theWindow.inputLock.wait();
                }
                theClient.value = theWindow.value;
                theClient.sendToServer(theClient.value);
                theWindow.clicked = false;
            }
            synchronized (theClient.inputLock) {
                while (!theClient.messageFromServerReceived) {
                    theClient.inputLock.wait();
                }
                if (theClient.getWhoWin() != -1) {
                    SwingUtilities.invokeLater(() -> {
                        theWindow.setWinner(theClient.getWhoWin());
                        theWindow.gameFinish();
                    });
                    break;
                }
                SwingUtilities.invokeLater(() -> {
                    theWindow.updateCards(theClient.getMyCard(), theClient.getAnotherPlayerCards(), theClient.getOnStack());
                    theWindow.rearangeCards();
                });
                theClient.messageFromServerReceived = false;
            }
        }
    }
    public static void main(String[] args) throws InterruptedException, IOException, ClassNotFoundException {
        new ClientController();
    }
}
