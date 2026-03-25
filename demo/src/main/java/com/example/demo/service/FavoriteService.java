package com.example.demo.service;

import com.example.demo.entity.Favorite;
import com.example.demo.entity.Guide;
import com.example.demo.repository.FavoriteRepository;
import com.example.demo.repository.GuideRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class FavoriteService {

    @Autowired
    private FavoriteRepository favoriteRepository;

    @Autowired
    private GuideRepository guideRepository;

    /**
     * 切换收藏状态
     * @param userId 用户ID
     * @param targetType 类型 (GUIDE / ATTRACTION)
     * @param targetId 目标ID
     * @return true: 收藏成功 (新增), false: 取消收藏 (删除)
     */
    @Transactional
    public boolean toggleFavorite(Long userId, String targetType, Long targetId) {
        // 1. 检查是否存在
        Favorite existing = favoriteRepository
                .findByUserIdAndTargetTypeAndTargetId(userId, targetType, targetId)
                .orElse(null);

        if (existing != null) {
            // 2. 存在则删除
            favoriteRepository.delete(existing);
            return false; // 当前状态：未收藏
        } else {
            // 3. 不存在则新增
            Favorite newFavorite = new Favorite();
            // 注意：这里我们可以只设 userId，或者设完整的 User 对象。
            // 如果只设 userId，需要实体类支持 @JoinColumn(insertable=false, updatable=false) 或者使用 setId 的方式，
            // 但更标准的做法是：既然实体类是 @ManyToOne(user)，最好传入 User 对象，或者利用 JPA 的引用功能。

            // 【优化方案】：为了不触发额外的 User 查询，我们可以创建一个仅包含 ID 的 User 引用对象
            com.example.demo.entity.User userRef = new com.example.demo.entity.User();
            userRef.setId(userId);
            newFavorite.setUser(userRef);

            newFavorite.setTargetType(targetType);
            newFavorite.setTargetId(targetId);
            // createTime 由 @CreationTimestamp 自动处理

            favoriteRepository.save(newFavorite);
            return true; // 当前状态：已收藏
        }
    }

    public boolean isFavorited(Long userId, String targetType, Long targetId) {
        return favoriteRepository.existsByUserIdAndTargetTypeAndTargetId(userId, targetType, targetId);
    }

    /**
     * 获取用户收藏的攻略列表 (不分页，全量返回)
     *
     * 逻辑：
     * 1. 从 favorites 表查出该用户所有 GUIDE 类型的记录 (按创建时间倒序)。
     * 2. 提取 targetId 列表。
     * 3. 批量查询 Guide 实体。
     * 4. 按收藏时间顺序重组列表并返回。
     */
    @Transactional(readOnly = true)
    public List<Guide> getFavoriteGuidesByUserId(Long userId) {
        // 1. 查询所有收藏记录 (按 createTime 倒序，确保最新的收藏在前面)
        // 需要在 Repository 中定义一个带排序的查询方法
        List<Favorite> favorites = favoriteRepository.findByUserIdAndTargetTypeOrderByCreateTimeDesc(
                userId, "GUIDE");

        if (favorites.isEmpty()) {
            return new ArrayList<>();
        }

        // 2. 提取目标 ID 列表
        List<Long> guideIds = favorites.stream()
                .map(Favorite::getTargetId)
                .collect(Collectors.toList());

        // 3. 批量查询攻略详情
        List<Guide> guides = guideRepository.findAllById(guideIds);

        // 4. 【关键】保持顺序：按照收藏时间的顺序排列攻略
        // 构建 ID -> Guide 的映射
        Map<Long, Guide> guideMap = guides.stream()
                .collect(Collectors.toMap(Guide::getId, g -> g));

        // 按照 favorites 列表的顺序（即收藏时间倒序）重组 guides
        return favorites.stream()
                .map(fav -> guideMap.get(fav.getTargetId()))
                .filter(Objects::nonNull) // 过滤掉已被删除的攻略
                .collect(Collectors.toList());
    }
    /**
     * 新增：获取某条攻略的收藏总数
     */
    public long getFavoriteCount(Long targetId, String targetType) {
        return favoriteRepository.countByTargetIdAndTargetType(targetId, targetType);
    }
}
