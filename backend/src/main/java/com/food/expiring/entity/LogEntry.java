package com.food.expiring.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("rzb_logs")
public class LogEntry {

    @TableId(type = IdType.AUTO)
    private Long id;            // 主键ID

    // 日志类型: frontend_error/user_behavior/business/security/system
    @TableField("type")
    private String logType;

    // 级别: ERROR/WARN/INFO
    private String level;

    // 操作用户ID
    private Long userId;

    // 用户名
    private String username;

    // 用户角色
    private String role;

    // 模块
    private String module;

    // 操作类型
    private String action;

    // 日志内容
    private String content;
}
