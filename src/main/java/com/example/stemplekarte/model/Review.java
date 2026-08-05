package com.example.stemplekarte.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Bewertung eines Ladens (Kunde von StampIT) ueber die App selbst.
 * Eine Bewertung pro Laden (Sterne 1-5 + Freitext). Wird auf der oeffentlichen
 * Startseite / Bewertungsseite als Social-Proof angezeigt.
 *
 * Eigene Tabelle "reviews" — beruehrt keine bestehenden Tabellen und keine
 * Wallet-Karten.
 */
@Entity
@Table(name = "reviews")
public class Review {

    @Id
    @Column(length = 64)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shop_id", nullable = false)
    private Shop shop;

    @Column(nullable = false)
    private int rating;                 // 1..5

    @Column(columnDefinition = "text")
    private String text;

    @Column(nullable = false)
    private boolean published;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Review() {}

    public static Review create(Shop shop, int rating, String text) {
        Review r = new Review();
        r.id = "REV-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        r.shop = shop;
        r.rating = clamp(rating);
        r.text = text;
        r.published = true;
        r.createdAt = Instant.now();
        r.updatedAt = r.createdAt;
        return r;
    }

    public void update(int rating, String text) {
        this.rating = clamp(rating);
        this.text = text;
        this.updatedAt = Instant.now();
    }

    public void setPublished(boolean published) {
        this.published = published;
        this.updatedAt = Instant.now();
    }

    private static int clamp(int r) {
        if (r < 1) return 1;
        if (r > 5) return 5;
        return r;
    }

    public String getId() { return id; }
    public Shop getShop() { return shop; }
    public int getRating() { return rating; }
    public String getText() { return text; }
    public boolean isPublished() { return published; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
