## Polymarket

本项目实现了一个简化版的预测市场后端，用 Java + Spring Boot 

### 功能特性

- **用户系统**
  - 启动时通过 `DataInitializer` 预置用户：`alice` / `bob`，带初始余额。
- **充值接口（幂等）**
  - `POST /api/users/{id}/deposit`
  - Header: `Idempotency-Key`
  - Body: `{ "amount": 100.00 }`
- **下注接口（幂等）**
  - `POST /api/bets`
  - Header: `Idempotency-Key`
  - Body: `{ "userId": 1, "gameId": "GAME-1", "amount": 50 }`
- **状态机**
  - `PLACED -> SETTLED / CANCELLED`，禁止非法状态流转。
- **结算接口**
  - `POST /api/bets/{id}/settle`，Body: `{ "result": "WIN" | "LOSE" }`
  - 赔率：1:1，赢则返还本金 + 等额盈利。
- **取消接口**
  - `POST /api/bets/{id}/cancel`，仅 `PLACED` 状态可以取消并退款。
- **账本模型（追加式）**
  - `Ledger` 表只追加记录（充值 / 扣款 / 赢利 / 退款），`User.balance` 只在创建账本时在事务中冗余更新。
- **对账接口**
  - `GET /api/admin/reconcile?userId=...`
  - 返回用户余额、按账本汇总的余额、各状态订单统计、以及潜在异常列表。
- **幂等性**
  - 统一使用 `Idempotency-Key` 表记录成功请求；
  - 重复调用相同 Key 且参数一致时不会重复执行，只返回结果；参数不一致返回 `409 Conflict`。
- **自动化测试**
  - 使用 JUnit + Spring Boot Test，包含至少 6 个核心用例（充值、余额不足、下注、结算、取消、对账等）。

### 运行方式

1. 克隆或下载本仓库代码到本地。
2. 确保已安装 JDK 16+ 和 Maven。
3. 在项目根目录执行下面命令：

```bash
mvn clean test        # 运行全部自动化测试
mvn spring-boot:run   # 启动本地服务
```

服务运行在 `http://localhost:8080`，数据库使用内存 H2，可通过 `/h2-console` 访问。

### API 说明（后端核心接口）

- **充值接口**
  - **URL**: `POST /api/users/{userId}/deposit`
  - **Headers**: `Idempotency-Key: <字符串>`
  - **Request Body**:
    ```json
    {
      "amount": 100.00
    }
    ```
  - **说明**: 幂等接口，同一个 `Idempotency-Key` + 相同参数只会成功充值一次。

- **下注接口**
  - **URL**: `POST /api/bets`
  - **Headers**: `Idempotency-Key: <字符串>`
  - **Request Body**:
    ```json
    {
      "userId": 1,
      "gameId": "GAME-1",
      "amount": 50.00
    }
    ```
  - **说明**: 幂等接口，同一个 `Idempotency-Key` + 相同参数只会创建一笔下注并扣款一次。

- **结算接口**
  - **URL**: `POST /api/bets/{betId}/settle`
  - **Request Body**:
    ```json
    {
      "result": "WIN"  
    }
    ```
  - **说明**: 仅 `PLACED` 状态的订单可结算，WIN 时返还本金并增加等额盈利。

- **取消接口**
  - **URL**: `POST /api/bets/{betId}/cancel`
  - **说明**: 仅 `PLACED` 状态的订单可取消，并原路退回下注金额。

- **对账接口**
  - **URL**: `GET /api/admin/reconcile?userId={userId}`
  - **说明**: 返回用户当前余额、账本汇总余额、各状态订单统计及异常列表（缺失账本、重复结算等）。

### SQLite 说明

当前项目默认使用 H2 数据库（方便测试和开发），如需符合题目“推荐 SQLite”的要求，可：

- 在 `pom.xml` 中添加 `org.xerial:sqlite-jdbc` 依赖；
- 配置 SQLite 的 Hibernate Dialect；
- 将 `spring.datasource.url` 切换为 `jdbc:sqlite:./db.sqlite`。
