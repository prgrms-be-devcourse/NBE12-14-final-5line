"""Loopback-only, closed-loop OUTPICK workload. Standard library; no redirects or credential output."""
import argparse, concurrent.futures as cf, csv, http.client, http.cookiejar, json, math, os
import pathlib, secrets, statistics, threading, time, urllib.parse, urllib.request

URL = "http://127.0.0.1:18429"
PREFIX = "/api/v1"
local = threading.local()

def get(path, cookie=""):
    if not hasattr(local, "conn"):
        local.conn = http.client.HTTPConnection("127.0.0.1",18429,timeout=5)
    start = time.perf_counter()
    try:
        local.conn.request("GET",PREFIX+path,headers={"Cookie":cookie} if cookie else {})
        r = local.conn.getresponse()
        body = r.read()
        return (r.status,len(body),(time.perf_counter()-start)*1000,body)
    except (OSError,http.client.HTTPException):
        local.conn.close()
        return (0,0,(time.perf_counter()-start)*1000,b"")

def public(path):
    code,_,_,body=get(path)
    if code!=200: raise RuntimeError(f"setup GET {path} returned {code}")
    return json.loads(body)

class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self,*args): return None

def authenticate(category):
    jar=http.cookiejar.CookieJar()
    client=urllib.request.build_opener(urllib.request.ProxyHandler({}),NoRedirect(),urllib.request.HTTPCookieProcessor(jar))
    def call(path, data=None, method=None):
        headers={}
        if data is not None:
            csrf=call("/auth/csrf")
            headers={csrf["headerName"]:csrf["token"],"Content-Type":"application/json"}
        req=urllib.request.Request(URL+PREFIX+path,data=None if data is None else json.dumps(data).encode(),method=method,headers=headers)
        with client.open(req,timeout=5) as r:
            body=r.read()
            return json.loads(body) if body else None
    suffix=secrets.token_hex(6)
    creds={"email":f"bench-{suffix}@example.invalid","password":secrets.token_urlsafe(20)}
    call("/auth/signup",dict(creds,nickname="bench-"+suffix))
    call("/auth/login",creds)
    call("/members/me/interests",{"categoryIds":[category]},"PUT")
    call("/auth/refresh",{})
    return "; ".join(f"{c.name}={c.value}" for c in jar if c.name=="outpick_access")

def routes():
    filters=public("/places/filters")
    ski=next(c for c in filters["categories"] if c["name"]=="스키")
    type_id=ski["activityTypeIds"][0]
    ski_path=f"/places?activityTypeIds={type_id}"
    ids=[p["id"] for p in public(ski_path)["items"]][:3]
    assert len(ids)==3
    place=f"/places/{ids[0]}"
    endpoints={"list":"/places","filters":"/places/filters","category":ski_path,"region":"/places?regionId="+str(filters["regions"][0]["id"]),
        "keyword":"/places?"+urllib.parse.urlencode({"query":"리조트"}),"page10":"/places?page=10","distance":"/places?sort=distance&latitude=37.56&longitude=126.98",
        "map":"/places?south=37&north=38&west=127&east=129","detail":place,"verified":place+"/verified-details","facts":place+"/research-details",
        "reviews":place+"/reviews","popular":"/places/recommendations","personal":"/places/recommendations","favorites":"/members/me/favorites","interests":"/members/me/interests"}
    comparison=[f"/places/{i}{s}" for s in ("","/verified-details","/research-details") for i in ids]
    return endpoints,comparison,ski["id"]

def pct(nums,p):
    return sorted(nums)[math.ceil(len(nums)*p)-1]

def phase(directory,name,vu,duration,endpoints,cookie,guard,think):
    start=time.monotonic()
    abort=threading.Event()
    def worker(index):
        rows=[]
        i=index
        while time.monotonic()-start<duration and not abort.is_set():
            if guard.exists(): abort.set(); break
            key,path=endpoints[i%len(endpoints)]
            code,size,ms,_=get(path,cookie if key in ("personal","favorites","interests") else "")
            rows.append((time.time(),key,code,size,round(ms,3)))
            if code!=200 or ms>3000: abort.set()
            i+=1
            time.sleep(think)
        return rows
    with cf.ThreadPoolExecutor(max_workers=vu) as pool:
        rows=[r for group in pool.map(worker,range(vu)) for r in group]
    elapsed=time.monotonic()-start
    with (directory/(name+".csv")).open("x") as f:
        out=csv.writer(f); out.writerow(["epoch_s","endpoint","http_status","bytes","ms"]); out.writerows(rows)
    summary={}
    for key in ["ALL"]+list(dict(endpoints)):
        subset=[r for r in rows if key=="ALL" or r[1]==key]
        if not subset: continue
        times=[r[4] for r in subset]
        summary[key]=dict(n=len(times),avg=statistics.mean(times),p50=pct(times,.50),p95=pct(times,.95),p99=pct(times,.99),
            max=max(times),error_pct=100*sum(r[2]!=200 for r in subset)/len(times),rps=len(times)/elapsed,avg_bytes=statistics.mean(r[3] for r in subset))
    result=dict(vu=vu,seconds=elapsed,stopped=abort.is_set(),summary=summary)
    (directory/(name+".json")).write_text(json.dumps(result,indent=2))
    print(name,len(rows),"stop" if abort.is_set() else "ok",flush=True)
    return not abort.is_set()

if __name__=="__main__":
    ap=argparse.ArgumentParser()
    ap.add_argument("mode",choices=["smoke","baseline","load","stress","spike","soak","scale"])
    ap.add_argument("output",type=pathlib.Path)
    ap.add_argument("--guard",required=True,type=pathlib.Path)
    ap.add_argument("--seconds",type=int)
    ap.add_argument("--public-only",action="store_true")
    args=ap.parse_args()
    args.output.mkdir(parents=True,exist_ok=True)
    endpoints,comparison,category=routes()
    if args.public_only:
        for k in ("personal","favorites","interests"): del endpoints[k]
    cookie="" if args.public_only else authenticate(category)
    for key,path in endpoints.items():
        status,*_=get(path,cookie if key in ("personal","favorites","interests") else "")
        if status!=200: raise SystemExit(f"{key} smoke {status}")
    if args.mode=="scale":
        endpoints={k:endpoints[k] for k in ("list","keyword","distance","map","popular")}
    if args.mode in ("baseline","scale"):
        for _ in range(10 if args.mode=="baseline" else 3):
            for k,path in endpoints.items(): get(path,cookie if k in ("personal","favorites","interests") else "")
    stages={"smoke":[(1,2)],"baseline":[(1,15)]*3,"load":[(1,5),(10,15)],"stress":[(10,5),(50,10),(100,10),(200,10)],
        "spike":[(1,4),(10,5),(1,4)],"soak":[(5,180)],"scale":[(1,10)]*3}
    for i,(vu,secs) in enumerate(stages[args.mode],1):
        if not phase(args.output,f"{args.mode}-{i}-{vu}",vu,args.seconds or secs,list(endpoints.items()),cookie,args.guard,.025):
            raise SystemExit("stopped by latency, HTTP or resource guard")
