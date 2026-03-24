package App.secretSanta.services;

import App.secretSanta.model.Participant;
import App.secretSanta.utils.DerangementUtils;

import jakarta.mail.MessagingException;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class SecretSantaService {

    private final EmailService emailService;

    public SecretSantaService(EmailService emailService) {
        this.emailService = emailService;
    }

    public Map<String, String> assignAndSend(List<Participant> participants,
                                              Consumer<String> progress) throws MessagingException {
        if (participants.size() < 2) throw new IllegalArgumentException("Servono almeno 2 partecipanti");

        List<String> names = participants.stream().map(Participant::name).collect(Collectors.toList());
        List<String> recipients = DerangementUtils.generateDerangement(names);

        Map<String, String> mapping = new HashMap<>();
        for (int i = 0; i < names.size(); i++) {
            mapping.put(names.get(i), recipients.get(i));
        }

        for (int i = 0; i < participants.size(); i++) {
            Participant p = participants.get(i);
            String assigned = mapping.get(p.name());

            if (progress != null) {
                progress.accept("Invio " + (i + 1) + "/" + participants.size() + " a " + p.name() + "...");
            }

            String subject = "Secret Santa - Leggi la mail per scoprire a chi dovrai fare il regalo";
            String body = String.format(
                    "Ciao %s,%n%nSei il Babbo Natale segreto di: %s%n%nBuon divertimento!%n",
                    p.name(), assigned);

            emailService.sendPlainText(p.email(), subject, body);

            try { Thread.sleep(500); } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }

        return mapping;
    }
}
