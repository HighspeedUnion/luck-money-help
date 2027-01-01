# MatchstickKill / 火柴杀

> 回合制卡牌对战游戏 · JavaFX 25 · GraalVM Native Image AOT  
> **版本：v27.1**

---

## 📌 项目简介

**火柴杀（Matchstick Kill）** 是一款回合制卡牌对战游戏。本仓库为 **Java + JavaFX** 重制版，支持单机人机对战、双人同机热座，以及局域网联机对战。项目采用单文件核心架构，并针对 **GraalVM Native Image（Liberica NIK）AOT 编译** 做了完整适配，可生成独立原生可执行文件。

---

## 🔗 相关链接

| 版本 | 仓库地址 |
|------|----------|
| Python 版 | https://github.com/946073/Card |
| Java 版（本仓库） | https://github.com/HighspeedUnion/luck-money-help |

---

## 🎮 核心特性

### 游戏模式
- 🤖 **人机对战**：启发式 AI 自动出牌、使用技能、判断攻防优先级
- 👥 **双人同机**：热座模式，自动切换当前玩家视角
- 🌐 **局域网联机**：主机创建房间，客户端输入 IP 加入，端口默认 `52330`
  - 主机为权威服务端，统一结算随机事件
  - 状态快照同步，客户端实时看到对手血量、装备、护盾与手牌数量

### 视觉与交互
- 🎨 **卡牌纹理**：每张卡牌按类型拥有独立渐变色、图标、圆角与阴影
- ✨ **悬浮动效**：卡牌悬停上浮、高亮边框、光晕扩散
- 🎬 **出牌动画**：点击卡牌后缩放 + 淡出
- 💯 **伤害飘字**：受击时红色数字飘起，暴击金色描边
- ❤️ **血条脉冲**：受伤时血条短暂红光闪烁
- 📜 **战斗日志**：深色终端风格滚动日志，同步输出至系统控制台

### 角色系统（12 位）
- **拾荒者**：高坦度装备拉扯坦克，装备上限 3 件
- **毒猎**：持续磨血 + 资源压制
- **罗伊**：法伤抗压坦克
- **吕山**：手牌爆发 + 单控收割
- **钟离**：高频小技能输出
- **利刃**：纯粹后期成长输出
- **枪手**：冷却压制 + 强控
- **帝郡**：持续减益 + 伤害转移
- **冷锋**：防御兜底 + 高额法伤
- **秦默**：手牌博弈 + 有限复活
- **玖恒**：装备拓展 + 强控
- **多斯**：全队持续续航核心，每回合被动回血

### 卡牌与装备
- 卡牌类型：攻击、物理、法术、治疗、护盾、狂暴、麻醉、沉思、拆除、抢夺、决斗、装备等
- 新增卡牌：重击、毒瓶、火把、冰封、陷阱、大治疗、侦察、吸血、净化、猛攻、命运骰子、强化、沉默、战鼓
- 装备系统：武器 / 防具 / 辅助三类栏位，含通用装备与角色专属装备
- 装备效果：属性加成、闪避、护盾、追伤、冷却缩减、装备栏扩展等

### 其他机制
- 中毒 / 灼烧持续伤害
- 沉默 / 麻醉 / 冰封控制
- 护盾层数抵挡伤害
- 濒死复活（多斯 / 秦默）
- 伤害转移（帝郡）
- 时空回溯（枪手）
- 装备拆除 / 抢夺 / 卸下

---

## 🧱 技术栈

| 项目 | 说明 |
|------|------|
| 语言 | Java 25 |
| GUI | JavaFX（Controls / Graphics / Base） |
| 运行时 | Liberica NIK 25 Full（内置 JavaFX） |
| AOT 编译 | GraalVM Native Image（via Liberica NIK） |
| 网络 | 原生 Java Socket，UTF-8 文本协议 |
| 构建 | 手动 `javac` + `native-image`（无需 Maven） |

AOT 友好设计：
- 零反射
- 零 Java 序列化
- 零动态代理
- 零外部资源文件依赖
- 单文件核心类 + 静态内部类
- 网络状态使用纯文本分隔符协议

---

## 📁 目录结构

```text
火柴杀/
├── src/
│   ├── module-info.java
│   └── com/
│       └── matchstickkill/
│           └── MatchstickKillApp.java
├── out/
├── matchstick-kill            # Native Image 生成的可执行文件
├── libawt.so                  # AOT 运行时依赖库
├── libjava.so
├── libjvm.so
├── libfontmanager.so
└── ...
```

> ⚠️ **注意**：`matchstick-kill` 与同目录下的 `.so` 动态库必须放在一起运行，不能单独复制可执行文件到别处。

---

## 🛠️ 环境要求

- Linux x86_64（本说明以 Ubuntu / Debian 为例）
- **Liberica NIK 25 Full** 或 GraalVM + JavaFX 25
- `gcc` 与系统开发库：

```bash
sudo apt update
sudo apt install -y \
  libgtk-3-dev \
  libpango1.0-dev \
  libcairo2-dev \
  libatk1.0-dev \
  libgdk-pixbuf-2.0-dev \
  libglib2.0-dev \
  libfontconfig1-dev \
  libfreetype6-dev \
  libharfbuzz-dev \
  libx11-dev \
  libxtst-dev \
  libgl1-mesa-dev
```

---

## ⚙️ 编译与运行

### 1. 编译 Java 字节码

```bash
javac --add-modules javafx.controls,javafx.graphics,javafx.base \
      -d out \
      src/module-info.java \
      src/com/matchstickkill/MatchstickKillApp.java
```

### 2. Native Image AOT 编译

```bash
native-image \
  --module-path out \
  --module matchstickkill/com.matchstickkill.MatchstickKillApp \
  -o matchstick-kill \
  --enable-url-protocols=http,https \
  --no-fallback \
  -H:+ReportExceptionStackTraces
```

编译成功后，当前目录生成 `matchstick-kill` 可执行文件及若干运行时 `.so` 库。

### 3. 运行

```bash
chmod +x matchstick-kill
./matchstick-kill
```

如果 JavaFX 图形后端异常，可尝试软件渲染：

```bash
./matchstick-kill -Dprism.order=sw
```

---

## 🌐 局域网联机说明

1. **主机**：启动游戏 → 点击「🌐 创建房间」→ 弹窗显示主机局域网 IP 与端口 `52330`
2. **客户端**：在另一台同局域网电脑启动游戏 → 点击「📡 加入房间」→ 输入主机 IP
3. 双方选择角色后自动进入对战
4. 若无法连接，检查防火墙：

```bash
sudo ufw allow 52330/tcp
```

---

## ℹ️ 关于界面

主菜单底部显示版本号与版权信息，点击标题或「关于」入口可查看：

- 版本：**v27.1**
- 版权：
  - © 946073 2026-2027
  - © HighspeedUnion 2022-2027
- GitHub：
  - Python 版：https://github.com/946073/Card
  - Java 版：https://github.com/HighspeedUnion/luck-money-help

> 在 Native Image 环境下，如果系统无法自动打开浏览器，关于对话框会提供可复制的链接文本框作为降级方案。

---

## ❓ 常见问题

### 1. `x86-64-v3` 警告
```text
Warning: The host machine does not support all features of 'x86-64-v3'. Falling back to '-march=compatibility'
```
这是 GraalVM 自动降级到兼容模式，不影响运行，可忽略。

### 2. 链接阶段 `找不到 -lX11 / -lgtk-3 / -lGL`
缺少系统开发库，执行上文「环境要求」中的 `apt install` 命令后重新编译。

### 3. 运行时报 `.so` 找不到
请确认 `matchstick-kill` 与生成的 `lib*.so` 位于同一目录，并从该目录运行。

### 4. 中文 / Emoji 显示异常
确保系统安装中文字体与 Emoji 字体，例如：

```bash
sudo apt install -y fonts-noto-cjk fonts-noto-color-emoji
```

---

## 📜 版权与许可

```text
© 946073 2026-2027
© HighspeedUnion 2022-2027
```

- 版本：`v27.1`
- Python 版：https://github.com/946073/Card
- Java 版：https://github.com/HighspeedUnion/luck-money-help

---

## 🎯 后续计划

- [ ] 更多角色与专属技能
- [ ] 卡组构筑与保存
- [ ] 联机断线重连
- [ ] 动画速度设置
- [ ] 跨平台打包（Windows / macOS）
