package com.example.demo.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 用户收藏记录实体类
 * 描述：统一存储用户对景点、攻略等内容的收藏关系
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "favorites",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "target_type", "target_id"}, name = "uk_user_target"))
public class Favorite {

    /**
     * 主键ID
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 用户
     * 关联 users 表
     */
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * 收藏目标类型
     * 枚举值: ATTRACTION (景点), GUIDE (攻略)
     */
    @Column(nullable = false, length = 20)
    private String targetType;

    /**
     * 目标内容ID
     * 对应 attractions.id 或 guides.id
     */
    @Column(nullable = false)
    private Long targetId;

    /**
     * 创建时间
     */
    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createTime;


    /**
     * 返回用户昵称 (示例：如果需要直接在此处暴露用户信息)
     * JSON 字段名: userNickname
     * 注意：这会触发懒加载，确保调用前 user 已被 fetch
     */
    @JsonProperty("userNickname")
    public String getUserNickname() {
        if (this.user == null) {
            return "未知用户";
        }
        String nickname = this.user.getNickname();
        if (nickname != null && !nickname.isEmpty()) {
            return nickname;
        }
        return "匿名用户";
    }

    /**
     * 返回目标类型显示名称 (可选)
     * JSON 字段名: targetTypeText
     */
    @JsonProperty("targetTypeText")
    public String getTargetTypeText() {
        if ("ATTRACTION".equals(this.targetType)) {
            return "景点";
        } else if ("GUIDE".equals(this.targetType)) {
            return "攻略";
        }
        return this.targetType;
    }
}
