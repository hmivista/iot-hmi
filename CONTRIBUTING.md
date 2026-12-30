# 参与贡献

感谢你愿意参与 `iot-hmi`。提 Issue、补文档、修 Bug、加功能都欢迎。

## 提 Issue 之前

1. 先在 Issue 列表和 [常见问题](README.md#常见问题) 里搜一遍，避免重复
2. 确认问题能在最新 `main` 分支复现
3. 附上环境信息：操作系统、JDK、MySQL / Redis 版本、浏览器版本、报错日志（脱敏后再贴）

Issue 模板会引导你填写上述内容；功能建议请说明使用场景，而不是只给一句"希望支持 X"。

## 提交代码

```bash
# 1. Fork 并克隆你的仓库
git clone git@github.com:<your-name>/iot-hmi.git
cd iot-hmi

# 2. 新建分支，命名建议：feat/xxx、fix/xxx、docs/xxx
git checkout -b fix/device-status-subscribe

# 3. 本地验证
mvn -DskipTests clean package           # 后端编译
cd iot-ui && npm install && npm run build:prod   # 前端构建
```

提交前请确认：

- [ ] 后端能编译通过，前端能构建通过
- [ ] 新增/修改的逻辑有必要的注释，公共工具放在 `iot-common` 复用，不复制粘贴
- [ ] 涉及数据库结构变更时，按 `db/migration/master` 现有命名规则新增脚本，不修改已发布的历史脚本
- [ ] 未提交任何真实凭据（数据库密码、密钥、Token、证书）

## 提交信息

采用 `类型: 简述` 的格式，类型取以下之一：

| 类型 | 含义 |
| --- | --- |
| `feat` | 新功能 |
| `fix` | 修复缺陷 |
| `docs` | 文档 |
| `refactor` | 重构（不改行为） |
| `perf` | 性能优化 |
| `chore` | 构建、依赖、脚本 |

示例：`fix: 设备离线告警未按租户隔离`

## Pull Request

- 一个 PR 只做一件事，描述里写清背景、改动点、验证方式
- 关联对应 Issue（`Closes #12`）
- 有界面改动请附截图；有接口改动请附请求/响应示例

## 关于商业模块

Web SCADA 组态与可视化大屏**不在本仓库**，仓库内置两道守卫：

- `.githooks/pre-commit`：本地提交时拦截相关路径与敏感文件
- `.github/workflows/guard.yml`：CI 再校验一次

请不要在 PR 中引入这两块的代码，也不要通过 Issue 索取商业模块源码。

## 行为准则

技术讨论对事不对人。人身攻击、广告、与项目无关的推广内容会被直接关闭。
