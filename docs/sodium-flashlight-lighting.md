# Sodium 手电筒顶点光照

手电筒光现在单独接入 Sodium / Embeddium 的光照管线。普通环境光、天空光和 AO 继续由原管线计算；手电筒在管线完成后按实际顶点坐标采样光锥，再与环境光合并。

旧路径先把动态光写入方块采样，Sodium 又将其压缩成整数亮度、进行四点平均和暗样本补亮。窄光束近端只有少数采样格被照亮时，这会产生亮尖、色边；靠邻格支撑压暗会同时降低光束亮度。新路径让手持手电筒跳过这段整数采样，不再对它使用边缘压暗或暗侧补一级亮度。

## 处理顺序

1. `PlayerFlashlightLineLightBehavior` 通过 `usesVertexLighting()` 选择连续采样。引擎沿用已捕获的光源快照、空间索引和区块重建通知。
2. `SodiumLightDataAccessMixin` 包装 `LightDataAccess.compute` 中的光照采样。该线程的方块采样暂时排除这些手电筒光源；原始查询和过滤查询使用独立缓存。`finally` 恢复采样范围，且范围不会传播到其他网格线程。
3. `SodiumLightPipelineMixin` 在 `SmoothLightPipeline.calculate` 和 `FlatLightPipeline.calculate` 返回处采样每个顶点。相邻共面的面片使用同一世界坐标，保留小数光照，不把零亮度邻格替换为亮格。
4. 只提高顶点的方块光照分量；保留天空光、AO、模型自带亮度以及更亮的原有光照。光色只应用于新增的光照能量，保留原有环境光及其颜色。

光源关闭或移除后仍使用原有重建机制恢复网格。未选择顶点光照的光源、缺少解析快照的光源以及非 Sodium 渲染路径继续使用原来的处理。

## 版本适配

| 目标 | 接口与适配 |
| --- | --- |
| Fabric / NeoForge 26.1 | 共用 Sodium 0.8 管线 Mixin，直接更新可修改面片的颜色。 |
| NeoForge 1.21.1 | Sodium 0.6 的方块缓存接口相同；面片颜色、亮度与材质接口不同，因此使用 target 内的管线适配。 |
| Forge 1.20.1 | Embeddium 的 Sodium 0.5 接口，`calculate` 少一个参数，旧版不可修改面片的颜色通过 `QuadLightData` 传到写入顶点步骤。 |
| Fabric 1.20.1 | Sodium 0.5.13，使用旧版管线适配；其 `ModelQuadView` 不提供 Embeddium 的模型亮度读取方法。 |

旧版管线 Mixin 在各 target 的 `prepareCommonSources` 排除清单中登记。1.20.1 的附加 Mixin 与原来的兼容层共用插件，仅在 Sodium / Embeddium 存在时启用。

26.1、1.21.1 与 Fabric 1.20.1 的采样范围使用 MixinExtras `WrapMethod`，编译接口版本为 0.4.1，运行依赖由现有加载器提供。Sodium 0.5.13 的缓存直接读取世界亮度，Fabric Loader 0.16.14 提供 MixinExtras 0.4.1。Forge 1.20.1 的 Embeddium 缓存通过 `LevelRenderer.getLightColor` 取得动态光，因此在该调用处使用原生 Mixin `Redirect` 并通过 `finally` 恢复范围；这避免要求 Embeddium 0.3.31 内置的 MixinExtras 0.3.5 提供尚不存在的 `WrapMethod`。

## 验证记录

2026-11-08：

- `common`、Fabric 26.1、NeoForge 26.1、NeoForge 1.21.1 和 Fabric 1.20.1 的构建及测试通过，各运行 36 项测试，失败数为 0。四个目标的 JAR 集中在 `build/sodium-flashlight/`，已检查 Mixin 注册及测试辅助代码未进入最终包。
- 在独立目录启动 NeoForge 26.1 客户端，使用实际加载并经 Mixin 转换的 Sodium 0.8.9 与 Iris，调用真实光照缓存、平滑管线和非平滑管线。验证手电筒未进入整数缓存、原有 AO / 天空光不变、原有方块光不降低、共享顶点连续、光锥外无颜色、非平滑管线能显示手电筒，以及移除光源后没有残留。
- NeoForge 1.21.1 使用实际加载的 Sodium 0.6.13 与 Iris 通过同样的客户端管线断言，客户端正常退出，`runClient` 成功。随后移除临时探针源码，重新执行正式包 `clean build`，36 项测试通过。
- Fabric 1.20.1 使用实际加载的 Sodium 0.5.13，通过方块渲染器 Mixin 加载检查及同样的客户端管线断言，客户端正常退出，`runClient` 成功。随后移除临时探针源码，正式包 `clean build` 及 36 项测试通过。启动探针临时固定使用 Minecraft 1.20.1 原配的 LWJGL 3.3.1，避免 Loom 自动升级到 3.3.2 后被 Sodium 拒绝；该设置仅在临时 init 脚本中，不进入正式包。
- 1.20.1 适配类分别对照 Embeddium 0.3.31 和 Sodium 0.5.13 的实际依赖进行 Java 17 定向编译，通过。
- Forge 1.20.1 已越过原先的 Forge userdev 下载失败点，但完整构建仍缺少 `net.neoforged:neoform-runtime:1.0.24`；官方 Maven 连接超时，已尝试的镜像返回 404。尚未完成该目标的完整构建和客户端运行检查，定向编译不能替代这两项验证。

自动回归测试位于 `SodiumVertexLightingTest`，覆盖连续光锥、光锥外不借邻格亮度、小数亮度、方块光下限、天空光、彩色环境光叠加、模型自带光照以及线程范围恢复。

客户端管线验证使用固定光源与测试面片；实际场景中的视觉效果仍需对照平地、墙面、台阶、光束近端和移动时的表现。

## Forge 1.20.1 内圈额外渐变

2026-11-12：针对“外缘渐变正常，但全亮内圈又出现一段渐变”的反馈，修正 Forge 1.20.1 第一人称同时启用真实光照与屏幕后处理时的渐变错位。

原先后处理使用固定屏幕半径：在 70° FOV 下，约离轴线 24° 就开始减弱，34° 左右结束；真实手电筒却在约 28.6° 内保持完整角度系数，到 40.1° 才结束。两层效果叠加，会让全亮内圈提前丢失后处理增亮，再进入真正的光束外缘。

现在后处理通过该版本 `GameRenderer.getFov` 的 Mixin invoker 取得有效 FOV，将像素位置还原为视线夹角，使用与真实光照相同的内外半角及余弦衰减区间。第一人称真实光照开启时，后处理中心与实时光束方向对齐；仅启用后处理及第三人称仍使用原来的屏幕滤镜范围。真实光照的中心亮度、距离衰减和外缘角度没有调整。

验证在 Forge 47.3.0、Embeddium 0.3.31、Mixin 0.8.5 的实际客户端执行，开发期 Embeddium 副本已从 SRG 映射到官方名称；临时映射副本不进入发布包。除原有光照管线断言外，直接在 GPU 上编译并绘制最终 shader，读取离屏帧缓冲：45°、70°、100° FOV 下可见内圈保持同一输出值，外缘正常渐暗，光束外与未增亮基准一致。客户端正常退出。

运行验证同时发现 Mixin 0.8.5 无法复制顶点颜色数组字面量初始化中的 `IASTORE`；Forge target 已改为分配数组并在目标构造完成后填充白色，保留相同初始颜色。

此次 Forge 1.20.1 正式包已执行 `clean build`（包含 `reobfJar`），36 项测试通过；`common build` 的 36 项测试也通过。之前缺失的构建工具已补齐，以上 11 月 8 日的构建阻塞记录已解除。正式 JAR 位于 `build/sodium-flashlight/HandheldMoon-forge-1.20.1-1.3.0.jar`，已检查生产 refmap、shader uniform 与 metadata，并确认没有临时测试类。

## Forge 1.20.1 滑块拖动与后处理颜色

手电筒配置页面的滑块点击后不连续移动，是该版本 `AbstractContainerScreen.mouseDragged` 直接处理物品栏拖动、没有继续向已聚焦的滑块派发事件所致。页面现在把已开始的左键滑块拖动持续交给该滑块，松开时结束捕获，鼠标移出滑块边界也能继续调整并正常松开。配置仍在关闭页面时统一提交，不在每次鼠标移动时发包。

此前屏幕后处理只做无色 gamma 增亮，未读取灯具颜色或透镜强度。真实光照已经染蓝的情况下，后处理仍会抬高红绿分量，尤其容易在外围形成偏白增亮。现在 `BeamTint` 从同一 `Config.flashlightColorArgb` 取得颜色和强度，只给后处理新增的亮度染色，保留原有场景与环境光；颜色强度为零时仍为无色增亮。此次修正针对 Forge 1.20.1。

运行验证使用真实 Forge 1.20.1 + Embeddium 客户端：三个真实界面滑块在一次按住后完成 75 次连续拖动，拖出控件范围后仍可调整并正确松开。GPU shader 检查以 RGB `(51,51,51)` 灰底和满强度蓝色透镜测试，在离轴线 0°、26°、32°、36°、38° 分别得到 `(51,51,90)`、`(51,51,90)`、`(51,51,81)`、`(51,51,67)`、`(51,51,61)`；新增亮度仅进入蓝色分量，光束之外保持灰底。零染色强度恢复无色增亮，45°/70°/100° FOV 的平坦内圈检查和原有 Embeddium 光照管线断言继续通过，客户端正常退出。

## Forge 1.20.1 普通 runClient 的外围颜色

2026-11-16：普通 `gradlew runClient` 不会自动加载 `compileOnly` 的 Embeddium。用户最新启动日志也确认没有加载该模组，因此此前 Embeddium 管线和独立 shader 验证没有覆盖用户实际使用的原版方块路径及事件调用链。

原版 `DynamicLightBlockModelLighterMixin` 此前只按方块中心计算整面染色，但 AO 光照使用邻格得到每个顶点的亮度。光束边缘会出现方块中心没有有效蓝光、顶点却已被照亮的情况。现在根据可见面的采样平面和各顶点最终亮度分别计算颜色，将 ARGB 系数转换为原版烘焙顶点的 ABGR 格式，只复制需要染色的 quad，不修改共享模型顶点；保留原始 AO、天空光、biome 颜色、烘焙颜色与顶点光照。

事件入口还曾在非 `AFTER_PARTICLES` 阶段提前返回，导致只处理 `AFTER_LEVEL` 的 `EffectManager` 永远没有执行。现已将后处理事件分发移至该筛选之前，使其在完整世界渲染后执行。

本次在没有 Embeddium 的实际 Forge 客户端运行原版平滑与非平滑模型渲染器，验证 51 个旧中心采样返回无色、实际已被照亮的边缘顶点均保留蓝色，天空光不变。随后从正式 Forge 事件入口处理真实 PostChain 并读回主帧缓冲，得到灰底 `(51,51,51)` 到 `(51,51,90)` 的蓝色增亮。滑块连续拖动、45°/70°/100° FOV 内圈、蓝色外缘与零透镜强度检查仍通过，客户端正常退出。

本机需要测试 Embeddium 时，`targets/forge-1.20.1/runs/client/mods/embeddium-0.3.31+mc1.20.1-dev-named.jar` 是开发环境专用副本，字节码、Mixin 成员与 refmap 已映射到官方开发名称。直接在该 target 执行 `gradlew runClient` 会加载它；文件在 gitignore 的运行目录中，不进入掌中明月发布包，也不能复制到正常发行版实例。普通启动原本不会自动加载 `compileOnly` 的 Embeddium。

同日再次在 Embeddium 0.3.31 环境运行平滑／非平滑光照断言和正式后处理事件入口，全部通过。主帧缓冲同样得到 `(51,51,90)`，蓝色外缘、不同 FOV 内圈与滑块拖动回归检查通过，客户端正常退出。

Forge target 提供 `runVanilla` 客户端任务，游戏目录为 `runs/vanilla`，用于与 `runClient` 的 Embeddium 环境对比；两套运行目录的存档、配置与 mods 相互独立，掌中明月仍从当前源码加载。新任务已实际启动并验证没有 Embeddium，原版平滑／非平滑模型、正式后处理事件、滑块与蓝色外缘检查全部通过。

## 原版关闭平滑光照后的放置灯采样

2026-11-17：回滚地上灯连续顶点采样和像素光照尝试后，修正原版非平滑光照的独立问题。`ModelBlockRenderer.tesselateWithoutAO` 与 `renderModelFaceFlat` 向 `LevelRenderer.getLightColor` 传递的是正在绘制的方块状态和面外采样位置；两者可能属于不同方块。动态光注入此前用传入的石头状态判断是否为实心，导致面外空气处的采样也被跳过。现在使用 `level.getBlockState(pos)` 判断实际采样位置的状态，保留实心采样排除和原有方块亮度处理，不恢复已回滚的地上灯连续采样或像素着色器。

复现使用没有 Embeddium 的实际 Forge 1.20.1 客户端、放置灯的 `FullMoonEntityLightBehavior` 与受控石头平面，直接运行原版平滑和非平滑模型渲染路径。修正前非平滑受光顶点为 0，平滑为 542；此检查专门覆盖放置灯，不再用手持手电模拟光源代替。

修正后同一场景非平滑受光顶点为 484，平滑仍为 542，天空光保持原值，59 个方块中心无光但表面受光的位置保留蓝色。正式后处理事件、三个滑块拖动以及 FOV／蓝色外围回归检查通过，客户端正常退出。运行检查使用受控世界和实际放置灯行为、原版模型渲染器，未修改用户存档。

## Forge 1.20.1 Embeddium 顶点颜色通道复查

2026-12-26：复查放置灯在 Embeddium 0.3.31 下的颜色输出，确认本模组提供的 ARGB 光照系数被直接乘进 Embeddium 的 ABGR 顶点颜色，导致最终网格的红、蓝通道交换。Forge target 现在在写入网格前将系数转换为 ABGR。之前的管线检查验证了 `QuadLightData` 中的颜色，但没有覆盖最终网格编码，因此漏掉了这一问题。

运行验证使用实际加载并应用 Mixin 的 Forge 47.3.0 / Embeddium 0.3.31 客户端、放置灯的 `FullMoonEntityLightBehavior` 和受控石头地面，执行真实平滑／非平滑光照管线、`BlockRenderer.writeGeometry` 和 `CompactChunkVertex` 编码器，并检查编码后的颜色。修复前蓝灯的非平滑路径中，612 个受光顶点全部出现红蓝交换；修复后红、绿、蓝、白及半透明蓝色的两个路径均无通道交换，非平滑受光顶点为 612 个、平滑为 682 个。天空光与共享模型顶点保持原值。

此次修复保留放置灯回滚后的方块采样路径，没有重新启用放置灯连续顶点采样或像素光照实验。上述检查验证了受控场景的颜色及网格输出，不能替代实际存档中的视觉对比。

## Forge 1.20.1 统一实体缓冲区染色

2026-12-26：实体颜色改为在 `EntityRenderDispatcher` 调用实体 renderer 时包装其 `MultiBufferSource`。`DynamicLightEntityTint` 为所有实体计算 lightmap-aware ARGB 系数，`EntityLightBufferSource` 为接受环境光的渲染层创建 `EntityLightVertexConsumer`，由包装器应用一次颜色。原有 `Cube.compile` 模型注入和 Embeddium `emitQuads` 临时补丁已由此入口替代。

普通环境使用原版 `VertexConsumer` 方法；安装 Embeddium 0.3.31 时，由可选 Mixin 为包装器增加 `VertexBufferWriter` 接口，保留底层消费者支持的快速路径。批量写入根据实际格式取得颜色偏移，将 ARGB 系数转换为 ABGR，在副本上染色，保留原始顶点数据；较大的批次使用临时 native 分配，避免耗尽 MemoryStack。无 Embeddium 时该接口 Mixin 被跳过，基础包装器不引用其类型。

每个包装器保存独立系数，嵌套实体渲染替换外层包装；无光实体恢复原缓冲区，不继承外层颜色。下落方块会调用方块模型渲染器，已有实体包装器时跳过方块的额外染色，避免双重染色。调度器的火焰、影子及调试线框不使用实体包装器；通过 lightmap 状态和渲染类型跳过自发光眼睛、附魔 glint、文字及 `entity_translucent_emissive` 等特殊层。

验证使用实际客户端、独立受控 ClientLevel、真实放置灯的 `FullMoonEntityLightBehavior`、完整实体渲染调度及各自 renderer。对比白灯和蓝灯的 BufferBuilder 字节输出，检查 RGB 只应用一次系数，顶点其他数据保持原值；检查实体动态亮度及天空光。嵌套包装、特殊材质过滤，以及 Embeddium 小／大批量输入副本和栈指针恢复也单独检查。此机制覆盖使用传入缓冲区和顶点颜色的标准实体渲染路径；自行提交 GPU 绘制或忽略顶点颜色的第三方着色器仍需适配。

两种环境分别检查了僵尸（168 顶点）、普通掉落物（84）、附魔掉落物（200）、箭（24）、船（216）、矿车（120）、下落方块（24）、三叉戟（120）、盔甲架（192）及玩家（144）。无 Embeddium 的独立 `runVanilla` 与 Embeddium 0.3.31 的 `runClient` 都通过受控渲染输出检查；RGB 允许 1/255 的量化差，位置、UV、透明度、overlay、法线及其他字节要求一致。Embeddium 批量检查分别使用 4 和 2048 个顶点，验证原始输入不变、输出染色正确、栈指针恢复。

最后移除临时探针源码集，执行 Forge 1.20.1 `clean build`（含 `reobfJar`），36 项测试通过；独立 `common build` 的 36 项测试也通过。正式包 `build/sodium-flashlight/HandheldMoon-forge-1.20.1-1.3.1.jar` 已检查 metadata、Mixin 注册、生产 refmap，确认不含临时测试类及旧模型染色 Mixin。

提交前同步上游 `unity` 至 `66dc980`，继承其 1.3.2 版本号及按键／开发依赖调整。同步后的 Forge 1.20.1 构建（含 `reobfJar`）与 `common build` 再次通过，各 36 项测试通过；1.3.2 JAR 重新检查 metadata、Mixin／refmap 和探针类排除。上面的实体运行验证在同步前完成，未在同步后重新运行客户端。
