from pathlib import Path
from statistics import median
from reportlab.graphics.shapes import Drawing, Rect, String, Line
from reportlab.graphics import renderSVG
from reportlab.lib.colors import HexColor
import csv
base=Path(__file__).resolve().parent
rows=list(csv.DictReader((base/'http_summary.csv').open()))
def metric(var,key):
    return median(float(r['p95']) for r in rows if r['variant']==var and r['endpoint']==key and r['places']=='50000' and
                  ((key=='popular' and r['phase']=='recommendation') or (key!='popular' and r['case']=='matrix')))
d=Drawing(760,360)
def label(x,y,t,size=10,color='#253148',font='Helvetica'):
    d.add(String(x,y,t,fontName=font,fontSize=size,fillColor=HexColor(color)))
d.add(Rect(0,0,760,360,fillColor=HexColor('#ffffff'),strokeColor=None))
label(20,328,'OUTPICK   /   HTTP p95 at 50,000 places',19,font='Helvetica-Bold')
label(20,308,'Guest recommendation: 180 warm requests per version. Search: median of three mixed-run p95s.',10)
for y,k,title in [(267,'popular','Recommendation'),(216,'list','Place list'),(165,'map','Map bounds'),(114,'distance','Distance'),(63,'keyword','Keyword')]:
    label(20,y-6,title,11,font='Helvetica-Bold')
    a,b=metric('before',k),metric('after',k)
    for off,v,col in [(0,a,'#8493a6'),(-17,b,'#4652b8')]:
        w=460*v/max(a,b)
        d.add(Rect(155,y+off-3,w,10,fillColor=HexColor(col),strokeColor=None))
        label(160+w,y+off-2,f'{v:,.1f} ms',10)
label(20,15,'Upper: baseline    Lower: optimized    |    Independent linear scale per endpoint, zero origin.',10)
renderSVG.drawToFile(d,str(base/'comparison.svg'))
sql=list(csv.DictReader((base/'sql_summary.csv').open()))
d=Drawing(760,350)
d.add(Rect(0,0,760,350,fillColor=HexColor('#ffffff'),strokeColor=None))
label(20,320,'OUTPICK   /   MySQL rows examined per request',18,font='Helvetica-Bold')
label(20,300,'50,000 places. Median of three standalone traces. Includes the exact count for each search.',10)
values=[]
for key in ('list','map','distance','keyword','popular'):
    pair=[median(float(r['rows_examined']) for r in sql if r['variant']==v and r['sample']=='sql_scaling' and r['label']==key) for v in ('before','after')]
    values.append((key,pair))
scale=440/max(max(pair) for _,pair in values)
for idx,(key,pair) in enumerate(values):
    y=259-48*idx
    label(20,y,key.title(),11,font='Helvetica-Bold')
    for off,v,col in zip((0,-15),pair,('#8493a6','#4652b8')):
        width=v*scale
        d.add(Rect(150,y+off,width,8,fillColor=HexColor(col),strokeColor=None))
        label(155+width,y+off,f'{v:,.0f}',10)
label(20,20,'Upper: baseline    Lower: optimized    |    Common linear scale, zero origin.',10)
renderSVG.drawToFile(d,str(base/'sql-rows.svg'))
