package com.example.demo.repository;

import com.example.demo.entity.Favorite;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    /**
     * 根据 用户ID、目标类型、目标ID 查找收藏记录
     * Spring Data JPA 会自动关联 user_id 字段
     */
    Optional<Favorite> findByUserIdAndTargetTypeAndTargetId(Long userId, String targetType, Long targetId);

    /**
     * 判断是否存在
     */
    boolean existsByUserIdAndTargetTypeAndTargetId(Long userId, String targetType, Long targetId);

    /**
     * 删除收藏
     */
    void deleteByUserIdAndTargetTypeAndTargetId(Long userId, String targetType, Long targetId);
    /**
     * 根据用户ID和类型查询所有收藏记录，并按创建时间倒序排列
     */
    List<Favorite> findByUserIdAndTargetTypeOrderByCreateTimeDesc(Long userId, String targetType);
    // 统计某目标下的收藏总数
    long countByTargetIdAndTargetType(Long targetId, String targetType);
}
