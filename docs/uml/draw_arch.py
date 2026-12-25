# -*- coding: utf-8 -*-
"""用 Pillow 绘制分层体系结构图（fig4-1），字号按 15cm 排版可读性设计。"""
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

W, H = 2400, 1720
BG = "#FFFFFF"
BAND = "#F7F9FF"
BAND_BORDER = "#9AA9D6"
BOX = "#EEF3FF"
BOX_BORDER = "#3155E0"
TEXT = "#1D2939"
TITLE = "#1F3864"
ARROW = "#3155E0"
LABEL = "#4B5563"

FONT = r"C:\Windows\Fonts\msyh.ttc"
FONT_B = r"C:\Windows\Fonts\msyhbd.ttc"
f_band = ImageFont.truetype(FONT_B, 48)
f_box = ImageFont.truetype(FONT, 44)
f_label = ImageFont.truetype(FONT, 32)
f_note = ImageFont.truetype(FONT, 28)

img = Image.new("RGB", (W, H), BG)
d = ImageDraw.Draw(img)

def band(x1, y1, x2, y2, title):
    d.rounded_rectangle([x1, y1, x2, y2], radius=20, fill=BAND, outline=BAND_BORDER, width=3)
    d.text((x1 + 28, y1 + 18), title, font=f_band, fill=TITLE)

def box(x, y, w, h, text):
    d.rounded_rectangle([x, y, x + w, y + h], radius=14, fill=BOX, outline=BOX_BORDER, width=2)
    tw = d.textlength(text, font=f_box)
    d.text((x + (w - tw) / 2, y + (h - 44) / 2 - 2), text, font=f_box, fill=TEXT)

def arrow(x1, y1, x2, y2, label=""):
    d.line([x1, y1, x2, y2], fill=ARROW, width=4)
    ang = math.atan2(y2 - y1, x2 - x1)
    L = 20
    p1 = (x2 - L * math.cos(ang - 0.42), y2 - L * math.sin(ang - 0.42))
    p2 = (x2 - L * math.cos(ang + 0.42), y2 - L * math.sin(ang + 0.42))
    d.polygon([(x2, y2), p1, p2], fill=ARROW)
    if label:
        tw = d.textlength(label, font=f_label)
        lx = x1 + 22
        mid = (y1 + y2) / 2
        d.rectangle([lx - 8, mid - 26, lx + tw + 8, mid + 22], fill="#FFFFFF")
        d.text((lx, mid - 22), label, font=f_label, fill=LABEL)

def row(x1, x2, y, h, items):
    n = len(items)
    gap = 22
    w = (x2 - x1 - gap * (n - 1)) / n
    for i, t in enumerate(items):
        box(x1 + i * (w + gap), y, w, h, t)

# ---------- 表现层 ----------
band(70, 40, 2330, 330, "表现层（Vue 3 + Vite + Element Plus）")
row(105, 2295, 150, 150, ["首页/轮播", "简历管理", "模拟面试", "面试心得", "题库/岗位", "会员/订单", "后台管理"])

# ---------- 业务服务层 ----------
band(70, 410, 2330, 700, "业务服务层（Spring Boot 3 · REST · 统一鉴权）")
row(105, 2295, 520, 150, ["用户模块", "简历模块", "面试模块", "题库/岗位", "会员订单", "社区模块", "后台模块"])

# ---------- 公共支撑 / AI 能力层 ----------
band(70, 780, 1150, 1160, "公共支撑")
box(105, 870, 475, 130, "JWT 鉴权拦截")
box(615, 870, 505, 130, "统一响应与异常")
box(105, 1015, 475, 130, "文件服务（OSS）")
box(615, 1015, 505, 130, "令牌与缓存（Redis）")

band(1250, 780, 2330, 1160, "AI 能力层")
box(1285, 870, 470, 130, "提示词组装")
box(1790, 870, 510, 130, "模型调用/流式")
box(1545, 1015, 470, 130, "失败降级/重试")

# ---------- 数据层 / 外部服务 ----------
band(70, 1240, 1150, 1610, "数据层")
box(105, 1350, 310, 140, "MySQL 8")
box(445, 1350, 280, 140, "Redis")
box(755, 1350, 365, 140, "对象存储 OSS")

band(1250, 1240, 2330, 1610, "外部服务")
box(1285, 1350, 480, 140, "DeepSeek 大模型")
box(1800, 1350, 500, 140, "阿里云 NLS 语音")

# ---------- 箭头 ----------
arrow(1200, 330, 1200, 410, "REST / JSON（HTTP）")
arrow(610, 700, 610, 780, "鉴权 / 文件 / 缓存")
arrow(1790, 700, 1790, 780, "解析 / 优化 / 面试问答")
arrow(610, 1160, 610, 1240, "文件 / 缓存访问")
arrow(1790, 1160, 1790, 1240, "HTTPS 调用")

d.text((75, 1655), "注：业务服务层通过 Mapper 访问 MySQL / Redis，通过 AiClient 调用 DeepSeek，通过 OssService 访问 OSS。", font=f_note, fill=LABEL)

out = Path(__file__).with_name("fig4-1_architecture.png")
img.save(out)
print("saved", out, img.size)
