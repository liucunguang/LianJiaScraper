package cn.ctkqiang.lianjiascraper.models;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * 房源信息数据模型类（JPA 实体）
 * 
 * 用于存储和传输房源相关信息，支持数据库持久化
 * 
 * @author 钟智强
 * @version 2.0 (PostgreSQL 持久化版)
 */
@Entity
@Table(name = "house", uniqueConstraints = {
    @UniqueConstraint(columnNames = "detail_url")
})
public class House {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 500)
    private String title;

    @Column(length = 50)
    private String province;

    @Column(length = 100)
    private String district;

    @Column(length = 200)
    private String community;

    @Column(length = 500)
    private String address;

    @Column(name = "house_type", length = 100)
    private String houseType;

    @Column(length = 50)
    private String area;

    @Column(length = 100)
    private String floor;

    @Column(length = 50)
    private String orientation;

    @Column(length = 50)
    private String decoration;

    @Column(name = "total_price", length = 50)
    private String totalPrice;

    @Column(name = "unit_price", length = 50)
    private String unitPrice;

    // 兼容旧字段
    @Transient
    private String price;

    @Transient
    private String location;

    @Column(name = "image_url", columnDefinition = "TEXT")
    private String imageUrl;

    @Column(name = "detail_url", columnDefinition = "TEXT")
    private String detailUrl;

    @Column(columnDefinition = "TEXT")
    private String tags;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public House() {}

    /**
     * 兼容旧构造函数（爬虫使用）
     */
    public House(String title, String price, String location, String imageUrl, String url) {
        this.title = title;
        this.price = price;
        this.totalPrice = price;
        this.location = location;
        this.address = location;
        this.imageUrl = imageUrl;
        this.detailUrl = url;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (updatedAt == null) updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // === Getters & Setters ===

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getProvince() { return province; }
    public void setProvince(String province) { this.province = province; }

    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }

    public String getCommunity() { return community; }
    public void setCommunity(String community) { this.community = community; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getHouseType() { return houseType; }
    public void setHouseType(String houseType) { this.houseType = houseType; }

    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }

    public String getFloor() { return floor; }
    public void setFloor(String floor) { this.floor = floor; }

    public String getOrientation() { return orientation; }
    public void setOrientation(String orientation) { this.orientation = orientation; }

    public String getDecoration() { return decoration; }
    public void setDecoration(String decoration) { this.decoration = decoration; }

    public String getTotalPrice() { return totalPrice; }
    public void setTotalPrice(String totalPrice) { this.totalPrice = totalPrice; }

    public String getUnitPrice() { return unitPrice; }
    public void setUnitPrice(String unitPrice) { this.unitPrice = unitPrice; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getDetailUrl() { return detailUrl; }
    public void setDetailUrl(String detailUrl) { this.detailUrl = detailUrl; }

    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    // 兼容旧 getter/setter
    public String getPrice() { return price != null ? price : totalPrice; }
    public void setPrice(String price) { this.price = price; this.totalPrice = price; }

    public String getLocation() { return location != null ? location : address; }
    public void setLocation(String location) { this.location = location; this.address = location; }

    public String getUrl() { return detailUrl; }
    public void setUrl(String url) { this.detailUrl = url; }
}
