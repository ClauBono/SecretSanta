package App.secretSanta.utils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class DerangementUtils {
    private static final Random RAND = new Random();

    public static List<String> generateDerangement(List<String> names) {
        if (names.size() < 2) throw new IllegalArgumentException("Servono almeno 2 partecipanti");
        List<String> recipients = new ArrayList<>(names);
        int attempts = 0;
        final int MAX = 2000;
        while (true) {
            attempts++;
            Collections.shuffle(recipients, RAND);
            boolean ok = true;
            for (int i = 0; i < names.size(); i++) {
                if (names.get(i).equals(recipients.get(i))) {
                    ok = false;
                    break;
                }
            }
            if (ok) break;
            if (attempts > MAX) throw new IllegalStateException("Impossibile generare derangement dopo molti tentativi");
        }
        return recipients;
    }
}
