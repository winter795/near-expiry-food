package com.food.expiring.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class DatabaseInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseInitializer.class);
    private final JdbcTemplate jdbcTemplate;

    public DatabaseInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) throws Exception {
        // 创建 announcements 表（如果不存在）
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS announcements (" +
            "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
            "title VARCHAR(100) NOT NULL, " +
            "content TEXT, " +
            "publish_time DATETIME DEFAULT NULL, " +
            "status VARCHAR(20) DEFAULT NULL" +
            ")");
        log.info("Announcements table created or verified");

        // 如果 announcements 表没有 receiver 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE announcements ADD COLUMN receiver VARCHAR(20) DEFAULT NULL");
            log.info("Added receiver column to announcements table");
        } catch (Exception e) {
            log.info("Receiver column may already exist or error: " + e.getMessage());
        }

        // 创建 merchants 表（如果不存在）
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS sjb_merchants (" +
            "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
            "user_id BIGINT NOT NULL, " +
            "shop_name VARCHAR(100) DEFAULT NULL, " +
            "shop_logo VARCHAR(500) DEFAULT NULL, " +
            "description TEXT, " +
            "address VARCHAR(500) DEFAULT NULL, " +
            "phone VARCHAR(20) DEFAULT NULL, " +
            "email VARCHAR(100) DEFAULT NULL, " +
            "business_hours VARCHAR(200) DEFAULT NULL, " +
            "approval_status VARCHAR(20) DEFAULT 'pending', " +
            "return_name VARCHAR(100) DEFAULT NULL, " +
            "return_phone VARCHAR(20) DEFAULT NULL, " +
            "return_address VARCHAR(500) DEFAULT NULL, " +
            "created_at DATETIME DEFAULT NULL, " +
            "updated_at DATETIME DEFAULT NULL" +
            ")");
        log.info("Merchants table created or verified");

        // 创建 banners 表（如果不存在）用于轮播图管理
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS lbtb_banners (" +
            "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
            "image_url VARCHAR(500) NOT NULL, " +
            "link_url VARCHAR(500) DEFAULT NULL, " +
            "sort_order INT DEFAULT 0, " +
            "status VARCHAR(20) DEFAULT 'active'" +
            ")");
        log.info("Banners table created or verified");

        // 创建 logs 表（如果不存在）用于日志记录
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS rzb_logs (" +
            "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
            "type VARCHAR(50) DEFAULT NULL, " +
            "level VARCHAR(20) DEFAULT NULL, " +
            "user_id BIGINT DEFAULT NULL, " +
            "username VARCHAR(100) DEFAULT NULL, " +
            "role VARCHAR(50) DEFAULT NULL, " +
            "module VARCHAR(100) DEFAULT NULL, " +
            "action VARCHAR(100) DEFAULT NULL, " +
            "content TEXT, " +
            "created_at DATETIME DEFAULT NULL" +
            ")");
        log.info("Logs table created or verified");

        // 如果 banners 表的 image_url 列太小（VARCHAR(500)），则修改为 TEXT
        try {
            jdbcTemplate.execute("ALTER TABLE lbtb_banners MODIFY COLUMN image_url TEXT NOT NULL");
            log.info("Modified image_url column to TEXT in banners table");
        } catch (Exception e) {
            log.info("image_url column may already be TEXT or error: " + e.getMessage());
        }

        // 如果 users 表没有 disable_reason 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE yhb_users ADD COLUMN disable_reason VARCHAR(500) DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 如果 users 表没有 disable_reason 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE yhb_users ADD COLUMN disable_reason VARCHAR(500) DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 创建 order_returns 表（如果不存在）
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS thb_order_returns (" +
            "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
            "user_id BIGINT NOT NULL, " +
            "order_id BIGINT NOT NULL, " +
            "type VARCHAR(20) DEFAULT NULL, " +
            "amount DECIMAL(10,2) DEFAULT NULL, " +
            "reason VARCHAR(100) DEFAULT NULL, " +
            "detail TEXT DEFAULT NULL, " +
            "remark VARCHAR(500) DEFAULT NULL, " +
            "status VARCHAR(20) DEFAULT NULL, " +
            "shipping_no VARCHAR(100) DEFAULT NULL, " +
            "created_at DATETIME DEFAULT NULL, " +
            "updated_at DATETIME DEFAULT NULL" +
            ")");

        // 如果表已存在且没有 user_id 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE thb_order_returns ADD COLUMN user_id BIGINT NOT NULL AFTER id");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 如果表已存在且没有 remark 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE thb_order_returns ADD COLUMN remark VARCHAR(500) DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 创建 messages 表（如果不存在）
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS xttzb_messages (" +
            "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
            "user_id BIGINT NOT NULL, " +
            "type VARCHAR(20) DEFAULT NULL, " +
            "title VARCHAR(100) DEFAULT NULL, " +
            "content TEXT DEFAULT NULL, " +
            "related_id BIGINT DEFAULT NULL, " +
            "is_read VARCHAR(10) DEFAULT 'unread', " +
            "created_at DATETIME DEFAULT NULL" +
            ")");

        // 如果 users 表没有 avatar 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE yhb_users ADD COLUMN avatar VARCHAR(500) DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 如果 users 表没有 bio 列，则添加（个人简介）
        try {
            jdbcTemplate.execute("ALTER TABLE yhb_users ADD COLUMN bio TEXT DEFAULT NULL COMMENT '个人简介'");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 如果 users 表没有 skills 列，则添加（技能标签）
        try {
            jdbcTemplate.execute("ALTER TABLE yhb_users ADD COLUMN skills TEXT DEFAULT NULL COMMENT '技能标签，JSON数组'");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 如果 users 表没有 balance 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE yhb_users ADD COLUMN balance DECIMAL(10,2) DEFAULT 0");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 添加未读计数相关列
        try {
            jdbcTemplate.execute("ALTER TABLE lthhb_chat_sessions ADD COLUMN customer_unread_count INT DEFAULT 0");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }
        try {
            jdbcTemplate.execute("ALTER TABLE lthhb_chat_sessions ADD COLUMN cs_unread_count INT DEFAULT 0");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }
        try {
            jdbcTemplate.execute("ALTER TABLE lthhb_chat_sessions ADD COLUMN last_read_at DATETIME DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }
        // 添加发起方角色和ID字段
        try {
            jdbcTemplate.execute("ALTER TABLE lthhb_chat_sessions ADD COLUMN initiator_role VARCHAR(20) DEFAULT NULL COMMENT '发起方角色: customer/merchant'");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }
        try {
            jdbcTemplate.execute("ALTER TABLE lthhb_chat_sessions ADD COLUMN initiator_id BIGINT DEFAULT NULL COMMENT '发起方用户ID'");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 创建 chat_messages 表（如果不存在）
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS ltxxb_chat_messages (" +
            "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
            "session_id BIGINT NOT NULL, " +
            "sender_id BIGINT NOT NULL, " +
            "sender_role VARCHAR(20) DEFAULT NULL, " +
            "content TEXT DEFAULT NULL, " +
            "message_type VARCHAR(50) DEFAULT 'text', " +
            "created_at DATETIME DEFAULT NULL" +
            ")");

        // 如果 chat_messages 表没有 sender_role 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE ltxxb_chat_messages ADD COLUMN sender_role VARCHAR(20) DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }
        try {
            jdbcTemplate.execute("ALTER TABLE ltxxb_chat_messages ADD COLUMN message_type VARCHAR(50) DEFAULT 'text'");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }
        // 确保 message_type 列长度足够
        try {
            jdbcTemplate.execute("ALTER TABLE ltxxb_chat_messages MODIFY COLUMN message_type VARCHAR(50) DEFAULT 'text'");
        } catch (Exception e) {
            // 忽略错误
        }
        // 如果 chat_messages 表没有 image_url 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE ltxxb_chat_messages ADD COLUMN image_url VARCHAR(500) DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 如果 orders 表没有 merchant_id 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE ddb_orders ADD COLUMN merchant_id BIGINT DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 如果 orders 表没有 shipping_address 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE ddb_orders ADD COLUMN shipping_address VARCHAR(500) DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 如果 orders 表没有 contact_phone 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE ddb_orders ADD COLUMN contact_phone VARCHAR(20) DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 如果 orders 表没有 contact_name 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE ddb_orders ADD COLUMN contact_name VARCHAR(50) DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 如果 orders 表没有 payment_method 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE ddb_orders ADD COLUMN payment_method VARCHAR(32) DEFAULT NULL COMMENT '支付方式：wechat-微信支付, alipay-支付宝, balance-余额支付'");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 如果 cs_applications 表没有 merchant_id 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE kfsqb_cs_applications ADD COLUMN merchant_id BIGINT DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 如果 cs_applications 表没有 skills 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE kfsqb_cs_applications ADD COLUMN skills TEXT DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 如果 cs_applications 表没有 merchant_approved 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE kfsqb_cs_applications ADD COLUMN merchant_approved VARCHAR(20) DEFAULT 'pending'");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 如果 order_returns 表没有 type 和 amount 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE thb_order_returns ADD COLUMN type VARCHAR(20) DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }
        try {
            jdbcTemplate.execute("ALTER TABLE thb_order_returns ADD COLUMN amount DECIMAL(10,2) DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }
        try {
            jdbcTemplate.execute("ALTER TABLE thb_order_returns ADD COLUMN shipping_no VARCHAR(100) DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }
        // 如果 order_returns 表没有 shipping_company 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE thb_order_returns ADD COLUMN shipping_company VARCHAR(50) DEFAULT NULL COMMENT '退货物流公司'");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 如果 merchants 表没有 return_name 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE sjb_merchants ADD COLUMN return_name VARCHAR(100) DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }
        try {
            jdbcTemplate.execute("ALTER TABLE sjb_merchants ADD COLUMN return_phone VARCHAR(20) DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }
        try {
            jdbcTemplate.execute("ALTER TABLE sjb_merchants ADD COLUMN return_address VARCHAR(500) DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 如果 cs_applications 表没有 photo 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE kfsqb_cs_applications ADD COLUMN photo TEXT DEFAULT NULL");
        } catch (Exception e) {
            // 忽略列已存在的错误
        }

        // 创建 spflb_product_categories 表（如果不存在）
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS spflb_product_categories (" +
            "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
            "parent_id BIGINT DEFAULT NULL, " +
            "name VARCHAR(100) NOT NULL, " +
            "sort_order INT DEFAULT 0" +
            ")");

        // 初始化食品分类（如果表为空则插入）
        Long categoryCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM spflb_product_categories", Long.class);
        if (categoryCount != null && categoryCount == 0) {
            String[] categories = {
                "乳品饮料", "饼干糕点", "方便速食", "休闲零食", "糖果巧克力",
                "冲调饮品", "粮油调味", "宠物食品", "酒水专区"
            };
            for (int i = 0; i < categories.length; i++) {
                jdbcTemplate.update(
                    "INSERT INTO spflb_product_categories (name, sort_order) VALUES (?, ?)",
                    categories[i], i + 1
                );
            }
        } else if (categoryCount != null && categoryCount < 9) {
            // 如果分类少于9个，清空并重新插入
            jdbcTemplate.execute("DELETE FROM spflb_product_categories");
            String[] categories = {
                "乳品饮料", "饼干糕点", "方便速食", "休闲零食", "糖果巧克力",
                "冲调饮品", "粮油调味", "宠物食品", "酒水专区"
            };
            for (int i = 0; i < categories.length; i++) {
                jdbcTemplate.update(
                    "INSERT INTO spflb_product_categories (name, sort_order) VALUES (?, ?)",
                    categories[i], i + 1
                );
            }
        }

        // ========== SKU功能新增 ==========

        // 创建 product_skus 表（如果不存在）用于SKU维度库存管理
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS spggb_product_skus (" +
            "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
            "product_id BIGINT, " +
            "merchant_id BIGINT NOT NULL, " +
            "name VARCHAR(200), " +
            "spec VARCHAR(100) NOT NULL, " +
            "manufacturer VARCHAR(200) NOT NULL, " +
            "original_price DECIMAL(10,2) NOT NULL, " +
            "current_price DECIMAL(10,2) NOT NULL, " +
            "stock INT DEFAULT 0, " +
            "on_sale BOOLEAN DEFAULT TRUE, " +
            "created_at DATETIME DEFAULT NULL, " +
            "updated_at DATETIME DEFAULT NULL" +
            ")");
        log.info("Product skus table created or verified");

        // 如果 product_skus 表没有 name 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE spggb_product_skus ADD COLUMN name VARCHAR(200) DEFAULT NULL COMMENT '商品名称'");
        } catch (Exception e) {
            log.info("spggb_product_skus name column may already exist or error: " + e.getMessage());
        }

        // 如果 products 表没有 spec_options 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE spb_products ADD COLUMN spec_options JSON COMMENT '预定义规格选项'");
        } catch (Exception e) {
            log.info("spec_options column may already exist or error: " + e.getMessage());
        }

        // 如果 products 表没有 manufacturer_options 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE spb_products ADD COLUMN manufacturer_options JSON COMMENT '预定义厂家选项'");
        } catch (Exception e) {
            log.info("manufacturer_options column may already exist or error: " + e.getMessage());
        }

        // 如果 products 表没有 has_skus 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE spb_products ADD COLUMN has_skus BOOLEAN DEFAULT FALSE COMMENT '是否有SKU规格'");
        } catch (Exception e) {
            log.info("has_skus column may already exist or error: " + e.getMessage());
        }

        // 如果 order_items 表没有 sku_id 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE ddmxb_order_items ADD COLUMN sku_id BIGINT COMMENT '关联product_skus表'");
        } catch (Exception e) {
            log.info("sku_id column may already exist or error: " + e.getMessage());
        }

        // 如果 order_items 表没有 spec 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE ddmxb_order_items ADD COLUMN spec VARCHAR(100) COMMENT '下单时规格'");
        } catch (Exception e) {
            log.info("spec column may already exist or error: " + e.getMessage());
        }

        // 如果 order_items 表没有 manufacturer 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE ddmxb_order_items ADD COLUMN manufacturer VARCHAR(200) COMMENT '下单时厂家'");
        } catch (Exception e) {
            log.info("manufacturer column may already exist or error: " + e.getMessage());
        }

        // 如果 cart_items 表没有 sku_id 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE gwcb_cart_items ADD COLUMN sku_id BIGINT COMMENT '关联product_skus表'");
        } catch (Exception e) {
            log.info("gwcb_cart_items sku_id column may already exist or error: " + e.getMessage());
        }

        // 如果 cart_items 表没有 spec 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE gwcb_cart_items ADD COLUMN spec VARCHAR(100) COMMENT '选中的规格'");
        } catch (Exception e) {
            log.info("gwcb_cart_items spec column may already exist or error: " + e.getMessage());
        }

        // 如果 cart_items 表没有 manufacturer 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE gwcb_cart_items ADD COLUMN manufacturer VARCHAR(200) COMMENT '选中的厂家'");
        } catch (Exception e) {
            log.info("gwcb_cart_items manufacturer column may already exist or error: " + e.getMessage());
        }

        log.info("SKU-related database changes completed");

        // 如果 user_addresses 表没有 created_at 列，则添加
        try {
            jdbcTemplate.execute("ALTER TABLE shdzb_user_addresses ADD COLUMN created_at DATETIME DEFAULT NULL");
            log.info("Added created_at column to user_addresses table");
        } catch (Exception e) {
            log.info("user_addresses created_at column may already exist or error: " + e.getMessage());
        }
    }
}
