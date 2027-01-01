package ma.mundiapolis.creditservice.service;

import lombok.AllArgsConstructor;
import ma.mundiapolis.creditservice.entities.TelegramAccountLink;
import ma.mundiapolis.creditservice.repository.TelegramAccountLinkRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@AllArgsConstructor
public class TelegramLinkService {
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int CODE_EXPIRY_MINUTES = 15;

    private final TelegramAccountLinkRepository linkRepository;

    @Transactional
    public TelegramAccountLink generateLinkCode(Long customerId, String customerName) {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException("Identifiant client invalide.");
        }
        // Supprimer les anciens codes non utilisés du même client
        List<TelegramAccountLink> existing = linkRepository.findByCustomerId(customerId);
        for (TelegramAccountLink item : existing) {
            if (!item.isLinked()) {
                linkRepository.delete(item);
            }
        }
        linkRepository.flush();

        String code = generateCode();
        TelegramAccountLink pending = TelegramAccountLink.builder()
                .customerId(customerId)
                .customerName(customerName != null && !customerName.isBlank() ? customerName.trim() : "Client #" + customerId)
                .linkCode(code)
                .expiresAt(LocalDateTime.now().plusMinutes(CODE_EXPIRY_MINUTES))
                .linked(false)
                .build();
        return linkRepository.save(pending);
    }

    @Transactional
    public TelegramAccountLink verifyAndLink(String linkCode, String telegramChatId, String telegramUsername) {
        if (linkCode == null || linkCode.isBlank()) {
            throw new IllegalArgumentException("Code de liaison requis.");
        }
        if (telegramChatId == null || telegramChatId.isBlank()) {
            throw new IllegalArgumentException("Identifiant de chat Telegram requis.");
        }

        TelegramAccountLink pending = linkRepository.findByLinkCodeIgnoreCase(linkCode.trim())
                .orElseThrow(() -> new IllegalArgumentException("Code de liaison invalide ou inconnu."));

        if (pending.isLinked()) {
            throw new IllegalStateException("Ce code de liaison a déjà été utilisé.");
        }
        if (pending.getExpiresAt() != null && pending.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Ce code de liaison a expiré. Générez un nouveau code depuis Angular.");
        }

        // Nettoyer toute liaison précédente sur ce chatId ou ce customerId pour garantir l'unicité
        linkRepository.findByTelegramChatId(telegramChatId.trim()).ifPresent(old -> {
            if (!old.getId().equals(pending.getId())) {
                linkRepository.delete(old);
            }
        });
        for (TelegramAccountLink old : linkRepository.findByCustomerId(pending.getCustomerId())) {
            if (!old.getId().equals(pending.getId())) {
                linkRepository.delete(old);
            }
        }
        linkRepository.flush();

        pending.setTelegramChatId(telegramChatId.trim());
        pending.setTelegramUsername(telegramUsername != null ? telegramUsername.trim() : null);
        pending.setLinked(true);
        pending.setLinkedAt(LocalDateTime.now());
        pending.setLinkCode(null);
        return linkRepository.save(pending);
    }

    public Optional<TelegramAccountLink> findByTelegramChatId(String telegramChatId) {
        if (telegramChatId == null || telegramChatId.isBlank()) {
            return Optional.empty();
        }
        return linkRepository.findByTelegramChatIdAndLinkedTrue(telegramChatId.trim());
    }

    public Optional<TelegramAccountLink> findActiveLinkByCustomerId(Long customerId) {
        return linkRepository.findFirstByCustomerIdAndLinkedTrueOrderByLinkedAtDesc(customerId);
    }

    @Transactional
    public void unlinkCustomer(Long customerId) {
        List<TelegramAccountLink> links = linkRepository.findByCustomerId(customerId);
        linkRepository.deleteAll(links);
    }

    private String generateCode() {
        StringBuilder sb = new StringBuilder("EBK-");
        for (int i = 0; i < 6; i++) {
            sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
        }
        return sb.toString();
    }
}
