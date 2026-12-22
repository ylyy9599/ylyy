# 片屿（Pianyu）项目说明

一个纯本地运行的 Android 视频采集/下载工具：在 App 内用 WebView 打开 B 站、抖音、快手的作者主页（或单条视频页），
用注入脚本从页面自身发出的接口响应里解析作品与直链，落库后由前台服务多线程分片下载、合并并导出到系统「下载」目录。

- 包名：`com.pianyu.app`
- 当前版本：1.3（versionCode 4）
- minSdk 24 / targetSdk 34
- 不依赖 AndroidX、Gradle、任何第三方库，只用 Android Framework，纯 Java + 自建 UI
- 不上传任何数据，不要账号密码，登录态只存在 WebView 本地

---

## 一、如何构建

环境：JDK 11、Android SDK（build-tools 里需要 `d8`、`aapt2`、`zipalign`、`apksigner`）。

> 注意：用 JDK 17+ 编译出的 class 会让部分版本 d8 报 NPE，请固定用 JDK 11。

```bash
cd pianyu
SDK=/workspace/sdk                       # 换成你的 SDK 路径
AJ=$SDK/android-34/android.jar
BT=$SDK/android-14                       # build-tools 目录

# 1) 编译
rm -rf classes && mkdir classes
javac -encoding UTF-8 -source 8 -target 8 -classpath $AJ -d classes *.java

# 2) 转 dex
rm -f classes.dex
$BT/d8 --min-api 24 --lib $AJ --output . classes/com/pianyu/app/*.class

# 3) 编译并链接资源
rm -f compiled.zip base.apk aligned.apk
$BT/aapt2 compile --dir res -o compiled.zip
$BT/aapt2 link -I $AJ --manifest AndroidManifest.xml -A assets \
    --min-sdk-version 24 --target-sdk-version 34 -o base.apk compiled.zip
zip -q -j base.apk classes.dex

# 4) 对齐 + 签名（签名文件见下）
$BT/zipalign -p -f 4 base.apk aligned.apk
$BT/apksigner sign --ks pianyu.keystore --ks-pass pass:pianyu123 \
    --key-pass pass:pianyu123 --ks-key-alias pianyu \
    --out Pianyu-v1.3.apk aligned.apk
$BT/apksigner verify Pianyu-v1.3.apk
```

签名：`pianyu.keystore`，store/key 密码均为 `pianyu123`，alias `pianyu`。
`assets/hook.js` 会被 `aapt2 link -A assets` 打进 APK 的 `assets/hook.js`。

改版本号只改 `AndroidManifest.xml` 的 `versionCode` / `versionName`。

---

## 二、目录结构

```
pianyu/
├── AndroidManifest.xml        权限、4 个 Activity、2 个 Service、分享入口
├── assets/hook.js             注入到 WebView 的解析脚本（最关键的一块）
├── res/mipmap-*/              各密度启动图标
└── *.java
    ├── MainActivity           首页：状态环、三平台入口、单条链接、队列、暂停/继续
    ├── CollectActivity        WebView 采集页：登录、自动滚动、单条解析、风控自动恢复
    ├── LibraryActivity        作品库：搜索、排序、封面墙/列表、批量、订阅管理
    ├── SettingsActivity       设置：清晰度、并发、限速、仅 Wi-Fi、音频、追更、目录
    ├── PlayerActivity         内置播放器（VideoView）
    ├── DownloadService        前台服务（dataSync）+ WakeLock，保活下载
    ├── SyncJobService         JobScheduler 定时追更任务
    ├── AutoSync               追更调度与增量检查
    ├── Engine                 下载引擎（任务领取、并行分片、合并、导出、速度统计）
    ├── Net                    网络层（UA/Referer、Range 续传、分片并发、限速）
    ├── BiliApi                B 站接口（空间投稿、播放地址、单条详情）
    ├── Db                     SQLite（works 表 + subs 订阅表）
    ├── Work                   作品数据模型
    ├── Mux                    MP4 视频轨 + 音频轨合并（自写 box 重排）
    ├── Notify                 通知渠道与进度通知
    ├── Prefs                  SharedPreferences 设置读写
    ├── Img                    封面加载（内存 LRU + 3 线程）
    ├── Ui                     手写 UI 工具（颜色、圆角、按钮、chip 等）
    └── RingView               首页进度环自定义 View
```

---

## 三、核心链路

### 1. 采集（WebView + hook.js）

1. `CollectActivity` 打开平台首页/作者主页，注入 `assets/hook.js`。
2. hook 同时做两件事：
   - 劫持 `window.fetch` 与 `XMLHttpRequest`，把页面自己请求到的 JSON 交给 `scan()` 解析；
   - 用 `MutationObserver` + `JSON.parse` 钩子兜底页面通过 SSR/其他方式拿到的数据（`sweep()`）。
3. 只认当前作者的作品：抖音用 `sec_uid`、快手用 `profile/{userId}` 比对，跨作者的丢弃。
4. 解析出的作品用 `Py.onWork(json)` 回调原生层，立即 `Db.upsert` 入库（status=`new`），
   UI 上的计数只是展示，退出页面也不丢数据。
5. 「开始抓取」后原生层每 1.3 秒滚动一屏并 `__PY_dump()` 兜底，连续 7 次没有新增视为到底。
6. 平台接口异常（快手 `result:2` / 空 feeds）会 `onEvent('risk'|'empty')`，
   原生层保留登录态和 URL 自动 reload 重试，最多 2 次，然后提示手动刷新。

### 2. 入库（Db）

`works` 表主键 `(platform, id)`，状态机：`new → run → done | fail`。

- `upsert`：新作品插入；已存在的只更新标题/封面/点赞等元数据，**不会把 done 改回 new**，这是「只下新作品」的基础。
- `claim(platform,id)`：`UPDATE ... WHERE status='new'` 的原子领取，避免多线程重复下载。
- `recoverRunning`：进程被杀后把 `run` 复位为 `new`，重启后继续。
- `subs` 表：`(platform, author_id)` 主键，记录订阅作者、主页 URL、上次检查时间、上次新增数。

### 3. 下载（Engine + Net）

- `Engine` 是进程内单例，固定 6 线程池，实际并发数读设置（2~6）。
- 每个任务：
  1. B 站任务先用 `BiliApi.resolve(bvid, cid, qn)` 换 DASH 视频/音频地址（带回退备份链），其他平台用采集到的直链；
  2. `Net.fetchFast` 先 `Range: bytes=0-0` 探测文件大小与是否支持分片：
     - 支持且 ≥2MB：按 8MB 切 2~6 片，多线程 `FileChannel` 定位写入同一个 `.v` 文件；
       每片进度写 `<file>.seg` 旁文件，进程被杀后可按片续传；服务端忽略 Range 时自动退回单流；
     - 不支持或文件小：退回原来的单流 `fetchOne`（带 `Range` 断点续传、多 CDN 依次回退）；
  3. B 站 DASH 的视频、音频**同时**下载（音频在独立线程），完成后 `Mux.merge` 无损合并；
  4. 小于 10KB 视为风控页，判失败；
  5. 导出到 `下载/<设置目录>/<作者>/`：Android 10+ 走 MediaStore（返回 content URI），以下走文件路径。
- 限速：`Net.throttle` 是全局令牌桶，所有连接共享同一个额度。
- 仅 Wi-Fi：`Engine.wifiOk` 不满足时 `kick()` 直接返回，队列停在 `new`，通知栏显示「等待 Wi-Fi」；
  `ConnectivityManager.registerDefaultNetworkCallback` 在网络恢复时自动 `kick()`。
- 速度：`Engine.sample` 用 800ms 窗口做指数平滑，首页/队列显示 `MB/s` 与剩余时间。

### 4. 订阅与自动追更

- 作品库 → 任意作品 → 「订阅该作者（只下新作品）」写入 `subs`。
- 手动检查：B 站走 `BiliApi.collect` 只补新增并自动入队；抖音/快手打开作者主页，由 hook 补新。
- 自动追更：`AutoSync.schedule` 用 `JobScheduler` 注册周期任务（6/12/24 小时），
  `SyncJobService` 在后台线程跑一次增量检查，有新增则发「订阅更新」通知并入队。
  **只覆盖 B 站**：抖音/快手必须靠 WebView 执行 JS，后台没有这个环境。

### 5. 单条链接

- B 站：`BiliApi.bvidOf`（支持 `b23.tv` 跟随一次 302）+ `BiliApi.one` 拿标题、作者、cid、封面，直接入队。
- 抖音/快手：打开对应视频页，hook 的 `aweme/detail`、`graphql` 等详情响应会被识别；
  详情页没有作者上下文时作品标记 `s:1`，`__PY_dump` 只返回详情页抓到的那条，避免把推荐流混进来。
- 其他 App 分享文字到「片屿」：B 站自动扫描，抖音/快手直接进采集页（`ACTION_SEND`）。

---

## 四、hook.js 关键约定

- 只在 `www.douyin.com` / `www.kuaishou.com` / `www.bilibili.com` 生效（B 站采集走原生接口，hook 主要处理前两个）。
- 输出给原生层的作品字段：`id / v（直链）/ a（作者 id）/ n（作者名）/ t（标题）/ c（封面）/ l（点赞）/ d（时长毫秒）`。
- 抖音直链来源优先级：`video.play_addr` → `bit_rate[].play_addr` → `video.download_addr`，
  不强制补 `.mp4` 后缀（很多直链是 `?video_id=...` 形式）。
- 快手：`photo.photoUrl` / `manifest` 自适应清晰度列表 / `photoUrl` 兜底。
- 调试：`window.__PY_stats()` 返回解析统计（push/json/works/rej/cross/noUrl/noId）。

---

## 五、已发布的版本

| 版本 | 内容 |
| --- | --- |
| 1.0 | 首版：三平台采集、作品库、断点续传、多 CDN 回退、MediaStore 导出 |
| 1.1 | 修复抖音直链解析（bit_rate/uri/SSR）、B 站登录入口、快手风控不再中断采集 |
| 1.2 | 分片并发加速 + 实时速度/剩余时间；快手异常自动软刷新；订阅只补新作品；分享入口；作品库搜索/排序/批量 |
| 1.3 | 设置项（清晰度/并发/限速/仅 Wi-Fi/音频/目录）；JobScheduler 自动追更 + 通知；单条链接直下；封面墙 + 内置播放器 |

---

## 六、已知限制

1. 抖音/快手的解析完全依赖网页版接口，平台改版或风控会直接影响采集；hook.js 是主要维护点。
2. 自动追更只覆盖 B 站；抖音/快手需要前台 WebView。
3. 手机厂商省电策略可能推迟 JobScheduler，追更需要允许后台运行。
4. B 站 DASH 音频另存 `.m4a` 只在下载时生效（音轨合并后会被清理），历史作品不支持补存。
5. 图集/图文作品没有视频直链，单条模式会明确提示解析失败。
6. 内置播放器是系统 `VideoView`，只保证 MP4（H.264/AAC）；HEVC 取决于机型解码器。
7. 日志：采集页右上「统计」可看 hook 解析计数；失败原因在作品库长按/点击作品的「查看失败原因」。

---

## 七、回归测试方法（无模拟器时）

1. **hook.js**：Node 里伪造 `window/location/fetch`，加载 `assets/hook.js`，喂抖音 `aweme/post`、`aweme/detail`、
   快手 `profile/feed`（正常 / 空 feeds / `result:2`）三种响应，检查 `PY.onWork` / `PY.onEvent` 与 `__PY_dump()`。
2. **Net**：本地起一个支持 `Range` 的 `HttpServer`，用 20MB 随机文件跑 `Net.fetchFast`，
   校验 MD5、`.seg` 续传（预置部分分片 + 旁文件）、不支持 Range 时的单流回退。
3. **B 站接口**：`BiliApi.collect` 分页 `code:0`，CDN `Range` 返回 206。
