# 在线合同比对系统

## 项目简介

在线合同比对系统是一个Web工具，用户上传两份PDF或Word合同，系统自动提取文本并高亮显示差异，生成差异报告。适用于法务、采购部门的合同审核。

## 功能特性

### 核心功能
- **文件上传**: 支持 PDF、DOCX 格式，单文件最大 10MB
- **文本提取**: 从文档中自动提取纯文本（忽略格式、图片、表格）
- **差异对比**: 基于 Myers Diff 算法，支持句子级、行级、字符级三种对比粒度
- **高亮展示**: 并排显示原文和修改文，差异内容用不同颜色背景标出
- **忽略规则**: 可设置忽略空格、数字、日期等变化，支持自定义正则表达式
- **报告导出**: 生成 HTML 或 PDF 差异报告，可下载
- **历史记录**: 保存对比历史，方便查询和管理

### 对比级别
- **句子级**: 按标点符号（。！？.!?）分割句子进行对比
- **行级**: 按换行符分割进行对比
- **字符级**: 逐字符进行精确对比

### 忽略规则
- 忽略空格变化（多个空格合并为一个）
- 忽略数字变化（合同编号、金额等）
- 忽略日期变化（如签署日期）
- 支持自定义正则表达式

## 技术栈

### 后端
- **框架**: Spring Boot 3.2.0
- **持久层**: Spring Data JPA
- **数据库**: H2 内存数据库
- **JDK**: Java 17

### 文档解析
- **PDF解析**: Apache PDFBox 2.0.29
- **DOCX解析**: Apache POI 5.2.5

### 差异算法
- **核心算法**: Myers Diff 算法
- **实现库**: Apache Commons Text 1.11.0

### 报告导出
- **PDF导出**: iText 7.2.5
- **HTML导出**: 原生生成

### 前端
- **框架**: Vue 3 (CDN方式)
- **HTTP库**: Axios
- **样式**: 原生 CSS

## 快速开始

### 环境要求
- JDK 17 或更高版本
- Maven 3.8 或更高版本

### 编译项目

```bash
cd fileCompare
mvn clean package -DskipTests
```

### 运行项目

```bash
java -jar target/contract-compare-1.0.0.jar
```

或者使用 Maven 直接运行：

```bash
mvn spring-boot:run
```

### 访问系统

启动成功后，访问以下地址：

- **主页面**: http://localhost:8080/
- **H2数据库控制台**: http://localhost:8080/h2-console

## 使用说明

### 1. 上传文件

1. 点击"点击或拖拽上传原文文件"区域，选择第一份合同文件
2. 点击"点击或拖拽上传修改文件"区域，选择第二份合同文件
3. 支持拖拽文件到上传区域

### 2. 设置比对选项

#### 比对级别
- **句子级比对** (默认): 适合合同条款级别的对比
- **行级比对**: 适合结构化文本或代码的对比
- **字符级比对**: 适合精确到单个字符的对比

#### 忽略规则
勾选需要忽略的变化类型：
- 忽略空格变化
- 忽略数字变化
- 忽略日期变化

点击"显示自定义正则规则"可添加自定义的忽略模式。

### 3. 开始比对

点击"开始比对"按钮，系统将：
1. 从两份文件中提取纯文本
2. 应用选中的忽略规则
3. 执行差异对比算法
4. 展示对比结果

### 4. 查看结果

#### 统计信息
- 新增: 新增的内容数量
- 删除: 删除的内容数量
- 总差异: 新增 + 删除的总数
- 相似度: 两份文档的相似百分比

#### 视图模式
- **并排视图**: 左右两列分别显示原文和修改文
- **行内视图**: 在单行中显示差异内容

#### 颜色说明
- 🔴 红色背景: 已删除的内容
- 🟢 绿色背景: 新增的内容
- 无背景: 相同的内容

### 5. 导出报告

点击相应按钮导出差异报告：
- **导出 HTML 报告**: 生成独立的 HTML 文件，可在浏览器中打开
- **导出 PDF 报告**: 生成 PDF 格式的报告

### 6. 查看历史记录

点击顶部的"历史记录"标签，可以：
- 查看所有对比历史
- 删除单条记录
- 清空所有记录

## 项目结构

```
fileCompare/
├── pom.xml                          # Maven 依赖配置
├── README.md                        # 项目说明文档
├── 设计文档.md                       # 详细设计文档
└── src/
    └── main/
        ├── java/
        │   └── com/
        │       └── contract/
        │           └── compare/
        │               ├── ContractCompareApplication.java    # 应用启动类
        │               ├── controller/
        │               │   └── ContractCompareController.java # REST API 控制器
        │               ├── dto/
        │               │   ├── CompareRequest.java            # 比对请求 DTO
        │               │   └── CompareResult.java             # 比对结果 DTO
        │               ├── entity/
        │               │   └── CompareHistory.java            # 历史记录实体
        │               ├── repository/
        │               │   └── CompareHistoryRepository.java  # 数据访问层
        │               └── service/
        │                   ├── ContractCompareService.java     # 核心比对服务
        │                   ├── DocumentExtractorService.java   # 文档提取服务
        │                   ├── DiffAlgorithmService.java       # 差异算法服务
        │                   ├── IgnoreRuleService.java          # 忽略规则服务
        │                   ├── ExportService.java              # 报告导出服务
        │                   └── HistoryService.java             # 历史记录服务
        └── resources/
            ├── application.properties       # 应用配置
            └── static/
                └── index.html               # 前端页面
```

## API 接口

### 比对接口

**POST** `/api/compare`

**Content-Type**: `multipart/form-data`

**参数**:
| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| file1 | MultipartFile | 是 | 原文文件 |
| file2 | MultipartFile | 是 | 修改文件 |
| request | String | 否 | 比对选项 (JSON) |

**request JSON 结构**:
```json
{
    "compareType": "sentence",
    "ignoreRules": {
        "ignoreWhitespace": false,
        "ignoreNumbers": false,
        "ignoreDates": false,
        "customPatterns": []
    }
}
```

**compareType 可选值**:
- `sentence`: 句子级
- `line`: 行级
- `char`: 字符级

### 导出接口

**POST** `/api/export/html` - 导出 HTML 报告

**POST** `/api/export/pdf` - 导出 PDF 报告

### 历史记录接口

**GET** `/api/history?page=0&size=10` - 分页查询历史

**DELETE** `/api/history/{id}` - 删除单条记录

**DELETE** `/api/history` - 清空所有记录

## 配置说明

### application.properties

```properties
# 服务端口
server.port=8080

# 数据库配置 (H2内存数据库)
spring.datasource.url=jdbc:h2:mem:contractdb;DB_CLOSE_DELAY=-1
spring.datasource.driverClassName=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=

# H2控制台
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console

# 文件上传限制
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=20MB
```

## 性能指标

- 20页文档比对 ≤ 3秒
- 支持最大单文件 10MB
- 支持 PDF 和 DOCX 两种格式

## 注意事项

1. **文件格式**: 仅支持 PDF 和 DOCX 格式，旧版 DOC 格式不支持
2. **扫描版 PDF**: 仅支持文本型 PDF，扫描版 PDF（图片）无法提取文本
3. **大文件**: 建议大文件在本地测试，网络传输可能需要较长时间
4. **H2数据库**: 使用内存数据库，重启服务后历史记录会丢失

## 许可证

本项目仅供学习和内部使用。

## 联系方式

如有问题，请联系技术支持。
