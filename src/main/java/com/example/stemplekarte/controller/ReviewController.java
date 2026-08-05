package com.example.stemplekarte.controller;

import com.example.stemplekarte.model.Review;
import com.example.stemplekarte.model.Shop;
import com.example.stemplekarte.repository.ReviewRepository;
import com.example.stemplekarte.security.JwtAuthFilter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bewertungen der Laeden ueber StampIT.
 *   GET  /api/reviews        -> oeffentlich (permitAll): alle veroeffentlichten Bewertungen
 *   GET  /api/shop/review    -> eingeloggter Laden: eigene Bewertung (oder leer)
 *   POST /api/shop/review    -> eingeloggter Laden: eigene Bewertung anlegen/aktualisieren
 *
 * /api/reviews wird in SecurityConfig permitAll gesetzt; /api/shop/** ist
 * bereits auf ROLE_SHOP beschraenkt.
 */
@Tag(name = "Reviews", description = "Bewertungen der Laeden ueber die App")
@RestController
public class ReviewController {

    private final ReviewRepository reviewRepo;

    public ReviewController(ReviewRepository reviewRepo) {
        this.reviewRepo = reviewRepo;
    }

    private Shop currentShop(Authentication auth) {
        return ((JwtAuthFilter.ShopPrincipal) auth.getPrincipal()).shop();
    }

    public record ReviewRequest(int rating, @Size(max = 1000) String text) {}

    // ── Oeffentlich: alle veroeffentlichten Bewertungen (Social-Proof) ──
    @Operation(summary = "Alle veroeffentlichten Bewertungen (oeffentlich)")
    @GetMapping("/api/reviews")
    public List<Map<String, Object>> publicReviews() {
        return reviewRepo.findByPublishedTrueOrderByUpdatedAtDesc().stream()
                .map(r -> {
                    Shop s = r.getShop();
                    Map<String, Object> m = new HashMap<>();
                    m.put("shopName", s.getName() != null ? s.getName() : "");
                    m.put("logoUrl", s.getLogoUrl() != null ? s.getLogoUrl() : "");
                    m.put("colorBackground", s.getColorBackground() != null ? s.getColorBackground() : "#3C3489");
                    m.put("rating", r.getRating());
                    m.put("text", r.getText() != null ? r.getText() : "");
                    m.put("createdAt", r.getCreatedAt().toString());
                    return m;
                })
                .toList();
    }

    // ── Laden: eigene Bewertung abrufen ──
    @Operation(summary = "Eigene Bewertung des eingeloggten Ladens")
    @GetMapping("/api/shop/review")
    public Map<String, Object> myReview(Authentication auth) {
        Shop shop = currentShop(auth);
        return reviewRepo.findByShop(shop)
                .map(this::toShopView)
                .orElseGet(() -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("rating", 0);
                    m.put("text", "");
                    m.put("published", true);
                    return m;
                });
    }

    // ── Laden: eigene Bewertung anlegen/aktualisieren (Upsert) ──
    @Operation(summary = "Eigene Bewertung anlegen oder aktualisieren")
    @PostMapping("/api/shop/review")
    public Map<String, Object> upsertReview(@RequestBody ReviewRequest req, Authentication auth) {
        Shop shop = currentShop(auth);
        Review r = reviewRepo.findByShop(shop).orElse(null);
        if (r == null) {
            r = Review.create(shop, req.rating(), req.text());
        } else {
            r.update(req.rating(), req.text());
        }
        reviewRepo.save(r);
        return toShopView(r);
    }

    private Map<String, Object> toShopView(Review r) {
        Map<String, Object> m = new HashMap<>();
        m.put("rating", r.getRating());
        m.put("text", r.getText() != null ? r.getText() : "");
        m.put("published", r.isPublished());
        return m;
    }
}
