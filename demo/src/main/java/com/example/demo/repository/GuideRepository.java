package com.example.demo.repository;

import com.example.demo.entity.Guide;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 攻略Repository
 */
@Repository
public interface GuideRepository extends JpaRepository<Guide, Long> {

    /**
     * 根据用户ID查找攻略
     */
//    Page<Guide> findByUserId(Long userId, Pageable pageable);
    Page<Guide> findByUser_Id(Long userId, Pageable pageable);
    /**
     * 根据审核状态查找攻略
     */
    Page<Guide> findByAuditStatus(String auditStatus, Pageable pageable);

    /**
     * 搜索攻略（标题或作者昵称）
     */
    @Query("SELECT g FROM Guide g WHERE g.title LIKE %:keyword% OR g.user.nickname LIKE %:keyword%")
    Page<Guide> searchGuides(@Param("keyword") String keyword, Pageable pageable);

    /**
     * 根据状态查找攻略
     */
    Page<Guide> findByStatus(Integer status, Pageable pageable);

    /**
     * 查找推荐的攻略
     * 【修正】移除了多余的 Integer status 参数，因为方法名中没有 ByStatus
     */
    Page<Guide> findByIsRecommendedTrue(Pageable pageable);

    /**
     * 根据浏览量排序查找攻略
     */
    List<Guide> findTop10ByStatusOrderByViewCountDesc(Integer status);

    /**
     * 根据点赞数排序查找攻略
     */
    List<Guide> findTop10ByStatusOrderByLikeCountDesc(Integer status);

    /**
     * 统计攻略数
     */
    Long countByAuditStatus(String auditStatus);

    /**
     * 统计待审核攻略数
     */
    @Query("SELECT COUNT(g) FROM Guide g WHERE g.auditStatus = '待审核'")
    Long countPendingAudit();

    /**
     * 【修改】根据ID获取攻略详情，同时加载用户信息
     * 【重要】去掉了 "AND g.isDeleted = false"，因为字段已不存在
     */
    @Query("SELECT g FROM Guide g JOIN FETCH g.user WHERE g.id = :id")
    Optional<Guide> findByIdWithUser(@Param("id") Long id);

    /**
     * 【删除】下面的方法必须删除！因为它引用了不存在的 isDeleted 字段
     * Optional<Guide> findByIdAndIsDeletedFalse(Long id);
     */
}
