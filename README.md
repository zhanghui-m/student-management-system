# Student Management System

Spring Boot 3.4.2 / Java 17 学生管理 REST API，支持 CRUD、参数校验、统一异常处理与 CSV 批量导入。

## 构建与测试

要求 JDK 17、Maven 3.6+、MySQL 8（运行环境）；测试使用 H2。

```bash
mvn clean verify
```

产物：target/student-management-system-1.0.0.jar

## 启动

创建 student_db 数据库，设置 DB_HOST、DB_PORT、DB_NAME、DB_USER、DB_PASS 环境变量后执行 mvn spring-boot:run。

## API

基础路径 /api/students：POST /、GET /、GET /{id}、PUT /{id}、DELETE /{id}、GET /email/{email}。

CSV 批量导入：POST /api/students/import，Content-Type: text/plain。CSV 首行固定为 name,age,gender,email。

```csv
name,age,gender,email
Alice Johnson,22,FEMALE,alice@example.com
"Bob, Jr.",20,MALE,bob@example.com
```

```bash
curl -X POST http://localhost:8080/api/students/import -H 'Content-Type: text/plain; charset=utf-8' --data-binary @students.csv
```

服务校验姓名长度、年龄范围、性别枚举、邮箱格式及重复邮箱；校验通过后批量保存。字段内换行暂不支持。

## 文档

参见 API_EXAMPLES.md、SETUP_GUIDE.md、CHANGELOG.md 与 docs/adr/0001-csv-import.md。
