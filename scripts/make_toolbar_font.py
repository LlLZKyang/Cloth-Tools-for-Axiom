"""Build a single original white wireframe cloth glyph, U+F8E7, from centerline curves."""
from pathlib import Path
from math import hypot, cos, sin, tau
from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen

ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'src/main/resources/assets/cloth_tools_axiom/cloth_icons.ttf'
S=8
def transform(p): return (round(p[0]*S),round((112-p[1])*S))
def polygon(pen,pts):
    # All stroke pieces have the same winding, so intersecting contours remain filled.
    pts=[transform(p) for p in pts]
    area=sum(a[0]*b[1]-b[0]*a[1] for a,b in zip(pts,pts[1:]+pts[:1]))
    if area>0: pts.reverse()
    pen.moveTo(pts[0])
    for p in pts[1:]: pen.lineTo(p)
    pen.closePath()
def disc(pen,p,r):
    polygon(pen,[(p[0]+r*cos(tau*i/16),p[1]+r*sin(tau*i/16)) for i in range(16)])
def segment(pen,a,b,r):
    dx,dy=b[0]-a[0],b[1]-a[1]; n=hypot(dx,dy)
    if n<1e-6:return
    nx,ny=-dy*r/n,dx*r/n
    polygon(pen,[(a[0]+nx,a[1]+ny),(b[0]+nx,b[1]+ny),(b[0]-nx,b[1]-ny),(a[0]-nx,a[1]-ny)])
def bezier(a,b,c,d,t):
    u=1-t
    return tuple(u**3*a[i]+3*u*u*t*b[i]+3*u*t*t*c[i]+t**3*d[i] for i in (0,1))
def stroke(pen,a,b,c,d,r=3.1):
    pts=[bezier(a,b,c,d,i/22) for i in range(23)]
    for x,y in zip(pts,pts[1:]):segment(pen,x,y,r)
    for p in pts:disc(pen,p,r)
pen=TTGlyphPen(None)
for row in range(4):
    y=18*row
    stroke(pen,(19,37+y),(35,18+y),(51,21+y),(65,34+y))
    stroke(pen,(65,34+y),(82,49+y),(97,48+y),(109-row*2,33+y))
for col in range(5):
    x=19+22.5*col;y=[37,23,34,42,33][col]
    stroke(pen,(x,y),(x-6,y+18),(x-5,y+36),(x-(6 if col==4 else 0),y+54))
for p in [(19,37),(109,33),(103,87),(19,91)]:disc(pen,p,4.5)
glyph=pen.glyph()
# Explicitly flag overlapping simple contours (stroke pieces intentionally overlap).
glyph.flags[0]|=0x40
fb=FontBuilder(1024,isTTF=True)
fb.setupGlyphOrder(['.notdef','cloth'])
fb.setupCharacterMap({0xF8E7:'cloth'})
fb.setupGlyf({'.notdef':TTGlyphPen(None).glyph(),'cloth':glyph})
fb.setupHorizontalMetrics({'.notdef':(1024,0),'cloth':(1024,116)})
fb.setupHorizontalHeader(ascent=896,descent=-128)
fb.setupNameTable({'familyName':'Cloth Tools Icons','styleName':'Regular','uniqueFontIdentifier':'ClothToolsIcons-1','fullName':'Cloth Tools Icons','psName':'ClothToolsIcons-Regular','version':'Version 1.0'})
fb.setupOS2(sTypoAscender=896,sTypoDescender=-128,usWinAscent=896,usWinDescent=128)
fb.setupPost()
fb.setupMaxp()
OUT.parent.mkdir(parents=True,exist_ok=True)
fb.save(str(OUT))
print(OUT)
