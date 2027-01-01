-- nginxLens full initialization: empty database only.
-- Order: ZXL framework, file storage, nginxLens business.

-- 基础后台初始化（20 张表）；与系统管理 01～12 文件保持一致，二选一执行。
-- EMPTY DATABASE INITIALIZATION ONLY: includes DROP TABLE statements.
-- Source: sql/mysql/system-系统管理/01-菜单权限.sql
-- 菜单与基础目录：表结构及本功能初始化数据。
-- 仅用于空库初始化；包含 DROP TABLE，不可在存量库重复执行。
SET NAMES utf8mb4;
SET @zxl_init_foreign_key_checks = @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- Table structure for system_menu
DROP TABLE IF EXISTS `system_menu`;
CREATE TABLE `system_menu`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '菜单ID',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '菜单名称',
  `permission` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '权限标识',
  `type` tinyint NOT NULL COMMENT '菜单类型',
  `sort` int NOT NULL DEFAULT 0 COMMENT '显示顺序',
  `parent_id` bigint NOT NULL DEFAULT 0 COMMENT '父菜单ID',
  `path` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '路由地址',
  `icon` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '#' COMMENT '菜单图标',
  `component` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '组件路径',
  `component_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '组件名',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '菜单状态',
  `visible` bit(1) NOT NULL DEFAULT b'1' COMMENT '是否可见',
  `keep_alive` bit(1) NOT NULL DEFAULT b'1' COMMENT '是否缓存',
  `always_show` bit(1) NOT NULL DEFAULT b'1' COMMENT '是否总是显示',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 12732 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '菜单权限表';

-- 本功能菜单、权限、字典及初始化记录。
BEGIN;
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (1, '系统管理', '', 1, 10, 0, '/system', 'ep:tools', NULL, NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (2, '基础设施', '', 1, 20, 0, '/infra', 'ep:monitor', NULL, NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (6, '菜单管理', '', 2, 3, 1, 'menu', 'ep:menu', 'system/menu/index', 'SystemMenu', 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (12, '审计日志', '', 1, 9, 1, 'log', 'ep:document-copy', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (35, '菜单查询', 'system:menu:query', 3, 1, 6, '', '#', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (36, '菜单新增', 'system:menu:create', 3, 2, 6, '', '#', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (37, '菜单修改', 'system:menu:update', 3, 3, 6, '', '#', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (38, '菜单删除', 'system:menu:delete', 3, 4, 6, '', '#', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
COMMIT;

SET FOREIGN_KEY_CHECKS = @zxl_init_foreign_key_checks;

-- Source: sql/mysql/system-系统管理/02-字典管理.sql
-- 公共字典与字典管理：表结构及本功能初始化数据。
-- 仅用于空库初始化；包含 DROP TABLE，不可在存量库重复执行。
SET NAMES utf8mb4;
SET @zxl_init_foreign_key_checks = @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- Table structure for system_dict_data
DROP TABLE IF EXISTS `system_dict_data`;
CREATE TABLE `system_dict_data`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '字典编码',
  `sort` int NOT NULL DEFAULT 0 COMMENT '字典排序',
  `label` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '字典标签',
  `value` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '字典键值',
  `dict_type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '字典类型',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态（0正常 1停用）',
  `color_type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '颜色类型',
  `css_class` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT 'css 样式',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1337 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '字典数据表';

-- Table structure for system_dict_type
DROP TABLE IF EXISTS `system_dict_type`;
CREATE TABLE `system_dict_type`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '字典主键',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '字典名称',
  `type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '字典类型',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态（0正常 1停用）',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `deleted_time` datetime NULL DEFAULT NULL COMMENT '删除时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 280 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '字典类型表';

-- 本功能菜单、权限、字典及初始化记录。
BEGIN;
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (9, '字典管理', '', 2, 6, 1, 'dict', 'ep:collection', 'system/dict/index', 'SystemDictType', 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (48, '字典查询', 'system:dict:query', 3, 1, 9, '#', '#', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (49, '字典新增', 'system:dict:create', 3, 2, 9, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (50, '字典修改', 'system:dict:update', 3, 3, 9, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (51, '字典删除', 'system:dict:delete', 3, 4, 9, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (52, '字典导出', 'system:dict:export', 3, 5, 9, '#', '#', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (16, 1, '开启', '0', 'common_status', 0, 'primary', '', '开启状态', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (17, 2, '关闭', '1', 'common_status', 0, 'info', '', '关闭状态', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (34, 1, '是', 'true', 'infra_boolean_string', 0, 'danger', '', 'Boolean 是否类型 - 是', '', '2021-01-19 03:20:55', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (35, 1, '否', 'false', 'infra_boolean_string', 0, 'info', '', 'Boolean 是否类型 - 否', '', '2021-01-19 03:20:55', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (42, 1, '会员', '1', 'user_type', 0, 'primary', '', NULL, '', '2021-02-26 00:16:27', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (43, 2, '管理员', '2', 'user_type', 0, 'success', '', NULL, '', '2021-02-26 00:16:34', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (148, 10, '微信小程序', '10', 'terminal', 0, 'default', '', '终端 - 微信小程序', '1', '2022-12-10 10:51:11', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (149, 20, 'H5 网页', '20', 'terminal', 0, 'default', '', '终端 - H5 网页', '1', '2022-12-10 10:51:30', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (150, 11, '微信公众号', '11', 'terminal', 0, 'default', '', '终端 - 微信公众号', '1', '2022-12-10 10:54:16', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (151, 31, '苹果 App', '31', 'terminal', 0, 'default', '', '终端 - 苹果 App', '1', '2022-12-10 10:54:42', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (152, 32, '安卓 App', '32', 'terminal', 0, 'default', '', '终端 - 安卓 App', '1', '2022-12-10 10:55:02', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_type` (`id`, `name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES (5, '系统状态', 'common_status', 0, NULL, 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0', NULL);
INSERT INTO `system_dict_type` (`id`, `name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES (6, 'Boolean 是否类型', 'infra_boolean_string', 0, 'boolean 转是否', '', '2021-01-19 03:20:08', '', '2026-08-14 01:49:42', b'0', NULL);
INSERT INTO `system_dict_type` (`id`, `name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES (11, '用户类型', 'user_type', 0, NULL, '', '2021-02-26 00:15:51', '', '2026-08-14 01:49:42', b'0', NULL);
INSERT INTO `system_dict_type` (`id`, `name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES (42, '终端', 'terminal', 0, '终端', '1', '2022-12-10 10:50:50', '1', '2026-08-14 01:49:42', b'0', NULL);
COMMIT;

SET FOREIGN_KEY_CHECKS = @zxl_init_foreign_key_checks;

-- Source: sql/mysql/system-系统管理/03-部门管理.sql
-- 部门：表结构及本功能初始化数据。
-- 仅用于空库初始化；包含 DROP TABLE，不可在存量库重复执行。
-- 依赖公共菜单表与字典表；按 README 顺序导入。
SET NAMES utf8mb4;
SET @zxl_init_foreign_key_checks = @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- Table structure for system_dept
DROP TABLE IF EXISTS `system_dept`;
CREATE TABLE `system_dept`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '部门id',
  `name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '部门名称',
  `parent_id` bigint NOT NULL DEFAULT 0 COMMENT '父部门id',
  `sort` int NOT NULL DEFAULT 0 COMMENT '显示顺序',
  `leader_user_id` bigint NULL DEFAULT NULL COMMENT '负责人',
  `phone` varchar(11) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '联系电话',
  `email` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '邮箱',
  `status` tinyint NOT NULL COMMENT '部门状态（0正常 1停用）',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 122 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '部门表';

-- 本功能菜单、权限、字典及初始化记录。
BEGIN;
INSERT INTO `system_dept` (`id`, `name`, `parent_id`, `sort`, `leader_user_id`, `phone`, `email`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (100, 'ZXL', 0, 0, 1, '', '', 0, 'admin', '2021-01-05 17:03:47', '1', '2026-01-04 18:01:12', b'0', 1);
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (7, '部门管理', '', 2, 4, 1, 'dept', 'fa:address-card', 'system/dept/index', 'SystemDept', 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (39, '部门查询', 'system:dept:query', 3, 1, 7, '', '#', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (40, '部门新增', 'system:dept:create', 3, 2, 7, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (41, '部门修改', 'system:dept:update', 3, 3, 7, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (42, '部门删除', 'system:dept:delete', 3, 4, 7, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
COMMIT;

SET FOREIGN_KEY_CHECKS = @zxl_init_foreign_key_checks;

-- Source: sql/mysql/system-系统管理/04-岗位管理.sql
-- 岗位：表结构及本功能初始化数据。
-- 仅用于空库初始化；包含 DROP TABLE，不可在存量库重复执行。
-- 依赖公共菜单表与字典表；按 README 顺序导入。
SET NAMES utf8mb4;
SET @zxl_init_foreign_key_checks = @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- Table structure for system_post
DROP TABLE IF EXISTS `system_post`;
CREATE TABLE `system_post`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '岗位ID',
  `code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '岗位编码',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '岗位名称',
  `sort` int NOT NULL COMMENT '显示顺序',
  `status` tinyint NOT NULL COMMENT '状态（0正常 1停用）',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 9 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '岗位信息表';

-- 本功能菜单、权限、字典及初始化记录。
BEGIN;
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (8, '岗位管理', '', 2, 5, 1, 'post', 'fa:address-book-o', 'system/post/index', 'SystemPost', 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (43, '岗位查询', 'system:post:query', 3, 1, 8, '', '#', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (44, '岗位新增', 'system:post:create', 3, 2, 8, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (45, '岗位修改', 'system:post:update', 3, 3, 8, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (46, '岗位删除', 'system:post:delete', 3, 4, 8, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (47, '岗位导出', 'system:post:export', 3, 5, 8, '', '#', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
COMMIT;

SET FOREIGN_KEY_CHECKS = @zxl_init_foreign_key_checks;

-- Source: sql/mysql/system-系统管理/05-角色管理.sql
-- 角色与角色菜单关系：表结构及本功能初始化数据。
-- 仅用于空库初始化；包含 DROP TABLE，不可在存量库重复执行。
-- 依赖公共菜单表与字典表；按 README 顺序导入。
SET NAMES utf8mb4;
SET @zxl_init_foreign_key_checks = @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- Table structure for system_role
DROP TABLE IF EXISTS `system_role`;
CREATE TABLE `system_role`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色名称',
  `code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色权限字符串',
  `sort` int NOT NULL COMMENT '显示顺序',
  `data_scope` tinyint NOT NULL DEFAULT 1 COMMENT '数据范围（1：全部数据权限 2：自定数据权限 3：本部门数据权限 4：本部门及以下数据权限）',
  `data_scope_dept_ids` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '数据范围(指定部门数组)',
  `status` tinyint NOT NULL COMMENT '角色状态（0正常 1停用）',
  `type` tinyint NOT NULL COMMENT '角色类型',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 164 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '角色信息表';

-- Table structure for system_role_menu
DROP TABLE IF EXISTS `system_role_menu`;
CREATE TABLE `system_role_menu`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增编号',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `menu_id` bigint NOT NULL COMMENT '菜单ID',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_role_id`(`role_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 9087 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '角色和菜单关联表';

-- 本功能菜单、权限、字典及初始化记录。
BEGIN;
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (5, '角色管理', '', 2, 2, 1, 'role', 'ep:user', 'system/role/index', 'SystemRole', 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (30, '角色查询', 'system:role:query', 3, 1, 5, '', '#', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (31, '角色新增', 'system:role:create', 3, 2, 5, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (32, '角色修改', 'system:role:update', 3, 3, 5, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (33, '角色删除', 'system:role:delete', 3, 4, 5, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (34, '角色导出', 'system:role:export', 3, 5, 5, '', '#', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (78, '设置角色菜单权限', 'system:permission:assign-role-menu', 3, 6, 5, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2021-01-06 17:53:44', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (79, '设置角色数据权限', 'system:permission:assign-role-data-scope', 3, 7, 5, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2021-01-06 17:56:31', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (80, '设置用户角色', 'system:permission:assign-user-role', 3, 8, 5, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2021-01-07 10:23:28', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_role` (`id`, `name`, `code`, `sort`, `data_scope`, `data_scope_dept_ids`, `status`, `type`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1, '超级管理员', 'super_admin', 1, 1, '', 0, 1, '超级管理员', 'admin', '2021-01-05 17:03:48', '', '2022-02-22 05:08:21', b'0', 1);
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (21, 1, '内置', '1', 'system_role_type', 0, 'danger', '', '内置角色', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (22, 2, '自定义', '2', 'system_role_type', 0, 'primary', '', '自定义角色', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_type` (`id`, `name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES (28, '角色类型', 'system_role_type', 0, '角色类型', '1', '2022-02-16 13:01:46', '1', '2026-08-14 01:49:42', b'0', NULL);
COMMIT;

SET FOREIGN_KEY_CHECKS = @zxl_init_foreign_key_checks;

-- Source: sql/mysql/system-系统管理/06-用户管理.sql
-- 用户与用户角色、岗位关系：表结构及本功能初始化数据。
-- 仅用于空库初始化；包含 DROP TABLE，不可在存量库重复执行。
-- 依赖公共菜单表与字典表；按 README 顺序导入。
SET NAMES utf8mb4;
SET @zxl_init_foreign_key_checks = @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- Table structure for system_user_post
DROP TABLE IF EXISTS `system_user_post`;
CREATE TABLE `system_user_post`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
  `user_id` bigint NOT NULL DEFAULT 0 COMMENT '用户ID',
  `post_id` bigint NOT NULL DEFAULT 0 COMMENT '岗位ID',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 130 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户岗位表';

-- Table structure for system_user_role
DROP TABLE IF EXISTS `system_user_role`;
CREATE TABLE `system_user_role`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增编号',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 89 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户和角色关联表';

-- Table structure for system_users
DROP TABLE IF EXISTS `system_users`;
CREATE TABLE `system_users`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户账号',
  `password` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '密码',
  `nickname` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户昵称',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注',
  `dept_id` bigint NULL DEFAULT NULL COMMENT '部门ID',
  `post_ids` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '岗位编号数组',
  `email` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '用户邮箱',
  `mobile` varchar(11) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '手机号码',
  `sex` tinyint NULL DEFAULT 0 COMMENT '用户性别',
  `avatar` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '头像地址',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '帐号状态（0正常 1停用）',
  `login_ip` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '最后登录IP',
  `login_date` datetime NULL DEFAULT NULL COMMENT '最后登录时间',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_username`(`username` ASC) USING BTREE,
  INDEX `idx_mobile`(`mobile` ASC) USING BTREE,
  INDEX `idx_email`(`email` ASC) USING BTREE,
  INDEX `idx_dept_id`(`dept_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 249 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户信息表';

-- 本功能菜单、权限、字典及初始化记录。
BEGIN;
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (4, '用户管理', 'system:user:list', 2, 1, 1, 'user', 'ep:avatar', 'system/user/index', 'SystemUser', 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (23, '用户查询', 'system:user:query', 3, 1, 4, '', '#', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (24, '用户新增', 'system:user:create', 3, 2, 4, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25, '用户修改', 'system:user:update', 3, 3, 4, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (26, '用户删除', 'system:user:delete', 3, 4, 4, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (27, '用户导出', 'system:user:export', 3, 5, 4, '', '#', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (28, '用户导入', 'system:user:import', 3, 6, 4, '', '#', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (29, '重置密码', 'system:user:update-password', 3, 7, 4, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_user_role` (`id`, `user_id`, `role_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1, 1, 1, '', '2022-01-11 13:19:45', '', '2022-05-12 12:35:17', b'0', 1);
INSERT INTO `system_users` (`id`, `username`, `password`, `nickname`, `remark`, `dept_id`, `post_ids`, `email`, `mobile`, `sex`, `avatar`, `status`, `login_ip`, `login_date`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1, 'admin', '$2a$04$.vd8nPeLwxt6hnSzmAoAyul8BOLX7Cib6QhcxRe30rfvrIPQHH1OG', 'ZXL Admin', '系统管理员', 100, '[]', '', '', 1, '', 0, '', NULL, 'admin', '2021-01-05 17:03:47', NULL, '2026-08-30 17:05:41', b'0', 1);
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (1, 1, '男', '1', 'system_user_sex', 0, 'primary', 'A', '性别男', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (2, 2, '女', '2', 'system_user_sex', 0, 'success', '', '性别女', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_type` (`id`, `name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES (1, '用户性别', 'system_user_sex', 0, NULL, 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0', NULL);
COMMIT;

SET FOREIGN_KEY_CHECKS = @zxl_init_foreign_key_checks;

-- Source: sql/mysql/system-系统管理/07-认证与OAuth2.sql
-- 认证令牌与 OAuth2：表结构及本功能初始化数据。
-- 仅用于空库初始化；包含 DROP TABLE，不可在存量库重复执行。
-- 依赖公共菜单表与字典表；按 README 顺序导入。
SET NAMES utf8mb4;
SET @zxl_init_foreign_key_checks = @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- Table structure for system_oauth2_access_token
DROP TABLE IF EXISTS `system_oauth2_access_token`;
CREATE TABLE `system_oauth2_access_token`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `user_id` bigint NOT NULL COMMENT '用户编号',
  `user_type` tinyint NOT NULL COMMENT '用户类型',
  `user_info` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户信息',
  `access_token` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '访问令牌',
  `refresh_token` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '刷新令牌',
  `client_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '客户端编号',
  `scopes` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '授权范围',
  `expires_time` datetime NOT NULL COMMENT '过期时间',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_access_token`(`access_token` ASC) USING BTREE,
  INDEX `idx_refresh_token`(`refresh_token` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 121205 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'OAuth2 访问令牌';

-- Table structure for system_oauth2_approve
DROP TABLE IF EXISTS `system_oauth2_approve`;
CREATE TABLE `system_oauth2_approve`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `user_id` bigint NOT NULL COMMENT '用户编号',
  `user_type` tinyint NOT NULL COMMENT '用户类型',
  `client_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '客户端编号',
  `scope` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '授权范围',
  `approved` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否接受',
  `expires_time` datetime NOT NULL COMMENT '过期时间',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_id_user_type_client_id`(`user_id` ASC, `user_type` ASC, `client_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 84 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'OAuth2 批准表';

-- Table structure for system_oauth2_client
DROP TABLE IF EXISTS `system_oauth2_client`;
CREATE TABLE `system_oauth2_client`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `client_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '客户端编号',
  `secret` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '客户端密钥',
  `name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '应用名',
  `logo` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '应用图标',
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '应用描述',
  `status` tinyint NOT NULL COMMENT '状态',
  `access_token_validity_seconds` int NOT NULL COMMENT '访问令牌的有效期',
  `refresh_token_validity_seconds` int NOT NULL COMMENT '刷新令牌的有效期',
  `redirect_uris` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '可重定向的 URI 地址',
  `authorized_grant_types` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '授权类型',
  `scopes` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '授权范围',
  `auto_approve_scopes` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '自动通过的授权范围',
  `authorities` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '权限',
  `resource_ids` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '资源',
  `additional_information` varchar(4096) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '附加信息',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_client_id`(`client_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 43 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'OAuth2 客户端表';

-- Table structure for system_oauth2_code
DROP TABLE IF EXISTS `system_oauth2_code`;
CREATE TABLE `system_oauth2_code`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `user_id` bigint NOT NULL COMMENT '用户编号',
  `user_type` tinyint NOT NULL COMMENT '用户类型',
  `code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '授权码',
  `client_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '客户端编号',
  `scopes` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '授权范围',
  `expires_time` datetime NOT NULL COMMENT '过期时间',
  `redirect_uri` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '可重定向的 URI 地址',
  `state` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '状态',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_code`(`code` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 155 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'OAuth2 授权码表';

-- Table structure for system_oauth2_refresh_token
DROP TABLE IF EXISTS `system_oauth2_refresh_token`;
CREATE TABLE `system_oauth2_refresh_token`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `user_id` bigint NOT NULL COMMENT '用户编号',
  `refresh_token` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '刷新令牌',
  `user_type` tinyint NOT NULL COMMENT '用户类型',
  `client_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '客户端编号',
  `scopes` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '授权范围',
  `expires_time` datetime NOT NULL COMMENT '过期时间',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_refresh_token`(`refresh_token` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5342 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'OAuth2 刷新令牌';

-- 本功能菜单、权限、字典及初始化记录。
BEGIN;
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (13, '令牌管理', '', 2, 2, 201, 'token', 'fa:key', 'system/oauth2/token/index', 'SystemTokenClient', 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (66, '令牌列表', 'system:oauth2-token:page', 3, 1, 13, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (67, '令牌删除', 'system:oauth2-token:delete', 3, 2, 13, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (201, 'OAuth 2.0', '', 2, 10, 1, 'oauth2', 'fa:dashcube', NULL, NULL, 0, b'1', b'1', b'1', '1', '2022-05-09 23:38:17', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (202, '应用管理', '', 2, 0, 201, 'oauth2/application', 'fa:hdd-o', 'system/oauth2/client/index', 'SystemOAuth2Client', 0, b'1', b'1', b'1', '', '2022-05-10 16:26:33', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (203, '客户端查询', 'system:oauth2-client:query', 3, 1, 202, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2022-05-10 16:26:33', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (204, '客户端创建', 'system:oauth2-client:create', 3, 2, 202, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2022-05-10 16:26:33', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (205, '客户端更新', 'system:oauth2-client:update', 3, 3, 202, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2022-05-10 16:26:33', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (206, '客户端删除', 'system:oauth2-client:delete', 3, 4, 202, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2022-05-10 16:26:33', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_oauth2_client` (`id`, `client_id`, `secret`, `name`, `logo`, `description`, `status`, `access_token_validity_seconds`, `refresh_token_validity_seconds`, `redirect_uris`, `authorized_grant_types`, `scopes`, `auto_approve_scopes`, `authorities`, `resource_ids`, `additional_information`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (1, 'default', 'admin123', 'ZXL', 'https://example.com/20250502/sort2_1746189740718.png', '我是描述', 0, 1800, 2592000, '[\"https://example.com\",\"https://doc.zxl.cn\"]', '[\"password\",\"authorization_code\",\"implicit\",\"refresh_token\",\"client_credentials\"]', '[\"user.read\",\"user.write\"]', '[]', '[\"user.read\",\"user.write\"]', '[]', '{}', '1', '2022-05-11 21:47:12', '1', '2025-12-07 20:07:09', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (111, 1, 'password', 'password', 'system_oauth2_grant_type', 0, 'default', '', '密码模式', '1', '2022-05-12 00:22:05', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (112, 2, 'authorization_code', 'authorization_code', 'system_oauth2_grant_type', 0, 'primary', '', '授权码模式', '1', '2022-05-12 00:22:59', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (113, 3, 'implicit', 'implicit', 'system_oauth2_grant_type', 0, 'success', '', '简化模式', '1', '2022-05-12 00:23:40', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (114, 4, 'client_credentials', 'client_credentials', 'system_oauth2_grant_type', 0, 'default', '', '客户端模式', '1', '2022-05-12 00:23:51', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (115, 5, 'refresh_token', 'refresh_token', 'system_oauth2_grant_type', 0, 'info', '', '刷新模式', '1', '2022-05-12 00:24:02', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_type` (`id`, `name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES (30, 'OAuth 2.0 授权类型', 'system_oauth2_grant_type', 0, 'OAuth 2.0 授权类型（模式）', '1', '2022-05-12 00:20:52', '1', '2026-08-14 01:49:42', b'0', NULL);
COMMIT;

SET FOREIGN_KEY_CHECKS = @zxl_init_foreign_key_checks;

-- Source: sql/mysql/system-系统管理/08-租户管理.sql
-- 租户与套餐：表结构及本功能初始化数据。
-- 仅用于空库初始化；包含 DROP TABLE，不可在存量库重复执行。
-- 依赖公共菜单表与字典表；按 README 顺序导入。
SET NAMES utf8mb4;
SET @zxl_init_foreign_key_checks = @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- Table structure for system_tenant
DROP TABLE IF EXISTS `system_tenant`;
CREATE TABLE `system_tenant`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '租户编号',
  `name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '租户名',
  `contact_user_id` bigint NULL DEFAULT NULL COMMENT '联系人的用户编号',
  `contact_name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '联系人',
  `contact_mobile` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '联系手机',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '租户状态',
  `websites` varchar(1024) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '绑定域名数组',
  `package_id` bigint NOT NULL COMMENT '租户套餐编号',
  `expire_time` datetime NOT NULL COMMENT '过期时间',
  `account_count` int NOT NULL COMMENT '账号数量',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 162 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '租户表';

-- Table structure for system_tenant_package
DROP TABLE IF EXISTS `system_tenant_package`;
CREATE TABLE `system_tenant_package`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '套餐编号',
  `name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '套餐名',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '租户状态（0正常 1停用）',
  `remark` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '备注',
  `menu_ids` varchar(4096) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '关联的菜单编号',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 114 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '租户套餐表';

-- 本功能菜单、权限、字典及初始化记录。
BEGIN;
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (129, '租户列表', '', 2, 0, 181, 'list', 'ep:house', 'system/tenant/index', 'SystemTenant', 0, b'1', b'1', b'1', '', '2021-12-14 12:31:43', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (130, '租户查询', 'system:tenant:query', 3, 1, 129, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2021-12-14 12:31:44', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (131, '租户创建', 'system:tenant:create', 3, 2, 129, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2021-12-14 12:31:44', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (132, '租户更新', 'system:tenant:update', 3, 3, 129, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2021-12-14 12:31:44', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (133, '租户删除', 'system:tenant:delete', 3, 4, 129, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2021-12-14 12:31:44', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (134, '租户导出', 'system:tenant:export', 3, 5, 129, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2021-12-14 12:31:44', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (181, '租户管理', '', 2, 0, 1, 'tenant', 'fa-solid:house-user', NULL, NULL, 0, b'1', b'1', b'1', '1', '2022-02-20 01:41:13', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (182, '租户套餐', '', 2, 0, 181, 'package', 'fa:bars', 'system/tenantPackage/index', 'SystemTenantPackage', 0, b'1', b'1', b'1', '', '2022-02-19 17:44:06', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (183, '租户套餐查询', 'system:tenant-package:query', 3, 1, 182, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2022-02-19 17:44:06', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (184, '租户套餐创建', 'system:tenant-package:create', 3, 2, 182, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2022-02-19 17:44:06', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (185, '租户套餐更新', 'system:tenant-package:update', 3, 3, 182, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2022-02-19 17:44:06', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (186, '租户套餐删除', 'system:tenant-package:delete', 3, 4, 182, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2022-02-19 17:44:06', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (920, '租户切换', 'system:tenant:visit', 3, 999, 129, '', '', '', '', 0, b'1', b'1', b'1', '1', '2025-05-05 15:25:32', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_tenant` (`id`, `name`, `contact_user_id`, `contact_name`, `contact_mobile`, `status`, `websites`, `package_id`, `expire_time`, `account_count`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (1, 'ZXL', 1, '管理员', '', 0, 'localhost,127.0.0.1', 0, '2099-02-19 17:14:16', 1, '1', '2021-01-05 17:03:47', '1', '2025-08-19 05:18:41', b'0');
COMMIT;

SET FOREIGN_KEY_CHECKS = @zxl_init_foreign_key_checks;

-- Source: sql/mysql/system-系统管理/09-参数配置.sql
-- 参数配置：表结构及本功能初始化数据。
-- 仅用于空库初始化；包含 DROP TABLE，不可在存量库重复执行。
-- 依赖公共菜单表与字典表；按 README 顺序导入。
SET NAMES utf8mb4;
SET @zxl_init_foreign_key_checks = @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- Table structure for infra_config
DROP TABLE IF EXISTS `infra_config`;
CREATE TABLE `infra_config`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '参数主键',
  `category` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '参数分组',
  `type` tinyint NOT NULL COMMENT '参数类型',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '参数名称',
  `config_key` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '参数键名',
  `value` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '参数键值',
  `visible` bit(1) NOT NULL COMMENT '是否可见',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_config_key`(`config_key` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 14 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '参数配置表';

-- 本功能菜单、权限、字典及初始化记录。
BEGIN;
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (10, '配置管理', '', 2, 8, 2, 'config', 'fa:connectdevelop', 'infra/config/index', 'InfraConfig', 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (53, '配置查询', 'infra:config:query', 3, 1, 10, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (54, '配置新增', 'infra:config:create', 3, 2, 10, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (55, '配置修改', 'infra:config:update', 3, 3, 10, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (56, '配置删除', 'infra:config:delete', 3, 4, 10, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (57, '配置导出', 'infra:config:export', 3, 5, 10, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (5, 1, '系统内置', '1', 'infra_config_type', 0, 'danger', '', '参数类型 - 系统内置', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (6, 2, '自定义', '2', 'infra_config_type', 0, 'primary', '', '参数类型 - 自定义', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_type` (`id`, `name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES (2, '参数类型', 'infra_config_type', 0, NULL, 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0', NULL);
INSERT INTO `infra_config` (`id`, `category`, `type`, `name`, `config_key`, `value`, `visible`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (2, 'biz', 1, '用户管理-账号初始密码', 'system.user.init-password', '123456', b'0', '初始化密码 123456', 'admin', '2021-01-05 17:03:48', '1', '2024-07-20 17:22:47', b'0');
INSERT INTO `infra_config` (`id`, `category`, `type`, `name`, `config_key`, `value`, `visible`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (13, 'biz', 2, '用户管理-注册开关', 'system.user.register-enabled', 'false', b'0', '', '1', '2025-04-26 17:23:41', '1', '2025-04-26 17:23:41', b'0');
COMMIT;

SET FOREIGN_KEY_CHECKS = @zxl_init_foreign_key_checks;

-- Source: sql/mysql/system-系统管理/10-登录日志.sql
-- 登录日志：表结构及本功能初始化数据。
-- 仅用于空库初始化；包含 DROP TABLE，不可在存量库重复执行。
-- 依赖公共菜单表与字典表；按 README 顺序导入。
SET NAMES utf8mb4;
SET @zxl_init_foreign_key_checks = @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- Table structure for system_login_log
DROP TABLE IF EXISTS `system_login_log`;
CREATE TABLE `system_login_log`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '访问ID',
  `log_type` bigint NOT NULL COMMENT '日志类型',
  `trace_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '链路追踪编号',
  `user_id` bigint NOT NULL DEFAULT 0 COMMENT '用户编号',
  `user_type` tinyint NOT NULL DEFAULT 0 COMMENT '用户类型',
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '用户账号',
  `result` tinyint NOT NULL COMMENT '登陆结果',
  `user_ip` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户 IP',
  `user_agent` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '浏览器 UA',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_username`(`username` ASC) USING BTREE,
  INDEX `idx_create_time`(`create_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 7387 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '系统访问记录';

-- 本功能菜单、权限、字典及初始化记录。
BEGIN;
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (22, '登录日志', '', 2, 2, 12, 'login-log', 'ep:promotion', 'system/loginlog/index', 'SystemLoginLog', 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (64, '登录查询', 'system:login-log:query', 3, 1, 22, '#', '#', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (65, '日志导出', 'system:login-log:export', 3, 3, 22, '#', '#', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (28, 0, '成功', '0', 'system_login_result', 0, 'success', '', '登陆结果 - 成功', '', '2021-01-18 06:17:36', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (29, 10, '账号或密码不正确', '10', 'system_login_result', 0, 'primary', '', '登陆结果 - 账号或密码不正确', '', '2021-01-18 06:17:54', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (30, 20, '用户被禁用', '20', 'system_login_result', 0, 'warning', '', '登陆结果 - 用户被禁用', '', '2021-01-18 06:17:54', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (31, 30, '验证码不存在', '30', 'system_login_result', 0, 'info', '', '登陆结果 - 验证码不存在', '', '2021-01-18 06:17:54', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (32, 31, '验证码不正确', '31', 'system_login_result', 0, 'info', '', '登陆结果 - 验证码不正确', '', '2021-01-18 06:17:54', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (33, 100, '未知异常', '100', 'system_login_result', 0, 'danger', '', '登陆结果 - 未知异常', '', '2021-01-18 06:17:54', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (59, 100, '账号登录', '100', 'system_login_type', 0, 'primary', '', '账号登录', '1', '2021-10-06 00:52:02', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (60, 101, '社交登录', '101', 'system_login_type', 0, 'info', '', '社交登录', '1', '2021-10-06 00:52:17', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (61, 200, '主动登出', '200', 'system_login_type', 0, 'primary', '', '主动登出', '1', '2021-10-06 00:52:58', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (62, 202, '强制登出', '202', 'system_login_type', 0, 'danger', '', '强制退出', '1', '2021-10-06 00:53:41', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (110, 103, '短信登录', '103', 'system_login_type', 0, 'default', '', NULL, '1', '2022-05-09 23:57:58', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_type` (`id`, `name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES (7, '登陆结果', 'system_login_result', 0, '登陆结果', '', '2021-01-18 06:17:11', '', '2026-08-14 01:49:42', b'0', NULL);
INSERT INTO `system_dict_type` (`id`, `name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES (17, '登陆日志的类型', 'system_login_type', 0, '登陆日志的类型', '1', '2021-10-06 00:50:46', '1', '2026-08-14 01:49:42', b'0', NULL);
COMMIT;

SET FOREIGN_KEY_CHECKS = @zxl_init_foreign_key_checks;

-- Source: sql/mysql/system-系统管理/11-操作日志.sql
-- 操作日志：表结构及本功能初始化数据。
-- 仅用于空库初始化；包含 DROP TABLE，不可在存量库重复执行。
-- 依赖公共菜单表与字典表；按 README 顺序导入。
SET NAMES utf8mb4;
SET @zxl_init_foreign_key_checks = @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- Table structure for system_operate_log
DROP TABLE IF EXISTS `system_operate_log`;
CREATE TABLE `system_operate_log`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '日志主键',
  `trace_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '链路追踪编号',
  `user_id` bigint NOT NULL COMMENT '用户编号',
  `user_type` tinyint NOT NULL DEFAULT 0 COMMENT '用户类型',
  `type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '操作模块类型',
  `sub_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '操作名',
  `biz_id` bigint NOT NULL COMMENT '操作数据模块编号',
  `action` varchar(2000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '操作内容',
  `success` bit(1) NOT NULL DEFAULT b'1' COMMENT '操作结果',
  `extra` varchar(2000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '拓展字段',
  `request_method` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '请求方法名',
  `request_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '请求地址',
  `user_ip` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '用户 IP',
  `user_agent` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '浏览器 UA',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_create_time`(`create_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 10012 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '操作日志记录 V2 版本';

-- 本功能菜单、权限、字典及初始化记录。
BEGIN;
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (21, '操作日志', '', 2, 1, 12, 'operate-log', 'ep:position', 'system/operatelog/index', 'SystemOperateLog', 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (62, '操作查询', 'system:operate-log:query', 3, 1, 21, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (63, '日志导出', 'system:operate-log:export', 3, 2, 21, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2021-01-05 17:03:48', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (9, 0, '其它', '0', 'infra_operate_type', 0, 'default', '', '其它操作', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (10, 1, '查询', '1', 'infra_operate_type', 0, 'info', '', '查询操作', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (11, 2, '新增', '2', 'infra_operate_type', 0, 'primary', '', '新增操作', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (12, 3, '修改', '3', 'infra_operate_type', 0, 'warning', '', '修改操作', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (13, 4, '删除', '4', 'infra_operate_type', 0, 'danger', '', '删除操作', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (14, 5, '导出', '5', 'infra_operate_type', 0, 'default', '', '导出操作', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (15, 6, '导入', '6', 'infra_operate_type', 0, 'default', '', '导入操作', 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_type` (`id`, `name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES (4, '操作类型', 'infra_operate_type', 0, NULL, 'admin', '2021-01-05 17:03:48', '1', '2026-08-14 01:49:42', b'0', NULL);
COMMIT;

SET FOREIGN_KEY_CHECKS = @zxl_init_foreign_key_checks;

-- Source: sql/mysql/system-系统管理/12-地区查询菜单.sql
-- 地区查询菜单：表结构及本功能初始化数据。
-- 仅用于空库初始化；包含 DROP TABLE，不可在存量库重复执行。
-- 依赖公共菜单表与字典表；按 README 顺序导入。
SET NAMES utf8mb4;
SET @zxl_init_foreign_key_checks = @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- 本功能菜单、权限、字典及初始化记录。
BEGIN;
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (271, '地区管理', '', 2, 14, 1, 'area', 'fa:map-marker', 'system/area/index', 'SystemArea', 0, b'1', b'1', b'1', '1', '2022-12-23 17:35:05', '1', '2026-08-14 01:49:42', b'0');
COMMIT;

SET FOREIGN_KEY_CHECKS = @zxl_init_foreign_key_checks;


-- 文件存储：表结构及本功能初始化数据。
-- 仅用于空库初始化；包含 DROP TABLE，不可在存量库重复执行。
-- 依赖公共菜单表与字典表；按 README 顺序导入。
SET NAMES utf8mb4;
SET @zxl_init_foreign_key_checks = @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- Table structure for infra_file
DROP TABLE IF EXISTS `infra_file`;
CREATE TABLE `infra_file`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '文件编号',
  `config_id` bigint NULL DEFAULT NULL COMMENT '配置编号',
  `name` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '文件名',
  `path` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文件路径',
  `url` varchar(1024) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文件 URL',
  `type` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '文件类型',
  `size` int NOT NULL COMMENT '文件大小',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2280 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '文件表';

-- Table structure for infra_file_config
DROP TABLE IF EXISTS `infra_file_config`;
CREATE TABLE `infra_file_config`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `name` varchar(63) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '配置名',
  `storage` tinyint NOT NULL COMMENT '存储器',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注',
  `master` bit(1) NOT NULL COMMENT '是否为主配置',
  `config` varchar(4096) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '存储配置',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 36 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '文件配置表';

-- Table structure for infra_file_content
DROP TABLE IF EXISTS `infra_file_content`;
CREATE TABLE `infra_file_content`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `config_id` bigint NOT NULL COMMENT '配置编号',
  `path` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文件路径',
  `content` mediumblob NOT NULL COMMENT '文件内容',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_config_id_path`(`config_id` ASC, `path` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 288 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '文件表';

-- 本功能菜单、权限、字典及初始化记录。
BEGIN;
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (95, '文件列表', '', 2, 5, 193, 'file', 'ep:upload-filled', 'infra/file/index', 'InfraFile', 0, b'1', b'1', b'1', '', '2021-03-12 20:16:20', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (96, '文件查询', 'infra:file:query', 3, 1, 95, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2021-03-12 20:16:20', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (97, '文件删除', 'infra:file:delete', 3, 4, 95, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2021-03-12 20:16:20', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (187, '文件配置', '', 2, 0, 193, 'file-config', 'fa-solid:file-signature', 'infra/fileConfig/index', 'InfraFileConfig', 0, b'1', b'1', b'1', '', '2022-03-15 14:35:28', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (188, '文件配置查询', 'infra:file-config:query', 3, 1, 187, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2022-03-15 14:35:28', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (189, '文件配置创建', 'infra:file-config:create', 3, 2, 187, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2022-03-15 14:35:28', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (190, '文件配置更新', 'infra:file-config:update', 3, 3, 187, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2022-03-15 14:35:28', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (191, '文件配置删除', 'infra:file-config:delete', 3, 4, 187, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2022-03-15 14:35:28', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (192, '文件配置导出', 'infra:file-config:export', 3, 5, 187, '', '', '', NULL, 0, b'1', b'1', b'1', '', '2022-03-15 14:35:28', '', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (193, '文件管理', '', 2, 6, 2, 'file', 'ep:files', NULL, '', 0, b'1', b'1', b'1', '1', '2022-03-16 23:47:40', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (105, 1, '数据库', '1', 'infra_file_storage', 0, 'default', '', NULL, '1', '2022-03-15 00:25:28', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (106, 10, '本地磁盘', '10', 'infra_file_storage', 0, 'default', '', NULL, '1', '2022-03-15 00:25:41', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (107, 11, 'FTP 服务器', '11', 'infra_file_storage', 0, 'default', '', NULL, '1', '2022-03-15 00:26:06', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (108, 12, 'SFTP 服务器', '12', 'infra_file_storage', 0, 'default', '', NULL, '1', '2022-03-15 00:26:22', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (109, 20, 'S3 对象存储', '20', 'infra_file_storage', 0, 'default', '', NULL, '1', '2022-03-15 00:26:31', '1', '2026-08-14 01:49:42', b'0');
INSERT INTO `system_dict_type` (`id`, `name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES (29, '文件存储器', 'infra_file_storage', 0, '文件存储器', '1', '2022-03-15 00:24:38', '1', '2026-08-14 01:49:42', b'0', NULL);
INSERT INTO `infra_file_config` (`id`, `name`, `storage`, `remark`, `master`, `config`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (4, '数据库存储', 1, '默认文件存储', b'1', '{\"@class\":\"com.suzzxl.module.infra.framework.file.core.client.db.DBFileClientConfig\",\"domain\":\"http://127.0.0.1:48080\"}', '1', '2022-03-15 23:56:24', '1', '2026-07-02 15:35:07', b'0');
COMMIT;

SET FOREIGN_KEY_CHECKS = @zxl_init_foreign_key_checks;


-- nginxLens 业务数据库初始化，框架和文件存储已在前面导入。
-- 仅供空库执行一次，已有库不能整份重跑。

-- ===== 001-create-site.sql =====
-- 仅创建站点元数据；日志来源和删除约束将在来源管理实现时补齐。
CREATE TABLE IF NOT EXISTS nl_site (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  name VARCHAR(50) NOT NULL COMMENT '站点名称',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户 ID，默认租户为 0',
  creator VARCHAR(64) DEFAULT '' COMMENT '创建人标识',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater VARCHAR(64) DEFAULT '' COMMENT '更新人标识',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '逻辑删除标记，0 为正常，1 为已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_site_name (tenant_id, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='监控站点';

-- ===== 002-site-menu.sql =====
-- 按 ZXL system_menu 结构初始化站点菜单。执行前应先备份并核对现有菜单；
-- 不自动分配角色，请在系统的角色权限页面中授权后重新登录。
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, status, visible, keep_alive, always_show)
SELECT '流镜', '', 1, 30, 0, '/nginxlens', 'ep:data-analysis', 0, b'1', b'1', b'0'
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = 0 AND path = '/nginxlens' AND deleted = b'0');

SET @nginxlens_root_id = (SELECT id FROM system_menu WHERE parent_id = 0 AND path = '/nginxlens' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '站点列表', '', 2, 1, @nginxlens_root_id, 'site', 'ep:office-building', 'nginxlens/site/index', 'NginxLensSite', 0, b'1', b'1', b'1'
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nginxlens_root_id AND component = 'nginxlens/site/index' AND deleted = b'0');

SET @nginxlens_site_id = (SELECT id FROM system_menu WHERE parent_id = @nginxlens_root_id AND component = 'nginxlens/site/index' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '站点查询', 'nginxlens:site:query', 3, 1, @nginxlens_site_id, '', 0, b'1', b'1', b'1'
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nginxlens_site_id AND permission = 'nginxlens:site:query' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '站点新增', 'nginxlens:site:create', 3, 2, @nginxlens_site_id, '', 0, b'1', b'1', b'1'
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nginxlens_site_id AND permission = 'nginxlens:site:create' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '站点修改', 'nginxlens:site:update', 3, 3, @nginxlens_site_id, '', 0, b'1', b'1', b'1'
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nginxlens_site_id AND permission = 'nginxlens:site:update' AND deleted = b'0');

-- ===== 003-create-server.sql =====
-- 仅登记服务器元数据，不表示 Agent 已连接。
CREATE TABLE IF NOT EXISTS nl_server (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  name VARCHAR(50) NOT NULL COMMENT '服务器名称',
  description VARCHAR(200) NOT NULL DEFAULT '' COMMENT '服务器备注',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户 ID，默认租户为 0',
  creator VARCHAR(64) DEFAULT '' COMMENT '创建人标识',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater VARCHAR(64) DEFAULT '' COMMENT '更新人标识',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '逻辑删除标记，0 为正常，1 为已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_server_name (tenant_id, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='采集服务器登记';

-- ===== 004-server-menu.sql =====
-- 执行前先执行站点菜单脚本；不自动分配角色权限。
SET @nl_root_id = (SELECT id FROM system_menu WHERE parent_id = 0 AND path = '/nginxlens' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '服务器', '', 2, 2, @nl_root_id, 'server', 'ep:monitor', 'nginxlens/server/index', 'NginxLensServer', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/server/index' AND deleted = b'0');
SET @nl_server_id = (SELECT id FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/server/index' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '服务器查询', 'nginxlens:server:query', 3, 1, @nl_server_id, '', 0, b'1', b'1', b'1'
WHERE @nl_server_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_server_id AND permission = 'nginxlens:server:query' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '服务器新增', 'nginxlens:server:create', 3, 2, @nl_server_id, '', 0, b'1', b'1', b'1'
WHERE @nl_server_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_server_id AND permission = 'nginxlens:server:create' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '服务器修改', 'nginxlens:server:update', 3, 3, @nl_server_id, '', 0, b'1', b'1', b'1'
WHERE @nl_server_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_server_id AND permission = 'nginxlens:server:update' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT 'Agent 凭据管理', 'nginxlens:agent:credential', 3, 4, @nl_server_id, '', 0, b'1', b'1', b'1'
WHERE @nl_server_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_server_id AND permission = 'nginxlens:agent:credential' AND deleted = b'0');

-- ===== 005-create-log-source.sql =====
-- 仅登记文件来源，尚不会读取或采集日志。
CREATE TABLE IF NOT EXISTS nl_log_source (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  server_id BIGINT NOT NULL COMMENT '采集服务器 ID',
  path VARCHAR(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Agent 可见的绝对路径，目录以斜杠结尾',
  log_format VARCHAR(32) NOT NULL COMMENT '日志格式标识',
  history_mode VARCHAR(32) NOT NULL COMMENT '首次采集策略，new_only 为仅新增，from_beginning 为从头读取',
  config_version INT NOT NULL DEFAULT 1 COMMENT '来源配置版本',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户 ID，默认租户为 0',
  creator VARCHAR(64) DEFAULT '' COMMENT '创建人标识',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater VARCHAR(64) DEFAULT '' COMMENT '更新人标识',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '逻辑删除标记，0 为正常，1 为已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_source_server_path (tenant_id, server_id, path),
  KEY idx_nl_source_site (tenant_id, site_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='站点日志来源配置';

-- ===== 006-create-agent.sql =====
-- 凭据仅保存 SHA-256 摘要；原始凭据只在轮换时返回一次。
CREATE TABLE IF NOT EXISTS nl_agent (
  server_id BIGINT NOT NULL COMMENT '绑定的采集服务器 ID，也是 Agent ID',
  credential_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'Agent 凭据的 SHA-256 十六进制摘要，未签发或撤销时为空',
  revoked BIT(1) NOT NULL DEFAULT b'0' COMMENT 'Agent 凭据撤销标记',
  last_heartbeat DATETIME DEFAULT NULL COMMENT '最后一次成功心跳时间，UTC',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户 ID，默认租户为 0',
  creator VARCHAR(64) DEFAULT '' COMMENT '创建人标识',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater VARCHAR(64) DEFAULT '' COMMENT '更新人标识',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '逻辑删除标记，0 为正常，1 为已删除',
  PRIMARY KEY (server_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Agent 凭据与心跳';

-- ===== 007-source-menu.sql =====
-- 执行前先执行站点菜单脚本；不自动分配角色权限。
SET @nl_root_id = (SELECT id FROM system_menu WHERE parent_id = 0 AND path = '/nginxlens' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '日志来源', '', 2, 3, @nl_root_id, 'source', 'ep:document', 'nginxlens/source/index', 'NginxLensSource', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/source/index' AND deleted = b'0');
SET @nl_source_id = (SELECT id FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/source/index' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '日志来源查询', 'nginxlens:source:query', 3, 1, @nl_source_id, '', 0, b'1', b'1', b'1'
WHERE @nl_source_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_source_id AND permission = 'nginxlens:source:query' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '日志来源新增', 'nginxlens:source:create', 3, 2, @nl_source_id, '', 0, b'1', b'1', b'1'
WHERE @nl_source_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_source_id AND permission = 'nginxlens:source:create' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '日志来源修改', 'nginxlens:source:update', 3, 3, @nl_source_id, '', 0, b'1', b'1', b'1'
WHERE @nl_source_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_source_id AND permission = 'nginxlens:source:update' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '日志来源删除', 'nginxlens:source:delete', 3, 4, @nl_source_id, '', 0, b'1', b'1', b'1'
WHERE @nl_source_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_source_id AND permission = 'nginxlens:source:delete' AND deleted = b'0');

-- ===== 008-create-log-format.sql =====
-- 自定义格式仅登记配置，不会启动采集或解析。
CREATE TABLE IF NOT EXISTS nl_log_format (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  name VARCHAR(100) NOT NULL COMMENT '日志格式名称',
  content VARCHAR(4096) NOT NULL COMMENT 'Nginx log_format 格式内容',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户 ID，默认租户为 0',
  creator VARCHAR(64) DEFAULT '' COMMENT '创建人标识',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater VARCHAR(64) DEFAULT '' COMMENT '更新人标识',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '逻辑删除标记，0 为正常，1 为已删除',
  PRIMARY KEY (id),
  KEY idx_nl_log_format_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户自定义日志格式';

-- ===== 009-log-format-menu.sql =====
-- 执行前核对现有菜单；执行后按角色分配权限并刷新登录。
SET @nl_root_id = (SELECT id FROM system_menu WHERE parent_id = 0 AND path = '/nginxlens' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '日志格式', '', 2, 4, @nl_root_id, 'log-format', 'ep:document', 'nginxlens/log-format/index', 'NginxLensLogFormat', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/log-format/index' AND deleted = b'0');
SET @nl_format_id = (SELECT id FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/log-format/index' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '日志格式查询', 'nginxlens:log-format:query', 3, 1, @nl_format_id, '', 0, b'1', b'1', b'1' WHERE @nl_format_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_format_id AND permission = 'nginxlens:log-format:query' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '日志格式新增', 'nginxlens:log-format:create', 3, 2, @nl_format_id, '', 0, b'1', b'1', b'1' WHERE @nl_format_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_format_id AND permission = 'nginxlens:log-format:create' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '日志格式修改', 'nginxlens:log-format:update', 3, 3, @nl_format_id, '', 0, b'1', b'1', b'1' WHERE @nl_format_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_format_id AND permission = 'nginxlens:log-format:update' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '日志格式删除', 'nginxlens:log-format:delete', 3, 4, @nl_format_id, '', 0, b'1', b'1', b'1' WHERE @nl_format_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_format_id AND permission = 'nginxlens:log-format:delete' AND deleted = b'0');

-- ===== 010-create-aggregate-batch.sql =====
-- 仅记录汇总批次的幂等身份和校验摘要，不保存原始日志行或逐条请求。
CREATE TABLE IF NOT EXISTS nl_aggregate_batch (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  server_id BIGINT NOT NULL COMMENT '采集服务器 ID',
  source_id BIGINT NOT NULL COMMENT '日志来源 ID',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  batch_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'Agent 生成的批次标识',
  payload_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '批次载荷 SHA-256 摘要，用于校验重复提交',
  source_config_version INT NOT NULL COMMENT '上报数据对应的来源配置版本',
  rule_version INT NOT NULL COMMENT '统计口径版本',
  bucket_count INT NOT NULL COMMENT '批次包含的分钟桶数量',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户 ID，默认租户为 0',
  creator VARCHAR(64) DEFAULT '' COMMENT '创建人标识',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater VARCHAR(64) DEFAULT '' COMMENT '更新人标识',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '逻辑删除标记，0 为正常，1 为已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_aggregate_batch (tenant_id, server_id, batch_id),
  KEY idx_nl_aggregate_source (tenant_id, source_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Agent 汇总批次幂等记录';

-- ===== 011-create-metric-bucket.sql =====
-- 分钟汇总桶只保存计数，不保存原始请求、IP、Cookie 或 Authorization。
CREATE TABLE IF NOT EXISTS nl_metric_bucket (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  server_id BIGINT NOT NULL COMMENT '采集服务器 ID',
  source_id BIGINT NOT NULL COMMENT '日志来源 ID',
  bucket_start DATETIME(3) NOT NULL COMMENT '分钟桶起点，UTC',
  rule_version INT NOT NULL COMMENT '统计口径版本',
  request_count BIGINT NOT NULL COMMENT '统计的请求数量',
  page_view_count BIGINT NOT NULL COMMENT '按当前统计规则计入 PV 的请求数',
  status2xx_count BIGINT NOT NULL COMMENT 'HTTP 2xx 请求数',
  status3xx_count BIGINT NOT NULL COMMENT 'HTTP 3xx 请求数',
  status4xx_count BIGINT NOT NULL COMMENT 'HTTP 4xx 请求数',
  status5xx_count BIGINT NOT NULL COMMENT 'HTTP 5xx 请求数',
  other_status_count BIGINT NOT NULL COMMENT 'HTTP 2xx 至 5xx 以外的请求数',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户 ID，默认租户为 0',
  creator VARCHAR(64) DEFAULT '' COMMENT '创建人标识',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater VARCHAR(64) DEFAULT '' COMMENT '更新人标识',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '逻辑删除标记，0 为正常，1 为已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_metric_bucket
    (tenant_id, site_id, server_id, source_id, bucket_start, rule_version),
  KEY idx_nl_metric_query (tenant_id, site_id, bucket_start, server_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='来源分钟级流量指标';

-- ===== 012-analytics-menu.sql =====
-- 执行前先执行站点菜单脚本；创建分析页面菜单但不自动分配角色权限。
SET @nl_root_id = (SELECT id FROM system_menu WHERE parent_id = 0 AND path = '/nginxlens' AND deleted = b'0' ORDER BY id LIMIT 1);
UPDATE system_menu SET name = '流镜', icon = 'ep:data-analysis', always_show = b'0' WHERE id = @nl_root_id;
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '访问概览', '', 2, 1, @nl_root_id, 'overview', 'ep:data-analysis', 'nginxlens/overview/index', 'NginxLensOverview', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/overview/index' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '流量日报', '', 2, 2, @nl_root_id, 'daily', 'ep:calendar', 'nginxlens/daily/index', 'NginxLensDaily', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/daily/index' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '实时访问', '', 2, 3, @nl_root_id, 'realtime', 'ep:odometer', 'nginxlens/realtime/index', 'NginxLensRealtime', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/realtime/index' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '访客分析', '', 2, 4, @nl_root_id, 'visitors', 'ep:user', 'nginxlens/visitors/index', 'NginxLensVisitors', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/visitors/index' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '异常分析', '', 2, 5, @nl_root_id, 'errors', 'ep:warning', 'nginxlens/errors/index', 'NginxLensErrors', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/errors/index' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '日志明细', '', 2, 6, @nl_root_id, 'request', 'ep:document', 'nginxlens/request/index', 'NginxLensRequest', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/request/index' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '站点与采集', '', 2, 7, @nl_root_id, 'collection', 'ep:folder', 'nginxlens/collection/index', 'NginxLensCollection', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/collection/index' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '统计设置', '', 2, 9, @nl_root_id, 'settings', 'ep:setting', 'nginxlens/settings/index', 'NginxLensSettings', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/settings/index' AND deleted = b'0');
UPDATE system_menu SET visible = b'0' WHERE parent_id = @nl_root_id AND component IN ('nginxlens/site/index', 'nginxlens/source/index', 'nginxlens/log-format/index') AND deleted = b'0';
UPDATE system_menu SET name = '服务器与 Agent', sort = 8, icon = 'ep:coin' WHERE parent_id = @nl_root_id AND component = 'nginxlens/server/index' AND deleted = b'0';
UPDATE system_menu SET name = '日志明细', sort = 6, icon = 'ep:document' WHERE parent_id = @nl_root_id AND component = 'nginxlens/request/index' AND deleted = b'0';
UPDATE system_menu SET sort = 9 WHERE parent_id = @nl_root_id AND component = 'nginxlens/settings/index' AND deleted = b'0';
UPDATE system_menu SET name = '日志明细', sort = 6, icon = 'ep:document' WHERE parent_id = @nl_root_id AND component = 'nginxlens/request/index' AND deleted = b'0';
UPDATE system_menu SET sort = 9 WHERE parent_id = @nl_root_id AND component = 'nginxlens/settings/index' AND deleted = b'0';
SET @nl_overview_id = (SELECT id FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/overview/index' AND deleted = b'0' ORDER BY id LIMIT 1);
UPDATE system_menu SET parent_id = @nl_overview_id WHERE parent_id = @nl_root_id AND permission = 'nginxlens:analytics:query' AND deleted = b'0';
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '访问分析查询', 'nginxlens:analytics:query', 3, 1, @nl_overview_id, '', 0, b'1', b'1', b'1'
WHERE @nl_overview_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE permission = 'nginxlens:analytics:query' AND deleted = b'0');

-- ===== 013-add-site-domain.sql =====
-- 已有站点保留为空；执行前核对目标数据库并备份。仅执行一次。
ALTER TABLE nl_site ADD COLUMN domain VARCHAR(253) NOT NULL DEFAULT '' COMMENT '站点域名，未配置时为空字符串' AFTER name;

-- ===== 015-extend-analytics.sql =====
-- 先执行 011。旧库升级前备份并确认这些列不存在；本脚本不自动执行。
-- 旧桶 distinct_complete=0，不从旧计数推算访客或独立 IP。
ALTER TABLE nl_metric_bucket
  ADD COLUMN ip_sketch VARBINARY(1024) NULL COMMENT '独立 IP 的 HLL p10 去重摘要',
  ADD COLUMN visitor_sketch VARBINARY(1024) NULL COMMENT '独立访客的 HLL p10 去重摘要',
  ADD COLUMN distinct_complete BIT(1) NOT NULL DEFAULT b'0' COMMENT '该分钟桶是否具备完整去重摘要';

CREATE TABLE IF NOT EXISTS nl_path_bucket (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户 ID，默认租户为 0',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  server_id BIGINT NOT NULL COMMENT '采集服务器 ID',
  source_id BIGINT NOT NULL COMMENT '日志来源 ID',
  bucket_start DATETIME(3) NOT NULL COMMENT '分钟桶起点，UTC',
  rule_version INT NOT NULL COMMENT '统计口径版本',
  path VARCHAR(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '规范化请求路径，超出统计上限时归入其他路径',
  path_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '规范化请求路径的 SHA-256 十六进制摘要',
  request_count BIGINT NOT NULL COMMENT '统计的请求数量',
  status4xx_count BIGINT NOT NULL COMMENT 'HTTP 4xx 请求数',
  status5xx_count BIGINT NOT NULL COMMENT 'HTTP 5xx 请求数',
  total_request_time_millis BIGINT NOT NULL COMMENT '提供耗时的请求总耗时，单位毫秒',
  timed_request_count BIGINT NOT NULL COMMENT '提供耗时的请求数',
  creator VARCHAR(64) DEFAULT '' COMMENT '创建人标识',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater VARCHAR(64) DEFAULT '' COMMENT '更新人标识',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '逻辑删除标记，0 为正常，1 为已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_path_bucket (tenant_id, site_id, server_id, source_id, bucket_start, rule_version, path_hash),
  KEY idx_nl_path_query (tenant_id, site_id, bucket_start, server_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='来源分钟级请求路径指标';

-- ===== 016-settings-and-request-details.sql =====
-- 在 001-015 完成后执行。仅建表，不启用明细、不更改Nginx、不触碰服务器源日志。
-- 执行前备份。设置及随机访客摘要密钥在首次使用时按租户创建，不在脚本中写固定密钥。
CREATE TABLE IF NOT EXISTS nl_settings (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户 ID，默认租户为 0',
  default_site_id BIGINT NULL COMMENT '管理员设置的默认站点 ID，空表示自动选择',
  version BIGINT NOT NULL DEFAULT 1 COMMENT '统计策略版本，防止并发覆盖',
  aggregate_retention_days INT NOT NULL DEFAULT 90 COMMENT '汇总数据保留天数',
  detail_retention_days INT NOT NULL DEFAULT 7 COMMENT '请求明细保留天数',
  details_enabled BIT(1) NOT NULL DEFAULT b'0' COMMENT '请求明细存储开关，默认关闭',
  timezone VARCHAR(64) NOT NULL DEFAULT 'Asia/Shanghai' COMMENT '报表统计时区',
  visitor_hash_key VARCHAR(64) NOT NULL COMMENT '租户访客摘要使用的 HMAC 密钥',
  creator VARCHAR(64) DEFAULT '' COMMENT '创建人标识',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater VARCHAR(64) DEFAULT '' COMMENT '更新人标识',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '逻辑删除标记，0 为正常，1 为已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_settings_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户统计与数据留存设置';

-- 仅显式开启后接收字段白名单；path不含查询参数和fragment。
CREATE TABLE IF NOT EXISTS nl_request_detail (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户 ID，默认租户为 0',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  server_id BIGINT NOT NULL COMMENT '采集服务器 ID',
  source_id BIGINT NOT NULL COMMENT '日志来源 ID',
  timestamp_epoch_millis BIGINT NOT NULL COMMENT '请求时间，Unix 毫秒',
  method VARCHAR(20) NOT NULL COMMENT 'HTTP 请求方法',
  path VARCHAR(512) NOT NULL COMMENT '请求路径，已去除查询参数和片段标识',
  status INT NOT NULL COMMENT 'HTTP 响应状态码',
  client_ip VARCHAR(45) NOT NULL COMMENT '客户端 IP 地址，支持 IPv4 和 IPv6',
  request_time_millis BIGINT DEFAULT NULL COMMENT '单条请求耗时，单位毫秒，未提供时为空',
  creator VARCHAR(64) DEFAULT '' COMMENT '创建人标识',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater VARCHAR(64) DEFAULT '' COMMENT '更新人标识',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '逻辑删除标记，0 为正常，1 为已删除',
  PRIMARY KEY (id),
  KEY idx_nl_request_query (tenant_id, site_id, timestamp_epoch_millis, id),
  KEY idx_nl_request_expiry (tenant_id, timestamp_epoch_millis),
  KEY idx_nl_request_server (tenant_id, site_id, server_id, timestamp_epoch_millis)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='显式开启后保存的请求明细';

-- 不含请求字段；清理和显式删除不删幂等身份，防止旧批次重试重建明细。
CREATE TABLE IF NOT EXISTS nl_detail_batch (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户 ID，默认租户为 0',
  server_id BIGINT NOT NULL COMMENT '采集服务器 ID',
  source_id BIGINT NOT NULL COMMENT '日志来源 ID',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  batch_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'Agent 生成的批次标识',
  payload_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '批次载荷 SHA-256 摘要，用于校验重复提交',
  policy_version BIGINT NOT NULL COMMENT '明细批次对应的统计策略版本',
  accepted_records INT NOT NULL COMMENT '该批次实际保留的请求明细条数',
  creator VARCHAR(64) DEFAULT '' COMMENT '创建人标识',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater VARCHAR(64) DEFAULT '' COMMENT '更新人标识',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '逻辑删除标记，0 为正常，1 为已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_detail_batch (tenant_id, server_id, batch_id),
  KEY idx_nl_detail_batch_site (tenant_id, site_id),
  KEY idx_nl_detail_batch_source (tenant_id, source_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Agent 请求明细批次幂等记录';

CREATE TABLE IF NOT EXISTS nl_cleanup_run (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户 ID，默认租户为 0',
  aggregate_deleted BIGINT NOT NULL COMMENT '本次清理删除的汇总记录数',
  details_deleted BIGINT NOT NULL COMMENT '本次清理删除的请求明细条数',
  partial BIT(1) NOT NULL DEFAULT b'0' COMMENT '本轮是否达到批次上限，可能仍有记录待清理',
  completed_at_epoch_millis BIGINT NOT NULL COMMENT '清理完成时间，Unix 毫秒',
  PRIMARY KEY (id),
  KEY idx_nl_cleanup_tenant (tenant_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='留存清理任务执行记录';

-- ===== 017-settings-and-request-permissions.sql =====
-- 在012和014后执行，兼容原页面已提升到根层级的情况。不会自动分配角色。
-- 执行前备份，并检查已有页面和按钮权限；执行后管理员分配权限并重新登录。
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '统计设置', '', 2, 9, 0, '/nginxlens/settings', 'ep:setting', 'nginxlens/settings/index', 'NginxLensSettings', 0, b'1', b'1', b'1'
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE component = 'nginxlens/settings/index' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '日志明细', '', 2, 6, 0, '/nginxlens/request', 'ep:document', 'nginxlens/request/index', 'NginxLensRequest', 0, b'1', b'1', b'1'
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE component = 'nginxlens/request/index' AND deleted = b'0');

SET @nl_settings_id = (SELECT id FROM system_menu WHERE component = 'nginxlens/settings/index' AND deleted = b'0' ORDER BY id LIMIT 1);
SET @nl_requests_id = (SELECT id FROM system_menu WHERE component = 'nginxlens/request/index' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '查询统计设置', 'nginxlens:settings:query', 3, 1, @nl_settings_id, '', 0, b'1', b'1', b'1'
WHERE @nl_settings_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE permission = 'nginxlens:settings:query' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '修改统计设置与清理', 'nginxlens:settings:update', 3, 2, @nl_settings_id, '', 0, b'1', b'1', b'1'
WHERE @nl_settings_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE permission = 'nginxlens:settings:update' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '查询日志明细', 'nginxlens:request:query', 3, 1, @nl_requests_id, '', 0, b'1', b'1', b'1'
WHERE @nl_requests_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE permission = 'nginxlens:request:query' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '删除日志明细', 'nginxlens:request:delete', 3, 2, @nl_requests_id, '', 0, b'1', b'1', b'1'
WHERE @nl_requests_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE permission = 'nginxlens:request:delete' AND deleted = b'0');

-- ===== 018-create-source-progress.sql =====
-- 仅保存来源采集元数据，不包含日志行、访问者标识或凭据。
CREATE TABLE IF NOT EXISTS nl_source_progress (
  source_id BIGINT NOT NULL COMMENT '日志来源 ID',
  server_id BIGINT NOT NULL COMMENT '采集服务器 ID',
  config_version INT NOT NULL COMMENT '来源配置版本',
  read_offset BIGINT NOT NULL DEFAULT 0 COMMENT 'Agent 上报的已读取字节数',
  parse_failures BIGINT NOT NULL DEFAULT 0 COMMENT '累计日志解析失败数',
  gap_count BIGINT NOT NULL DEFAULT 0 COMMENT '累计采集缺口次数',
  dropped_details BIGINT NOT NULL DEFAULT 0 COMMENT '累计未确认或丢弃的明细数',
  pending_batches INT NOT NULL DEFAULT 0 COMMENT '尚未得到服务端确认的汇总批次数',
  last_success_epoch_millis BIGINT NOT NULL DEFAULT 0 COMMENT '最后一次成功发送汇总的时间，Unix 毫秒，0 表示尚未成功',
  state VARCHAR(64) NOT NULL COMMENT 'Agent 上报的来源采集状态',
  reported_at_epoch_millis BIGINT NOT NULL COMMENT '服务端接收进度上报的时间，Unix 毫秒',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户 ID，默认租户为 0',
  creator VARCHAR(64) DEFAULT '' COMMENT '创建人标识',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater VARCHAR(64) DEFAULT '' COMMENT '更新人标识',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '逻辑删除标记，0 为正常，1 为已删除',
  PRIMARY KEY (source_id),
  KEY idx_nl_source_progress_server (tenant_id, server_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='日志来源最近一次采集进度';

-- ===== 019-resource-delete-permissions.sql =====
-- 在站点、服务器菜单建立后执行；不自动分配角色、不执行任何业务删除。
-- 删除接口拒绝存在来源、历史配置、汇总/明细或幂等记录的对象，不级联删除历史。
SET @nl_site_id = (SELECT id FROM system_menu WHERE component = 'nginxlens/site/index' AND deleted = b'0' ORDER BY id LIMIT 1);
SET @nl_server_id = (SELECT id FROM system_menu WHERE component = 'nginxlens/server/index' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '删除站点', 'nginxlens:site:delete', 3, 4, @nl_site_id, '', 0, b'1', b'1', b'1'
WHERE @nl_site_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE permission = 'nginxlens:site:delete' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '删除服务器', 'nginxlens:server:delete', 3, 4, @nl_server_id, '', 0, b'1', b'1', b'1'
WHERE @nl_server_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE permission = 'nginxlens:server:delete' AND deleted = b'0');

-- ===== 020-create-source-revision.sql =====
-- 编辑来源前保留旧关联，允许已冻结批次按原版本安全确认。
CREATE TABLE IF NOT EXISTS nl_source_revision (
  source_id BIGINT NOT NULL COMMENT '日志来源 ID',
  config_version INT NOT NULL COMMENT '来源配置版本',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  server_id BIGINT NOT NULL COMMENT '采集服务器 ID',
  path VARCHAR(1024) NOT NULL COMMENT '该版本的日志来源路径',
  log_format VARCHAR(32) NOT NULL COMMENT '日志格式标识',
  history_mode VARCHAR(32) NOT NULL COMMENT '首次采集策略，new_only 为仅新增，from_beginning 为从头读取',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户 ID，默认租户为 0',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '历史配置归档时间',
  PRIMARY KEY (tenant_id, source_id, config_version),
  KEY idx_nl_source_revision_site (tenant_id, site_id),
  KEY idx_nl_source_revision_server (tenant_id, server_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='日志来源的历史配置版本';

-- ===== 021-add-source-coverage.sql =====
-- 保存 Agent 最近可验证的连续采集时段。已有来源与旧 Agent 的覆盖时间为空。
ALTER TABLE nl_source_progress
  ADD COLUMN coverage_start_epoch_millis BIGINT NULL COMMENT '最近可确认连续采集时段的起点，Unix 毫秒',
  ADD COLUMN coverage_end_epoch_millis BIGINT NULL COMMENT '最近可确认连续采集时段的截止时间，Unix 毫秒';

-- ===== 022-add-aggregate-coverage-floor.sql =====
-- 保留已经清理过的汇总时间边界，延长保留期后仍可识别缺失数据。
ALTER TABLE nl_settings
  ADD COLUMN aggregate_coverage_floor_millis BIGINT NOT NULL DEFAULT 0 COMMENT '汇总历史可确认覆盖的最早边界，Unix 毫秒';

-- 旧版本没有永久保存清理边界，升级前的区间仅展示仍可查询的汇总。
UPDATE nl_settings SET aggregate_coverage_floor_millis = FLOOR(UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000);

-- ===== 023-create-visitor-bucket.sql =====
-- 访客维度随分钟汇总保留和清理，只保存分类及请求数。
CREATE TABLE IF NOT EXISTS nl_visitor_bucket (
  metric_bucket_id BIGINT NOT NULL COMMENT '关联的分钟流量指标桶 ID',
  dimension VARCHAR(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '分类维度，涵盖地域、来源、浏览器、系统和设备',
  label VARCHAR(145) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '分类标识，地区分类可含带密钥的 IP 标识',
  request_count BIGINT NOT NULL COMMENT '归入该维度分类的请求数',
  PRIMARY KEY (metric_bucket_id, dimension, label),
  CONSTRAINT fk_nl_visitor_metric FOREIGN KEY (metric_bucket_id) REFERENCES nl_metric_bucket (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin COMMENT='分钟桶内的访客维度分类统计';

-- ===== 024-add-aggregate-expiry-indexes.sql =====
-- 按租户和过期时间定位待清理的记录。
CREATE INDEX idx_nl_metric_expiry ON nl_metric_bucket (tenant_id, bucket_start);
CREATE INDEX idx_nl_path_expiry ON nl_path_bucket (tenant_id, bucket_start);

-- ===== 025-create-hour-sketch.sql =====
-- 已有库先停止旧版采集写入，再建表并升级中央服务。已有分钟桶可直接查询。
CREATE TABLE IF NOT EXISTS nl_hour_sketch (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID，默认租户为 0',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  server_id BIGINT NOT NULL COMMENT '采集服务器 ID',
  source_id BIGINT NOT NULL COMMENT '日志来源 ID',
  rule_version INT NOT NULL COMMENT '统计口径版本',
  hour_start DATETIME NOT NULL COMMENT '小时桶起点，UTC',
  anchor_id BIGINT NOT NULL COMMENT '查询时代表该小时摘要的分钟桶 ID',
  ip_sketch VARBINARY(1024) NOT NULL COMMENT '独立 IP 的 HLL p10 去重摘要',
  visitor_sketch VARBINARY(1024) NOT NULL COMMENT '独立访客的 HLL p10 去重摘要',
  PRIMARY KEY (tenant_id, site_id, server_id, source_id, rule_version, hour_start),
  KEY idx_nl_hour_expiry (tenant_id, hour_start)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='来源小时级去重摘要';

-- 手动规则由用户明确添加，按租户隔离；不包含自动采集的访客数据。
CREATE TABLE IF NOT EXISTS nl_ip_area_rule (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户 ID',
  ip VARCHAR(45) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '规范化 IPv4 或 IPv6 地址',
  country VARCHAR(80) NOT NULL COMMENT '国家或地区名称，用于访客统计',
  area VARCHAR(256) NOT NULL COMMENT '完整归属地，用于请求明细',
  creator VARCHAR(64) DEFAULT '' COMMENT '创建人标识',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater VARCHAR(64) DEFAULT '' COMMENT '更新人标识',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '逻辑删除标记',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_ip_area_rule (tenant_id, ip)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户维护的 IP 归属地规则';

-- 手动规则由用户明确添加，按租户隔离；不包含自动采集的访客数据。
CREATE TABLE IF NOT EXISTS nl_ip_area_rule (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户 ID',
  ip VARCHAR(45) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '规范化 IPv4 或 IPv6 地址',
  country VARCHAR(80) NOT NULL COMMENT '国家或地区名称，用于访客统计',
  area VARCHAR(256) NOT NULL COMMENT '完整归属地，用于请求明细',
  creator VARCHAR(64) DEFAULT '' COMMENT '创建人标识',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater VARCHAR(64) DEFAULT '' COMMENT '更新人标识',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '逻辑删除标记',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_ip_area_rule (tenant_id, ip)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户维护的 IP 归属地规则';

-- IP 状态及标记原因。
ALTER TABLE nl_ip_area_rule
  ADD COLUMN is_normal TINYINT NULL COMMENT '用户标记状态，1 为正常，0 为异常，2 为一般，NULL 为未标记',
  ADD COLUMN reason VARCHAR(500) NOT NULL DEFAULT '' COMMENT '用户标记原因';

-- IP 累计请求次数。
ALTER TABLE nl_ip_area_rule
  ADD COLUMN request_count BIGINT NOT NULL DEFAULT 0 COMMENT '该租户所有站点的累计请求次数，单位：次';

-- IP 拉黑标记。
ALTER TABLE nl_ip_area_rule
  ADD COLUMN nginx_blocked BIT(1) NOT NULL DEFAULT b'0' COMMENT '手工标记 Nginx 拉黑状态，1 为已拉黑，0 为未拉黑';

-- IP 异常行为标签。
ALTER TABLE nl_ip_area_rule
  ADD COLUMN behavior_tags VARCHAR(128) NOT NULL DEFAULT '' COMMENT '手工标记的异常行为代码，以逗号分隔';

-- ===== 026-create-ip-site.sql =====
CREATE TABLE IF NOT EXISTS nl_ip_site (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  ip_rule_id BIGINT NOT NULL COMMENT 'IP 归属地记录 ID',
  site_id BIGINT NOT NULL COMMENT '已观察到该 IP 访问的站点 ID',
  PRIMARY KEY (tenant_id, ip_rule_id, site_id),
  KEY idx_nl_ip_site_filter (tenant_id, site_id, ip_rule_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IP 与已访问站点的关系，每对只保留一条记录';

-- IP 归属地页面菜单。
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT 'IP 归属地', '', 2, 10, 0, '/nginxlens/ip-areas', 'ep:location', 'nginxlens/ip-areas/index', 'NginxLensIpAreas', 0, b'1', b'1', b'1'
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE component = 'nginxlens/ip-areas/index' AND deleted = b'0');

-- ===== 014-flatten-business-menus.sql =====
-- 在 002、004、007、009 和 012 完成后执行。执行前备份并核对重复菜单和角色授权。
-- 原菜单 ID 和按钮子节点保持不变；仅移动本产品已知页面，路由地址保持不变。
SET @nl_root_id = (SELECT id FROM system_menu WHERE parent_id = 0 AND path = '/nginxlens' AND deleted = b'0' ORDER BY id LIMIT 1);
UPDATE system_menu
SET parent_id = 0, path = CONCAT('/nginxlens/', path)
WHERE parent_id = @nl_root_id AND deleted = b'0' AND path NOT LIKE '/%'
  AND component IN ('nginxlens/overview/index', 'nginxlens/daily/index',
    'nginxlens/realtime/index', 'nginxlens/visitors/index', 'nginxlens/errors/index',
    'nginxlens/request/index', 'nginxlens/collection/index', 'nginxlens/settings/index',
    'nginxlens/site/index', 'nginxlens/source/index', 'nginxlens/server/index',
    'nginxlens/log-format/index');
UPDATE system_menu
SET parent_id = 0
WHERE parent_id = @nl_root_id AND deleted = b'0' AND path LIKE '/nginxlens/%'
  AND component IN ('nginxlens/overview/index', 'nginxlens/daily/index',
    'nginxlens/realtime/index', 'nginxlens/visitors/index', 'nginxlens/errors/index',
    'nginxlens/request/index', 'nginxlens/collection/index', 'nginxlens/settings/index',
    'nginxlens/site/index', 'nginxlens/source/index', 'nginxlens/server/index',
    'nginxlens/log-format/index');
-- 访问概览已由首页承载；保留路由及查询权限，不再显示单独菜单。
UPDATE system_menu SET visible = b'0'
WHERE parent_id = 0 AND component = 'nginxlens/overview/index' AND deleted = b'0';
-- 若仍有未知子菜单，保留根节点供管理员检查，避免破坏其他功能。
UPDATE system_menu SET deleted = b'1'
WHERE id = @nl_root_id AND NOT EXISTS (
  SELECT 1 FROM (SELECT parent_id FROM system_menu WHERE deleted = b'0') AS remaining
  WHERE remaining.parent_id = @nl_root_id
);

-- ===== 029-ip-ban-permissions.sql =====
SET @nl_ip_areas = (SELECT id FROM system_menu WHERE component = 'nginxlens/ip-areas/index' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '查看 IP 封禁', 'nginxlens:ip-ban:query', 3, 1, @nl_ip_areas, '', 0, b'1', b'1', b'1'
WHERE @nl_ip_areas IS NOT NULL AND NOT EXISTS (
  SELECT 1 FROM system_menu WHERE permission = 'nginxlens:ip-ban:query' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '管理 IP 封禁', 'nginxlens:ip-ban:update', 3, 2, @nl_ip_areas, '', 0, b'1', b'1', b'1'
WHERE @nl_ip_areas IS NOT NULL AND NOT EXISTS (
  SELECT 1 FROM system_menu WHERE permission = 'nginxlens:ip-ban:update' AND deleted = b'0');

-- ===== 030-server-blacklist-snapshot.sql =====
CREATE TABLE IF NOT EXISTS nl_server_blacklist_snapshot (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  server_id BIGINT NOT NULL COMMENT '服务器 ID',
  version VARCHAR(64) NOT NULL DEFAULT '' COMMENT '最近成功读取的名单摘要',
  complete BIT(1) NOT NULL DEFAULT b'0' COMMENT '名单是否全部为可识别的单 IP 规则',
  readable BIT(1) NOT NULL DEFAULT b'0' COMMENT '最近一次上报是否成功读取文件',
  synced_at BIGINT NOT NULL DEFAULT 0 COMMENT '最近一次成功读取时间，Unix 毫秒',
  reported_at BIGINT NOT NULL DEFAULT 0 COMMENT '最近一次上报时间，Unix 毫秒',
  PRIMARY KEY (tenant_id, server_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='服务器黑名单同步状态';

CREATE TABLE IF NOT EXISTS nl_server_blacklist_ip (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  server_id BIGINT NOT NULL COMMENT '服务器 ID',
  ip VARCHAR(45) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '单个 IPv4 或 IPv6 地址',
  PRIMARY KEY (tenant_id, server_id, ip),
  KEY idx_nl_server_blacklist_ip (tenant_id, ip, server_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='服务器最近成功同步的单 IP 黑名单';

-- ===== 031-register-blacklist-ips.sql =====
-- 为已有黑名单快照补齐 IP 归属地记录，不覆盖已有记录和历史标记。
INSERT IGNORE INTO nl_ip_area_rule (tenant_id, ip, country, area)
SELECT DISTINCT tenant_id, ip, '', '' FROM nl_server_blacklist_ip;

SET @nl_ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='nl_server_blacklist_snapshot' AND column_name='cidr_version'), 'SELECT 1', 'ALTER TABLE nl_server_blacklist_snapshot ADD COLUMN cidr_version VARCHAR(64) NULL COMMENT ''已同步的地址段名单摘要''');
PREPARE nl_stmt FROM @nl_ddl; EXECUTE nl_stmt; DEALLOCATE PREPARE nl_stmt;
SET @nl_ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='nl_server_blacklist_snapshot' AND column_name='confirmed_version'), 'SELECT 1', 'ALTER TABLE nl_server_blacklist_snapshot ADD COLUMN confirmed_version VARCHAR(64) NULL COMMENT ''用户确认已重载的名单摘要''');
PREPARE nl_stmt FROM @nl_ddl; EXECUTE nl_stmt; DEALLOCATE PREPARE nl_stmt;
SET @nl_ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='nl_server_blacklist_snapshot' AND column_name='confirmed_at'), 'SELECT 1', 'ALTER TABLE nl_server_blacklist_snapshot ADD COLUMN confirmed_at BIGINT NULL COMMENT ''用户确认重载时间，Unix 毫秒''');
PREPARE nl_stmt FROM @nl_ddl; EXECUTE nl_stmt; DEALLOCATE PREPARE nl_stmt;
SET @nl_ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='nl_server_blacklist_snapshot' AND column_name='error_reason'), 'SELECT 1', 'ALTER TABLE nl_server_blacklist_snapshot ADD COLUMN error_reason VARCHAR(32) NULL COMMENT ''Agent 读取失败原因代码''');
PREPARE nl_stmt FROM @nl_ddl; EXECUTE nl_stmt; DEALLOCATE PREPARE nl_stmt;

CREATE TABLE IF NOT EXISTS nl_server_blacklist_cidr (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  server_id BIGINT NOT NULL COMMENT '服务器 ID',
  cidr VARCHAR(49) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'CIDR 规则',
  first_ip VARBINARY(16) NOT NULL COMMENT '地址段起始地址',
  last_ip VARBINARY(16) NOT NULL COMMENT '地址段结束地址',
  PRIMARY KEY (tenant_id, server_id, cidr),
  KEY idx_nl_blacklist_cidr_range (tenant_id, server_id, first_ip, last_ip)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='服务器最近同步的黑名单地址段';

-- 032 采集暂停、清理状态、明细查询及地区统计。已有库在 031 之后执行。
ALTER TABLE nl_log_source
  ADD COLUMN paused BIT(1) NOT NULL DEFAULT b'0' COMMENT '是否停用采集，0 采集，1 停用';

ALTER TABLE nl_cleanup_run
  ADD COLUMN failed BIT(1) NOT NULL DEFAULT b'0' COMMENT '本轮清理是否失败，1 表示已安排重试';

ALTER TABLE nl_request_detail
  MODIFY COLUMN path VARCHAR(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '精确请求路径，已去除查询参数和片段标识',
  ADD INDEX idx_nl_request_ip (tenant_id, site_id, client_ip, timestamp_epoch_millis, id);

ALTER TABLE nl_ip_area_rule
  ADD COLUMN region_token CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NULL COMMENT '有地区规则时用于匹配访客统计的带密钥 IP 摘要',
  ADD INDEX idx_nl_ip_region_token (tenant_id, region_token);

UPDATE nl_ip_area_rule a JOIN nl_settings s ON s.tenant_id = a.tenant_id AND s.deleted = b'0'
SET a.region_token = SHA2(CONCAT(FROM_BASE64(s.visitor_hash_key), 'nginxlens:region:', INET6_ATON(a.ip)), 256),
    a.update_time = a.update_time
WHERE a.deleted = b'0' AND a.country != '' AND a.region_token IS NULL;

-- 创建日期：2027-01-01
-- 033 先停写，备份 032 版本数据库。新库使用已合并的总脚本。
ALTER TABLE nl_ip_area_rule
  ADD COLUMN ip_binary VARBINARY(16) GENERATED ALWAYS AS (INET6_ATON(ip)) STORED COMMENT 'CIDR 匹配使用的网络字节序 IPv4 或 IPv6';

CREATE TABLE nl_ip_behavior (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  ip_rule_id BIGINT NOT NULL COMMENT '归属地记录 ID',
  tag VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '已标记的行为代码',
  PRIMARY KEY (tenant_id, tag, ip_rule_id),
  KEY idx_nl_behavior_rule (tenant_id, ip_rule_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IP 行为标签筛选索引';

INSERT INTO nl_ip_behavior (tenant_id, ip_rule_id, tag)
SELECT a.tenant_id, a.id, t.tag FROM nl_ip_area_rule a
JOIN (
  SELECT 'malicious_crawler' AS tag UNION ALL SELECT 'brute_force' UNION ALL SELECT 'vulnerability_scan'
  UNION ALL SELECT 'sensitive_path' UNION ALL SELECT 'request_flood' UNION ALL SELECT 'other'
) t ON FIND_IN_SET(t.tag, a.behavior_tags) > 0
WHERE a.deleted = b'0' AND a.behavior_tags != '';

-- 精确路径使用前缀缩小候选集，仍按完整区分大小写的路径比较。
ALTER TABLE nl_request_detail
  ADD COLUMN status_family TINYINT GENERATED ALWAYS AS (status DIV 100) VIRTUAL COMMENT 'HTTP 状态码百位，用于 4xx 和 5xx 查询',
  ADD INDEX idx_nl_request_family (tenant_id, site_id, status_family, timestamp_epoch_millis, id),
  ADD INDEX idx_nl_request_path (tenant_id, site_id, path(96), timestamp_epoch_millis, id),
  ADD INDEX idx_nl_request_clear (tenant_id, site_id, id);

CREATE TABLE IF NOT EXISTS nl_request_clear (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  task_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '本次清理标识，重试沿用',
  through_id BIGINT NOT NULL COMMENT '本次可删除的明细最大 ID，0 表示无明细',
  deleted_count BIGINT NOT NULL DEFAULT 0 COMMENT '本次已提交删除的明细条数',
  state VARCHAR(12) NOT NULL COMMENT 'running 清理中，failed 待重试，done 已结束',
  update_time DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT '最近清理进度提交时间，微秒精度',
  PRIMARY KEY (tenant_id, site_id),
  KEY idx_nl_request_clear_state (state, update_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每站点最近一次请求明细清理进度';

-- 停止旧版服务写入后执行。汇总只缓存可加计数，独立 IP 与 UV 仍合并原始 HLL 摘要。
CREATE TABLE nl_metric_rollup (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  server_id BIGINT NOT NULL COMMENT '服务器 ID',
  source_id BIGINT NOT NULL COMMENT '日志来源 ID',
  rule_version INT NOT NULL COMMENT '统计口径版本',
  period_minutes SMALLINT NOT NULL COMMENT '周期长度，60 为小时，1440 为 UTC 自然日',
  bucket_start DATETIME NOT NULL COMMENT '周期起点，UTC',
  minute_count SMALLINT NOT NULL COMMENT '本周期实际包含的分钟桶数量',
  request_count BIGINT NOT NULL COMMENT '请求总数',
  page_view_count BIGINT NOT NULL COMMENT '计入 PV 的请求数',
  status2xx_count BIGINT NOT NULL COMMENT 'HTTP 2xx 请求数',
  status3xx_count BIGINT NOT NULL COMMENT 'HTTP 3xx 请求数',
  status4xx_count BIGINT NOT NULL COMMENT 'HTTP 4xx 请求数',
  status5xx_count BIGINT NOT NULL COMMENT 'HTTP 5xx 请求数',
  other_status_count BIGINT NOT NULL COMMENT 'HTTP 2xx 至 5xx 以外的请求数',
  distinct_complete TINYINT NOT NULL COMMENT '1 表示本周期全部分钟桶都有完整去重摘要',
  update_time DATETIME NOT NULL COMMENT '本周期内分钟桶的最后更新时间',
  PRIMARY KEY (tenant_id, site_id, server_id, source_id, rule_version, period_minutes, bucket_start),
  KEY idx_nl_rollup_query (tenant_id, site_id, rule_version, period_minutes, bucket_start, server_id),
  KEY idx_nl_rollup_expiry (tenant_id, bucket_start)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='来源小时与日统计计数缓存';

-- 回填必须全部完成后再启动新版服务。仅在停写期间可清空本缓存表并重新执行下列两条回填。
INSERT INTO nl_metric_rollup
  (tenant_id, site_id, server_id, source_id, rule_version, period_minutes, bucket_start,
   minute_count, request_count, page_view_count, status2xx_count, status3xx_count,
   status4xx_count, status5xx_count, other_status_count, distinct_complete, update_time)
SELECT tenant_id, site_id, server_id, source_id, rule_version, 60,
       DATE_FORMAT(bucket_start, '%Y-%m-%d %H:00:00') AS period_start,
       COUNT(*), SUM(request_count), SUM(page_view_count), SUM(status2xx_count), SUM(status3xx_count),
       SUM(status4xx_count), SUM(status5xx_count), SUM(other_status_count),
       MIN(CAST(distinct_complete AS UNSIGNED)), MAX(update_time)
FROM nl_metric_bucket WHERE deleted = b'0'
GROUP BY tenant_id, site_id, server_id, source_id, rule_version, period_start;

INSERT INTO nl_metric_rollup
  (tenant_id, site_id, server_id, source_id, rule_version, period_minutes, bucket_start,
   minute_count, request_count, page_view_count, status2xx_count, status3xx_count,
   status4xx_count, status5xx_count, other_status_count, distinct_complete, update_time)
SELECT tenant_id, site_id, server_id, source_id, rule_version, 1440,
       DATE(bucket_start) AS period_start,
       SUM(minute_count), SUM(request_count), SUM(page_view_count), SUM(status2xx_count), SUM(status3xx_count),
       SUM(status4xx_count), SUM(status5xx_count), SUM(other_status_count),
       MIN(distinct_complete), MAX(update_time)
FROM nl_metric_rollup r WHERE period_minutes = 60
GROUP BY tenant_id, site_id, server_id, source_id, rule_version, period_start;

-- 创建日期：2027-01-01
-- 034 先停写并备份 033 版本数据库。已有标签按两处记录的并集修复，保留并发追加的标签。
CREATE TABLE nl_request_clear_history (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  request_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '用户确认时生成的请求标识',
  task_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '实际处理该请求的任务 ID，同站点并发确认共用任务',
  through_id BIGINT NOT NULL COMMENT '本次允许清理的明细最大 ID',
  deleted_count BIGINT NOT NULL COMMENT '累计已删除的明细条数',
  PRIMARY KEY (tenant_id, site_id, request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='历史清理回执及并发请求映射，不保存请求内容';

START TRANSACTION;
INSERT IGNORE INTO nl_ip_behavior (tenant_id, ip_rule_id, tag)
SELECT a.tenant_id, a.id, t.tag FROM nl_ip_area_rule a
JOIN (
  SELECT 'malicious_crawler' AS tag UNION ALL SELECT 'brute_force' UNION ALL SELECT 'vulnerability_scan'
  UNION ALL SELECT 'sensitive_path' UNION ALL SELECT 'request_flood' UNION ALL SELECT 'other'
) t ON FIND_IN_SET(t.tag, a.behavior_tags) > 0
WHERE a.deleted = b'0' AND a.behavior_tags != '';

UPDATE nl_ip_area_rule a JOIN (
  SELECT tenant_id, ip_rule_id, GROUP_CONCAT(tag ORDER BY tag SEPARATOR ',') AS tags
  FROM nl_ip_behavior GROUP BY tenant_id, ip_rule_id
) b ON b.tenant_id = a.tenant_id AND b.ip_rule_id = a.id
SET a.behavior_tags = b.tags
WHERE a.deleted = b'0' AND BINARY a.behavior_tags <> BINARY b.tags;
COMMIT;

-- 创建日期：2027-01-01
-- 034 小时维度汇总。旧库在停写期间回填，地区始终依据最新归属地规则读取分钟数据。
CREATE TABLE nl_path_hour (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  server_id BIGINT NOT NULL COMMENT '服务器 ID',
  source_id BIGINT NOT NULL COMMENT '来源 ID',
  rule_version INT NOT NULL COMMENT '统计口径版本',
  bucket_start DATETIME NOT NULL COMMENT 'UTC 小时起点',
  path_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '分钟桶路径摘要',
  path VARCHAR(512) COLLATE utf8mb4_bin NOT NULL COMMENT '分钟桶规范路径或其他路径分组',
  request_count BIGINT NOT NULL COMMENT '该小时路径请求数',
  status4xx_count BIGINT NOT NULL COMMENT 'HTTP 4xx 请求数',
  status5xx_count BIGINT NOT NULL COMMENT 'HTTP 5xx 请求数',
  total_request_time_millis BIGINT NOT NULL COMMENT '已提供耗时的请求总耗时，毫秒',
  timed_request_count BIGINT NOT NULL COMMENT '提供耗时的请求数',
  PRIMARY KEY (tenant_id, site_id, rule_version, bucket_start, server_id, source_id, path_hash),
  KEY idx_nl_path_hour_expiry (tenant_id, bucket_start)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='来源路径小时计数缓存';

CREATE TABLE nl_visitor_hour (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  server_id BIGINT NOT NULL COMMENT '服务器 ID',
  source_id BIGINT NOT NULL COMMENT '来源 ID',
  rule_version INT NOT NULL COMMENT '统计口径版本',
  bucket_start DATETIME NOT NULL COMMENT 'UTC 小时起点',
  dimension VARCHAR(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '来源、浏览器、系统或设备',
  label VARCHAR(145) COLLATE utf8mb4_bin NOT NULL COMMENT '维度分类代码',
  request_count BIGINT NOT NULL COMMENT '分类的小时请求数',
  PRIMARY KEY (tenant_id, site_id, rule_version, bucket_start, server_id, source_id, dimension, label),
  KEY idx_nl_visitor_hour_expiry (tenant_id, bucket_start)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='来源非地区访客分类小时计数缓存';

INSERT INTO nl_path_hour (tenant_id, site_id, server_id, source_id, rule_version, bucket_start,
  path_hash, path, request_count, status4xx_count, status5xx_count, total_request_time_millis, timed_request_count)
SELECT tenant_id, site_id, server_id, source_id, rule_version, DATE_FORMAT(bucket_start,'%Y-%m-%d %H:00:00') AS hour_start,
  path_hash, path, SUM(request_count), SUM(status4xx_count), SUM(status5xx_count), SUM(total_request_time_millis), SUM(timed_request_count)
FROM nl_path_bucket WHERE deleted = b'0'
GROUP BY tenant_id, site_id, server_id, source_id, rule_version, hour_start, path_hash, path;

INSERT INTO nl_visitor_hour (tenant_id, site_id, server_id, source_id, rule_version, bucket_start, dimension, label, request_count)
SELECT m.tenant_id, m.site_id, m.server_id, m.source_id, m.rule_version, DATE_FORMAT(m.bucket_start,'%Y-%m-%d %H:00:00') AS hour_start,
  v.dimension, v.label, SUM(v.request_count)
FROM nl_metric_bucket m JOIN nl_visitor_bucket v ON v.metric_bucket_id = m.id
WHERE m.deleted = b'0' AND v.dimension != 'region'
GROUP BY m.tenant_id, m.site_id, m.server_id, m.source_id, m.rule_version, hour_start, v.dimension, v.label;
