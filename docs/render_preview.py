from PIL import Image, ImageDraw, ImageFont, ImageFilter
import numpy as np
W,H=1080,2400; D=3.0
def dp(x): return int(round(x*D))
def playfair(sz, weight='Black'):
    return ImageFont.truetype(f'/root/timefan-tools/fonts/PlayfairDisplay-{weight}.ttf', sz)
def serif(sz):
    return ImageFont.truetype('/system/fonts/NotoSerifCJK-Regular.ttc', sz, index=2)
def sans(sz):
    return ImageFont.truetype('/system/fonts/NotoSansCJK-Regular.ttc', sz, index=2)
def sans_bold(sz):
    return ImageFont.truetype('/system/fonts/NotoSansCJK-Regular.ttc', sz, index=2)
def letter(d, xy, text, font, fill, tracking=0, anchor=None):
    if tracking==0:
        d.text(xy,text,font=font,fill=fill,anchor=anchor); return
    x,y=xy
    for ch in text:
        d.text((x,y),ch,font=font,fill=fill,anchor=anchor)
        x+=d.textlength(ch,font=font)+tracking

# paper
yy,xx=np.mgrid[0:H,0:W]
t=np.clip((xx*0.18+yy*0.82)/(H-1),0,1)
c1=np.array([248,246,239]); c2=np.array([233,230,220])
img=Image.fromarray((c1[None,None,:]*(1-t[...,None])+c2[None,None,:]*t[...,None]).astype(np.uint8),'RGB').convert('RGBA')
glow=Image.new('RGBA',(W,H),(0,0,0,0)); gd=ImageDraw.Draw(glow)
gd.ellipse((dp(250),-dp(180),dp(700),dp(260),),fill=(255,255,255,70))
gd.ellipse((-dp(200),dp(520),dp(400),dp(1150)),fill=(190,185,170,20))
glow=glow.filter(ImageFilter.GaussianBlur(dp(70))); img=Image.alpha_composite(img,glow)
rng=np.random.default_rng(9); alpha=rng.integers(2,8,(H,W)).astype(np.uint8)
noise=np.zeros((H,W,4),dtype=np.uint8); noise[:,:,3]=alpha
img=Image.alpha_composite(img,Image.fromarray(noise,'RGBA')); d=ImageDraw.Draw(img,'RGBA')

# status
d.text((dp(24),dp(12)),'12:30',font=sans_bold(dp(11)),fill=(20,20,18,255))
for i in range(4):
    d.rounded_rectangle((W-dp(58)+i*dp(6),dp(17)-i*dp(2),W-dp(54)+i*dp(6),dp(21)),radius=dp(1),fill=(20,20,18,230))
d.rounded_rectangle((W-dp(24),dp(14),W-dp(14),dp(22)),radius=dp(2),outline=(20,20,18,230),width=dp(1))
d.rectangle((W-dp(13),dp(17),W-dp(10),dp(19)),fill=(20,20,18,230))

# header: exactly 72dp high below status bar
top=dp(30)
d.text((dp(26),top+dp(47)),'CostLu',font=playfair(dp(31),'Black'),fill=(16,16,14,255),anchor='ls')
# flat settings button
sc=dp(46); sx=W-dp(26)-sc; sy=top+dp(39)-sc//2
d.ellipse((sx,sy,sx+sc,sy+sc),fill=(240,237,228,255))
cx,cy=sx+sc/2,sy+sc/2
for i,yy0 in enumerate([-dp(4),0,dp(4)]):
    d.line((cx-dp(7),cy+yy0,cx+dp(7),cy+yy0),fill=(20,20,18,255),width=dp(1.5))
    kx=cx+[dp(2),-dp(3),dp(4)][i]
    d.ellipse((kx-dp(2.2),cy+yy0-dp(2.2),kx+dp(2.2),cy+yy0+dp(2.2)),fill=(239,237,229,255),outline=(20,20,18,255),width=dp(1.1))

# no header rule: buttons are borderless
y=top+dp(72)

# archive label
y+=dp(24)
letter(d,(dp(26),y),'ARCHIVE  —  5',sans_bold(dp(9.5)),(119,114,103,255),tracking=dp(1.8))
y+=dp(22)

rows=[
 ('CERTIFICATE  ·  身份','中华人民共和国居民身份证','上海市公安局  ·  2024.05.12','有效至 2044.05.12',None),
 ('CERTIFICATE  ·  驾驶','中华人民共和国机动车驾驶证','上海市公安局交通警察总队  ·  2023.09.08','有效至 2029.09.08',None),
 ('CERTIFICATE  ·  学历','复旦大学 毕业证书','复旦大学  ·  2022.06.30','长期',None),
 ('RECEIPT  ·  购物','购物收据','茑屋书店  ·  2026.12.08',None,'¥ 286.00'),
 ('RECEIPT  ·  餐饮','餐饮收据','福和慧  ·  2026.12.05',None,'¥ 1,280.00'),
]
for i,(ov,title,meta,expiry,amount) in enumerate(rows):
    row_top=y
    letter(d,(dp(26),y+dp(6)),ov,sans_bold(dp(9.5)),(119,114,103,255),tracking=dp(1.4))
    if amount:
        d.text((W-dp(26),y+dp(4)),amount,font=playfair(dp(15.5),'SemiBold'),fill=(16,16,14,255),anchor='ra')
    else:
        d.text((W-dp(26),y+dp(7)),expiry,font=sans(dp(9.5)),fill=(119,114,103,255),anchor='ra')
    y+=dp(34)
    d.text((dp(26),y+dp(12)),title,font=serif(dp(21)),fill=(16,16,14,255),anchor='ls')
    y+=dp(36)
    d.text((dp(26),y+dp(8)),meta,font=sans(dp(11.5)),fill=(119,114,103,255),anchor='ls')
    y+=dp(38)
    if i<len(rows)-1:
        y+=dp(12)

# flat black add button
fc=dp(58); fx=W-dp(26)-fc; fy=H-dp(24)-fc-dp(22)
d.ellipse((fx,fy,fx+fc,fy+fc),fill=(23,23,20,255))
ccx,ccy=fx+fc/2,fy+fc/2
d.line((ccx-dp(8),ccy,ccx+dp(8),ccy),fill=(248,246,239,255),width=dp(1.6))
d.line((ccx,ccy-dp(8),ccx,ccy+dp(8)),fill=(248,246,239,255),width=dp(1.6))

img.convert('RGB').save('docs/preview-home.png',quality=95)
print('saved')
