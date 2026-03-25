package com.example.demo.service;

import com.example.demo.entity.Order;
import com.example.demo.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 订单 Service
 */
@Service
@Transactional
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    /**
     * 分页查询订单列表 (后台管理用)
     */
    @Transactional(readOnly = true)
    public Page<Order> getOrders(String keyword, String status, LocalDate visitDate, Pageable pageable) {
        Page<Order> page;
        if (keyword != null && !keyword.isEmpty()) {
            page = orderRepository.searchOrders(keyword, pageable);
        } else if (status != null) {
            page = orderRepository.findByStatus(status, pageable);
        } else if (visitDate != null) {
            page = orderRepository.findByVisitDate(visitDate, pageable);
        } else {
            page = orderRepository.findAll(pageable);
        }

        // 【重要】初始化关联对象，防止 JSON 序列化时懒加载报错
        initOrderRelations(page.getContent());

        return page;
    }

    /**
     * 根据 ID 获取订单详情
     */
    @Transactional(readOnly = true)
    public Optional<Order> getOrderById(Long id) {
        Optional<Order> orderOpt = orderRepository.findById(id);

        if (orderOpt.isPresent()) {
            Order order = orderOpt.get();
            // 初始化关联对象
            initSingleOrder(order);
            return Optional.of(order);
        }
        return orderOpt;
    }

    /**
     * 根据订单号获取订单
     */
    @Transactional(readOnly = true)
    public Order getOrderByOrderNo(String orderNo) {
        Order order = orderRepository.findByOrderNo(orderNo);
        if (order != null) {
            initSingleOrder(order);
        }
        return order;
    }

    /**
     * 根据用户 ID 获取订单列表 (小程序端用)
     * 【关键修改点】：在这里初始化关联数据
     */
    @Transactional(readOnly = true)
    public Page<Order> getOrdersByUserId(Long userId, Pageable pageable) {
        // 确保 Repository 里的查询使用了 JOIN FETCH，如果没有，这里初始化也能补救
        Page<Order> page = orderRepository.findByUserId(userId, pageable);

        // 【核心操作】遍历列表，强制加载关联对象 (User, Attraction, TicketType)
        // 这样 Entity 里的 getAttractionName() 等方法才能正常执行
        initOrderRelations(page.getContent());

        return page;
    }

    /**
     * 根据用户 ID 和状态获取订单列表
     */
    @Transactional(readOnly = true)
    public Page<Order> getOrdersByUserIdAndStatus(Long userId, String status, Pageable pageable) {
        Page<Order> page = orderRepository.findByUserIdAndStatus(userId, status, pageable);

        // 【核心操作】同样需要初始化
        initOrderRelations(page.getContent());

        return page;
    }

    /**
     * 创建订单
     */
    public Order createOrder(Order order) {
        // 生成订单号
        String orderNo = "ORD" + System.currentTimeMillis()
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        order.setOrderNo(orderNo);

        // 新建的订单通常关联对象已经由 Controller 设好了（持久化对象），不需要额外初始化
        // 但为了保险，如果后续逻辑需要访问，也可以 save 后重新查一下
        return orderRepository.save(order);
    }

    /**
     * 更新订单信息
     */
    public Order updateOrder(Long id, Order order) {
        order.setId(id);
        return orderRepository.save(order);
    }

    /**
     * 更新订单状态
     */
    @Transactional
    public Order updateOrderStatus(Long id, String status) {
        Optional<Order> orderOpt = orderRepository.findById(id);
        if (orderOpt.isPresent()) {
            Order order = orderOpt.get();
            order.setStatus(status);
            return orderRepository.save(order);
        }
        return null;
    }

    // ============================================================
    // 【新增】辅助方法：批量初始化关联对象
    // 作用：在事务内访问关联对象的属性，触发 SQL 查询，将数据加载到内存
    // ============================================================
    private void initOrderRelations(List<Order> orders) {
        if (orders == null) return;
        for (Order order : orders) {
            initSingleOrder(order);
        }
    }

    private void initSingleOrder(Order order) {
        if (order == null) return;
        try {
            // 1. 初始化景点信息 (为了 getAttractionName, getAttractionCoverImage 等)
            if (order.getAttraction() != null) {
                order.getAttraction().getName();
                order.getAttraction().getCoverImage();
                order.getAttraction().getDescription();
                order.getAttraction().getAddress();
            }

            // 2. 初始化门票信息 (为了 getTicketTypeName, getTicketTypePrice)
            if (order.getTicketType() != null) {
                order.getTicketType().getName();
                order.getTicketType().getPrice();
            }

            // 3. 初始化用户信息 (为了 getUserNickname, getUserPhone)
            if (order.getUser() != null) {
                order.getUser().getNickname();

                order.getUser().getPhone();
            }
        } catch (Exception e) {
            // 记录日志但不中断流程，防止个别数据问题导致整个列表挂掉
            System.err.println("订单关联数据初始化失败: " + e.getMessage());
        }
    }

    // ============================================================
    // 统计相关方法 (通常不需要初始化关联对象，因为只查聚合数据)
    // ============================================================

    public Long countByStatus(String status) {
        return orderRepository.countByStatus(status);
    }

    public Long countAll() {
        return orderRepository.count();
    }

    public BigDecimal sumTotalAmountByStatus(String status) {
        BigDecimal result = orderRepository.sumTotalAmountByStatus(status);
        return result != null ? result : BigDecimal.ZERO;
    }

    public Long countByCreateTimeBetween(LocalDateTime startTime, LocalDateTime endTime) {
        return orderRepository.countByCreateTimeBetween(startTime, endTime);
    }

    public BigDecimal sumTotalAmountByCreateTimeBetween(LocalDateTime startTime, LocalDateTime endTime) {
        BigDecimal result = orderRepository.sumTotalAmountByCreateTimeBetween(startTime, endTime);
        return result != null ? result : BigDecimal.ZERO;
    }

    public List<Object[]> countByAttraction() {
        return orderRepository.countByAttraction();
    }

    public List<Order> getAllOrders() {
        List<Order> list = orderRepository.findAll();
        // 如果是全量导出，也建议初始化一下，防止序列化报错
        initOrderRelations(list);
        return list;
    }
}
