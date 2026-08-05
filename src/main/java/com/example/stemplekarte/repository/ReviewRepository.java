package com.example.stemplekarte.repository;

import com.example.stemplekarte.model.Review;
import com.example.stemplekarte.model.Shop;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, String> {

    /** Bewertung eines bestimmten Ladens (eine pro Laden). */
    Optional<Review> findByShop(Shop shop);

    /** Alle veroeffentlichten Bewertungen, neueste zuerst (fuer die oeffentliche Seite). */
    List<Review> findByPublishedTrueOrderByUpdatedAtDesc();
}
