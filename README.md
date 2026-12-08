# ListMyApp

批量分享本机已安装应用列表的 Android 工具应用。

- **应用名**：ListMyApp
- **包名**：`com.feng.listmyapp`
- **版本**：v1.1（versionCode 2）
- **作者**：FengPwner · <https://github.com/FengPwner>

## 功能

1. **授权与自动加载**：首次打开弹出「获取已安装应用列表」授权说明，同意后自动加载；之后每次启动也自动加载，无需手动操作。
2. **刷新**：顶栏刷新按钮 + 列表下拉刷新，随时重新读取已安装应用（新装/卸载后即时同步）。
3. **分类页签**：全部 / 系统 / 用户 三类分开展示；支持按应用名/包名搜索、全选、跨页签多选。
4. **批量分享**：勾选后通过系统分享面板发送到微信、QQ、备忘录等任意支持文本的应用。
5. **格式可选**（默认纯文本）：
   - 纯文本 + 基本：每行一个应用名
   - 纯文本 + 详细：每行 `应用名 (包名)`
   - Java + 基本：生成 `String[] apps = { "应用名", ... };` 代码
   - Java + 详细：每个数组元素后附 `// 包名` 注释
6. **多语言**：简体中文、英语（默认）、日语、韩语、德语、西班牙语、法语、俄语，跟随系统语言自动切换。
7. **界面**：Material 3 设计，卡片式列表、页签、筛选 Chips、深色模式自适应；自适应图标。
8. **作者入口**：底部署名「作者：FengPwner」与顶栏「关于」弹窗均可点击打开 <https://github.com/FengPwner>。

## 编译方法

1. 安装 Android Studio（Hedgehog 2023.1.1 或更新版本，自带 JDK 17+）。
2. 用 Android Studio「Open」打开本目录，等待 Gradle 同步完成（首次需联网下载依赖）。
3. 连接手机或模拟器点击 Run；或 Build → Build APK(s) 生成安装包。

技术栈：Java、minSdk 24（Android 7.0+）、targetSdk 34、AGP 8.2.2、Gradle 8.7；依赖 AppCompat、RecyclerView、SwipeRefreshLayout、Material Components。

## 关于随包附带的 APK

交付包中的「ListMyApp-v1.1.apk」由本工程实际编译产出（debug 签名），可直接传到 Android 7.0+ 手机安装；安装时系统可能提示「未知来源应用」，允许即可。debug 签名仅供自用测试，正式上架请用自己的签名密钥重新打包 release 版。

## 关键设计说明

- **平台**：仅 Android。iOS 系统不允许读取已安装应用列表。
- **权限**：Android 11+ 读取完整应用列表需要清单权限 `QUERY_ALL_PACKAGES`（安装时授予，系统不弹运行时授权框）。应用内授权弹窗是产品层面的知情同意，首次同意后记录在本地。
- **上架提示**：Google Play 对 `QUERY_ALL_PACKAGES` 有申报要求；国内应用市场及自用侧载分发不受此限制。
- **数据隐私**：应用列表仅在本机内存中处理，不联网、不上传、不落盘。
- **旧版共存**：包名由 `com.example.appshare` 改为 `com.feng.listmyapp`，旧版「应用分享」不会被覆盖，可手动卸载。

---

内容由 AI 生成