"""Start immediately after the isolated JVM becomes ready; MySQL is already running."""
from bench import get
import pathlib,json,sys
out=pathlib.Path(sys.argv[1]);out.mkdir(exist_ok=True,parents=True)
rows=[]
for i in range(6):
    for k,path in [('list','/places'),('popular','/places/recommendations')]:
        status,size,ms,_=get(path)
        rows.append(dict(pass_number=i+1,endpoint=k,status=status,bytes=size,ms=ms))
        assert status==200
(out/'first_and_repeat.json').write_text(json.dumps(rows,indent=2))
