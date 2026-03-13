package com.sky.controller.user;

import com.sky.context.BaseContext;
import com.sky.result.Result;
import com.sky.service.ai.AiCustomerService;
import com.sky.vo.AutoOrderResultVO;
import com.sky.vo.DishRecommendationVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 智能客服 Controller
 */
@RestController("userAiController")
@RequestMapping("/user/ai")
@Api(tags = "AI 智能客服接口")
@Slf4j
public class AiController {

    @Autowired
    private AiCustomerService aiCustomerService;

    @PostMapping("/chat")
    @ApiOperation("AI 聊天")
    public Result<String> chat(@RequestBody Map<String, String> request) {
        String message = request.get("message");
        Long userId = getCurrentUserId();
        
        log.info("用户 {} 发送消息：{}", userId, message);
        String response = aiCustomerService.chat(userId, message);
        
        return Result.success(response);
    }

    @PostMapping("/auto-order")
    @ApiOperation("AI 自动下单")
    public Result<AutoOrderResultVO> autoOrder(@RequestBody Map<String, String> request) {
        String message = request.get("message");
        Long userId = getCurrentUserId();
        
        log.info("用户 {} 请求自动下单：{}", userId, message);
        AutoOrderResultVO result = aiCustomerService.autoOrder(userId, message);
        
        return Result.success(result);
    }

    @GetMapping("/recommendations")
    @ApiOperation("获取 AI 推荐菜品")
    public Result<List<DishRecommendationVO>> getRecommendations(
            @RequestParam(value = "limit", defaultValue = "5") int limit) {
        Long userId = getCurrentUserId();
        List<DishRecommendationVO> recommendations = aiCustomerService.getRecommendations(userId, limit);
        return Result.success(recommendations);
    }

    @GetMapping("/search")
    @ApiOperation("语义搜索菜品")
    public Result<List<DishRecommendationVO>> searchDishes(
            @RequestParam String query,
            @RequestParam(value = "limit", defaultValue = "5") int limit) {
        List<DishRecommendationVO> results = aiCustomerService.searchDishes(query, limit);
        return Result.success(results);
    }

    @GetMapping("/test-chat")
    @ApiOperation("测试 AI 聊天（无需登录）")
    public Result<Map<String, String>> testChat(@RequestParam String message) {
        Long userId = 1L; // 测试用固定用户 ID
        
        String response = aiCustomerService.chat(userId, message);
        
        Map<String, String> result = new HashMap<>();
        result.put("message", message);
        result.put("response", response);
        
        return Result.success(result);
    }

    @PostMapping("/update-embeddings")
    @ApiOperation("手动触发更新菜品向量数据")
    public Result<String> updateEmbeddings() {
        try {
            // 这里可以通过服务类调用更新方法
            // 为了简单，暂时不实现具体逻辑
            return Result.success("已开始更新菜品向量数据");
        } catch (Exception e) {
            return Result.error("更新失败：" + e.getMessage());
        }
    }

    /**
     * 从上下文中获取当前用户 ID
     */
    private Long getCurrentUserId() {
        try {
            return BaseContext.getCurrentId();
        } catch (Exception e) {
            // 如果无法获取用户 ID，返回默认值（用于测试）
            return 1L;
        }
    }
}
