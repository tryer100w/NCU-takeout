package com.sky.service.ai.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.sky.context.BaseContext;
import com.sky.dto.OrdersSubmitDTO;
import com.sky.entity.*;
import com.sky.mapper.*;
import com.sky.result.Result;
import com.sky.service.DishService;
import com.sky.service.OrderService;
import com.sky.service.ai.AiCustomerService;
import com.sky.service.ai.DishEmbeddingService;
import com.sky.vo.AutoOrderResultVO;
import com.sky.vo.DishRecommendationVO;
import com.sky.vo.DishVO;
import com.sky.vo.OrderSubmitVO;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.dashscope.QwenChatModel;
import dev.langchain4j.service.AiServices;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 智能客服服务实现类
 */
@Slf4j
@Service
public class AiCustomerServiceImpl implements AiCustomerService {

    @Autowired
    private QwenChatModel chatModel;

    @Autowired
    private DishEmbeddingService dishEmbeddingService;

    @Autowired
    private DishService dishService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private DishMapper dishMapper;

    @Autowired
    private ShoppingCartMapper shoppingCartMapper;

    @Autowired
    private AddressBookMapper addressBookMapper;

    // 存储每个用户的聊天记忆
    private final Map<Long, MessageWindowChatMemory> userMemories = new ConcurrentHashMap<>();

    // 系统提示词
    private static final String SYSTEM_PROMPT = "你是一个智能餐厅客服助手，名叫'苍穹小助手'。你的任务是：\n" +
            "1. 热情友好地回答用户关于菜品的问题\n" +
            "2. 根据用户口味偏好和历史订单推荐菜品\n" +
            "3. 帮助用户快速下单\n" +
            "4. 简洁明了，每次回复不超过 150 字\n" +
            "5. 使用亲切的口语化表达\n" +
            "6. 如果用户要点菜，确认菜品信息和数量后再下单";

    @Override
    public String chat(Long userId, String message) {
        try {
            log.info("用户 {} 发送消息：{}", userId, message);
            
            // 获取或创建用户聊天记忆
            MessageWindowChatMemory chatMemory = userMemories.computeIfAbsent(userId, 
                    k -> MessageWindowChatMemory.withMaxMessages(10));

            // 构建 AI 服务
            CustomerServiceAssistant assistant = AiServices.builder(CustomerServiceAssistant.class)
                    .chatLanguageModel(chatModel)
                    .chatMemory(chatMemory)
                    .tools(new CustomerTools(userId))
                    .build();

            // 添加系统提示
            ChatMessage systemMessage = new SystemMessage(SYSTEM_PROMPT);
            chatMemory.add(systemMessage);

            // 发送消息并获取回复
            String response = assistant.chat(message);
            log.info("AI 回复：{}", response);
            
            return response;
        } catch (Exception e) {
            log.error("AI 聊天失败", e);
            return "抱歉，我现在有点忙，请稍后再试~";
        }
    }

    @Override
    public AutoOrderResultVO autoOrder(Long userId, String message) {
        try {
            log.info("用户 {} 请求自动下单：{}", userId, message);
            
            // 获取用户信息
            User user = userMapper.getById(userId);
            if (user == null) {
                return AutoOrderResultVO.builder()
                        .success(false)
                        .message("用户信息不存在")
                        .build();
            }

            // 构建 AI 服务
            AutoOrderAssistant assistant = AiServices.builder(AutoOrderAssistant.class)
                    .chatLanguageModel(chatModel)
                    .tools(new AutoOrderTools(userId))
                    .build();

            // 调用 AI 进行下单，返回要购买的菜品列表
            String orderItemsJson = assistant.createOrder(message);
            
            // 解析 JSON 获取菜品信息
            JSONObject orderData = JSON.parseObject(orderItemsJson);
            if (orderData.containsKey("error")) {
                return AutoOrderResultVO.builder()
                        .success(false)
                        .message(orderData.getString("error"))
                        .build();
            }
            
            // 1. 将商品添加到购物车
            JSONArray items = orderData.getJSONArray("items");
            addToShoppingCart(userId, items);
            
            // 2. 构造订单提交 DTO
            OrdersSubmitDTO submitDTO = new OrdersSubmitDTO();
            submitDTO.setAddressBookId(orderData.getLong("addressId"));
            submitDTO.setRemark(orderData.getString("remark"));
            submitDTO.setPayMethod(1); // 默认微信支付
            
            // 3. 提交订单（从购物车读取数据）
            OrderSubmitVO orderSubmitVO = orderService.submitOrder(submitDTO);
            
            if (orderSubmitVO != null && orderSubmitVO.getId() != null) {
                return AutoOrderResultVO.builder()
                        .success(true)
                        .message("下单成功！订单号：" + orderSubmitVO.getId())
                        .orderId(orderSubmitVO.getId())
                        .amount(orderSubmitVO.getOrderAmount())
                        .build();
            } else {
                return AutoOrderResultVO.builder()
                        .success(false)
                        .message("下单失败")
                        .build();
            }
        } catch (Exception e) {
            log.error("自动下单失败", e);
            return AutoOrderResultVO.builder()
                    .success(false)
                    .message("下单失败：" + e.getMessage())
                    .build();
        }
    }

    @Override
    public List<DishRecommendationVO> getRecommendations(Long userId, int limit) {
        try {
            log.info("为用户 {} 获取推荐菜品，限制数量：{}", userId, limit);
            
            // 1. 获取用户历史订单
            List<Orders> historyOrders = orderMapper.getByUserId(userId);
            
            // 2. 分析用户喜好
            Map<String, Integer> tastePreferences = analyzeUserPreferences(historyOrders);
            
            // 3. 获取所有在售菜品
            Dish dishQuery = Dish.builder().status(1).build();
            List<DishVO> availableDishes = dishService.listWithFlavor(dishQuery);
            
            // 4. 基于向量的语义搜索（如果用户有历史订单）
            List<Long> similarDishIds = new ArrayList<>();
            if (!tastePreferences.isEmpty()) {
                // 取用户最常点的菜品作为查询
                String favoriteDish = Collections.max(tastePreferences.entrySet(), 
                        Map.Entry.comparingByValue()).getKey();
                similarDishIds = dishEmbeddingService.searchSimilarDishes(favoriteDish, limit);
            }
            
            // 5. 综合评分和推荐
            List<DishRecommendationVO> recommendations = new ArrayList<>();
            Set<Long> addedDishIds = new HashSet<>();
            
            // 先添加语义相似的菜品
            for (Long dishId : similarDishIds) {
                if (addedDishIds.size() >= limit) break;
                
                DishVO dish = findDishById(availableDishes, dishId);
                if (dish != null && !addedDishIds.contains(dishId)) {
                    String reason = generateRecommendReason(dish, tastePreferences, true);
                    recommendations.add(DishRecommendationVO.builder()
                            .id(dish.getId())
                            .name(dish.getName())
                            .price(dish.getPrice())
                            .description(dish.getDescription())
                            .reason(reason)
                            .build());
                    addedDishIds.add(dishId);
                }
            }
            
            // 再补充一些热销菜品
            for (DishVO dish : availableDishes) {
                if (addedDishIds.size() >= limit) break;
                
                if (!addedDishIds.contains(dish.getId())) {
                    String reason = generateRecommendReason(dish, tastePreferences, false);
                    recommendations.add(DishRecommendationVO.builder()
                            .id(dish.getId())
                            .name(dish.getName())
                            .price(dish.getPrice())
                            .description(dish.getDescription())
                            .reason(reason)
                            .build());
                    addedDishIds.add(dish.getId());
                }
            }
            
            return recommendations.subList(0, Math.min(limit, recommendations.size()));
        } catch (Exception e) {
            log.error("获取推荐菜品失败", e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<DishRecommendationVO> searchDishes(String query, int limit) {
        try {
            log.info("语义搜索菜品：{}, 限制：{}", query, limit);
            
            // 使用向量搜索
            List<Long> similarDishIds = dishEmbeddingService.searchSimilarDishes(query, limit);
            
            // 获取菜品详情
            Dish dishQuery = Dish.builder().status(1).build();
            List<DishVO> availableDishes = dishService.listWithFlavor(dishQuery);
            
            List<DishRecommendationVO> results = new ArrayList<>();
            for (Long dishId : similarDishIds) {
                DishVO dish = findDishById(availableDishes, dishId);
                if (dish != null) {
                    results.add(DishRecommendationVO.builder()
                            .id(dish.getId())
                            .name(dish.getName())
                            .price(dish.getPrice())
                            .description(dish.getDescription())
                            .reason("与您的搜索相关")
                            .build());
                }
            }
            
            return results;
        } catch (Exception e) {
            log.error("搜索菜品失败", e);
            return new ArrayList<>();
        }
    }

    // ==================== 辅助方法 ====================

    /**
     * 将商品添加到购物车
     */
    private void addToShoppingCart(Long userId, JSONArray items) {
        for (int i = 0; i < items.size(); i++) {
            JSONObject item = items.getJSONObject(i);
            Long dishId = item.getLong("dishId");
            Integer quantity = item.getInteger("quantity");
            
            // 查询购物车中是否已有该商品
            ShoppingCart cart = new ShoppingCart();
            cart.setUserId(userId);
            cart.setDishId(dishId);
            List<ShoppingCart> shoppingCarts = shoppingCartMapper.list(cart);
            
            if (shoppingCarts != null && !shoppingCarts.isEmpty()) {
                // 已有该商品，增加数量
                ShoppingCart existingCart = shoppingCarts.get(0);
                existingCart.setNumber(existingCart.getNumber() + quantity);
                shoppingCartMapper.updateNumberById(existingCart);
            } else {
                // 没有该商品，新增
                ShoppingCart newCart = ShoppingCart.builder()
                        .userId(userId)
                        .dishId(dishId)
                        .number(quantity)
                        .build();
                shoppingCartMapper.insert(newCart);
            }
        }
    }

    /**
     * 分析用户喜好
     */
    private Map<String, Integer> analyzeUserPreferences(List<Orders> orders) {
        Map<String, Integer> preferences = new HashMap<>();
        if (orders == null || orders.isEmpty()) {
            return preferences;
        }
        
        for (Orders order : orders) {
            List<OrderDetail> details = orderMapper.getDetailByOrderId(order.getId());
            for (OrderDetail detail : details) {
                String name = detail.getName();
                preferences.put(name, preferences.getOrDefault(name, 0) + 1);
            }
        }
        return preferences;
    }

    /**
     * 生成推荐理由
     */
    private String generateRecommendReason(DishVO dish, Map<String, Integer> preferences, boolean isSimilar) {
        if (preferences.containsKey(dish.getName())) {
            return "您经常点这道菜哦~";
        }
        if (isSimilar) {
            return "与您喜欢的菜品口味相似~";
        }
        if (dish.getPrice().compareTo(BigDecimal.valueOf(30)) < 0) {
            return "经济实惠，性价比高~";
        }
        return "本店热销招牌菜~";
    }

    /**
     * 根据 ID 查找菜品
     */
    private DishVO findDishById(List<DishVO> dishes, Long dishId) {
        for (DishVO dish : dishes) {
            if (dish.getId().equals(dishId)) {
                return dish;
            }
        }
        return null;
    }

    // ==================== AI 助手接口定义 ====================

    interface CustomerServiceAssistant {
        String chat(String message);
    }

    interface AutoOrderAssistant {
        String createOrder(String message);
    }

    // ==================== Tool 工具类 ====================

    /**
     * 客服功能工具类
     */
    class CustomerTools {
        private final Long userId;

        public CustomerTools(Long userId) {
            this.userId = userId;
        }

        @Tool("获取当前在售的所有菜品信息")
        public String getAvailableDishes() {
            Dish dishQuery = Dish.builder().status(1).build();
            List<DishVO> dishes = dishService.listWithFlavor(dishQuery);
            return JSON.toJSONString(dishes);
        }

        @Tool("获取用户的历史订单信息")
        public String getUserHistoryOrders() {
            List<Orders> orders = orderMapper.getByUserId(userId);
            return JSON.toJSONString(orders);
        }

        @Tool("根据用户口味推荐菜品，返回推荐列表")
        public String recommendDishes() {
            List<DishRecommendationVO> recommendations = getRecommendations(userId, 5);
            return JSON.toJSONString(recommendations);
        }

        @Tool("获取菜品的详细信息，包括价格、描述等")
        public String getDishDetails(@P("菜品 ID") Long dishId) {
            DishVO dishVO = dishService.getByIdWithFlavor(dishId);
            return JSON.toJSONString(dishVO);
        }

        @Tool("语义搜索相似的菜品")
        public String searchSimilarDishes(@P("搜索关键词") String query) {
            List<DishRecommendationVO> results = searchDishes(query, 5);
            return JSON.toJSONString(results);
        }
    }

    /**
     * 自动下单工具类
     */
    class AutoOrderTools {
        private final Long userId;

        public AutoOrderTools(Long userId) {
            this.userId = userId;
        }

        @Tool("创建订单，返回 JSON 格式：{\"items\":[{\"dishId\":1,\"quantity\":2}],\"addressId\":1,\"remark\":\"备注\"}")
        public String createOrder(@P("订单物品列表，格式：[{\"dishId\":1,\"quantity\":2}]") String itemsJson,
                                   @P("地址 ID") Long addressId,
                                   @P("备注") String remark) {
            try {
                JSONObject result = new JSONObject();
                JSONArray items = JSON.parseArray(itemsJson);
                result.put("items", items);
                result.put("addressId", addressId);
                result.put("remark", remark);
                return result.toJSONString();
            } catch (Exception e) {
                log.error("创建订单失败", e);
                return "{\"error\":\"" + e.getMessage() + "\"}";
            }
        }

        @Tool("获取用户的默认地址 ID")
        public Long getDefaultAddressId() {
            // 这里简化处理，实际应该查询地址簿
            // 可以返回用户的第一个地址
            return 1L;
        }

        @Tool("检查菜品是否在售以及库存是否充足")
        public boolean checkDishAvailability(@P("菜品 ID") Long dishId, @P("数量") Integer quantity) {
            DishVO dishVO = dishService.getByIdWithFlavor(dishId);
            return dishVO != null && dishVO.getStatus() == 1;
        }

        @Tool("获取所有在售菜品，用于让用户选择")
        public String getAvailableDishesForOrder() {
            Dish dishQuery = Dish.builder().status(1).build();
            List<DishVO> dishes = dishService.listWithFlavor(dishQuery);
            return JSON.toJSONString(dishes);
        }
    }
}
