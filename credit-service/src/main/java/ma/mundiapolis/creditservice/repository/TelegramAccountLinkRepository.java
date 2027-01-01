package ma.mundiapolis.creditservice.repository;

import ma.mundiapolis.creditservice.entities.TelegramAccountLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TelegramAccountLinkRepository extends JpaRepository<TelegramAccountLink, Long> {
    Optional<TelegramAccountLink> findByLinkCodeIgnoreCase(String linkCode);

    Optional<TelegramAccountLink> findByTelegramChatId(String telegramChatId);

    Optional<TelegramAccountLink> findByTelegramChatIdAndLinkedTrue(String telegramChatId);

    Optional<TelegramAccountLink> findFirstByCustomerIdAndLinkedTrueOrderByLinkedAtDesc(Long customerId);

    List<TelegramAccountLink> findByCustomerId(Long customerId);
}
