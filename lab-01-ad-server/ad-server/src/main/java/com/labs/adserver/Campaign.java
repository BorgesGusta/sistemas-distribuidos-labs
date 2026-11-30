package com.labs.adserver;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity @Table(name = "campaigns")
public class Campaign {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "advertiser_name") private String advertiserName;
    private String category;
    @Column(name = "bid_amount") private BigDecimal bidAmount;
    @Column(name = "remaining_budget") private BigDecimal remainingBudget;
    private Boolean active;
    public Long getId() { return id; }
    public String getAdvertiserName() { return advertiserName; }
    public String getCategory() { return category; }
    public BigDecimal getBidAmount() { return bidAmount; }
    public BigDecimal getRemainingBudget() { return remainingBudget; }
    public Boolean getActive() { return active; }
}
