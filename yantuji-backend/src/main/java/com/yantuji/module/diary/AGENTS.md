# diary 模块规约
- 职责：学习日记与草稿，按用户业务日归集。
- 所有“今天”必须 `clock.today(userId)`；草稿读写不能绕过 service。
- DTO 校验放 record，事务放 service，SQL 放 mapper。
- 验证：补业务日相关离线测试 + `check.bat`。