package com.foodfusion.app.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "restaurants")
public class Restaurant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 140)
    private String name;

    @Column(nullable = false, unique = true, length = 160)
    private String slug;

    @Column(length = 220)
    private String tagline;

    @Column(nullable = false, length = 200)
    private String cuisines; // Comma-separated e.g. "Biryani, North Indian, Mughlai"

    @Column(nullable = false, length = 80)
    private String city;

    @Column(nullable = false, length = 100)
    private String locality;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(nullable = false)
    private Double rating = 4.2;

    @Column(nullable = false)
    private Integer ratingCount = 120;

    @Column(nullable = false)
    private Integer deliveryTimeMins = 30;

    @Column(nullable = false)
    private Integer costForTwo = 500;

    @Column(nullable = false, length = 500)
    private String imageUrl;

    @Column(length = 500)
    private String bannerUrl;

    @Column(nullable = false)
    private boolean pureVeg = false;

    @Column(nullable = false)
    private boolean open = true;

    @Column(length = 120)
    private String offerText;

    @Column(nullable = false)
    private boolean featured = false;

    @Column(nullable = false)
    private boolean promoted = false;

    @Column(nullable = false)
    private Double distanceKm = 2.4;

    @Column(length = 80)
    private String openHours = "10:00 AM - 11:30 PM";

    @Column(nullable = false, columnDefinition = "boolean default true")
    private boolean diningAvailable = true;

    @Column(nullable = false, columnDefinition = "boolean default true")
    private boolean goldPartner = true;

    @OneToMany(mappedBy = "restaurant", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MenuItem> menuItems = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getTagline() { return tagline; }
    public void setTagline(String tagline) { this.tagline = tagline; }
    public String getCuisines() { return cuisines; }
    public void setCuisines(String cuisines) { this.cuisines = cuisines; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getLocality() { return locality; }
    public void setLocality(String locality) { this.locality = locality; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }
    public Integer getRatingCount() { return ratingCount; }
    public void setRatingCount(Integer ratingCount) { this.ratingCount = ratingCount; }
    public Integer getDeliveryTimeMins() { return deliveryTimeMins; }
    public void setDeliveryTimeMins(Integer deliveryTimeMins) { this.deliveryTimeMins = deliveryTimeMins; }
    public Integer getCostForTwo() { return costForTwo; }
    public void setCostForTwo(Integer costForTwo) { this.costForTwo = costForTwo; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getBannerUrl() { return bannerUrl; }
    public void setBannerUrl(String bannerUrl) { this.bannerUrl = bannerUrl; }
    public boolean isPureVeg() { return pureVeg; }
    public void setPureVeg(boolean pureVeg) { this.pureVeg = pureVeg; }
    public boolean isOpen() { return open; }
    public void setOpen(boolean open) { this.open = open; }
    public String getOfferText() { return offerText; }
    public void setOfferText(String offerText) { this.offerText = offerText; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public boolean isPromoted() { return promoted; }
    public void setPromoted(boolean promoted) { this.promoted = promoted; }
    public Double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(Double distanceKm) { this.distanceKm = distanceKm; }
    public String getOpenHours() { return openHours; }
    public void setOpenHours(String openHours) { this.openHours = openHours; }
    public boolean isDiningAvailable() { return diningAvailable; }
    public void setDiningAvailable(boolean diningAvailable) { this.diningAvailable = diningAvailable; }
    public boolean isGoldPartner() { return goldPartner; }
    public void setGoldPartner(boolean goldPartner) { this.goldPartner = goldPartner; }
    public List<MenuItem> getMenuItems() { return menuItems; }
    public void setMenuItems(List<MenuItem> menuItems) { this.menuItems = menuItems; }
}
