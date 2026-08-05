package com.example.stemplekarte.controller;

import com.example.stemplekarte.model.Card;
import com.example.stemplekarte.model.CustomerCard;
import com.example.stemplekarte.model.Shop;
import com.example.stemplekarte.service.CardService;
import com.example.stemplekarte.service.CustomerService;
import com.example.stemplekarte.wallet.GoogleWalletService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * Oeffentliche (permitAll) JSON-Endpunkte fuer die Kunden-Seiten, die frueher
 * vom Backend als HTML gerendert wurden. Die Seiten selbst liegen jetzt im
 * React-Frontend (stampit-app.de); hier kommen nur noch die Anzeige-Daten.
 *
 *   GET /karte-neu/{cardId}/info            -> Anmeldeseite (neuer Kunde)
 *   GET /karte/{customerId}/{cardId}/info   -> Karten-Seite (Stempel + Wallet)
 *
 * /karte-neu/** und /karte/** sind in SecurityConfig bereits permitAll.
 * Die alten HTML-Endpunkte (LandingController) bleiben als Fallback bestehen.
 */
@RestController
public class PublicCardController {

    @Value("${stempelkarte.base-url:http://localhost:8080}")
    private String baseUrl;

    private final CardService cardService;
    private final CustomerService customerService;
    private final GoogleWalletService googleWalletService;

    public PublicCardController(CardService cardService,
                                CustomerService customerService,
                                GoogleWalletService googleWalletService) {
        this.cardService = cardService;
        this.customerService = customerService;
        this.googleWalletService = googleWalletService;
    }

    /** Anzeige-Daten fuer die Anmeldeseite eines neuen Kunden. */
    @GetMapping("/karte-neu/{cardId}/info")
    public ResponseEntity<Map<String, Object>> newCustomerInfo(@PathVariable String cardId) {
        try {
            Card card = cardService.getById(cardId);
            Shop shop = card.getShop();
            return ResponseEntity.ok(Map.of(
                    "cardId", cardId,
                    "cardName", card.getName() != null ? card.getName() : "",
                    "shopName", shop.getName() != null ? shop.getName() : "",
                    "logoUrl", shop.getLogoUrl() != null ? shop.getLogoUrl() : "",
                    "colorBackground", shop.getColorBackground() != null ? shop.getColorBackground() : "#3C3489"
            ));
        } catch (Exception e) {
            return ResponseEntity.status(404).body(Map.of("error", "Karte nicht gefunden"));
        }
    }

    /** Anzeige-Daten fuer die Karten-Seite eines bestehenden Kunden (Stempel + Wallet). */
    @GetMapping("/karte/{customerId}/{cardId}/info")
    public ResponseEntity<Map<String, Object>> customerCardInfo(@PathVariable String customerId,
                                                                @PathVariable String cardId) {
        try {
            CustomerCard cc = customerService.getOrCreateCustomerCard(customerId, cardId);
            Card card = cc.getCard();
            Shop shop = card.getShop();
            int stamps = cc.getStamps();
            int threshold = card.getRewardThreshold();

            String googleSaveUrl = "";
            try {
                googleSaveUrl = googleWalletService.generateSaveUrl(cc);
            } catch (Exception ignored) {
                // Google Wallet nicht konfiguriert -> Button wird im Frontend ausgeblendet
            }
            String applePassUrl = baseUrl + "/api/customer/" + customerId
                    + "/card/" + cardId + "/apple-pass";

            Map<String, Object> body = new HashMap<>();
            body.put("customerId", customerId);
            body.put("cardId", cardId);
            body.put("shopName", shop.getName() != null ? shop.getName() : "");
            body.put("cardName", card.getName() != null ? card.getName() : "");
            body.put("customerName", cc.getCustomer().getName() != null ? cc.getCustomer().getName() : "");
            body.put("stamps", stamps);
            body.put("threshold", threshold);
            body.put("rewardText", card.getRewardText() != null ? card.getRewardText() : "");
            body.put("rewardAvailable", stamps >= threshold);
            body.put("colorBackground", shop.getColorBackground() != null ? shop.getColorBackground() : "#3C3489");
            body.put("logoUrl", shop.getLogoUrl() != null ? shop.getLogoUrl() : "");
            body.put("applePassUrl", applePassUrl);
            body.put("googleSaveUrl", googleSaveUrl != null ? googleSaveUrl : "");
            return ResponseEntity.ok(body);
        } catch (Exception e) {
            return ResponseEntity.status(404).body(Map.of("error", "Karte nicht gefunden"));
        }
    }
}
