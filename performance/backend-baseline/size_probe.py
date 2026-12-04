import pathlib,json,sys
from bench import routes
from dbprobe import measure
out=pathlib.Path(sys.argv[1]); endpoints,_,_=routes()
samples=[measure(k,[endpoints[k]],'') for _ in range(3) for k in ('list','keyword','distance','map','popular')]
(out/'sql_scaling.json').write_text(json.dumps(samples,indent=1))
