# 五层契约参考（add-module）

## 依赖方向

```
controller -> service -> mapper -> entity
     \          \
      dto       dto
```

禁止：controller 直接调 mapper；service 依赖 controller；entity 里写业务逻辑；dto 继承 entity。

## 文件与命名

| 层 | 路径 | 命名 | 允许内容 |
| --- | --- | --- | --- |
| entity | `module/<name>/entity/` | `<Name>Entity.java` | 表字段映射、getter/setter，无业务方法 |
| mapper | `module/<name>/mapper/` | `<Name>Mapper.java` | 接口，SQL 用注解或 LambdaQueryWrapper |
| dto | `module/<name>/dto/` | `<Name>Dtos.java` | `record`，Jakarta Validation 注解 |
| service | `module/<name>/service/` | `<Name>Service.java` | 业务逻辑、`@Transactional`、注入 `BusinessClock` 时传 userId |
| controller | `module/<name>/controller/` | `<Name>Controller.java` | `@RestController`、`@RequestMapping("/api/<name>")`，只绑定与转发 |

## 统一契约

- 成功：`R.ok(data)` / `R.ok()`，`code = 0`。
- 失败：抛 `BizException(code, message)`，由 `GlobalExceptionHandler` 统一转换。
- 校验：dto 上 `@Valid` + 注解，异常统一 `code = 400`。
- 未知异常：交给 `GlobalExceptionHandler`，不要各处 catch 后吞掉。
- 当前日期：`BusinessClock.today(userId)` / `of(moment, userId)` / `cutoverHour(userId)`。

## 离线测试约束

- JUnit 5；`@Test` / `@ParameterizedTest`。
- Mapper 与依赖 Bean 用 `Proxy.newProxyInstance` 伪造，不启 Spring 上下文，不引 Mockito。
- 断言必须覆盖：正常路径、边界值、幂等重复调用、业务日跨切点。
