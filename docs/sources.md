# 参考资源及实现说明

## 产品与算法参考

| 来源 | 参考范围 | 在物迹中的实现 |
|---|---|---|
| [HomeBox](https://github.com/sysadminsmedia/homebox) | 家庭物品与位置管理思路 | 使用可选的位置文本、常用位置和本地搜索，没有部署或调用该服务 |
| [Asset Daily Cost](https://github.com/Kirara0/asset-daily-cost) | 购置金额和使用天数的日均展示 | 使用以分为单位的整数计算、缺失状态与归档筛选 |
| [Material Color Utilities](https://github.com/material-foundation/material-color-utilities) | 从图像提取代表色的思路 | 自行实现取样、4096 个 RGB 分箱及中心加权，没有引入其量化器源码 |
| [Android Photo Picker](https://developer.android.com/training/data-storage/shared/photopicker) | 选取用户指定的图片 | PickVisualMedia 与本地压缩 |
| [Android Canvas](https://developer.android.com/reference/android/graphics/Canvas) | 图形绘制 API | 物品插画、构成图和 1080 × 1440 收藏卡 |

上表的项目用于设计调研，没有复制第三方项目的业务源码、品牌图片或 UI 页面。物品插画、应用标识、导航图形由本工程的绘制代码和矢量资源生成。示例展品为演示数据。

## 直接使用的开源组件

- [AndroidX](https://github.com/androidx/androidx) 提供 Activity Compose、Core KTX、Compose UI、Foundation、Material 3 与基础 Material 图标。依赖版本见 `app/build.gradle`，采用 Apache License 2.0。
- [Kotlin](https://github.com/JetBrains/kotlin) 与 [Kotlin 协程](https://github.com/Kotlin/kotlinx.coroutines) 提供语言、Compose 编译支持与异步任务。采用 Apache License 2.0。
- [Gradle](https://github.com/gradle/gradle) 的标准 Wrapper 由 Gradle 生成，包含脚本和 JAR。使用 Android Gradle Plugin 构建工程。相关许可证见 [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0)。
- [JUnit 4](https://github.com/junit-team/junit4) 用于测试，采用 EPL 1.0。[AndroidX Test](https://github.com/android/android-test) 提供设备测试运行器，采用 Apache License 2.0。测试依赖不作为应用业务模块。

## 字体与图片

- 标题字体使用 [Noto Serif SC](https://github.com/google/fonts/tree/main/ofl/notoserifsc) 2.02 的本机开源字体文件。通过 fontTools 固定字重 730，保留 GB 2312 字集和常用拉丁字符，子集重命名为 Album Serif SC。原版权及 SIL Open Font License 1.1 全文随 APK 放在 [AlbumSerif-OFL.txt](../app/src/main/assets/AlbumSerif-OFL.txt)。
- [示例照片图集](../app/src/main/res/drawable-nodpi/album_samples.png) 使用内置图像生成工具制作。设计内容为九十年代胶片风格静物摄影，三行三列依次呈现相机、耳机、台灯、帆布包、手记、腕表、笔记本电脑、跑鞋和随身听。运行时从图集读取各帧，仅用于示例。首页、物品档案和回看的参考效果图也通过图像生成工具制作，页面以 Compose 实现。

## 开发辅助说明

使用生成式编程助手参与选题分析、交互设计、代码和插画绘制逻辑生成、调试、测试与文档整理。课程提交时请如实保留实际参与情况，按课程独立完成要求核实允许的辅助范围。
