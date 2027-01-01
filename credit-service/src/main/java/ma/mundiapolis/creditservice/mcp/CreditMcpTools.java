package ma.mundiapolis.creditservice.mcp;

import lombok.AllArgsConstructor;
import ma.mundiapolis.creditservice.entities.Credit;
import ma.mundiapolis.creditservice.entities.CreditChannel;
import ma.mundiapolis.creditservice.entities.TelegramAccountLink;
import ma.mundiapolis.creditservice.service.CreditService;
import ma.mundiapolis.creditservice.service.TelegramLinkService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@AllArgsConstructor
public class CreditMcpTools {
    private final CreditService creditService;
    private final TelegramLinkService telegramLinkService;

    @McpTool(description = "Link a Telegram chat account to an authenticated E-Bank customer using the temporary code generated from Angular")
    public Map<String, Object> linkTelegramAccount(
            @McpToolParam(description = "The temporary link code generated from the Angular client portal (e.g. EBK-XXXXXX)") String linkCode,
            @McpToolParam(description = "The verified Telegram chat id") String telegramChatId,
            @McpToolParam(description = "The Telegram username (optional)") String telegramUsername) {
        TelegramAccountLink link = telegramLinkService.verifyAndLink(linkCode, telegramChatId, telegramUsername);
        return Map.of(
                "linked", true,
                "customerId", link.getCustomerId(),
                "customerName", link.getCustomerName() != null ? link.getCustomerName() : "",
                "telegramChatId", link.getTelegramChatId(),
                "message", "Compte Telegram associé avec succès au client " + link.getCustomerName() + " (ID " + link.getCustomerId() + ")."
        );
    }

    @McpTool(description = "Submit a new credit request for a verified Telegram client. Call ONLY after the client explicitly confirmed the recap (amount and duration).")
    public Credit submitTelegramCreditRequest(
            @McpToolParam(description = "The verified Telegram chat id of the linked client") String telegramChatId,
            @McpToolParam(description = "Requested credit amount (strictly positive)") double amount,
            @McpToolParam(description = "Requested credit duration in months (1 to 360)") Integer durationMonths,
            @McpToolParam(description = "Credit type, e.g. CREDIT_CONSOMMATION, CREDIT_IMMOBILIER, CREDIT_AUTO") String creditType) {
        TelegramAccountLink link = requireLinkedAccount(telegramChatId);
        return creditService.submitCreditRequest(
                link.getCustomerId(),
                amount,
                durationMonths,
                creditType,
                CreditChannel.TELEGRAM
        );
    }

    @McpTool(description = "List all credit requests belonging exclusively to the verified Telegram client (extension: tracking credit requests via Telegram)")
    public List<Credit> getMyCreditRequests(
            @McpToolParam(description = "The verified Telegram chat id of the linked client") String telegramChatId) {
        TelegramAccountLink link = requireLinkedAccount(telegramChatId);
        return creditService.getCreditsByCustomerId(link.getCustomerId());
    }

    @McpTool(description = "Get the status and decision details of one specific credit request by its reference, strictly verifying that it belongs to the linked Telegram client")
    public Credit getMyCreditRequestByReference(
            @McpToolParam(description = "The verified Telegram chat id of the linked client") String telegramChatId,
            @McpToolParam(description = "The credit request reference (e.g. CRD-2027-XXXXXXXX)") String reference) {
        TelegramAccountLink link = requireLinkedAccount(telegramChatId);
        Credit credit = creditService.getCreditByReference(reference);
        if (!link.getCustomerId().equals(credit.getCustomerId())) {
            throw new SecurityException("Accès refusé : cette demande de crédit n'appartient pas à votre compte.");
        }
        return credit;
    }

    private TelegramAccountLink requireLinkedAccount(String telegramChatId) {
        return telegramLinkService.findByTelegramChatId(telegramChatId)
                .orElseThrow(() -> new IllegalStateException(
                        "Votre compte Telegram n'est pas encore associé à votre identité E-Bank. Connectez-vous sur Angular pour générer un code puis envoyez /link <CODE>."));
    }
}
