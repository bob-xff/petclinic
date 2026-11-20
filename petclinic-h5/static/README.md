# Static 静态资源说明

本目录存放 H5 移动端的静态图片、图标以及各类占位图。

## 目录结构
```text
static/
├── tabbar/                  # 底部导航栏图标（规格 81x81 PNG，适配 @2x / @3x）
│   ├── home.png             # 首页（未选中灰态 #8C8C8C）
│   ├── home-active.png      # 首页（选中高亮态 #FF9A3C 品牌橙黄）
│   ├── appointment.png      # 预约挂号（未选中）
│   ├── appointment-active.png # 预约挂号（选中高亮）
│   ├── message.png          # 消息通知（未选中）
│   ├── message-active.png   # 消息通知（选中高亮）
│   ├── mine.png             # 个人中心（未选中）
│   └── mine-active.png      # 个人中心（选中高亮）
└── icons/                   # 业务图标与插画占位
```

## 设计规范
- 主色调：`#FF9A3C`（暖橙黄）
- 未激活色：`#8C8C8C`
- 图标尺寸：建议 81x81 像素，透明背景 PNG 格式。
