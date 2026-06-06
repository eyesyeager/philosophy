# Flyway 数据库迁移目录

> 由 @后端 在建设阶段创建 `V1__init_schema.sql`，内容 = `docs/architecture.md` §5.3 全部建表 DDL + §5.4 sys_config 初始化数据。

## 命名规范
- `V1__init_schema.sql`：建表 + 索引 + 全文索引（ngram）
- `V2__seed_sys_config.sql`：sys_config 初始化（PRD §七，见 architecture.md §5.4）
- `V3__seed_content.sql`：12 哲学家 + 24 议题 + 流派内容（由内容侧/后端导入）

## 注意
- 当前 `philosophy` 库为空（架构师已用 mysql MCP 核对：table_count=0）。
- `spring.jpa.hibernate.ddl-auto=none`，建表完全交给 Flyway，禁止 JPA 自动 DDL。
- 本骨架阶段此目录无 SQL 文件，Flyway 将跳过迁移，不影响应用启动（健康检查可用）。
