# 数据库设计文档

## 数据库概述

本系统采用 MySQL 作为主数据库，Redis 作为缓存数据库。数据库设计遵循第三范式，保证数据的完整性和一致性。

### 数据库信息

**数据库名称：** `online_learning`（在线学习平台）

**数据库创建语句：**

```sql
CREATE DATABASE IF NOT EXISTS online_learning 
DEFAULT CHARACTER SET utf8mb4 
COLLATE utf8mb4_unicode_ci;

USE online_learning;
```

## 核心数据表设计

### 1. 用户表 (users)

```sql
CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) UNIQUE NOT NULL COMMENT '用户名',
    password VARCHAR(255) NOT NULL COMMENT '密码',
    real_name VARCHAR(50) COMMENT '真实姓名',
    avatar VARCHAR(255) COMMENT '头像URL',
    role ENUM('student', 'teacher', 'admin') DEFAULT 'student' COMMENT '角色',
    status TINYINT DEFAULT 1 COMMENT '状态：1-正常，0-禁用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_username (username),
    INDEX idx_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';
```

### 2. 课程表 (courses)

```sql
CREATE TABLE courses (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(200) NOT NULL COMMENT '课程标题',
    description TEXT COMMENT '课程描述',
    cover VARCHAR(255) COMMENT '课程封面',
    category VARCHAR(50) COMMENT '课程分类',
    teacher_id BIGINT NOT NULL COMMENT '教师ID',
    status ENUM('draft', 'published', 'archived') DEFAULT 'draft' COMMENT '状态',
    student_count INT DEFAULT 0 COMMENT '选课人数',
    total_chapters INT DEFAULT 0 COMMENT '总章节数',
    total_duration INT DEFAULT 0 COMMENT '总时长（分钟）',
    price DECIMAL(10,2) DEFAULT 0.00 COMMENT '价格',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (teacher_id) REFERENCES users(id),
    INDEX idx_teacher_id (teacher_id),
    INDEX idx_category (category),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程表';
```

### 3. 章节表 (chapters)

```sql
CREATE TABLE chapters (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    course_id BIGINT NOT NULL COMMENT '课程ID',
    parent_id BIGINT DEFAULT 0 COMMENT '父章节ID',
    title VARCHAR(200) NOT NULL COMMENT '章节标题',
    description TEXT COMMENT '章节描述',
    order_num INT DEFAULT 0 COMMENT '排序号',
    video_url VARCHAR(500) COMMENT '视频URL',
    video_duration INT DEFAULT 0 COMMENT '视频时长（秒）',
    is_free TINYINT DEFAULT 0 COMMENT '是否免费：1-是，0-否',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (course_id) REFERENCES courses(id),
    INDEX idx_course_id (course_id),
    INDEX idx_parent_id (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='章节表';
```

### 4. 选课记录表 (enrollments)

```sql
CREATE TABLE enrollments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    course_id BIGINT NOT NULL COMMENT '课程ID',
    progress INT DEFAULT 0 COMMENT '学习进度（百分比）',
    last_study_time DATETIME COMMENT '最后学习时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (course_id) REFERENCES courses(id),
    UNIQUE KEY uk_user_course (user_id, course_id),
    INDEX idx_user_id (user_id),
    INDEX idx_course_id (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='选课记录表';
```

### 5. 学习进度表 (learning_progress)

```sql
CREATE TABLE learning_progress (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    chapter_id BIGINT NOT NULL COMMENT '章节ID',
    progress INT DEFAULT 0 COMMENT '观看进度（百分比）',
    last_position INT DEFAULT 0 COMMENT '最后观看位置（秒）',
    is_completed TINYINT DEFAULT 0 COMMENT '是否完成：1-是，0-否',
    study_duration INT DEFAULT 0 COMMENT '本次学习时长（秒）',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (chapter_id) REFERENCES chapters(id),
    INDEX idx_user_id (user_id),
    INDEX idx_chapter_id (chapter_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习进度表';
```

### 6. 试题表 (questions)

```sql
CREATE TABLE questions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    course_id BIGINT NOT NULL COMMENT '课程ID',
    type ENUM('choice', 'judge', 'fill', 'essay') NOT NULL COMMENT '题型',
    title TEXT NOT NULL COMMENT '题目标题',
    options TEXT COMMENT '选项（JSON格式）',
    answer TEXT NOT NULL COMMENT '正确答案',
    score INT DEFAULT 10 COMMENT '分值',
    difficulty ENUM('easy', 'medium', 'hard') DEFAULT 'medium' COMMENT '难度',
    created_by BIGINT NOT NULL COMMENT '创建者ID',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (course_id) REFERENCES courses(id),
    INDEX idx_course_id (course_id),
    INDEX idx_type (type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试题表';
```

### 7. 测试表 (exams)

```sql
CREATE TABLE exams (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    course_id BIGINT NOT NULL COMMENT '课程ID',
    title VARCHAR(200) NOT NULL COMMENT '测试标题',
    description TEXT COMMENT '测试描述',
    duration INT NOT NULL COMMENT '测试时长（分钟）',
    total_score INT DEFAULT 100 COMMENT '总分',
    passing_score INT DEFAULT 60 COMMENT '及格分',
    created_by BIGINT NOT NULL COMMENT '创建者ID',
    status ENUM('draft', 'published') DEFAULT 'draft' COMMENT '状态',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (course_id) REFERENCES courses(id),
    INDEX idx_course_id (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='测试表';
```

### 8. 测试题目关联表 (exam_questions)

```sql
CREATE TABLE exam_questions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    exam_id BIGINT NOT NULL COMMENT '测试ID',
    question_id BIGINT NOT NULL COMMENT '题目ID',
    order_num INT DEFAULT 0 COMMENT '题目顺序',
    score INT DEFAULT 10 COMMENT '该题分值',
    FOREIGN KEY (exam_id) REFERENCES exams(id),
    FOREIGN KEY (question_id) REFERENCES questions(id),
    INDEX idx_exam_id (exam_id),
    INDEX idx_question_id (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='测试题目关联表';
```

### 9. 测试记录表 (exam_records)

```sql
CREATE TABLE exam_records (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    exam_id BIGINT NOT NULL COMMENT '测试ID',
    answers TEXT NOT NULL COMMENT '答案（JSON格式）',
    score INT DEFAULT 0 COMMENT '得分',
    accuracy DECIMAL(5,2) COMMENT '正确率',
    duration INT COMMENT '用时（分钟）',
    is_passed TINYINT DEFAULT 0 COMMENT '是否通过',
    submitted_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (exam_id) REFERENCES exams(id),
    INDEX idx_user_id (user_id),
    INDEX idx_exam_id (exam_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='测试记录表';
```

### 10. 笔记表 (notes)

```sql
CREATE TABLE notes (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    chapter_id BIGINT NOT NULL COMMENT '章节ID',
    content TEXT NOT NULL COMMENT '笔记内容',
    position INT DEFAULT 0 COMMENT '视频时间戳（秒）',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (chapter_id) REFERENCES chapters(id),
    INDEX idx_user_id (user_id),
    INDEX idx_chapter_id (chapter_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='笔记表';
```

### 11. 消息表 (messages)

```sql
CREATE TABLE messages (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    course_id BIGINT COMMENT '课程ID（课程讨论区消息）',
    sender_id BIGINT NOT NULL COMMENT '发送者ID',
    receiver_id BIGINT COMMENT '接收者ID（一对一消息）',
    content TEXT NOT NULL COMMENT '消息内容',
    type ENUM('public', 'private') DEFAULT 'public' COMMENT '消息类型',
    is_read TINYINT DEFAULT 0 COMMENT '是否已读',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (sender_id) REFERENCES users(id),
    FOREIGN KEY (receiver_id) REFERENCES users(id),
    FOREIGN KEY (course_id) REFERENCES courses(id),
    INDEX idx_course_id (course_id),
    INDEX idx_sender_id (sender_id),
    INDEX idx_receiver_id (receiver_id),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息表';
```

## E-R 图说明

### 主要实体关系

1. **用户 - 课程**：多对多（通过选课记录表）
2. **课程 - 章节**：一对多
3. **章节 - 学习进度**：一对多（用户与章节）
4. **课程 - 测试**：一对多
5. **测试 - 题目**：多对多（通过关联表）
6. **用户 - 测试记录**：一对多
7. **用户 - 笔记**：一对多
8. **用户 - 消息**：多对多（发送者与接收者）

## 索引优化策略

1. **主键索引**：所有表的主键
2. **外键索引**：所有外键字段
3. **唯一索引**：用户名、邮箱等
4. **复合索引**：频繁查询的字段组合
5. **时间索引**：按时间范围查询的字段

## 缓存策略

使用 Redis 缓存以下数据：
- 用户会话信息
- 热门课程列表
- 课程详情
- 测试题目
- 实时消息

