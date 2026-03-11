-- =====================================================
-- 在线学习平台数据库初始化脚本
-- 数据库名称: online_learning
-- 创建日期: 2024
-- =====================================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS online_learning 
DEFAULT CHARACTER SET utf8mb4 
COLLATE utf8mb4_unicode_ci;

-- 使用数据库
USE online_learning;

-- =====================================================
-- 1. 用户表 (users)
-- =====================================================
CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) UNIQUE NOT NULL COMMENT '用户名',
    password VARCHAR(255) NOT NULL COMMENT '密码',
    real_name VARCHAR(50) COMMENT '真实姓名',
    avatar TEXT COMMENT '头像（可存储较长的 Base64 或 URL）',
    role ENUM('student', 'teacher', 'admin') DEFAULT 'student' COMMENT '角色',
    status TINYINT DEFAULT 1 COMMENT '状态：1-正常，0-禁用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_username (username),
    INDEX idx_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- =====================================================
-- 2. 课程表 (courses)
-- =====================================================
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

-- =====================================================
-- 3. 章节表 (chapters)
-- =====================================================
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

-- =====================================================
-- 4. 选课记录表 (enrollments)
-- =====================================================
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

-- =====================================================
-- 5. 学习进度表 (learning_progress)
-- =====================================================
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

-- =====================================================
-- 6. 试题表 (questions)
-- =====================================================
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
    FOREIGN KEY (created_by) REFERENCES users(id),
    INDEX idx_course_id (course_id),
    INDEX idx_type (type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试题表';

-- =====================================================
-- 7. 测试表 (exams)
-- =====================================================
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
    FOREIGN KEY (created_by) REFERENCES users(id),
    INDEX idx_course_id (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='测试表';

-- =====================================================
-- 8. 测试题目关联表 (exam_questions)
-- =====================================================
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

-- =====================================================
-- 9. 测试记录表 (exam_records)
-- =====================================================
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

-- =====================================================
-- 10. 笔记表 (notes)
-- =====================================================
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

-- =====================================================
-- 11. 消息表 (messages)
-- =====================================================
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

-- =====================================================
-- 初始化测试数据（可选）
-- =====================================================

-- =====================================================
-- 插入测试用户数据
-- =====================================================
-- 注意：所有用户的默认密码都是 123456
-- 这些 BCrypt 哈希值对应密码 "123456"
-- 如果要更改密码，需要使用 BCrypt 重新生成哈希值
-- 在线工具：https://bcrypt-generator.com/

INSERT INTO users (username, password, email, real_name, role, status) VALUES
-- 管理员账户（用户名: admin，密码: 123456）
('admin',   '$2b$10$aJ85PgXPpBPVvY7NBYFCZuaaJxk3qUVNc8XbKYl4z2K8EIJkmQbvK', 'admin@example.com',   'admin',     'admin',   1),
-- 教师账户（用户名: teacher1，密码: 123456）
('teacher1','$2b$10$aJ85PgXPpBPVvY7NBYFCZuaaJxk3qUVNc8XbKYl4z2K8EIJkmQbvK', 'teacher1@example.com','teacher1',  'teacher', 1),
-- 学生账户（用户名: student1，密码: 123456）
('student1','$2b$10$aJ85PgXPpBPVvY7NBYFCZuaaJxk3qUVNc8XbKYl4z2K8EIJkmQbvK', 'student1@example.com','student1',  'student', 1),
-- 互动管理页中用到的额外教师与学生账号，密码同为 123456
('teacher2','$2b$10$aJ85PgXPpBPVvY7NBYFCZuaaJxk3qUVNc8XbKYl4z2K8EIJkmQbvK', 'teacher2@qq.com',     '李老师',   'teacher', 1),
('teacher3','$2b$10$aJ85PgXPpBPVvY7NBYFCZuaaJxk3qUVNc8XbKYl4z2K8EIJkmQbvK', 'teacher3@example.com','张老师',   'teacher', 1),
('student2','$2b$10$aJ85PgXPpBPVvY7NBYFCZuaaJxk3qUVNc8XbKYl4z2K8EIJkmQbvK', 'student2@example.com','王同学',   'student', 1),
('student3','$2b$10$aJ85PgXPpBPVvY7NBYFCZuaaJxk3qUVNc8XbKYl4z2K8EIJkmQbvK', 'student3@example.com','赵同学',   'student', 1),
('student4','$2b$10$aJ85PgXPpBPVvY7NBYFCZuaaJxk3qUVNc8XbKYl4z2K8EIJkmQbvK', 'student4@example.com','张同学',   'student', 1);

-- =====================================================
-- 测试账户说明：
-- 管理员 (admin) - 拥有所有权限，可以管理系统中的所有内容
-- 教师 (teacher1) - 可以创建和管理自己的课程、发布测试等
-- 学生 (student1) - 可以选课、学习、参加测试、记录笔记等
-- 所有账户的默认密码都是: 123456
-- =====================================================

-- =====================================================
-- 插入课程与章节初始数据（根据用户名 teacher1 / teacher2 关联教师）
-- =====================================================
SET @teacher1_id := (SELECT id FROM users WHERE username = 'teacher1' LIMIT 1);
SET @teacher2_id := (SELECT id FROM users WHERE username = 'teacher2' LIMIT 1);

INSERT INTO courses (title, description, cover, category, teacher_id, status, student_count, total_chapters, total_duration, price) VALUES
('Java 入门与进阶', '从零开始学习 Java 编程，涵盖基础语法、面向对象、集合与 IO。', '/covers/java.jpg', '编程', @teacher1_id, 'published', 0, 3, 90, 0.00);

SET @java_course_id := LAST_INSERT_ID();

-- 章节（使用变量 @java_course_id）
INSERT INTO chapters (course_id, parent_id, title, description, order_num, video_url, video_duration, is_free) VALUES
(@java_course_id, 0, '第一章：环境搭建与 Hello World', '安装 JDK、配置环境变量、第一个程序', 1, 'https://example.com/video/ch1', 600, 1),
(@java_course_id, 0, '第二章：变量与数据类型', '基本类型、字符串、类型转换', 2, 'https://example.com/video/ch2', 900, 1),
(@java_course_id, 0, '第三章：面向对象基础', '类与对象、继承、多态', 3, 'https://example.com/video/ch3', 1200, 0);

-- =====================================================
-- 插入试题与测试（使用变量 @java_course_id、@teacher1_id）
-- =====================================================
INSERT INTO questions (course_id, type, title, options, answer, score, difficulty, created_by) VALUES
(@java_course_id, 'choice', 'Java 程序运行的入口方法是？', '["public static void main(String[] args)","public void main()","public static main(String[] args)","static void main()"]', 'A', 10, 'easy', @teacher1_id);
SET @q1_id := LAST_INSERT_ID();

INSERT INTO questions (course_id, type, title, options, answer, score, difficulty, created_by) VALUES
(@java_course_id, 'choice', '下列哪个不是 Java 基本数据类型？', '["int","boolean","String","double"]', 'C', 10, 'easy', @teacher1_id);
SET @q2_id := LAST_INSERT_ID();

INSERT INTO questions (course_id, type, title, options, answer, score, difficulty, created_by) VALUES
(@java_course_id, 'judge', 'Java 中 String 是基本数据类型。', NULL, 'false', 10, 'easy', @teacher1_id);
SET @q3_id := LAST_INSERT_ID();

INSERT INTO questions (course_id, type, title, options, answer, score, difficulty, created_by) VALUES
(@java_course_id, 'choice', '面向对象三大特性不包括？', '["封装","继承","多态","重载"]', 'D', 10, 'medium', @teacher1_id);
SET @q4_id := LAST_INSERT_ID();

INSERT INTO exams (course_id, title, description, duration, total_score, passing_score, created_by, status) VALUES
(@java_course_id, 'Java 入门测验', '第一章至第三章基础测验', 30, 40, 24, @teacher1_id, 'published');

SET @java_exam_id := LAST_INSERT_ID();

INSERT INTO exam_questions (exam_id, question_id, order_num, score) VALUES
(@java_exam_id, @q1_id, 1, 10),
(@java_exam_id, @q2_id, 2, 10),
(@java_exam_id, @q3_id, 3, 10),
(@java_exam_id, @q4_id, 4, 10);

-- =====================================================
-- 其他示例课程：大学通识与理工类
-- =====================================================

-- 大学语文
INSERT INTO courses (title, description, cover, category, teacher_id, status, student_count, total_chapters, total_duration, price) VALUES
('大学语文', '提升人文素养与文学鉴赏能力，涵盖古代诗文、现代文学与写作基础。', '/covers/chinese.jpg', '通识', @teacher1_id, 'published', 0, 4, 120, 0.00);
SET @chinese_course_id := LAST_INSERT_ID();

INSERT INTO chapters (course_id, parent_id, title, description, order_num, video_url, video_duration, is_free) VALUES
(@chinese_course_id, 0, '第一讲：先秦散文选读', '阅读《论语》《孟子》等经典段落，体会先秦散文的文风与思想。', 1, 'https://example.com/video/cn1', 900, 1),
(@chinese_course_id, 0, '第二讲：唐诗鉴赏', '从声韵、意境、典故等角度赏析唐代代表性诗作。', 2, 'https://example.com/video/cn2', 1200, 0),
(@chinese_course_id, 0, '第三讲：宋词与元曲', '理解宋词婉约、豪放两派风格及元曲的戏剧性。', 3, 'https://example.com/video/cn3', 1100, 0),
(@chinese_course_id, 0, '第四讲：现代散文与写作', '学习鲁迅、朱自清等现代散文，并进行基础写作训练。', 4, 'https://example.com/video/cn4', 1000, 0);

-- 高等数学 A（授课教师：teacher2 / 李老师）
INSERT INTO courses (title, description, cover, category, teacher_id, status, student_count, total_chapters, total_duration, price) VALUES
('高等数学 A', '工科必修课程，涵盖极限、导数、积分、多元函数与级数等内容。', '/covers/math.jpg', '数学', @teacher2_id, 'published', 0, 5, 200, 0.00);
SET @math_course_id := LAST_INSERT_ID();

INSERT INTO chapters (course_id, parent_id, title, description, order_num, video_url, video_duration, is_free) VALUES
(@math_course_id, 0, '第一章：函数与极限', '函数概念、极限与连续，理解数学分析的基础。', 1, 'https://example.com/video/ma1', 1200, 1),
(@math_course_id, 0, '第二章：一元函数微分学', '导数与微分、几何意义及中值定理。', 2, 'https://example.com/video/ma2', 1500, 0),
(@math_course_id, 0, '第三章：一元函数积分学', '不定积分与定积分，掌握基本积分公式与换元积分法。', 3, 'https://example.com/video/ma3', 1500, 0),
(@math_course_id, 0, '第四章：多元函数微分学', '偏导数、全微分与方向导数，理解多元函数变化。', 4, 'https://example.com/video/ma4', 1600, 0),
(@math_course_id, 0, '第五章：重积分与曲线曲面积分', '二重积分、三重积分及曲线曲面积分基础。', 5, 'https://example.com/video/ma5', 1800, 0);

-- 高等数学 A 测试与试题（创建者：teacher2）
INSERT INTO questions (course_id, type, title, options, answer, score, difficulty, created_by) VALUES
(@math_course_id, 'choice', '函数极限存在的充要条件是？', '["左右极限都存在且相等","函数有界","自变量趋于无穷大","导数存在"]', 'A', 10, 'easy', @teacher2_id);
SET @math_q1_id := LAST_INSERT_ID();

INSERT INTO questions (course_id, type, title, options, answer, score, difficulty, created_by) VALUES
(@math_course_id, 'choice', '下列哪个不属于常见的求极限方法？', '["等价无穷小替换","洛必达法则","有理运算","傅里叶变换"]', 'D', 10, 'medium', @teacher2_id);
SET @math_q2_id := LAST_INSERT_ID();

INSERT INTO questions (course_id, type, title, options, answer, score, difficulty, created_by) VALUES
(@math_course_id, 'judge', '连续函数在有界闭区间上必有界。', NULL, 'true', 10, 'easy', @teacher2_id);
SET @math_q3_id := LAST_INSERT_ID();

INSERT INTO exams (course_id, title, description, duration, total_score, passing_score, created_by, status) VALUES
(@math_course_id, '高等数学 A · 极限与连续测验', '考察第一章至第三章的极限、连续与一元微积分基础。', 45, 30, 18, @teacher2_id, 'published');

SET @math_exam_id := LAST_INSERT_ID();

INSERT INTO exam_questions (exam_id, question_id, order_num, score) VALUES
(@math_exam_id, @math_q1_id, 1, 10),
(@math_exam_id, @math_q2_id, 2, 10),
(@math_exam_id, @math_q3_id, 3, 10);

-- 大学英语
INSERT INTO courses (title, description, cover, category, teacher_id, status, student_count, total_chapters, total_duration, price) VALUES
('大学英语', '提高大学生英语听说读写综合能力，涵盖日常交流与学术英语。', '/covers/english.jpg', '外语', @teacher1_id, 'published', 0, 4, 160, 0.00);
SET @english_course_id := LAST_INSERT_ID();

INSERT INTO chapters (course_id, parent_id, title, description, order_num, video_url, video_duration, is_free) VALUES
(@english_course_id, 0, 'Unit 1：Campus Life', '校园生活主题词汇与对话练习。', 1, 'https://example.com/video/en1', 1000, 1),
(@english_course_id, 0, 'Unit 2：Culture & Communication', '跨文化交流中的常见表达与注意事项。', 2, 'https://example.com/video/en2', 1100, 0),
(@english_course_id, 0, 'Unit 3：Academic Reading', '学术文章阅读策略与长难句分析。', 3, 'https://example.com/video/en3', 1200, 0),
(@english_course_id, 0, 'Unit 4：Writing & Presentation', '英语写作与口头报告的结构与表达。', 4, 'https://example.com/video/en4', 1300, 0);

-- 日语入门
INSERT INTO courses (title, description, cover, category, teacher_id, status, student_count, total_chapters, total_duration, price) VALUES
('日语入门', '从五十音图开始学习基础日语，会话与简单阅读。', '/covers/japanese.jpg', '外语', @teacher1_id, 'published', 0, 4, 140, 0.00);
SET @japanese_course_id := LAST_INSERT_ID();

INSERT INTO chapters (course_id, parent_id, title, description, order_num, video_url, video_duration, is_free) VALUES
(@japanese_course_id, 0, '第一课：五十音图（あ行〜さ行）', '掌握假名书写与基本发音。', 1, 'https://example.com/video/ja1', 900, 1),
(@japanese_course_id, 0, '第二课：日常问候与自我介绍', '简单寒暄语与自我介绍句型。', 2, 'https://example.com/video/ja2', 1000, 0),
(@japanese_course_id, 0, '第三课：数字与时间表达', '数字、日期与时间相关表达。', 3, 'https://example.com/video/ja3', 900, 0),
(@japanese_course_id, 0, '第四课：在校园与商店', '在校园和商店情景下的常用表达。', 4, 'https://example.com/video/ja4', 1000, 0);

-- 线性代数（授课教师：teacher2 / 李老师）
INSERT INTO courses (title, description, cover, category, teacher_id, status, student_count, total_chapters, total_duration, price) VALUES
('线性代数', '介绍矩阵、向量空间、特征值与特征向量，在工程与数据科学中广泛应用。', '/covers/linear-algebra.jpg', '数学', @teacher2_id, 'published', 0, 4, 150, 0.00);
SET @linear_course_id := LAST_INSERT_ID();

INSERT INTO chapters (course_id, parent_id, title, description, order_num, video_url, video_duration, is_free) VALUES
(@linear_course_id, 0, '第一章：行列式与矩阵', '行列式性质、矩阵运算与线性方程组。', 1, 'https://example.com/video/la1', 1200, 1),
(@linear_course_id, 0, '第二章：向量空间', '线性相关、基与维数等核心概念。', 2, 'https://example.com/video/la2', 1300, 0),
(@linear_course_id, 0, '第三章：特征值与特征向量', '特征分解及在对角化中的应用。', 3, 'https://example.com/video/la3', 1400, 0),
(@linear_course_id, 0, '第四章：二次型', '二次型的标准形与分类。', 4, 'https://example.com/video/la4', 1200, 0);

-- 线性代数 测试与试题（创建者：teacher2）
INSERT INTO questions (course_id, type, title, options, answer, score, difficulty, created_by) VALUES
(@linear_course_id, 'choice', '下列关于行列式的说法正确的是？', '["行列式等于矩阵中所有元素之和","初等行变换不改变行列式的值","互换两行行列式变号","零行列式对应可逆矩阵"]', 'C', 10, 'easy', @teacher2_id);
SET @la_q1_id := LAST_INSERT_ID();

INSERT INTO questions (course_id, type, title, options, answer, score, difficulty, created_by) VALUES
(@linear_course_id, 'choice', 'n 维向量空间的一组基向量个数是？', '["n","n-1","2n","不一定"]', 'A', 10, 'easy', @teacher2_id);
SET @la_q2_id := LAST_INSERT_ID();

INSERT INTO questions (course_id, type, title, options, answer, score, difficulty, created_by) VALUES
(@linear_course_id, 'judge', '特征值为 0 的矩阵一定不可逆。', NULL, 'true', 10, 'medium', @teacher2_id);
SET @la_q3_id := LAST_INSERT_ID();

INSERT INTO exams (course_id, title, description, duration, total_score, passing_score, created_by, status) VALUES
(@linear_course_id, '线性代数基础测验', '覆盖行列式、向量空间及特征值相关基础概念。', 40, 30, 18, @teacher2_id, 'published');

SET @la_exam_id := LAST_INSERT_ID();

INSERT INTO exam_questions (exam_id, question_id, order_num, score) VALUES
(@la_exam_id, @la_q1_id, 1, 10),
(@la_exam_id, @la_q2_id, 2, 10),
(@la_exam_id, @la_q3_id, 3, 10);

-- 数据结构与算法
INSERT INTO courses (title, description, cover, category, teacher_id, status, student_count, total_chapters, total_duration, price) VALUES
('数据结构与算法', '学习线性表、树、图及基础算法设计，为程序设计打下扎实基础。', '/covers/dsa.jpg', '计算机', @teacher1_id, 'published', 0, 5, 180, 0.00);
SET @dsa_course_id := LAST_INSERT_ID();

INSERT INTO chapters (course_id, parent_id, title, description, order_num, video_url, video_duration, is_free) VALUES
(@dsa_course_id, 0, '第一章：复杂度与线性表', '时间与空间复杂度分析、顺序表与链表。', 1, 'https://example.com/video/ds1', 1200, 1),
(@dsa_course_id, 0, '第二章：栈与队列', '栈与队列的基本操作及典型应用。', 2, 'https://example.com/video/ds2', 1100, 0),
(@dsa_course_id, 0, '第三章：树与二叉树', '树的基本概念、二叉树遍历与应用。', 3, 'https://example.com/video/ds3', 1300, 0),
(@dsa_course_id, 0, '第四章：图与图算法', '图的存储结构、深度优先与广度优先搜索。', 4, 'https://example.com/video/ds4', 1400, 0),
(@dsa_course_id, 0, '第五章：排序与查找', '常见排序算法与查找算法对比分析。', 5, 'https://example.com/video/ds5', 1500, 0);

-- =====================================================
-- 12. 初始化部分互动消息（课程讨论与一对一消息）
-- =====================================================

SET @admin_id := (SELECT id FROM users WHERE username = 'admin' LIMIT 1);
SET @teacher1_id := (SELECT id FROM users WHERE username = 'teacher1' LIMIT 1);
SET @teacher2_id := (SELECT id FROM users WHERE username = 'teacher2' LIMIT 1);
SET @student1_id := (SELECT id FROM users WHERE username = 'student1' LIMIT 1);
SET @student2_id := (SELECT id FROM users WHERE username = 'student2' LIMIT 1);
SET @student3_id := (SELECT id FROM users WHERE username = 'student3' LIMIT 1);
SET @student4_id := (SELECT id FROM users WHERE username = 'student4' LIMIT 1);

-- 课程讨论（public）：Java 入门与进阶
INSERT INTO messages (course_id, sender_id, receiver_id, content, type, is_read)
VALUES
(@java_course_id, @student1_id, NULL, '老师，我在环境搭建这里 JDK 配置有点问题，可以再讲一下吗？', 'public', 0),
(@java_course_id, @teacher1_id, NULL, '可以的，同学。遇到什么报错信息，可以贴在这里，我帮你看看。', 'public', 0),
(@java_course_id, @student1_id, NULL, '好的，谢谢老师！另外 Hello World 已经能正常输出了。', 'public', 0);

-- 课程讨论（public）：高等数学 A
INSERT INTO messages (course_id, sender_id, receiver_id, content, type, is_read)
VALUES
(@math_course_id, @student1_id, NULL, '极限那一节中无穷小和无穷大的区别我有点混淆。', 'public', 0),
(@math_course_id, @teacher1_id, NULL, '可以重点再看一下例题 3 和例题 4，对比它们在数轴上的位置关系。', 'public', 0);

-- 课程讨论（public）：大学英语
INSERT INTO messages (course_id, sender_id, receiver_id, content, type, is_read)
VALUES
(@english_course_id, @student1_id, NULL, 'Unit 1 的听力有点快，有没有推荐的练习方法？', 'public', 0),
(@english_course_id, @teacher1_id, NULL, '可以先把文本打印出来，先精读再跟读，最后再关掉文本听一遍。', 'public', 0);

-- 一对一私信（private）：学生给老师发消息
INSERT INTO messages (course_id, sender_id, receiver_id, content, type, is_read)
VALUES
(NULL, @student1_id, @teacher1_id, '老师，我想咨询一下本周作业的截止时间。', 'private', 0),
(NULL, @teacher1_id, @student1_id, '本周作业截止到周日晚上 23:59，有问题可以随时私信我。', 'private', 0);

-- 一对一私信（private）：学生与管理员
INSERT INTO messages (course_id, sender_id, receiver_id, content, type, is_read)
VALUES
(NULL, @student1_id, @admin_id, '管理员您好，我的账号之前无法登录，现在已经恢复了，感谢处理。', 'private', 0);

-- 更多课程讨论与答疑：大学语文、高等数学 A、线性代数、数据结构与算法
INSERT INTO messages (course_id, sender_id, receiver_id, content, type, is_read)
VALUES
(@chinese_course_id, @student2_id, NULL, '老师，唐诗鉴赏这一讲中平仄和押韵的规则能再举几个例子吗？', 'public', 0),
(@chinese_course_id, @teacher1_id, NULL, '可以的，下节课我会补充几个杜甫和李白的例子。', 'public', 0),
(@math_course_id, @student2_id, NULL, '极限作业第 5 题的洛必达法则我不知道什么时候可以用。', 'public', 0),
(@math_course_id, @teacher2_id, NULL, '同学可以回顾一下“0/0 型”与“∞/∞ 型”的判断条件，那是使用洛必达的前提。', 'public', 0),
(@linear_course_id, @student3_id, NULL, '特征向量在实际工程中有哪些应用场景？', 'public', 0),
(@linear_course_id, @teacher2_id, NULL, '在图像压缩、主成分分析（PCA）等场景都会用到特征值分解，后面章节会简单介绍。', 'public', 0),
(@dsa_course_id, @student4_id, NULL, '栈和队列在实际项目中更常用于哪些地方？', 'public', 0),
(@dsa_course_id, @teacher1_id, NULL, '例如函数调用栈、浏览器前进后退、任务调度队列等，都是典型应用。', 'public', 0);

-- 更多一对一即时消息：学生与不同教师、不同课程背景
INSERT INTO messages (course_id, sender_id, receiver_id, content, type, is_read)
VALUES
(NULL, @student2_id, @teacher2_id, '老师，我想提前了解一下下周“多元函数微分学”的预习要点。', 'private', 0),
(NULL, @teacher2_id, @student2_id, '可以先预习教材第 10 章和第 11 章，尤其是偏导数的几何意义。', 'private', 0),
(NULL, @student3_id, @teacher1_id, '老师，数据结构作业可以用 Python 实现吗，还是必须用 Java？', 'private', 0),
(NULL, @teacher1_id, @student3_id, '本门课默认使用 Java，如果你用 Python 实现，也可以附上详细注释。', 'private', 0);

-- =====================================================
-- 完成
-- =====================================================
SELECT 'Database initialization completed!' as message;
