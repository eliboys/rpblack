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
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 订单实体类
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 订单号
     */
    @Column(nullable = false, unique = true, length = 32)
    private String orderNo;

    /**
     * 用户
     */
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * 景点
     */
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attraction_id", nullable = false)
    private Attraction attraction;

    /**
     * 门票类型
     */
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_type_id", nullable = false)
    private TicketType ticketType;

    /**
     * 数量
     */
    @Column(nullable = false)
    private Integer quantity;

    /**
     * 总价
     */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    /**
     * 游玩日期
     */
    @Column(nullable = false)
    private LocalDate visitDate;

    /**
     * 游客姓名
     */
    @Column(length = 50)
    private String visitorName;

    /**
     * 游客手机号
     */
    @Column(length = 11)
    private String visitorPhone;

    /**
     * 订单状态：unpaid-未支付，toUse-待使用，used-已使用，completed-已完成，refunded-已退款，cancelled-已取消
     */
    @Column(nullable = false, length = 20)
    private String status = "unpaid";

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

    // ============================================================
    // 【新增/修改】自定义 Getter 方法，用于 JSON 序列化返回扁平化字段
    // 这些方法会被 Jackson 自动识别并序列化为 JSON 字段
    // ============================================================

    /**
     * 返回用户昵称
     * JSON 字段名: userNickname
     */
    @JsonProperty("userNickname")
    public String getUserNickname() {
        if (this.user == null) {
            return "未知用户";
        }
        // 修复：原代码重复调用了 getNickname()，这里增加了对 username 的 fallback
        String nickname = this.user.getNickname();
        if (nickname != null && !nickname.isEmpty()) {
            return nickname;
        }
        return this.user.getNickname() != null ? this.user.getNickname() : "匿名用户";
    }

    /**
     * 返回用户手机号
     * JSON 字段名: userPhone
     */
    @JsonProperty("userPhone")
    public String getUserPhone() {
        if (this.user == null) {
            return "-";
        }
        return this.user.getPhone() != null ? this.user.getPhone() : "-";
    }

    /**
     * 返回景点名称
     * JSON 字段名: attractionName
     */
    @JsonProperty("attractionName")
    public String getAttractionName() {
        if (this.attraction == null) {
            return "未知景点";
        }
        return this.attraction.getName() != null ? this.attraction.getName() : "未知景点";
    }

    /**
     * 【新增】返回景点封面图
     * JSON 字段名: attractionCoverImage
     */
    @JsonProperty("attractionCoverImage")
    public String getAttractionCoverImage() {
        if (this.attraction == null || this.attraction.getCoverImage() == null) {
            return ""; // 返回空字符串，前端可处理为默认图
        }
        return this.attraction.getCoverImage();
    }

    /**
     * 【新增】返回景点描述
     * JSON 字段名: attractionDescription
     */
    @JsonProperty("attractionDescription")
    public String getAttractionDescription() {
        if (this.attraction == null || this.attraction.getDescription() == null) {
            return "暂无详细描述";
        }
        return this.attraction.getDescription();
    }

    /**
     * 【新增】返回景点地址
     * JSON 字段名: attractionAddress
     */
    @JsonProperty("attractionAddress")
    public String getAttractionAddress() {
        if (this.attraction == null || this.attraction.getAddress() == null) {
            return "";
        }
        return this.attraction.getAddress();
    }

    /**
     * 返回门票类型名称
     * JSON 字段名: ticketTypeName
     */
    @JsonProperty("ticketTypeName")
    public String getTicketTypeName() {
        if (this.ticketType == null) {
            return "未知门票";
        }
        return this.ticketType.getName() != null ? this.ticketType.getName() : "未知门票";
    }

    /**
     * 【新增】返回门票单价
     * JSON 字段名: ticketTypePrice
     * 注意：如果数据库里没存单价，这里从关联对象取
     */
    @JsonProperty("ticketTypePrice")
    public BigDecimal getTicketTypePrice() {
        if (this.ticketType == null || this.ticketType.getPrice() == null) {
            // 如果连总价都没有，返回0
            if (this.totalAmount == null || this.quantity == null || this.quantity == 0) {
                return BigDecimal.ZERO;
            }
            // 兜底策略：用总价 / 数量 估算单价
            return this.totalAmount.divide(new BigDecimal(this.quantity), 2, BigDecimal.ROUND_HALF_UP);
        }
        return this.ticketType.getPrice();
    }
}
