package com.labs.adserver;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
public interface CampaignRepository extends JpaRepository<Campaign, Long> {
    @Query(value = "SELECT * FROM campaigns WHERE category = :category AND active = true AND remaining_budget > 10.0 ORDER BY bid_amount DESC, RANDOM() LIMIT 3", nativeQuery = true)
    List<Campaign> findTopAdsByCategory(@Param("category") String category);
}
