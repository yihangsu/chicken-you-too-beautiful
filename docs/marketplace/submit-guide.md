# JetBrains Marketplace 上架逐步填写指南

按顺序操作，每一步直接复制对应内容即可。

---

## 第 1 步：注册 Vendor（发布者）

1. 打开：https://plugins.jetbrains.com/vendor/edit
2. 用 JetBrains Account 登录（没有就免费注册）
3. 填写 Vendor 信息：

| 字段 | 填写内容 |
|------|----------|
| Vendor name | `hang` |
| Email | `1143543316@qq.com` |
| Website（可选） | `https://github.com/yihangsu/chicken-you-too-beautiful` |

4. 保存

---

## 第 2 步：上传插件 ZIP

1. 打开：https://plugins.jetbrains.com/author/me
2. 点击 **Upload Plugin**
3. 选择你打包好的 ZIP（一般在 `build/distributions/chicken-you-too-beautiful-0.1.0.zip`）
4. 等待上传和解析完成

---

## 第 3 步：基本信息

| 字段 | 填写内容 |
|------|----------|
| Plugin name | `Chicken You Too Beautiful` |
| Plugin ID | `com.jntm.chickenyoutoobeautiful`（上传后自动识别，不要改） |
| Version | `0.1.0`（上传后自动识别） |
| Pricing | **Free**（免费） |

---

## 第 4 步：Short Description（短描述，英文，约 140 字符内）

直接复制：

```
A playful IntelliJ IDEA companion with build/run celebration popups, a themed background, a progress mascot, and a basketball mini-game.
```

---

## 第 5 步：Full Description（完整描述，英文，支持 HTML）

直接复制：

```html
<p>Chicken You Too Beautiful adds a lighthearted practice companion to IntelliJ IDEA.</p>

<p>It tracks your current IDE session, reacts to build and run results, shows small success/failure popup images, and gives you a basketball mini-game in the right-side tool window. Successful builds and runs can trigger an automatic shot, while the tool window keeps simple counters for build/run success and failure.</p>

<p>The plugin also includes a themed IDE background with dark and light theme support, a progress-bar mascot animation, and compact settings directly inside the basketball tool window.</p>

<p><b>Features:</b></p>
<ul>
  <li>Build and run success/failure celebration popups</li>
  <li>Basketball mini-game with scoring, arc preview, and auto-shoot</li>
  <li>Session practice timer and build/run counters</li>
  <li>IDE background image with opacity control</li>
  <li>Dark and light theme background support</li>
  <li>Progress-bar mascot animation</li>
  <li>Compact settings in the right-side tool window</li>
</ul>

<p><b>Privacy:</b> This plugin works entirely offline. It does not collect, transmit, or share user data.</p>
```

---

## 第 6 步：Change Notes（更新说明，0.1.0 首次发布）

直接复制：

```html
<ul>
  <li>Added build/run celebration popups.</li>
  <li>Added dark and light IDE background support.</li>
  <li>Added basketball tool window with scoring and compact settings.</li>
  <li>Added progress-bar mascot animation.</li>
</ul>
```

---

## 第 7 步：Compatibility（兼容性）

| 字段 | 填写内容 |
|------|----------|
| IDE | **IntelliJ IDEA** |
| Since build | `243`（即 2024.3，上传 ZIP 后可能已自动填好） |
| Until build | 留空（表示支持后续所有版本） |

---

## 第 8 步：Tags（标签）

直接复制（逗号分隔或逐个选）：

```
fun, productivity, build, progress, game, theme
```

---

## 第 9 步：Support（支持联系方式）

| 字段 | 填写内容 |
|------|----------|
| Email | `1143543316@qq.com` |
| Issue tracker / URL | `https://github.com/yihangsu/chicken-you-too-beautiful/issues` |

---

## 第 10 步：Privacy Policy（隐私政策）

Marketplace 表单里如果有 Privacy Policy 文本框，直接复制：

```
Effective date: 2026-06-07

Chicken You Too Beautiful does not collect, transmit, sell, or share personal data.

The plugin stores only local IDE settings needed for its features, such as whether text notifications are enabled and the selected background opacity. These settings are stored by IntelliJ IDEA on the user's local machine.

The plugin does not send analytics, telemetry, source code, project files, logs, or user content to any external server.

The plugin may copy bundled visual assets to the local IntelliJ IDEA configuration directory so that IDEA can display the background image. This happens locally on the user's machine.

For support, contact 1143543316@qq.com or open an issue at https://github.com/yihangsu/chicken-you-too-beautiful/issues
```

如果表单只有 URL 字段，填 GitHub 仓库地址即可：
`https://github.com/yihangsu/chicken-you-too-beautiful`

---

## 第 11 步：Notes for Reviewer（给审核员的说明，如有此字段）

直接复制：

```
This plugin adds local-only visual enhancements to IntelliJ IDEA: a basketball tool window, build/run popup images, IDE background support, and a progress-bar mascot. It does not collect user data and does not use a network service.
```

---

## 第 12 步：上传截图

按你自己截的图上传，建议顺序：

1. 篮球工具窗口
2. 构建成功弹窗
3. 构建失败弹窗
4. 暗色主题背景
5. 亮色主题背景
6. 进度条吉祥物动画

图标使用项目内文件：`src/main/resources/META-INF/pluginIcon.svg`（Marketplace 也支持上传 PNG，项目里有 `docs/marketplace/assets/` 下的预生成图标可选）

---

## 第 13 步：提交审核

1. 检查所有必填项已填写
2. 确认 Pricing 为 **Free**
3. 点击 **Submit for review**
4. 等待审核（免费插件通常 1～3 个工作日）

---

## 不需要填写 / 不需要准备的内容

- 证书、SSL、代码签名：**不需要**
- License Server / product-descriptor：**不需要**（仅付费插件）
- 单独的隐私政策网站：**不需要**（直接粘贴文本即可）

---

## 审核通过后

- 插件页地址格式：`https://plugins.jetbrains.com/plugin/插件数字ID`
- 用户可在 IDEA 内 `Settings → Plugins → Marketplace` 搜索 **Chicken You Too Beautiful** 安装
