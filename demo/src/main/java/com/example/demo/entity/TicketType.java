package com.example.demo.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 门票类型实体类
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "ticket_types")
public class TicketType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 所属景点
     */
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attraction_id", nullable = false)
    private Attraction attraction;

    // 2. 添加一个虚拟的 Getter 方法，专门用于 JSON 输出
    // 这样 JSON 里会有一个 "attractionId" 字段
    @JsonProperty("attractionId")
    public Long getAttractionIdForJson() {
        if (this.attraction == null) return null;
        return this.attraction.getId();
    }

    // 3. 如果需要景点名称，也可以加一个 (注意：这可能会触发懒加载查询)
    @JsonProperty("attractionName")
    public String getAttractionNameForJson() {
        if (this.attraction == null) return null;
        // 确保在 Service 层已经初始化了 attraction 对象，否则这里可能报错或查不到
        return this.attraction.getName();
    }
    // 专门用于接收 JSON 中的 attractionId 字段
    @JsonProperty("attractionId")
    public void setAttractionId(Long attractionId) {
        if (attractionId != null) {
            // 创建一个轻量级的代理对象，JPA 保存时会自动识别为外键引用
            Attraction proxy = new Attraction();
            proxy.setId(attractionId);
            this.attraction = proxy;
        }}
    /**
     * 门票名称
     */
    @Column(nullable = false, length = 100)
    private String name;

    /**
     * 描述
     */
    @Column(columnDefinition = "TEXT")
    private String description;

    /**
     * 价格
     */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    /**
     * 库存
     */
    @Column(nullable = false)
    private Integer stock;

    /**
     * 状态：0-下架，1-上架
     */
    @Column(nullable = false)
    private Integer status = 1;

    /**
     * 排序
     */
    @Column
    private Integer sort = 0;

    /**
     * 创建时间
     */
    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updateTime;
}
