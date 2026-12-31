# Cloth-Tools-for-Axiom

[简体中文](#简体中文) · [English](#english)

## 简体中文

Axiom 附属模组，可以模拟布料。用控制线搭出布面，让它随重力和风落在建筑上，再用笔刷画出褶皱，最后生成 Minecraft 方块。

by b站LlLZK校长


| 布料工具 | Axiom | Minecraft（点击下载 JAR） | 源码 |
|---|---|---|---|
| v0.7.8 | 6.2.1 | [26.1](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Axiom6.2.1-MC26.1.jar) · [26.2](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Axiom6.2.1-MC26.2.jar) · [26.3](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Axiom6.2.1-MC26.3.jar) · [26.4](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Axiom6.2.1-MC26.4.jar) | [ZIP](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Source.zip) |
| v0.7.8 | 6.2.0 | [26.1](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Axiom6.2.0-MC26.1.jar) · [26.2](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Axiom6.2.0-MC26.2.jar) · [26.3](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Axiom6.2.0-MC26.3.jar) | [ZIP](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Source.zip) |
| v0.7.7 | 6.1.5 | [26.1](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.7-Axiom6.1.5-MC26.1.jar) · [26.2](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.7-Axiom6.1.5-MC26.2.jar) · [26.3](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.7-Axiom6.1.5-MC26.3.jar) | [ZIP](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.7-Source.zip) |

## 安装

使用 Java 25、Fabric Loader 0.20.1 或更新版本、Fabric API 和上表中的 Axiom。以 MC 26.4 为例，安装 Axiom 6.2.1 后选择 `Cloth-Tools-for-Axiom-0.7.8-Axiom6.2.1-MC26.4.jar`。

1. 关闭游戏，在 Fabric 实例中安装 Fabric API 和 Axiom。本附属模组不包含这两个依赖。
2. 选择文件名中 Axiom 和 MC 版本与游戏完全一致的 JAR，放入该实例的 `mods` 文件夹。如果装过旧版，请移走旧版 Cloth Tools，只保留一个版本。
3. 启动游戏，进入 Axiom 编辑模式，在工具栏选择 **多点建面（布料模拟）**。

26.1 和 26.2 中，羊毛和混凝土保留整块。需要平滑效果时可选圆石等有对应半砖和楼梯的材料。

## 快速上手：用四个点做一块桌布

1. 在桌面上方按 **E** 依次放置左后、右后两个点，组成第一条线。也可以右键点方块表面。
2. 点击 **添加线**，再依次放置左前、右前两个点。两条线都从左向右画，避免布面扭转。
3. 左键选中白点，用三轴手柄调整高度。让布面略大于桌面，四周留出下垂的部分。
4. 开启 **方块碰撞**，保持外边界未固定。点击 **开始布料模拟**，等布边垂下后暂停。想直接放置平面可以跳过模拟。
5. 可选 **布料雕刻**，沿布边拖出褶皱，点击 **完成雕刻**。
6. 在 Axiom 选择材质，例如白色羊毛，检查蓝色轮廓后点击 **确认生成方块**。想再调整，按一次 **Ctrl+Z** 撤销放置并恢复编辑。

## 常用操作

| 操作 | 建面时 | 雕刻时 |
| --- | --- | --- |
| 左键拖动 | 移动控制点 | 绘制一笔 |
| 右键 / E | 贴面加点 / 空中加点 | 暂停加点 |
| Ctrl+Z | 撤回当前线末点 | 撤销上一笔 |
| Enter | 确认生成 | 完成雕刻，进入方块预览 |

## 多线建面（默认）

1. 在“建面模式”下拉列表选择平面、Catmull-Rom 卡特莫尔曲面或 Bézier 贝塞尔曲面。
2. 右键贴方块表面加点，或将鼠标移到世界视口按 E 空中加点。第一条线至少需要两个点。
3. 点击“添加线”，沿相同方向添加下一条线。至少两条线各有两个点时生成曲面。
4. 可以继续添加线、通过“当前编辑线”选择任意一条旧线，再按 E 或右键追加该线的控制点，也可以直接左键点世界中的旧控制点切换到所属线。
5. 按住左键拖动 Axiom 原生箭头、平面或中心移动点；曲线及曲面随控制点更新。当前线有青色引导线，其他线红色。
6. Delete 删除选中点，撤销操作移除当前线最后一个点；“删除当前线”删除整条线。未完成的新线不会清除已有曲面。切换三种线建面模式不会丢失线或点。
7. 保留轮廓建面模式（沿闭合外轮廓选点），切换到轮廓模式会将现有控制线合并为一个边界。

### 曲面模式

- **平面** 分段线性连接。
- **Catmull-Rom** 沿线和线间曲面插值，经过控制点，适合柔和连续的形状。
- **Bézier** 沿线及线间使用 de Casteljau 张量曲面，内侧控制点只影响曲率，不一定落在曲面上。支持不同长度和点数的线。

最多 16 条控制线，64 个控制点。控制点之间没有固定最大间距，最小间距 0.5 格，须处于有效世界坐标范围。

## 空中加点

使用 Axiom 的“挤出选点”动作（默认 E，改键后使用对应按键）。鼠标对准空中，每按一次向当前线末尾添加一个控制点并选中，无需垫方块。原生三轴手柄可继续调整位置。Ctrl+Z 撤回当前线末点。

首点默认取镜头前方深度 8 格。后续点在穿过选中点、平行于屏幕的平面上生成。未选点时参考线末点，新线为空时沿用前一条线的末点深度。参考点在镜头后方或过近时回到默认深度。模拟、雕刻、固定点编辑和拖动中不加点。

## 布料模拟

- 先建面，再点击“开始布料模拟”。直接将当前曲面作为初始物理网格。
- 默认**整张布料自由落下**，建面控制点不固定布料。只有手动勾选外边界固定或编辑固定点时才固定。
- X、Y、Z 三轴风力可独立调整并叠加，范围均为 -15 到 15，默认 0。正 X 向东、正 Y 向上、正 Z 向南。默认重力下将 Y 调到 9.8 可抵消重力加速度，调到 12 可向上吹。
- 开启“方块碰撞”时，半砖、楼梯、墙、栅栏、玻璃板等已有方块按整格阻挡布料，纯水和岩浆不阻挡。模拟预览会尝试把切入障碍的布面移到外侧空气格（最多查找 8 格，未加载区域不放置），放置时保留原建筑。平滑放置仍可生成半砖、楼梯和墙。
- 模拟中可调重力、风力、拉伸和弯曲刚度，支持方块碰撞、暂停、恢复初始曲面。可右键抓取布面或切换固定点。
- Enter 或“确认生成方块”提交当前预览；仅写入已加载的空方块位置，不覆盖已有建筑。按一次 Ctrl+Z 撤销放置，恢复蓝色预览、控制线和选中的控制点，可继续拖动后再次确认。
- 已模拟的布料撤回时暂停在提交形状，保留固定点。点击“继续布料模拟”可接着模拟，点击“恢复初始曲面”回到控制线编辑。仅在同一世界、没有新草稿时恢复。
- 物理网格和光栅化采用有限计算预算（150000 个预览方块，1800000 次检查）；超大布面会保留控制点并提示分段生成，不会静默提交不完整布面。

## 布料雕刻

1. 建出曲面，或等布料模拟到合适形状后点击“布料雕刻”。工具暂停模拟、隐藏手柄，显示带明暗的连续布面。
2. 选“褶皱”后按住左键沿布面画线。建议先试半径 5 格、宽度 3 格、高度 2 格、强度 0.6。Ctrl 反向，Shift 临时平滑。按住 F 左右移动调半径，Shift+F 调强度，也可直接使用滑杆。
3. “聚拢”将附近顶点拉向笔迹，“拖拽”沿视平面拉动局部布面，“平滑”将顶点向邻点平均位置移动。可关闭边界保护，手动固定点始终保留。自动细分最多 16000 个顶点，达到预算会提示。
4. 一次按下到松开记一笔，最多保留 20 步。使用 Axiom 撤销/重做（Ctrl+Z / Ctrl+Y）或面板按钮。“清除褶皱”可以撤销。“放弃雕刻，返回原布面”会丢弃本次雕刻及笔画历史，返回原建面或暂停的模拟。
5. 勾选“查看方块轮廓”检查占用格。点击“完成雕刻”或按 Enter 进入方块预览，调整半砖、楼梯和墙，再点击“确认生成方块”或再次按 Enter。放置后 Ctrl+Z 恢复雕刻结果，可点“继续雕刻”，此前逐笔历史不随世界撤销保存。

雕刻使用独立网格，不继续对笔画做物理求解。褶皱过细可能在方块化时消失，建议适当增大高度或宽度。紧贴的多层布料可能同时受到笔刷影响。

## 平滑放置

建面后可单独切换“半砖”“楼梯”“墙”，默认全开。先在 Axiom 选完整方块，例如圆石。平缓区域可生成上、下半砖，斜面按坡向选择正放或倒放楼梯，近竖直区域按相邻格生成连接墙。布面重叠或形状不合适时保留原方块。

只使用同材质变体。16 色羊毛和混凝土支持同色半砖、楼梯，没有对应墙时保留原方块。三个选项全关可恢复旧版方块化。蓝色轮廓显示占用格，确认生成后可查看具体形状。静态曲面和模拟后的布料都支持。

## 构建与验证

使用 Python 3.10+、JDK 25 和对应游戏版本的 Axiom 6.2.0 或 6.2.1。将下面两处 26.2 一起替换为目标版本，省略 --mc 默认构建 26.3。

```
python build.py --mc 26.2 --axiom "C:\path\to\Axiom-6.2.1-for-MC26.2.jar"
```

构建脚本在 dist/ 中生成单版本 JAR。测试覆盖原生 GizmoList 的创建、选中和位置同步、原生 ImGui 字形、鼠标行为、线编辑、三种曲面、自由落体、方块化及 1024 格以上范围。尚未在完整游戏客户端验证新模式的最终界面和操作。

工具交互参考 [MoreScript](https://github.com/TangciSC/MoreScript)，使用 Axiom 原生工具和 GizmoList。布料图标为原创字形。

---

## English

[简体中文](#简体中文) · [Installation](#installation) · [Quick start](#quick-start) · [Controls](#controls) · [Build from source](#build-from-source)

**Cloth Tools for Axiom** is a client-side Fabric add-on for Minecraft. Draw a surface, let it drape over a build, sculpt folds by hand, and turn the result into blocks. You can skip simulation or sculpting if you already like the shape.

Created by LlLZK校长 on Bilibili. The in-game interface is in Chinese. This guide includes the Chinese labels so you can find each control.


| Cloth Tools | Axiom | Minecraft (download JAR) | Source |
|---|---|---|---|
| v0.7.8 | 6.2.1 | [26.1](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Axiom6.2.1-MC26.1.jar) · [26.2](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Axiom6.2.1-MC26.2.jar) · [26.3](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Axiom6.2.1-MC26.3.jar) · [26.4](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Axiom6.2.1-MC26.4.jar) | [ZIP](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Source.zip) |
| v0.7.8 | 6.2.0 | [26.1](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Axiom6.2.0-MC26.1.jar) · [26.2](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Axiom6.2.0-MC26.2.jar) · [26.3](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Axiom6.2.0-MC26.3.jar) | [ZIP](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.8-Source.zip) |
| v0.7.7 | 6.1.5 | [26.1](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.7-Axiom6.1.5-MC26.1.jar) · [26.2](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.7-Axiom6.1.5-MC26.2.jar) · [26.3](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.7-Axiom6.1.5-MC26.3.jar) | [ZIP](https://github.com/LlLZKyang/Cloth-Tools-for-Axiom/raw/main/downloads/Cloth-Tools-for-Axiom-0.7.7-Source.zip) |

### Installation

Use Java 25, Fabric Loader 0.20.1 or newer, Fabric API and the matching Axiom build from the table.

1. Close Minecraft. Install Fabric API and Axiom separately in your Fabric instance.
2. Put only the JAR matching your exact Axiom and Minecraft versions in that instance’s `mods` folder. Remove any older copies of Cloth Tools.
3. Start Minecraft, enter Axiom’s editor, and select **多点建面（布料模拟）** in the toolbar.

On 26.1 and 26.2, wool and concrete stay full blocks. For smoothing, choose a material with slab and stair variants, such as cobblestone.

### Quick start

Try making a tablecloth with four points.

1. Above the table, press **E** at the back-left corner, then at the back-right corner. These two points form the first line.
2. Click **添加线** (Add Line). Place the front-left point, then the front-right point. Draw both lines from left to right to avoid twisting the surface.
3. Left-click a white point and drag its axis handles. Make the cloth a little wider than the table so the edges can hang down.
4. Enable **方块碰撞** (Block Collision) and leave **固定外边界** (Pin Boundary) off. Click **开始布料模拟** (Start Simulation), then pause when the cloth settles.
5. Optionally, click **布料雕刻** (Sculpt Cloth), draw folds along the edges, and click **完成雕刻** (Finish Sculpting).
6. Select a material in Axiom, such as white wool. Check the blue outline and click **确认生成方块** (Place Blocks). Press **Ctrl+Z** once after placement to return to editing.

### Controls

| Input | Surface editing | Sculpting |
| --- | --- | --- |
| Left-click and drag | Move a control point | Paint a stroke |
| Right-click | Add a point on a block face | Point placement disabled |
| E | Add a point in midair | Point placement disabled |
| Delete | Remove the selected point | Point deletion disabled |
| Ctrl+Z | Remove the active line’s last point | Undo a stroke |
| Enter | Place blocks | Finish sculpting and preview blocks |

### Drawing surfaces

In **建面模式** (Surface Mode), choose a curve type. The surface appears once at least two lines have two or more points each. You can add up to **16 lines and 64 points total**. Keep points at least half a block apart. There is no fixed maximum spacing within valid world coordinates.

| Mode | How the surface follows your points |
| --- | --- |
| 平面 (Flat) | Connects points with straight segments. |
| Catmull-Rom | Passes through the control points and curves smoothly between lines. |
| Bézier | Uses interior points to shape the curve without necessarily passing through them. Lines can have different lengths and point counts. |

Switching among these three modes preserves the points. **轮廓建面** (Closed Outline) combines the lines into one boundary.

Select a line in **当前编辑线** (Active Line) or click one of its white points. The active guide is cyan and the others are red. Append points with right-click or **E**. Drag an arrow, plane handle, or center handle to reposition a point. **删除当前线** removes the active line. An unfinished new line leaves the existing surface visible.

### Placing points in midair

Use Axiom’s **Extrude Point** binding, **E** by default. The first point starts at a depth of eight blocks. Later points lie on a plane parallel to the screen through the selected point. With no selection, the tool uses the last point on the line. An empty new line inherits the previous line’s depth. If the reference point is too close or behind the camera, the tool returns to the default depth.

Point placement pauses during simulation, sculpting, pin editing, and dragging.

### Cloth simulation

The whole sheet falls freely by default. To hang a curtain, use **编辑固定点** (Edit Pins) and right-click along the top edge to pin individual vertices before starting. **固定外边界** locks the entire outer edge instead.

- Adjust gravity, stretch stiffness, and bending stiffness during simulation. Right-click and hold to grab the cloth when pin editing is off.
- Combine X, Y, and Z wind values from −15 to 15. Positive X blows east, positive Y upward, and positive Z south. All three start at zero. With default gravity, Y = 9.8 cancels gravitational acceleration and Y = 12 pushes upward.
- Block collision treats existing slabs, stairs, walls, fences, and panes as full cubes. Water and lava alone do not block cloth. The preview can search up to eight blocks outward for free space where cloth intersects terrain.
- Pause to inspect the result. **恢复初始曲面** returns to the original control surface.

### Sculpting folds

Open **布料雕刻** on a static or simulated surface. Simulation pauses and a shaded mesh replaces the handles. Try a radius of 5 blocks, strength of 0.6, height of 2 blocks, and width of 3 blocks.

| Brush | Effect |
| --- | --- |
| 褶皱 (Fold) | Raises a ridge with a trough on each side. |
| 聚拢 (Pinch) | Pulls nearby vertices toward the stroke. |
| 拖拽 (Grab) | Moves a patch parallel to the screen. |
| 平滑 (Smooth) | Softens sharp changes by averaging nearby vertices. |

Hold **Ctrl** to invert the stroke or **Shift** to smooth temporarily. Hold **F** and move horizontally to change radius, or **Shift+F** to change strength. The panel also has sliders. Boundary protection is optional. Manually pinned vertices stay fixed. Local subdivision stops at 16,000 vertices.

Each drag counts as one stroke. Use **Ctrl+Z / Ctrl+Y** or the panel buttons for up to 20 undo steps and redo. **清除褶皱** (Clear Folds) can be undone. **放弃雕刻，返回原布面** discards the sculpt and its stroke history.

Sculpting uses a separate mesh. Physics does not run on the sculpted folds. A brush can affect several closely spaced layers. If a fold disappears when converted to blocks, increase its height or width.

### Placing blocks and undoing placement

**查看方块轮廓** shows the occupied cells. After sculpting, press **Enter** once to finish and again to place. The blue outline shows cell positions. The exact shapes appear after placement.

Select a full block in Axiom. **半砖** (Slabs), **楼梯** (Stairs), and **墙** (Walls) are enabled independently by default. Gentle slopes can use top or bottom slabs, steeper slopes can use oriented stairs, and near-vertical areas can use connected walls. The tool keeps the original block when a matching variant is unavailable. All 16 wool and concrete colors support matching slabs and stairs. Turn all three options off for full-block output.

Placement only fills air in loaded chunks. In the same world, before starting another draft, **Ctrl+Z** removes the placed blocks and restores the editable preview. Simulated cloth returns paused with its pins intact. Use **继续布料模拟** to resume or **继续雕刻** to edit a restored sculpt. Individual stroke history does not survive placement.

The preview has a budget of 150,000 cells and 1,800,000 intersection checks. If you reach the limit, keep the control points and work in smaller sections.

### Build from source

Use Python 3.10+, JDK 25, and your own copy of Axiom 6.2.0 or 6.2.1 for the target game version. Change both occurrences of 26.2 together. Omitting --mc selects 26.3.

```sh
python build.py --mc 26.2 --jdk "/path/to/jdk-25" --axiom "/path/to/Axiom-6.2.1-for-MC26.2.jar"
```

The script downloads dependencies, compiles the add-on, runs headless tests, and writes the JAR to `dist/`. Tests cover Axiom’s native GizmoList, ImGui glyphs, input handling, surface modes, simulation, sculpting, and block conversion. In-game rendering and interaction still need client testing.

The tool uses Axiom’s native tools and GizmoList, with interaction design informed by [MoreScript](https://github.com/TangciSC/MoreScript). The cloth icon is original.

[Back to top](#cloth-tools-for-axiom)
