-- =============================================================
-- AI求职简历优化与模拟面试平台  数据库初始化脚本  V3.0
-- 数据库: MySQL 8.0+   字符集: utf8mb4
-- 配套技术栈: SpringBoot + MyBatis-Plus
-- 说明: 主键统一 BIGINT 自增; 逻辑删除 is_deleted; 审计字段 create_time/update_time
-- 覆盖: 用户/会员商业化、简历多版本、JD岗位库、模拟面试全链路、投递收藏、支付、后台管理
-- =============================================================

CREATE DATABASE IF NOT EXISTS `ai_resume_platform_v3` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `ai_resume_platform_v3`;

SET NAMES utf8mb4;

-- =============================================================
-- 一、用户与会员商业化
-- =============================================================

-- 1. 用户表 user
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
  `id`                 bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username`           varchar(50)  NOT NULL                COMMENT '登录账号',
  `password`           varchar(100) NOT NULL                COMMENT 'BCrypt加密密码',
  `nickname`           varchar(50)  DEFAULT NULL            COMMENT '昵称',
  `avatar`             varchar(255) DEFAULT NULL            COMMENT '头像OSS地址',
  `phone`              varchar(20)  DEFAULT NULL            COMMENT '手机号',
  `email`              varchar(100) DEFAULT NULL            COMMENT '邮箱',
  `gender`             tinyint      DEFAULT NULL            COMMENT '性别: 0未知 1男 2女',
  `role`               tinyint      NOT NULL DEFAULT '1'    COMMENT '角色: 0管理员 1普通用户',
  `member_status`      tinyint      NOT NULL DEFAULT '0'    COMMENT '会员状态: 0免费用户 1会员',
  `member_plan_id`     bigint       DEFAULT NULL            COMMENT '当前会员套餐id',
  `member_expire_time` datetime     DEFAULT NULL            COMMENT '会员到期时间',
  `free_resume_daily`  int          NOT NULL DEFAULT '1'    COMMENT '免费用户每日简历优化额度',
  `free_interview_daily` int       NOT NULL DEFAULT '2'    COMMENT '免费用户每日面试额度',
  `user_status`        tinyint      NOT NULL DEFAULT '1'    COMMENT '账号状态: 1正常 2禁用',
  `last_login_time`    datetime     DEFAULT NULL            COMMENT '最后登录时间',
  `last_login_ip`      varchar(50)  DEFAULT NULL            COMMENT '最后登录IP',
  `register_source`    varchar(20) DEFAULT NULL            COMMENT '注册来源: wx/web/app',
  `create_time`        datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`        datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`         tinyint      NOT NULL DEFAULT '0'    COMMENT '逻辑删除: 0未删除 1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_phone` (`phone`),
  KEY `idx_member_status` (`member_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 2. 会员套餐表 member_plan
DROP TABLE IF EXISTS `member_plan`;
CREATE TABLE `member_plan` (
  `id`               bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `plan_name`        varchar(50)   NOT NULL                COMMENT '套餐名称',
  `plan_code`        varchar(30)   NOT NULL                COMMENT '套餐编码: month_1/month_6/year_1',
  `plan_month`       int           NOT NULL DEFAULT '1'    COMMENT '时长(月)',
  `price`            decimal(10,2) NOT NULL                COMMENT '售价(元)',
  `original_price`   decimal(10,2) DEFAULT NULL            COMMENT '原价(元)',
  `resume_limit`     int           NOT NULL DEFAULT '0'    COMMENT '简历优化次数, 0为不限',
  `interview_limit`  int           NOT NULL DEFAULT '0'    COMMENT '模拟面试次数, 0为不限',
  `export_limit`     int           NOT NULL DEFAULT '0'    COMMENT '简历导出次数, 0为不限',
  `enable_flag`      tinyint       NOT NULL DEFAULT '1'    COMMENT '是否上架: 1上架 0下架',
  `sort`             int           NOT NULL DEFAULT '0'    COMMENT '排序',
  `description`      varchar(500)  DEFAULT NULL            COMMENT '套餐说明',
  `create_time`      datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`      datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`       tinyint       NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_plan_code` (`plan_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员套餐表';

-- 3. 会员订单表 member_order
DROP TABLE IF EXISTS `member_order`;
CREATE TABLE `member_order` (
  `id`            bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`       bigint        NOT NULL                COMMENT '下单用户id',
  `order_no`      varchar(64)   NOT NULL                COMMENT '业务订单号',
  `plan_id`       bigint        NOT NULL                COMMENT '套餐id',
  `plan_name`     varchar(50)   DEFAULT NULL            COMMENT '套餐名称快照',
  `member_month`  int           NOT NULL DEFAULT '1'    COMMENT '开通月数',
  `pay_amount`    decimal(10,2) NOT NULL                COMMENT '应付金额(元)',
  `discount_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '优惠金额',
  `pay_status`    tinyint       NOT NULL DEFAULT '0'    COMMENT '支付状态: 0待支付 1已支付 2已关闭 3已退款',
  `pay_type`      varchar(20)   DEFAULT NULL            COMMENT '支付方式: wechat/alipay',
  `pay_time`      datetime      DEFAULT NULL            COMMENT '支付时间',
  `channel_order_no` varchar(64) DEFAULT NULL           COMMENT '第三方支付流水号',
  `member_expire_time` datetime DEFAULT NULL            COMMENT '本次开通后的会员到期时间',
  `remark`        varchar(255)  DEFAULT NULL            COMMENT '备注',
  `create_time`   datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`    tinyint       NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_channel_order_no` (`channel_order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员订单表';

-- 4. 支付流水表 payment_record
DROP TABLE IF EXISTS `payment_record`;
CREATE TABLE `payment_record` (
  `id`            bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `payment_no`    varchar(64)   NOT NULL                COMMENT '支付流水号',
  `order_no`      varchar(64)   NOT NULL                COMMENT '关联业务订单号',
  `user_id`       bigint        NOT NULL                COMMENT '用户id',
  `pay_type`      varchar(20)   DEFAULT NULL            COMMENT '支付方式',
  `pay_amount`    decimal(10,2) NOT NULL                COMMENT '支付金额(元)',
  `pay_status`    tinyint       NOT NULL DEFAULT '0'    COMMENT '状态: 0处理中 1成功 2失败 3退款',
  `channel_order_no` varchar(64) DEFAULT NULL           COMMENT '第三方渠道流水号',
  `callback_body` text          COMMENT '支付回调原始报文',
  `pay_time`      datetime      DEFAULT NULL            COMMENT '支付成功时间',
  `create_time`   datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`    tinyint       NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_payment_no` (`payment_no`),
  KEY `idx_order_no` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付流水表';

-- 5. 会员权益使用记录表 member_usage_record
DROP TABLE IF EXISTS `member_usage_record`;
CREATE TABLE `member_usage_record` (
  `id`          bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`     bigint      NOT NULL                COMMENT '用户id',
  `biz_type`    varchar(30) NOT NULL                COMMENT '权益类型: resume/interview/export',
  `biz_id`      bigint      DEFAULT NULL            COMMENT '关联业务id(简历/会话/导出)',
  `is_member`   tinyint     NOT NULL DEFAULT '0'    COMMENT '是否消耗会员权益: 0否(免费额度) 1是',
  `quota_date`  varchar(10) NOT NULL                COMMENT '统计日期 yyyyMMdd',
  `create_time` datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `is_deleted`  tinyint     NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_user_date` (`user_id`, `quota_date`),
  KEY `idx_biz` (`biz_type`, `biz_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员权益使用记录表(额度与结算依据)';

-- =============================================================
-- 二、简历与JD匹配
-- =============================================================

-- 6. 简历表 resume
DROP TABLE IF EXISTS `resume`;
CREATE TABLE `resume` (
  `id`                bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`           bigint       NOT NULL                COMMENT '所属用户id',
  `resume_name`       varchar(100) NOT NULL                COMMENT '简历名称',
  `original_file_url` varchar(255) DEFAULT NULL            COMMENT '原始简历OSS地址',
  `template_id`       bigint       DEFAULT NULL            COMMENT '使用的简历模板id',
  `base_info`         text         COMMENT '基础信息JSON(姓名/电话/邮箱/意向岗位等)',
  `parsed_content`    text         COMMENT 'AI解析后的结构化JSON(工作/项目/教育/技能)',
  `optimized_content` text         COMMENT '当前生效优化内容JSON',
  `diagnose_report`   text         COMMENT '最新诊断报告JSON',
  `current_version`   int          NOT NULL DEFAULT '1'    COMMENT '当前版本号',
  `status`            tinyint      NOT NULL DEFAULT '0'    COMMENT '状态: 0待解析 1解析中 2解析完成 3优化完成 4解析失败',
  `is_default`        tinyint      NOT NULL DEFAULT '0'    COMMENT '是否默认简历: 1是',
  `create_time`       datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`       datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`        tinyint      NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='简历表';

-- 7. 简历版本表 resume_version (多版本快照)
DROP TABLE IF EXISTS `resume_version`;
CREATE TABLE `resume_version` (
  `id`                bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `resume_id`         bigint       NOT NULL                COMMENT '简历id',
  `version_no`        int          NOT NULL                COMMENT '版本号',
  `version_name`      varchar(100) DEFAULT NULL            COMMENT '版本名称',
  `content`           text         COMMENT '该版本简历内容JSON',
  `match_score`       int          DEFAULT NULL            COMMENT '该版本JD匹配分',
  `match_jd_id`       bigint       DEFAULT NULL            COMMENT '匹配的JD id',
  `source`            varchar(20)  DEFAULT NULL            COMMENT '来源: original/ai_optimize/manual_edit',
  `create_time`       datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `is_deleted`        tinyint      NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_resume_id` (`resume_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='简历版本表';

-- 8. 简历优化记录表 resume_optimize_record
DROP TABLE IF EXISTS `resume_optimize_record`;
CREATE TABLE `resume_optimize_record` (
  `id`             bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`        bigint      NOT NULL                COMMENT '用户id',
  `resume_id`      bigint      NOT NULL                COMMENT '简历id',
  `resume_version_id` bigint   DEFAULT NULL            COMMENT '基于的版本id',
  `target_job`     varchar(100) DEFAULT NULL           COMMENT '优化目标岗位',
  `jd_id`          bigint      DEFAULT NULL            COMMENT '关联JD id(可选)',
  `prompt_text`    text        COMMENT '请求AI的原始prompt',
  `ai_response`    text        COMMENT 'AI返回的优化内容JSON',
  `input_tokens`   int         DEFAULT NULL            COMMENT '消耗input tokens',
  `output_tokens`  int         DEFAULT NULL            COMMENT '消耗output tokens',
  `cost_amount`    decimal(10,4) DEFAULT NULL          COMMENT '估算成本(元)',
  `status`         tinyint     NOT NULL DEFAULT '0'    COMMENT '状态: 0成功 1失败',
  `error_msg`      varchar(500) DEFAULT NULL           COMMENT '失败原因',
  `duration_ms`    int         DEFAULT NULL            COMMENT '耗时(毫秒)',
  `create_time`    datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `is_deleted`     tinyint     NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_resume_id` (`resume_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='简历优化记录表(AI调用审计与成本核算)';

-- 9. 岗位JD库表 jd_info
DROP TABLE IF EXISTS `jd_info`;
CREATE TABLE `jd_info` (
  `id`            bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `jd_title`      varchar(100) NOT NULL                COMMENT 'JD标题/岗位名称',
  `company_name`  varchar(100) DEFAULT NULL            COMMENT '公司名称',
  `industry`      varchar(50)  DEFAULT NULL            COMMENT '行业',
  `job_category`  varchar(50)  DEFAULT NULL            COMMENT '岗位类别: 技术/产品/运营等',
  `job_city`      varchar(50)  DEFAULT NULL            COMMENT '工作城市',
  `salary_min`    int          DEFAULT NULL            COMMENT '薪资下限(K)',
  `salary_max`    int          DEFAULT NULL            COMMENT '薪资上限(K)',
  `jd_content`    text         COMMENT 'JD完整文本',
  `required_skills` text       COMMENT '必备技能JSON数组',
  `hot_score`     int          NOT NULL DEFAULT '0'    COMMENT '热度分',
  `source`        varchar(30)  DEFAULT NULL            COMMENT '来源: admin/platform_import/user',
  `publish_time`  datetime     DEFAULT NULL            COMMENT '发布时间',
  `create_time`   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`    tinyint      NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_industry_category` (`industry`, `job_category`),
  KEY `idx_title` (`jd_title`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='岗位JD库表';

-- 10. 简历JD匹配记录表 resume_jd_match
DROP TABLE IF EXISTS `resume_jd_match`;
CREATE TABLE `resume_jd_match` (
  `id`              bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `resume_id`       bigint      NOT NULL                COMMENT '简历id',
  `jd_id`           bigint      NOT NULL                COMMENT 'JD id',
  `user_id`         bigint      NOT NULL                COMMENT '用户id',
  `match_score`     int         NOT NULL DEFAULT '0'    COMMENT '匹配分0-100',
  `match_detail`    text        COMMENT '匹配明细JSON(各维度得分/命中项/缺失项)',
  `match_time`      datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '匹配时间',
  `is_deleted`      tinyint     NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_resume_jd` (`resume_id`, `jd_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='简历JD匹配记录表';

-- 11. 简历模板表 resume_template
DROP TABLE IF EXISTS `resume_template`;
CREATE TABLE `resume_template` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `template_name` varchar(50) NOT NULL               COMMENT '模板名称',
  `template_img`  varchar(255) DEFAULT NULL          COMMENT '模板预览图',
  `style_json`  text         COMMENT '模板样式JSON',
  `is_premium`  tinyint      NOT NULL DEFAULT '0'    COMMENT '是否会员专属: 1是',
  `enable_flag` tinyint      NOT NULL DEFAULT '1'    COMMENT '是否启用: 1是',
  `sort`        int          NOT NULL DEFAULT '0'    COMMENT '排序',
  `create_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`  tinyint      NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='简历模板表';

-- =============================================================
-- 三、模拟面试全链路
-- =============================================================

-- 12. 面试会话表 interview_session
DROP TABLE IF EXISTS `interview_session`;
CREATE TABLE `interview_session` (
  `id`              bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`         bigint       NOT NULL                COMMENT '用户id',
  `resume_id`       bigint       DEFAULT NULL            COMMENT '关联简历id',
  `jd_id`           bigint       DEFAULT NULL            COMMENT '关联JD id(可选)',
  `jd_content`      text         DEFAULT NULL            COMMENT '面试关联的岗位JD原文(可选)',
  `job_title`       varchar(100) NOT NULL                COMMENT '目标岗位',
  `interview_type`  varchar(20)  NOT NULL                COMMENT '面试类型: HR面/技术面/综合面',
  `difficulty`      tinyint      NOT NULL DEFAULT '1'    COMMENT '难度: 1简单 2中等 3困难',
  `status`          tinyint      NOT NULL DEFAULT '0'    COMMENT '状态: 0进行中 1已结束 2已中断',
  `question_count`  int          NOT NULL DEFAULT '0'    COMMENT '已提问数',
  `max_question`    int          NOT NULL DEFAULT '10'   COMMENT '最大提问数',
  `total_score`     int          DEFAULT NULL            COMMENT '总分0-100',
  `review_report`   text         COMMENT '复盘报告JSON',
  `ai_model`        varchar(50)  DEFAULT NULL            COMMENT '使用的AI模型',
  `start_time`      datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '开始时间',
  `end_time`        datetime     DEFAULT NULL            COMMENT '结束时间',
  `create_time`     datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`     datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`      tinyint      NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_resume_id` (`resume_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='面试会话表';

-- 13. 面试对话消息表 interview_message
DROP TABLE IF EXISTS `interview_message`;
CREATE TABLE `interview_message` (
  `id`          bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `session_id`  bigint      NOT NULL                COMMENT '会话id',
  `role`        varchar(20) NOT NULL                COMMENT '角色: ai/user/system',
  `content`     text        NOT NULL                COMMENT '对话内容',
  `sequence`    int         NOT NULL DEFAULT '0'    COMMENT '消息序号(会话内递增)',
  `ai_model`    varchar(50) DEFAULT NULL            COMMENT 'AI模型',
  `create_time` datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `is_deleted`  tinyint     NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_session_id` (`session_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='面试对话消息表';

-- 14. 面试题库表 question_bank
DROP TABLE IF EXISTS `question_bank`;
CREATE TABLE `question_bank` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `industry`    varchar(50)  NOT NULL                COMMENT '行业',
  `job_title`   varchar(100) NOT NULL                COMMENT '岗位',
  `question_type` varchar(20) DEFAULT NULL           COMMENT '题型: HR面/技术面/综合',
  `question`    text         NOT NULL                COMMENT '题目',
  `answer`      text         NOT NULL                COMMENT '参考高分回答',
  `answer_tips` text         COMMENT '答题思路点拨',
  `difficulty`  tinyint      NOT NULL DEFAULT '1'    COMMENT '难度: 1简单 2中等 3困难',
  `hot_flag`    tinyint      NOT NULL DEFAULT '0'    COMMENT '是否热门: 1是',
  `create_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`  tinyint      NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_industry_job` (`industry`, `job_title`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='面试题库表';

-- 15. 面试评分维度表 interview_dimension
DROP TABLE IF EXISTS `interview_dimension`;
CREATE TABLE `interview_dimension` (
  `id`           bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `interview_type` varchar(20) NOT NULL              COMMENT '面试类型',
  `dimension_name` varchar(50) NOT NULL              COMMENT '维度名称(表达能力/技术深度等)',
  `weight`       decimal(5,2) NOT NULL DEFAULT '0'   COMMENT '权重(百分比, 各维度合计100)',
  `description`  varchar(255) DEFAULT NULL           COMMENT '维度说明',
  `sort`         int          NOT NULL DEFAULT '0'   COMMENT '排序',
  `enable_flag`  tinyint      NOT NULL DEFAULT '1'   COMMENT '是否启用',
  `create_time`  datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`  datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`   tinyint      NOT NULL DEFAULT '0'   COMMENT '逻辑删除',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='面试评分维度表(配置复盘维度与权重)';

-- 16. 面试单题评分表 interview_question_score
DROP TABLE IF EXISTS `interview_question_score`;
CREATE TABLE `interview_question_score` (
  `id`             bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `session_id`     bigint      NOT NULL                COMMENT '会话id',
  `message_id`     bigint      NOT NULL                COMMENT '对应问题消息id',
  `question`       text        COMMENT '问题文本',
  `user_answer`    text        COMMENT '用户回答',
  `score`          int         DEFAULT NULL            COMMENT '单题得分0-100',
  `ai_comment`     text        COMMENT 'AI点评',
  `improve_tip`    text        COMMENT '改进建议',
  `create_time`    datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `is_deleted`     tinyint     NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_session_id` (`session_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='面试单题评分表';

-- =============================================================
-- 四、求职行为与运营
-- =============================================================

-- 17. 投递记录表 apply_record
DROP TABLE IF EXISTS `apply_record`;
CREATE TABLE `apply_record` (
  `id`          bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`     bigint      NOT NULL                COMMENT '用户id',
  `jd_id`       bigint      NOT NULL                COMMENT 'JD id',
  `resume_id`   bigint      DEFAULT NULL            COMMENT '投递所用简历id',
  `apply_channel` varchar(30) DEFAULT NULL          COMMENT '投递渠道',
  `status`      tinyint     NOT NULL DEFAULT '0'    COMMENT '状态: 0已投递 1被查看 2待面试 3已offer 4已拒绝',
  `remark`      varchar(255) DEFAULT NULL           COMMENT '备注',
  `create_time` datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '投递时间',
  `update_time` datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`  tinyint     NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_jd_id` (`jd_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='投递记录表';

-- 18. 岗位收藏表 favorite
DROP TABLE IF EXISTS `favorite`;
CREATE TABLE `favorite` (
  `id`          bigint   NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`     bigint   NOT NULL                COMMENT '用户id',
  `jd_id`       bigint   NOT NULL                COMMENT 'JD id',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  `is_deleted`  tinyint  NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_jd` (`user_id`, `jd_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='岗位收藏表';

-- =============================================================
-- 五、后台管理与系统
-- =============================================================

-- 19. 系统公告表 notice
DROP TABLE IF EXISTS `notice`;
CREATE TABLE `notice` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title`       varchar(100) NOT NULL                COMMENT '公告标题',
  `content`     text         COMMENT '公告内容',
  `type`        varchar(20)  NOT NULL DEFAULT 'notice' COMMENT '类型: notice公告 activity活动',
  `target_role` varchar(20)  DEFAULT NULL            COMMENT '投放对象: all/member',
  `status`      tinyint      NOT NULL DEFAULT '1'    COMMENT '状态: 1发布 0下架',
  `publish_time` datetime    DEFAULT NULL            COMMENT '发布时间',
  `create_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`  tinyint      NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统公告表';

-- 20. 轮播图表 banner
DROP TABLE IF EXISTS `banner`;
CREATE TABLE `banner` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `banner_title` varchar(100) DEFAULT NULL           COMMENT '标题',
  `image_url`   varchar(255) NOT NULL                COMMENT '图片OSS地址',
  `link_url`    varchar(255) DEFAULT NULL            COMMENT '跳转链接',
  `position`    varchar(20)  NOT NULL DEFAULT 'home' COMMENT '位置: home首页',
  `sort`        int          NOT NULL DEFAULT '0'    COMMENT '排序',
  `enable_flag` tinyint      NOT NULL DEFAULT '1'    COMMENT '是否启用',
  `create_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`  tinyint      NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='轮播图表';

-- 21. 用户反馈表 user_feedback
DROP TABLE IF EXISTS `user_feedback`;
CREATE TABLE `user_feedback` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`     bigint       NOT NULL                COMMENT '用户id',
  `feedback_type` varchar(20) DEFAULT NULL           COMMENT '类型: bug/advice/question',
  `content`     varchar(1000) NOT NULL               COMMENT '反馈内容',
  `contact`     varchar(100) DEFAULT NULL            COMMENT '联系方式',
  `images`      varchar(2000) DEFAULT NULL           COMMENT '截图OSS地址(逗号分隔)',
  `status`      tinyint      NOT NULL DEFAULT '0'    COMMENT '状态: 0待处理 1处理中 2已处理',
  `reply`       varchar(500) DEFAULT NULL            COMMENT '处理回复',
  `handle_time` datetime     DEFAULT NULL            COMMENT '处理时间',
  `create_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`  tinyint      NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户反馈表';

-- 22. 后台操作日志表 operate_log
DROP TABLE IF EXISTS `operate_log`;
CREATE TABLE `operate_log` (
  `id`           bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `admin_id`     bigint       DEFAULT NULL            COMMENT '操作管理员id',
  `module`       varchar(30)  DEFAULT NULL            COMMENT '模块',
  `operation`    varchar(50)  DEFAULT NULL            COMMENT '操作类型',
  `method`       varchar(100) DEFAULT NULL            COMMENT '请求方法',
  `request_url`  varchar(255) DEFAULT NULL            COMMENT '请求地址',
  `request_params` text       COMMENT '请求参数',
  `ip`           varchar(50)  DEFAULT NULL            COMMENT '操作IP',
  `status`       tinyint      NOT NULL DEFAULT '0'    COMMENT '结果: 0成功 1失败',
  `error_msg`    varchar(500) DEFAULT NULL            COMMENT '异常信息',
  `duration_ms`  int          DEFAULT NULL            COMMENT '耗时(毫秒)',
  `create_time`  datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `is_deleted`   tinyint      NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台操作日志表';

-- =============================================================
-- 六、初始化数据
-- =============================================================

-- 6.1 默认管理员账号: admin / admin123 (BCrypt, 生产环境务必重置)
INSERT INTO `user` (`username`, `password`, `nickname`, `role`, `member_status`, `user_status`) VALUES
('admin', '$2b$10$B4QznBkALds6ATMoYKq.tuQML46RnQVBVXqEsvvvL76aM/nER./FG', '系统管理员', 0, 1, 1);

-- 6.2 会员套餐
INSERT INTO `member_plan` (`plan_name`, `plan_code`, `plan_month`, `price`, `original_price`, `resume_limit`, `interview_limit`, `export_limit`, `enable_flag`, `sort`, `description`) VALUES
('月度会员', 'month_1', 1, 29.00, 39.00, 0, 0, 0, 1, 1, '30天不限次简历优化与模拟面试，支持简历导出'),
('半年会员', 'month_6', 6, 149.00, 234.00, 0, 0, 0, 1, 2, '180天不限次使用，享8.5折'),
('年度会员', 'year_1', 12, 259.00, 468.00, 0, 0, 0, 1, 3, '365天不限次使用，享5.5折，含全部高级模板');

-- 6.3 面试评分维度(技术面 / HR面)
INSERT INTO `interview_dimension` (`interview_type`, `dimension_name`, `weight`, `description`, `sort`) VALUES
('技术面', '技术深度', 30.00, '对核心知识点的理解深度', 1),
('技术面', '项目经验', 25.00, '项目描述是否真实具体、有亮点', 2),
('技术面', '逻辑表达', 25.00, '回答是否条理清晰、结构化', 3),
('技术面', '岗位匹配', 20.00, '与目标岗位的契合度', 4),
('HR面', '表达能力', 30.00, '语言流畅度与感染力', 1),
('HR面', '应变能力', 25.00, '面对追问与压力的反应', 2),
('HR面', '价值观匹配', 25.00, '与公司文化的契合', 3),
('HR面', '职业规划', 20.00, '规划是否清晰合理', 4);

-- 6.4 面试题库
INSERT INTO `question_bank` (`industry`, `job_title`, `question_type`, `question`, `answer`, `answer_tips`, `difficulty`, `hot_flag`) VALUES
('互联网', 'Java后端开发', 'HR面', '请做一下自我介绍，重点介绍项目经历。', '我是谁(教育/工作背景)->做过什么(核心项目+量化成果)->擅长什么(技术栈)->为什么适合这个岗位。控制1-2分钟。', '突出与岗位相关的关键词，数据量化。', 1, 1),
('互联网', 'Java后端开发', '技术面', 'HashMap底层数据结构是什么？说说put过程。', '数组+链表/红黑树; hash定位桶; 链长超阈值转红黑树; 扩容机制。结合JDK8/11差异说明。', '分条回答，带复杂度分析。', 2, 1),
('互联网', 'Java后端开发', '技术面', 'Spring事务的传播机制有哪些？', 'REQUIRED/REQUIRES_NEW/NESTED等7种，说明各自适用场景与嵌套行为。', '结合实际场景举例。', 2, 1),
('互联网', 'Java后端开发', '技术面', '如何保证缓存与数据库的一致性？', '先更新DB再删缓存/延迟双删/消息队列异步补偿，说明取舍与最终一致。', '体现方案权衡思维。', 3, 1),
('互联网', 'Java后端开发', '技术面', '说说JVM内存模型与常见的垃圾回收器。', '堆/栈/方法区划分，CMS/G1/ZGC特点与适用场景，GC参数调优经验。', '结合线上调优案例更佳。', 3, 0),
('互联网', '前端开发', '技术面', '谈谈Vue3响应式原理与Vue2的区别。', 'Vue2基于Object.defineProperty，Vue3基于Proxy，说明依赖收集与性能优势。', '对比回答体现深度。', 2, 1),
('互联网', '前端开发', '技术面', '描述从输入URL到页面渲染的完整过程。', 'DNS->TCP->HTTP->响应->HTML解析->CSSOM->渲染树->布局绘制。', '分阶段逐步说明。', 2, 1),
('互联网', '产品经理', 'HR面', '请介绍一个你负责过的产品项目。', '用STAR法则: 背景-任务-行动-结果，突出数据指标与推动过程。', '量化结果，说明协作。', 1, 1),
('金融', '数据分析师', '技术面', '如何设计用户留存分析的指标体系？', '核心留存指标(次日/7日/30日)到漏斗拆解，结合用户分层与行为分析。', '体现指标体系构建能力。', 2, 0),
('通用', '通用', 'HR面', '你的职业规划是什么？未来3年的目标？', '短期提升硬技能->中期承担更大责任->长期成为领域专家，结合岗位说明。', '真诚且与岗位相关。', 1, 1);

-- 6.5 简历模板
INSERT INTO `resume_template` (`template_name`, `template_img`, `style_json`, `is_premium`, `enable_flag`, `sort`) VALUES
('经典简约', 'https://oss.xxx/template/classic.png', '{"font":"默认","accent":"#2563eb","layout":"single"}', 0, 1, 1),
('现代商务', 'https://oss.xxx/template/modern.png', '{"font":"默认","accent":"#0ea5e9","layout":"single"}', 0, 1, 2),
('创意配色', 'https://oss.xxx/template/creative.png', '{"font":"默认","accent":"#f43f5e","layout":"single"}', 1, 1, 3);

-- 6.6 岗位JD库
INSERT INTO `jd_info` (`jd_title`, `company_name`, `industry`, `job_category`, `job_city`, `salary_min`, `salary_max`, `jd_content`, `required_skills`, `hot_score`) VALUES
('Java后端开发工程师', '某互联网科技公司', '互联网', '技术', '郑州', 15, 25, '负责核心业务系统后端研发，参与高并发架构设计……', '["Java","SpringBoot","MySQL","Redis","高并发"]', 98),
('前端开发工程师', '某SaaS公司', '互联网', '技术', '郑州', 12, 20, '负责Web端产品研发，参与组件库建设……', '["Vue3","TypeScript","Vite"]', 90),
('产品经理', '某电商平台', '互联网', '产品', '郑州', 13, 22, '负责电商核心流程产品设计，推动项目落地……', '["PRD","数据分析","项目管理"]', 85);

-- =============================================================
-- 七、上线前检查清单(建议)
-- =============================================================
-- 1. 大文本字段(parsed_content/optimized_content/review_report等)若超 64KB, 需将字段类型调整为 LONGTEXT
-- 2. 生产环境 user.password 必须为 BCrypt 密文, 禁止明文
-- 3. 根据真实查询频度补充联合索引; 高频统计可引入汇总表
-- 4. 支付相关表(payment_record/member_order)建议增加唯一约束与幂等处理
-- 5. 面试会话历史量大后, 建议按 user_id 分区或归档冷数据
-- =============================================================

-- =============================================================
-- 八、面试心得社区（V3.1 新增）
-- =============================================================

DROP TABLE IF EXISTS `community_post`;
CREATE TABLE `community_post` (
  `id`             bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`        bigint       NOT NULL                COMMENT '作者id',
  `content`        varchar(2000) NOT NULL               COMMENT '正文',
  `images`         varchar(2000) DEFAULT NULL           COMMENT '图片地址JSON数组',
  `topic`          varchar(40)  DEFAULT NULL            COMMENT '话题标签',
  `company`        varchar(100) DEFAULT NULL            COMMENT '相关公司',
  `position`       varchar(100) DEFAULT NULL            COMMENT '相关岗位',
  `like_count`     int          NOT NULL DEFAULT '0'    COMMENT '点赞数',
  `comment_count`  int          NOT NULL DEFAULT '0'    COMMENT '评论数',
  `view_count`     int          NOT NULL DEFAULT '0'    COMMENT '浏览数',
  `create_time`    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`     tinyint      NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_create_time` (`create_time`),
  KEY `idx_topic` (`topic`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='面试心得帖子';

DROP TABLE IF EXISTS `community_comment`;
CREATE TABLE `community_comment` (
  `id`             bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `post_id`        bigint       NOT NULL                COMMENT '帖子id',
  `user_id`        bigint       NOT NULL                COMMENT '评论人id',
  `content`        varchar(500) NOT NULL                COMMENT '评论内容',
  `create_time`    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `is_deleted`     tinyint      NOT NULL DEFAULT '0'    COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_post` (`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='面试心得评论';

DROP TABLE IF EXISTS `community_post_like`;
CREATE TABLE `community_post_like` (
  `id`             bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `post_id`        bigint       NOT NULL                COMMENT '帖子id',
  `user_id`        bigint       NOT NULL                COMMENT '用户id',
  `create_time`    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_user` (`post_id`, `user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='面试心得点赞';
