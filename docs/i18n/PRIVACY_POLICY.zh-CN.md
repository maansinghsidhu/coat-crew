# 隐私政策 — CoatCrew

**生效日期：** 2026年12月28日  
**发布者：** Northfield Software LTD (`89 Queens Head Road, Birmingham, UK`)  
**联系邮箱：** `maanindersinghsidhu@gmail.com`

## 1. 本地优先与离线运行
CoatCrew 使用 Room 和 Jetpack DataStore 在您的设备本地存储您的涂装报价、房间尺寸、基层设置及自定义 SKU 预设。核心测算计算器、CSV 调色清单导出及施工计时器均无需账号或互联网连接。

## 2. 可选云同步与 AI 功能 (Pro 版)
- **可选 Google 登录与云同步：** 如果您选择在设置中登录 Google 账号，您的报价和预设将仅同步至 Firebase 项目 (`fleet-04-maani`) 下您专属的隔离 Cloud Firestore 数据库中的私人用户记录中。
- **AI 照片基层评估：** 当您通过 Android 的零权限照片选择器选择照片进行 Pro 版 AI 检查时，缩放后的图像将安全发送至 Firebase AI Logic (`gemini-2.5-flash`)，仅用于返回结构化的涂层和基层处理估算结果。CoatCrew 绝不会在后台读取您的相册。
- **Google Play 计费：** 订阅和永久买断由 Google Play 直接处理。CoatCrew 不会收集或存储您的支付卡号。

## 3. 权限与数据删除
CoatCrew 不会请求任何危险的运行时权限（无后台定位、无联系人、无相机权限）。您可以随时在“已存报价”中删除本地报价，在设置中退出登录，或发送邮件至 `maanindersinghsidhu@gmail.com` 请求删除云端记录。