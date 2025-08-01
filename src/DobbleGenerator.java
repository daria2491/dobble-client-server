
import java.io.*;
import java.util.*;

public class DobbleGenerator {

    public static Set<List<Integer>> generateDobbleCards(int p) {
        int n = p + 1;
        Set<List<Integer>> cards = new HashSet<>();

        // Pierwsze p+1 kart
        for (int i = 0; i < n; i++) {
            List<Integer> card = new ArrayList<>();
            card.add(0);
            for (int j = 0; j < p; j++) {
                card.add(i * p + j + 1);
            }
            cards.add(card);
        }

        // Kolejne p * p kart
        for (int a = 0; a < p; a++) {
            for (int b = 0; b < p; b++) {
                List<Integer> card = new ArrayList<>();
                card.add(a + 1);
                for (int k = 0; k < p; k++) {
                    int symbol = p + 1 + p * k + ((a * k + b) % p);
                    card.add(symbol);
                }
                cards.add(card);
            }
        }

        return cards;
    }

    public static void serializeCards(Set<List<Integer>> cards, String filename) {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(filename))) {
            oos.writeObject(cards);
            System.out.println("Zserializowano karty do pliku: " + filename);
        } catch (IOException e) {
            System.err.println("Błąd serializacji: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    public static Set<List<Integer>> deserializeCards(String filename) {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(filename))) {
            return (Set<List<Integer>>) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            e.printStackTrace();
            return Collections.emptySet();
        }
    }

    public static void main(String[] args) {
        int p = 5;
        Set<List<Integer>> cards = generateDobbleCards(p);
        serializeCards(cards, "dobble_cards.ser");

        // Test odczytu
        Set<List<Integer>> loaded = deserializeCards("dobble_cards.ser");
        System.out.println("Wczytano " + loaded.size() + " kart z pliku.");
        System.out.println("Wczytano " + loaded);
    }
}
