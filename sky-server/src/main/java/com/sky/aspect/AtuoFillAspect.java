package com.sky.aspect;

import com.sky.annotation.AtuoFill;
import com.sky.context.BaseContext;
import com.sky.enumeration.OperationType;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.LocalDateTime;


/**
 * @Description: 自定义切面$
 * @Author: xrh
 * @Date: $
 */
@Aspect
@Component
@Slf4j
public class AtuoFillAspect {
    /**
     * 切入点
     */
    @Pointcut("execution( * com.sky.mapper.*.*(..)) && @annotation(com.sky.annotation.AtuoFill)")
    public void autoFillPointCut(){}

    /**
     * 前置通知，在通知中进行公共字段赋值
     */
    @Before("autoFillPointCut()")
    public void autoFill(JoinPoint joinPoint) throws InvocationTargetException, IllegalAccessException {
        log.info("开始进行公共字段自动填充");

        //获取拦截的方法的数据库操作类型
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        AtuoFill autoFill = signature.getMethod().getAnnotation(AtuoFill.class);
        OperationType value = autoFill.value();

        // 获取当前方法参数
        Object[] args = joinPoint.getArgs();
        if(args == null || args.length == 0){
            return;
        }
        Object object = args[0];

        LocalDateTime now = LocalDateTime.now();
        Long currentId = BaseContext.getCurrentId();
        if(value == OperationType.INSERT){
            // 插入操作，为数据库设置创建时间和更新时间
            // 获取当前时间
           try{
               Method setCreateTime = object.getClass().getMethod("setCreateTime", LocalDateTime.class);
               Method setUpdateTime = object.getClass().getMethod("setUpdateTime", LocalDateTime.class);
               Method setCreateUser = object.getClass().getMethod("setCreateUser", Long.class);
               Method setUpdateUser = object.getClass().getMethod("setUpdateUser", Long.class);

               setCreateTime.invoke(object, LocalDateTime.now());
               setUpdateTime.invoke(object, LocalDateTime.now());
               setCreateUser.invoke(object, BaseContext.getCurrentId());
               setUpdateUser.invoke(object, BaseContext.getCurrentId());
           } catch (InvocationTargetException e) {
               throw new RuntimeException(e);
           } catch (NoSuchMethodException e) {
               throw new RuntimeException(e);
           } catch (IllegalAccessException e) {
               throw new RuntimeException(e);
           }

        }else if(value == OperationType.UPDATE){
            try{
                Method setUpdateTime = object.getClass().getMethod("setUpdateTime", LocalDateTime.class);
                setUpdateTime.invoke(object, LocalDateTime.now());
                Method setUpdateUser = object.getClass().getMethod("setUpdateUser", Long.class);
                setUpdateUser.invoke(object, BaseContext.getCurrentId());

            } catch (NoSuchMethodException e) {
                throw new RuntimeException(e);
            }

        }

    }
}
