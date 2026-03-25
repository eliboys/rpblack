package com.example.demo.controller;

import com.example.demo.common.ApiResponse;
import com.example.demo.entity.*;
import com.example.demo.request.*;
import com.example.demo.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/**
 * 公开API Controller
 * 提供给小程序使用的公开接口
 */
@Tag(name = "公开接口", description = "小程序端公开API接口")
@RestController
@RequestMapping("/api/public")
@CrossOrigin(origins = "*")
public class PublicController {

    @Autowired
    private UserService userService;

    @Autowired
    private AttractionService attractionService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private GuideService guideService;

    @Autowired
    private CommentService commentService;

    @Autowired
    private BannerService bannerService;

    @Autowired
    private TicketTypeService ticketTypeService;

    @Autowired
    private FavoriteService favoriteService;


    // ==================== 用户认证相关 ====================

    @Operation(summary = "用户登录", description = "用户通过手机号登录")
    @PostMapping("/user/login")
    public ApiResponse<Map<String, Object>> login(@RequestBody Map<String, String> request) {
        String phone = request.get("phone");
        String rawPassword = request.get("password");

        if (phone == null || phone.trim().isEmpty()) {
            return ApiResponse.error("手机号不能为空");
        }
        if (rawPassword == null || rawPassword.trim().isEmpty()) {
            return ApiResponse.error("密码不能为空");
        }

        Optional<User> userOpt = userService.getUserByPhone(phone.trim());
        if (!userOpt.isPresent()) {
            return ApiResponse.error("用户名或密码错误");
        }
        User user = userOpt.get();

        if (user.getStatus() != null && user.getStatus() == 0) {
            return ApiResponse.error("账号已被禁用，请联系管理员");
        }

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        boolean isPasswordValid = encoder.matches(rawPassword, user.getPassword());

        if (!isPasswordValid) {
            return ApiResponse.error("用户名或密码错误");
        }

        String token = "TOKEN_" + System.currentTimeMillis() + "_" + user.getId();

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);

        Map<String, Object> userData = new HashMap<>();
        userData.put("id", user.getId());
        userData.put("phone", user.getPhone());
        userData.put("nickname", user.getNickname());
        userData.put("avatar", user.getAvatar());
        userData.put("gender", user.getGender());
        userData.put("status", user.getStatus());
        userData.put("birthday", user.getBirthday());

        result.put("user", userData);

        return ApiResponse.success(result);
    }

    @Operation(summary = "用户注册", description = "用户注册")
    @PostMapping("/user/register")
    public ApiResponse<?> register(@RequestBody User user) {
        if (user.getPhone() == null || user.getPhone().isEmpty()) {
            return ApiResponse.error("手机号不能为空");
        }
        if (user.getPassword() == null || user.getPassword().length() < 6) {
            return ApiResponse.error("密码长度至少为6位");
        }

        Optional<User> existingUserOpt = userService.getUserByPhone(user.getPhone());
        if (existingUserOpt.isPresent()) {
            return ApiResponse.error("该手机号已被注册");
        }

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String encodedPassword = encoder.encode(user.getPassword());
        user.setPassword(encodedPassword);

        if (user.getNickname() == null || user.getNickname().isEmpty()) {
            String phoneSuffix = user.getPhone().length() > 7 ? user.getPhone().substring(7) : user.getPhone();
            user.setNickname("用户" + phoneSuffix);
        }

        if (user.getAvatar() == null) {
            user.setAvatar("/static/avatar/default.png");
        }
        if (user.getStatus() == null) {
            user.setStatus(1);
        }

        User newUser = userService.createUser(user);

        if (newUser != null && newUser.getId() != null) {
            Map<String, Object> result = new HashMap<>();
            result.put("id", newUser.getId());
            result.put("phone", newUser.getPhone());
            result.put("nickname", newUser.getNickname());
            result.put("avatar", newUser.getAvatar());
            result.put("status", newUser.getStatus());
            return ApiResponse.success(result);
        } else {
            return ApiResponse.error("注册失败");
        }
    }

    @Operation(summary = "获取用户信息", description = "根据token获取用户信息")
    @GetMapping("/user/info")
    public ApiResponse<User> getUserInfo(
            @Parameter(description = "用户ID") @RequestParam Long userId) {
        return userService.getUserById(userId)
                .map(ApiResponse::success)
                .orElse(ApiResponse.error("用户不存在"));
    }

    @Operation(summary = "更新用户信息", description = "更新用户头像、昵称等信息")
    @PutMapping("/user/info")
    public ApiResponse<User> updateUserInfo(@RequestBody User frontendUser) {
        if (frontendUser.getId() == null) {
            return ApiResponse.error("用户ID不能为空");
        }

        Optional<User> existingUserOpt = userService.getUserById(frontendUser.getId());
        if (!existingUserOpt.isPresent()) {
            return ApiResponse.error("用户不存在");
        }

        User existingUser = existingUserOpt.get();

        if (frontendUser.getNickname() != null) {
            existingUser.setNickname(frontendUser.getNickname());
        }
        if (frontendUser.getPhone() != null) {
            existingUser.setPhone(frontendUser.getPhone());
        }
        if (frontendUser.getGender() != null) {
            existingUser.setGender(frontendUser.getGender());
        }
        if (frontendUser.getAvatar() != null) {
            existingUser.setAvatar(frontendUser.getAvatar());
        }
        if (frontendUser.getBirthday() != null) {
            existingUser.setBirthday(frontendUser.getBirthday());
        }
        if (frontendUser.getStatus() != null) {
            existingUser.setStatus(frontendUser.getStatus());
        }

        User updatedUser = userService.updateUser(existingUser.getId(), existingUser);
        return ApiResponse.success(updatedUser);
    }

    @Operation(summary = "修改登录密码", description = "用户验证原密码后设置新密码")
    @PutMapping("/user/password")
    public ApiResponse<Void> updatePassword(@RequestBody Map<String, String> request) {
        String idStr = request.get("id");
        String oldPassword = request.get("oldPassword");
        String newPassword = request.get("newPassword");

        System.out.println("=== 收到修改密码请求 ===");
        System.out.println("Raw Request Map: " + request);

        if (idStr == null || idStr.trim().isEmpty()) {
            return ApiResponse.error("用户ID不能为空");
        }
        if (oldPassword == null || oldPassword.trim().isEmpty()) {
            return ApiResponse.error("原密码不能为空");
        }
        if (newPassword == null || newPassword.length() < 6) {
            return ApiResponse.error("新密码长度至少为6位");
        }

        Long userId;
        try {
            userId = Long.parseLong(idStr);
        } catch (NumberFormatException e) {
            return ApiResponse.error("无效的用户ID");
        }

        Optional<User> userOpt = userService.getUserById(userId);
        if (!userOpt.isPresent()) {
            return ApiResponse.error("用户不存在");
        }
        User user = userOpt.get();

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        if (!encoder.matches(oldPassword, user.getPassword())) {
            return ApiResponse.error("原密码错误");
        }

        if (encoder.matches(newPassword, user.getPassword())) {
            return ApiResponse.error("新密码不能与原密码相同");
        }

        String encodedNewPassword = encoder.encode(newPassword);
        User updatedUser = userService.updatePassword(userId, encodedNewPassword);

        if (updatedUser != null) {
            return ApiResponse.success();
        } else {
            return ApiResponse.error("密码修改失败");
        }
    }

    // ==================== 景点相关 ====================

    @Operation(summary = "获取景点列表", description = "分页获取景点列表")
    @GetMapping("/attractions")
    public ApiResponse<Page<Attraction>> getAttractions(
            @Parameter(description = "搜索关键词") @RequestParam(required = false) String keyword,
            @Parameter(description = "分类") @RequestParam(required = false) String category,
            @Parameter(description = "排序：default-默认，price_asc-价格升序， -价格降序，rating-评分，booking_desc-预订量降序") @RequestParam(defaultValue = "default") String sortBy,
            @Parameter(description = "页码") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") int size) {
        Sort sort = getSort(sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Attraction> attractions = attractionService.getAttractions(keyword, category, 1, pageable);
        return ApiResponse.success(attractions);
    }

    private Sort getSort(String sortBy) {
        switch (sortBy) {
            case "price_asc":
                return Sort.by("minPrice").ascending();
            case "price_desc":
                return Sort.by("minPrice").descending();
            case "rating":
                return Sort.by("rating").descending();
            case "booking_desc":
                return Sort.by("bookingCount").descending();
            default:
                return Sort.by("id").ascending();
        }
    }

    @Operation(summary = "获取热门景点", description = "获取热门景点（按预订量排序）")
    @GetMapping("/attractions/hot")
    public ApiResponse<List<Attraction>> getHotAttractions(
            @Parameter(description = "返回数量") @RequestParam(defaultValue = "8") int limit) {
        Sort sort = Sort.by("bookingCount").descending();
        Pageable pageable = PageRequest.of(0, limit, sort);
        Page<Attraction> attractions = attractionService.getAttractions(null, null, 1, pageable);
        return ApiResponse.success(attractions.getContent());
    }

    @Operation(summary = "获取推荐景点", description = "获取推荐景点（按评分排序）")
    @GetMapping("/attractions/recommend")
    public ApiResponse<List<Attraction>> getRecommendAttractions(
            @Parameter(description = "返回数量") @RequestParam(defaultValue = "10") int limit) {
        Sort sort = Sort.by("rating").descending();
        Pageable pageable = PageRequest.of(0, limit, sort);
        Page<Attraction> attractions = attractionService.getAttractions(null, null, 1, pageable);
        return ApiResponse.success(attractions.getContent());
    }

    @Operation(summary = "获取景点详情", description = "根据景点ID获取详情")
    @GetMapping("/attractions/{id}")
    public ApiResponse<Attraction> getAttractionDetail(
            @Parameter(description = "景点ID") @PathVariable Long id) {
        Optional<Attraction> attractionOpt = attractionService.getAttractionById(id);
        if (!attractionOpt.isPresent()) {
            return ApiResponse.error("景点不存在");
        }
        Attraction attraction = attractionOpt.get();
        attraction.setViewCount((attraction.getViewCount() != null ? attraction.getViewCount() : 0) + 1);
        attractionService.updateAttraction(id, attraction);
        return ApiResponse.success(attraction);
    }

    @Operation(summary = "获取景点门票类型", description = "获取指定景点的门票类型")
    @GetMapping("/attractions/{id}/tickets")
    public ApiResponse<List<TicketType>> getAttractionTickets(
            @Parameter(description = "景点ID") @PathVariable Long id) {
        List<TicketType> tickets = attractionService.getAttractionById(id)
                .map(Attraction::getTicketTypes)
                .orElse(Collections.emptyList());
        return ApiResponse.success(tickets);
    }

    // ==================== 订单相关 ====================

    @Operation(summary = "创建订单", description = "用户创建订单")
    @PostMapping("/orders")
    public ApiResponse<Order> createOrder(@RequestBody OrderRequest request) {
        try {
            if (request.getUserId() == null) return ApiResponse.error("用户ID不能为空");
            if (request.getAttractionId() == null) return ApiResponse.error("景点ID不能为空");
            if (request.getTicketTypeId() == null) return ApiResponse.error("门票类型ID不能为空");
            if (request.getQuantity() == null || request.getQuantity() <= 0) return ApiResponse.error("数量必须大于0");
            if (request.getVisitDate() == null) return ApiResponse.error("游玩日期不能为空");
            if (request.getVisitorName() == null || request.getVisitorName().trim().isEmpty()) return ApiResponse.error("游客姓名不能为空");
            if (request.getVisitorPhone() == null || request.getVisitorPhone().trim().isEmpty()) return ApiResponse.error("游客手机号不能为空");

            Optional<User> userOpt = userService.getUserById(request.getUserId());
            if (!userOpt.isPresent()) return ApiResponse.error("用户不存在");

            if (!attractionService.getAttractionById(request.getAttractionId()).isPresent()) return ApiResponse.error("景点不存在");

            Optional<TicketType> ticketTypeOpt = ticketTypeService.getTicketTypeById(request.getTicketTypeId());
            if (!ticketTypeOpt.isPresent()) return ApiResponse.error("门票类型不存在");

            Order order = new Order();
            order.setUser(userOpt.get());
            order.setAttraction(attractionService.getAttractionById(request.getAttractionId()).get());
            order.setTicketType(ticketTypeOpt.get());
            order.setQuantity(request.getQuantity());
            order.setVisitDate(request.getVisitDate());
            order.setVisitorName(request.getVisitorName());
            order.setVisitorPhone(request.getVisitorPhone());

            BigDecimal unitPrice = ticketTypeOpt.get().getPrice();
            order.setTotalAmount(unitPrice.multiply(BigDecimal.valueOf(request.getQuantity())));
            order.setStatus("unpaid");

            Order createdOrder = orderService.createOrder(order);
            return ApiResponse.success(createdOrder);
        } catch (Exception e) {
            return ApiResponse.error("创建订单失败: " + e.getMessage());
        }
    }

    @Operation(summary = "获取我的订单", description = "获取当前用户的订单列表")
    @GetMapping("/orders/my")
    public ApiResponse<Page<Order>> getMyOrders(
            @Parameter(description = "用户ID") @RequestParam Long userId,
            @Parameter(description = "订单状态") @RequestParam(required = false) String status,
            @Parameter(description = "页码") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page, size);
        Page<Order> orders;

        if (status != null && !status.isEmpty()) {
            orders = orderService.getOrdersByUserIdAndStatus(userId, status, pageable);
        } else {
            orders = orderService.getOrdersByUserId(userId, pageable);
        }
        return ApiResponse.success(orders);
    }

    @Operation(summary = "获取订单详情", description = "根据订单ID获取详情")
    @GetMapping("/orders/{id}")
    public ApiResponse<Order> getOrderDetail(
            @Parameter(description = "订单ID") @PathVariable Long id) {
        return orderService.getOrderById(id)
                .map(ApiResponse::success)
                .orElse(ApiResponse.error("订单不存在"));
    }

    @Operation(summary = "取消订单", description = "取消未支付的订单")
    @PutMapping("/orders/{id}/cancel")
    public ApiResponse<Order> cancelOrder(
            @Parameter(description = "订单ID") @PathVariable Long id) {
        Order order = orderService.updateOrderStatus(id, "cancelled");
        if (order != null) {
            return ApiResponse.success(order);
        }
        return ApiResponse.error("订单不存在");
    }

    @Operation(summary = "更新订单状态", description = "用于模拟支付成功或申请退款")
    @PutMapping("/orders/{id}/status")
    public ApiResponse<Order> updateOrderStatus(
            @Parameter(description = "订单ID") @PathVariable Long id,
            @RequestBody Map<String, String> params) {

        String newStatus = params.get("status");
        if (newStatus == null || newStatus.trim().isEmpty()) {
            return ApiResponse.error("状态不能为空");
        }

        List<String> allowedStatuses = Arrays.asList("unpaid", "toUse", "used", "completed", "refunded", "cancelled");
        if (!allowedStatuses.contains(newStatus)) {
            return ApiResponse.error("非法的状态值: " + newStatus);
        }

        Order updatedOrder = orderService.updateOrderStatus(id, newStatus);
        if (updatedOrder != null) {
            return ApiResponse.success(updatedOrder);
        } else {
            return ApiResponse.error("订单不存在或更新失败");
        }
    }

    // ==================== 游记相关 ====================

    @Operation(summary = "获取攻略列表", description = "获取已审核通过的攻略列表")
    @GetMapping("/guides")
    public ApiResponse<Page<Guide>> getGuides(
            @Parameter(description = "搜索关键词") @RequestParam(required = false) String keyword,
            @Parameter(description = "页码") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Guide> guides = guideService.getGuides(keyword, "已通过", 1, pageable);
        return ApiResponse.success(guides);
    }

    @Operation(summary = "获取游记详情", description = "根据游记ID获取详情 (公开接口，无需登录)")
    @GetMapping("/guides/{id}")
    public ApiResponse<Map<String, Object>> getGuideDetail(
            @Parameter(description = "游记ID") @PathVariable Long id) {

        try {
            if (id == null || id <= 0) {
                return ApiResponse.error("游记ID无效");
            }

            // 1. 获取攻略及关联用户信息
            Optional<Guide> guideOpt = guideService.getGuideByIdWithUser(id);
            if (!guideOpt.isPresent()) {
                return ApiResponse.error("游记不存在");
            }
            Guide guide = guideOpt.get();

            // 2. 校验状态 (只有已发布的才能看)
            if (guide.getStatus() == null || guide.getStatus() != 1) {
                return ApiResponse.error("游记已下架或未审核");
            }

            // 3. 异步或同步增加浏览量 (建议异步，这里简化为同步)
            guideService.incrementViewCount(id);

            // 4. 构建返回数据 (只包含攻略本身信息)
            Map<String, Object> guideData = new HashMap<>();
            guideData.put("id", guide.getId());
            guideData.put("title", guide.getTitle());
            guideData.put("content", guide.getContent());
            guideData.put("coverImage", guide.getCoverImage());
            guideData.put("createTime", guide.getCreateTime());
            guideData.put("viewCount", guide.getViewCount());
            guideData.put("likeCount", guide.getLikeCount());

            // 5. 组装用户信息
            User user = guide.getUser();
            if (user != null) {
                Map<String, Object> userData = new HashMap<>();
                userData.put("id", user.getId());
                userData.put("nickname", user.getNickname());
                userData.put("avatar", user.getAvatar());
                guideData.put("user", userData);
            } else {
                guideData.put("user", null);
            }

            // 6. 组装景点信息
            if (guide.getAttractionId() != null) {
                attractionService.getAttractionById(guide.getAttractionId()).ifPresent(attraction -> {
                    Map<String, Object> attractionData = new HashMap<>();
                    attractionData.put("id", attraction.getId());
                    attractionData.put("name", attraction.getName());
                    attractionData.put("address", attraction.getAddress()); // 确保字段名对应
                    attractionData.put("rating", attraction.getRating());
                    attractionData.put("category", attraction.getCategory());
                    attractionData.put("minPrice", attraction.getMinPrice());
                    attractionData.put("coverImage", attraction.getCoverImage());
                    guideData.put("attraction", attractionData);
                });
            } else {
                guideData.put("attraction", null);
            }

            return ApiResponse.success(guideData);

        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("系统错误: " + e.getMessage());
        }
    }


    @Operation(summary = "发布游记", description = "用户发布新游记")
    @PostMapping("/guides")
    public ApiResponse<Guide> createGuide(@Valid @RequestBody GuideCreateRequest request) {
        Guide created = guideService.createGuide(request);
        return ApiResponse.success(created);
    }

    @Operation(summary = "点赞游记", description = "点赞或取消点赞")
    @PostMapping("/guides/{id}/like")
    public ApiResponse<Void> likeGuide(
            @Parameter(description = "游记ID") @PathVariable Long id) {
        // 简单实现：只加不减，实际项目需要判断是否已赞
        Optional<Guide> guideOpt = guideService.getGuideById(id);
        if (guideOpt.isPresent()) {
            Guide guide = guideOpt.get();
            guide.setLikeCount((guide.getLikeCount() != null ? guide.getLikeCount() : 0) + 1);
            guideService.updateGuide(id, guide);
            return ApiResponse.success();
        }
        return ApiResponse.error("游记不存在");
    }
    @Operation(summary = "获取指定用户的攻略列表", description = "用于个人中心，展示某用户发布的所有攻略")
    @GetMapping("/guides/user/{userId}")
    public ApiResponse<Page<Guide>> getGuidesByUserId(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") int size) {

        try {
            if (userId == null || userId <= 0) {
                return ApiResponse.error("用户ID无效");
            }

            Pageable pageable = PageRequest.of(page, size);
            Page<Guide> guides = guideService.getGuidesByUserId(userId, pageable);

            return ApiResponse.success(guides);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("获取用户攻略列表失败: " + e.getMessage());
        }
    }

    @Operation(summary = "删除游记", description = "物理删除游记及其关联数据，不可恢复")
    @DeleteMapping("/guides/{id}")
    public ApiResponse<Void> deleteGuide(
            @Parameter(description = "游记ID") @PathVariable Long id) {

        try {
            if (id == null || id <= 0) {
                return ApiResponse.error("游记ID无效");
            }

            // 【核心修改】直接调用 Service 层进行删除
            // Service 内部已经包含了 existsById 检查以及子表数据的清理逻辑
            boolean deleted = guideService.deleteGuide(id);

            if (deleted) {
                return ApiResponse.success();
            } else {
                // 如果返回 false，说明记录不存在（或已被删除）
                return ApiResponse.error("游记不存在或删除失败");
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("删除操作发生异常: " + e.getMessage());
        }
    }

    // ==================== 收藏列表相关 ====================
    @Operation(summary = "检查收藏状态", description = "判断当前用户是否已收藏指定攻略")
    @GetMapping("/favorites/check")
    public ApiResponse<Map<String, Object>> checkFavoriteStatus(
            @Parameter(description = "用户ID") @RequestParam Long userId,
            @Parameter(description = "目标ID (攻略ID)") @RequestParam Long targetId,
            @Parameter(description = "类型 (GUIDE)") @RequestParam(defaultValue = "GUIDE") String targetType) {

        try {
            if (userId == null || targetId == null) {
                return ApiResponse.error("参数无效");
            }

            boolean isFavorited = favoriteService.isFavorited(userId,  targetType,targetId);

            Map<String, Object> result = new HashMap<>();
            result.put("isFavorited", isFavorited);

            return ApiResponse.success(result);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("检查收藏状态失败: " + e.getMessage());
        }
    }

    @Operation(summary = "切换收藏状态", description = "收藏或取消收藏攻略/景点")
    @PostMapping("/favorites/toggle")
    public ApiResponse<Map<String, Object>> toggleFavorite(
            @Parameter(description = "用户ID") @RequestParam Long userId,
            @Parameter(description = "目标ID") @RequestParam Long targetId,
            @Parameter(description = "目标类型 (GUIDE 或 ATTRACTION)") @RequestParam String targetType) {
        // 去掉 defaultValue，强制前端传，或者确保默认值是 GUIDE

        try {
            if (userId == null || targetId == null || targetType == null) {
                return ApiResponse.error("参数无效");
            }

            boolean nowFavorited = favoriteService.toggleFavorite(userId, targetType, targetId);

            Map<String, Object> result = new HashMap<>();
            result.put("isFavorited", nowFavorited);
            result.put("message", nowFavorited ? "收藏成功" : "已取消收藏");

            return ApiResponse.success(result);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("操作失败: " + e.getMessage());
        }
    }

    @Operation(summary = "获取用户收藏的攻略列表", description = "获取指定用户收藏的所有攻略（不分页）")
    @GetMapping("/favorites/guides/list/{userId}")
    public ApiResponse<List<Guide>> getUserFavoriteGuides(
            @Parameter(description = "用户ID") @PathVariable Long userId) {

        try {
            if (userId == null || userId <= 0) {
                return ApiResponse.error("用户ID无效");
            }

            // 调用 Service 获取列表
            List<Guide> favoriteGuides = favoriteService.getFavoriteGuidesByUserId(userId);

            return ApiResponse.success(favoriteGuides);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("获取收藏攻略列表失败: " + e.getMessage());
        }
    }
    /**
     * 新增：获取收藏总数
     * 请求示例：GET /favorites/count?targetId=1&targetType=GUIDE
     */
    @Operation(summary = "获取收藏总数", description = "统计某条攻略或景点被收藏的总次数")
    @GetMapping("/favorites/count") // 路径变为 /favorites/count
    public ApiResponse<Long> getFavoriteCount(
            @Parameter(description = "目标ID (攻略ID或景点ID)") @RequestParam Long targetId,
            @Parameter(description = "目标类型 (GUIDE 或 ATTRACTION)") @RequestParam(defaultValue = "GUIDE") String targetType) {

        try {
            if (targetId == null) {
                return ApiResponse.error("目标ID不能为空");
            }

            // 调用 Service 统计数量
            long count = favoriteService.getFavoriteCount(targetId, targetType);

            // 直接返回数字，包装在 ApiResponse 中
            // 返回结构示例：{ code: 200, msg: "success", data: 15 }
            return ApiResponse.success(count);

        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error("统计收藏数量失败: " + e.getMessage());
        }
    }

    // ==================== 评论相关 ====================

    @Operation(summary = "获取游记评论", description = "获取指定游记的评论列表")
    @GetMapping("/comments")
    public ApiResponse<List<Comment>> getComments(
            @Parameter(description = "游记ID") @RequestParam Long guideId) {
        Pageable pageable = PageRequest.of(0, 100);
        Page<Comment> commentPage = commentService.getCommentsByGuideId(guideId, pageable);
        return ApiResponse.success(commentPage.getContent());
    }
    @Operation(summary = "获取游记评论", description = "分页获取指定游记的已审核评论列表及总数")
    @GetMapping("/comments2")
    public ApiResponse<Map<String, Object>> getComments(
            @Parameter(description = "游记ID") @RequestParam Long guideId,
            @Parameter(description = "页码 (从0开始)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int size) {

        // 构建分页参数
        Pageable pageable = PageRequest.of(page, size);

        // 调用 Service 获取 Page 对象
        Page<Comment> commentPage = commentService.getCommentsByGuideId2(guideId, pageable);

        // 封装返回结果
        Map<String, Object> result = new HashMap<>();
        result.put("list", commentPage.getContent());      // 当前页的评论列表
        result.put("total", commentPage.getTotalElements()); // 总记录数
        result.put("page", commentPage.getNumber());       // 当前页码 (可选)
        result.put("size", commentPage.getSize());         // 每页大小 (可选)
        result.put("totalPages", commentPage.getTotalPages()); // 总页数 (可选)

        return ApiResponse.success(result);
    }


    @Operation(summary = "发表评论", description = "用户发表评论")
    @PostMapping("/comments")
    public ApiResponse<Comment> createComment(@Valid @RequestBody CommentCreateRequest request) {
        Comment created = commentService.createComment(request);
        return ApiResponse.success(created);
    }

    @Operation(summary = "回复评论", description = "用户回复评论")
    @PostMapping("/comments/reply")
    public ApiResponse<Comment> replyComment(@Valid @RequestBody CommentReplyRequest request) {
        Comment created = commentService.createCommentReply(request);
        return ApiResponse.success(created);
    }

    @Operation(summary = "点赞评论", description = "点赞评论")
    @PostMapping("/comments/{id}/like")
    public ApiResponse<Void> likeComment(
            @Parameter(description = "评论ID") @PathVariable Long id) {
        Optional<Comment> commentOpt = commentService.getCommentById(id);
        if (commentOpt.isPresent()) {
            Comment comment = commentOpt.get();
            comment.setLikeCount((comment.getLikeCount() != null ? comment.getLikeCount() : 0) + 1);
            commentService.updateComment(id, comment);
            return ApiResponse.success();
        }
        return ApiResponse.error("评论不存在");
    }

    // ==================== Banner相关 ====================

    @Operation(summary = "获取轮播图", description = "获取上线的Banner列表")
    @GetMapping("/banners")
    public ApiResponse<List<Banner>> getBanners() {
        List<Banner> banners = bannerService.getOnlineBanners();
        return ApiResponse.success(banners);
    }
}
