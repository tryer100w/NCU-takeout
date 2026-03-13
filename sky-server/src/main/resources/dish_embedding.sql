-- 菜品向量表
CREATE TABLE IF NOT EXISTS `dish_embedding` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  `dish_id` bigint(20) NOT NULL COMMENT '菜品 ID',
  `dish_name` varchar(100) NOT NULL COMMENT '菜品名称',
  `description_text` text COMMENT '菜品描述文本（用于生成向量）',
  `embedding_vector` text COMMENT '向量数据（JSON 格式存储）',
  `category_id` bigint(20) DEFAULT NULL COMMENT '分类 ID',
  `price` decimal(10,2) DEFAULT NULL COMMENT '价格',
  `status` int(11) DEFAULT '1' COMMENT '状态 0 停售 1 起售',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dish_id` (`dish_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜品向量表';
