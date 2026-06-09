package com.neuedu.hisweb.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 公告实体类
 * @author teacher
 * @since 2024-01-01
 */
@Data
@TableName("announcement")
public class Announcement implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID，数据库自增
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 公告标题
     */
    private String title;

    /**
     * 公告内容
     */
    private String content;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 删除标记：1=有效，0=已删除
     * @JsonProperty 控制在JSON序列化时 write-only（只写不读，前端看不到此字段）
     * @TableLogic 由MyBatis-Plus自动处理逻辑删除
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @TableLogic(value = "1", delval = "0")
    private Integer delMark;
}