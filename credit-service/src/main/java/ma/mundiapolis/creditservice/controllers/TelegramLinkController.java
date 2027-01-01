package ma.mundiapolis.creditservice.controllers;

import lombok.AllArgsConstructor;
import ma.mundiapolis.creditservice.dto.TelegramLinkGenerateRequest;
import ma.mundiapolis.creditservice.dto.TelegramLinkVerifyRequest;
import ma.mundiapolis.creditservice.entities.TelegramAccountLink;
import ma.mundiapolis.creditservice.exception.ForbiddenAccessException;
import ma.mundiapolis.creditservice.service.TelegramLinkService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/telegram-links")
@AllArgsConstructor
public class TelegramLinkController {

    private final TelegramLinkService telegramLinkService;

    @PostMapping("/generate")
    @ResponseStatus(HttpStatus.CREATED)
    public TelegramAccountLink generateLinkCode(
            @RequestBody TelegramLinkGenerateRequest request,
            @RequestHeader(name = "X-User-Role", required = false) String role,
            @RequestHeader(name = "X-Customer-Id", required = false) Long callerCustomerId) {
        Long customerId = request.customerId();
        if (role != null && "CLIENT".equalsIgnoreCase(role.trim())) {
            if (callerCustomerId == null) {
                throw new ForbiddenAccessException("Identifiant client requis.");
            }
            if (customerId != null && !customerId.equals(callerCustomerId)) {
                throw new ForbiddenAccessException("Vous ne pouvez lier que votre propre compte Telegram.");
            }
            customerId = callerCustomerId;
        }
        return telegramLinkService.generateLinkCode(customerId, request.customerName());
    }

    @PostMapping("/verify")
    public TelegramAccountLink verifyLink(@RequestBody TelegramLinkVerifyRequest request) {
        return telegramLinkService.verifyAndLink(
                request.linkCode(),
                request.telegramChatId(),
                request.telegramUsername());
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<Map<String, Object>> getLinkStatusForCustomer(
            @PathVariable Long customerId,
            @RequestHeader(name = "X-User-Role", required = false) String role,
            @RequestHeader(name = "X-Customer-Id", required = false) Long callerCustomerId) {
        if (role != null && "CLIENT".equalsIgnoreCase(role.trim())
                && (callerCustomerId == null || !callerCustomerId.equals(customerId))) {
            throw new ForbiddenAccessException("Accès refusé à la liaison Telegram d'un autre client.");
        }
        return telegramLinkService.findActiveLinkByCustomerId(customerId)
                .<ResponseEntity<Map<String, Object>>>map(link -> ResponseEntity.ok(Map.of(
                        "linked", true,
                        "customerId", link.getCustomerId(),
                        "customerName", link.getCustomerName() != null ? link.getCustomerName() : "",
                        "telegramChatId", link.getTelegramChatId(),
                        "telegramUsername", link.getTelegramUsername() != null ? link.getTelegramUsername() : "",
                        "linkedAt", link.getLinkedAt() != null ? link.getLinkedAt().toString() : ""
                )))
                .orElseGet(() -> ResponseEntity.ok(Map.of(
                        "linked", false,
                        "customerId", customerId
                )));
    }

    @GetMapping("/chat/{chatId}")
    public ResponseEntity<Map<String, Object>> getLinkByChatId(@PathVariable String chatId) {
        return telegramLinkService.findByTelegramChatId(chatId)
                .<ResponseEntity<Map<String, Object>>>map(link -> ResponseEntity.ok(Map.of(
                        "linked", true,
                        "customerId", link.getCustomerId(),
                        "customerName", link.getCustomerName() != null ? link.getCustomerName() : "",
                        "telegramChatId", link.getTelegramChatId(),
                        "telegramUsername", link.getTelegramUsername() != null ? link.getTelegramUsername() : ""
                )))
                .orElseGet(() -> ResponseEntity.ok(Map.of(
                        "linked", false,
                        "telegramChatId", chatId
                )));
    }

    @DeleteMapping("/customer/{customerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlinkCustomer(
            @PathVariable Long customerId,
            @RequestHeader(name = "X-User-Role", required = false) String role,
            @RequestHeader(name = "X-Customer-Id", required = false) Long callerCustomerId) {
        if (role != null && "CLIENT".equalsIgnoreCase(role.trim())
                && (callerCustomerId == null || !callerCustomerId.equals(customerId))) {
            throw new ForbiddenAccessException("Vous ne pouvez dissocier que votre propre compte Telegram.");
        }
        telegramLinkService.unlinkCustomer(customerId);
    }

    @ExceptionHandler(ForbiddenAccessException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Map<String, String> handleForbidden(ForbiddenAccessException e) {
        return Map.of("error", e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleBadRequest(IllegalArgumentException e) {
        return Map.of("error", e.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> handleConflict(IllegalStateException e) {
        return Map.of("error", e.getMessage());
    }
}
