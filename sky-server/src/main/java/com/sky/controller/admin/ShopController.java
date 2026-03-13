package com.sky.controller.admin;

import com.sky.result.Result;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @Description: $
 * @Author: xrh
 * @Date: $
 */
@RestController("adminSopController")
@RequestMapping("/admin/shop")
@Slf4j
@Api(tags="店铺管理接口")
public class ShopController {

    private static final String KEY = "SHOP_STATUS";

    @Autowired
    private RedisTemplate redisTemplate;

    @RequestMapping("/{status}")
    @ApiOperation("起售、停售")
    public Result setStatus(@PathVariable Integer status){
        log.info("设置起售、停售状态：{}",status==1?"起售":"停售");
        redisTemplate.opsForValue().set(KEY,status);
        return Result.success();

    }

    @GetMapping("/status")
    @ApiOperation("查询状态")
    public Result<Integer> getStatus(){
        Integer status = (Integer) redisTemplate.opsForValue().get(KEY);
        log.info("查询状态：{}",status==null?1:status);
        return Result.success(status);
    }


}
