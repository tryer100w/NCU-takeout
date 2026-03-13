package com.sky.mapper;

import com.sky.entity.DishEmbedding;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * 菜品向量 Mapper
 */
@Mapper
public interface DishEmbeddingMapper {

    /**
     * 插入菜品向量数据
     * @param dishEmbedding
     */
    @Insert("INSERT INTO dish_embedding (dish_id, dish_name, description_text, embedding_vector, category_id, price, status, create_time, update_time) " +
            "VALUES (#{dishId}, #{dishName}, #{descriptionText}, #{embeddingVector}, #{categoryId}, #{price}, #{status}, #{createTime}, #{updateTime})")
    void insert(DishEmbedding dishEmbedding);

    /**
     * 批量插入
     * @param dishEmbeddings
     */
    void batchInsert(@Param("list") List<DishEmbedding> dishEmbeddings);

    /**
     * 根据菜品 ID 删除
     * @param dishId
     */
    @Delete("DELETE FROM dish_embedding WHERE dish_id = #{dishId}")
    void deleteByDishId(Long dishId);

    /**
     * 清空所有数据
     */
    @Delete("DELETE FROM dish_embedding")
    void deleteAll();

    /**
     * 查询所有菜品向量
     * @return
     */
    @Select("SELECT * FROM dish_embedding WHERE status = 1 ORDER BY dish_name")
    List<DishEmbedding> selectAll();

    /**
     * 根据菜品 ID 查询
     * @param dishId
     * @return
     */
    @Select("SELECT * FROM dish_embedding WHERE dish_id = #{dishId}")
    DishEmbedding getByDishId(Long dishId);

    /**
     * 更新菜品向量
     * @param dishEmbedding
     */
    void update(DishEmbedding dishEmbedding);
}
