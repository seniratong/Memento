# 物迹 · Memento

一款离线 Android 物品管理应用。记录一件物品只需名称。既能用“书桌左侧抽屉”找回东西，也可以从一张照片、一段维修记录，回看一件物品的使用经历。

## 运行

1. 用 Android Studio 打开包含 `settings.gradle` 的目录，将 Gradle JDK 设为 JDK 21，安装 Android SDK Platform 35。新电脑由 Android Studio 生成自己的 `local.properties`。
2. 首次同步可能需要从 Google Maven 和 Maven Central 下载工程依赖。连接 Android 10 或以上设备或启动对应模拟器，选择 `app` 运行。
3. 在 Windows PowerShell 中也可以运行以下命令。

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

安装包位于 `app/build/outputs/apk/debug/app-debug.apk`。这是本地调试签名版本。若换电脑后签名不同，应先在旧应用中导出备份，再处理安装冲突。

工程采用 Gradle 9.5.0、Android Gradle Plugin 9.3.3、Kotlin Compose 编译插件 2.2.10、Compose BOM 2025.08.00。最低 API 29，编译和目标 API 35。Windows 中文目录使用路径检查兼容选项和 JDK 平台兼容编码。

## 三分钟演示

1. 在展馆左右滑动，打开示例展品，观察插画和收藏卡。示例不计入个人统计。
2. 点加号，输入“降噪耳机”。检查分类建议，点键盘完成键，验证只填名称可以保存。
3. 编辑同一物品，选一张照片，补入价格、购入日期和位置。再收录一件物品时可以选择用过的位置。
4. 用位置关键字搜索，打开物品详情，记一条维修足迹。生成收藏卡并保存到相册。卡片不印出价格、位置、备注和足迹，请自行留意照片及名称中的个人信息。
5. 到洞察切换件数和金额，点分类查看明细。将物品归档，确认统计随之变化，再从藏品页的已归档入口恢复。
6. 到设置导出 ZIP 备份。恢复相同备份时查看新增件数，检查有无重复。

## 如何计算与保存

- 以人民币分存储金额。持有天数按本地自然日计算，含购入当天。日均成本四舍五入到分。未填写和免费分开处理。总额只累加已填价格的在用物品，归档物品不计入洞察。
- 物品与足迹通过 SQLite 外键关联。照片缩小至长边最多 1600 像素，存入应用私有目录。色彩提取采用 RGB 分箱，结合画面中心位置与颜色饱和程度加权。无图时按名称选择 Canvas 插画。
- 备份 ZIP 包含档案、照片和足迹，不含主题。按 UUID 合并，保留设备上已有的物品信息，新增缺失物品与足迹。恢复旧备份可能带回已删除的记录。备份未加密，请妥善保管，卸载前先备份。
- 备份限制为 10,000 件、单图 8 MiB、单件记录含足迹 2 MiB、解压总量 512 MiB。应用不要求联网。系统相机与照片选择器的界面取决于设备。
- 分类来自本地关键词，用户可以更改。插画只作无图时的示意，不做品牌或型号识别。

## 源码导览

| 文件 | 主要职责 |
|---|---|
| MainActivity.kt | 导航状态、外观、异步读写 |
| Editor.kt | 快速录入、照片导入、分类推荐与颜色提取 |
| Gallery.kt、Objects.kt | 展馆、检索、手绘插画 |
| Detail.kt、Gift.kt | 足迹管理与收藏卡 PNG 渲染 |
| Insights.kt | 分类分布、排序、缺失信息定位 |
| Store.kt、Settings.kt | 本地存储、照片清理与备份恢复 |

单元测试位于 `app/src/test`。设备测试位于 `app/src/androidTest`，使用隔离的临时数据库。可在专用模拟器上运行 `.\gradlew.bat :app:connectedDebugAndroidTest`。设计说明见 [设计记录](docs/design.md)，参考来源和开发辅助说明见 [来源说明](docs/sources.md)。
