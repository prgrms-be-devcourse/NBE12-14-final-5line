"""Local generated identities, normal CSRF and cookies. Use only after disposable fixtures."""
from bench import URL,PREFIX,NoRedirect,get
from dbprobe import sql,measure
import concurrent.futures as cf, http.cookiejar,json,secrets,pathlib,time,urllib.request,urllib.error,sys,threading
out=pathlib.Path(sys.argv[1]);out.mkdir(exist_ok=True,parents=True)
assert sql("SELECT DATABASE()")=="outpick_perf"
jar=http.cookiejar.CookieJar()
client=urllib.request.build_opener(urllib.request.ProxyHandler({}),NoRedirect(),urllib.request.HTTPCookieProcessor(jar))
def request(path,method="GET",data=None,headers=None):
    req=urllib.request.Request(URL+PREFIX+path,method=method,headers=headers or {},data=None if data is None else json.dumps(data).encode())
    start=time.perf_counter()
    try:
        with client.open(req,timeout=10) as r:return r.status,r.read(),(time.perf_counter()-start)*1000
    except urllib.error.HTTPError as e:return e.code,b'',(time.perf_counter()-start)*1000
def csrf():
    status,body,_=request('/auth/csrf');assert status==200
    t=json.loads(body);return {'Content-Type':'application/json',t['headerName']:t['token']}
suffix=secrets.token_hex(6)
creds=dict(email='bench-admin-'+suffix+'@example.invalid',password=secrets.token_urlsafe(24))
res={}
def save_call(key,path,data):
    status,_,ms=request(path,'POST',data,csrf())
    res[key]=dict(status=status,ms=ms)
    assert 200<=status<300,(path,status)
save_call('signup','/auth/signup',dict(creds,nickname='bench-admin-'+suffix))
assert sql("UPDATE user SET role='ADMIN' WHERE email='"+creds['email']+"' AND nickname='bench-admin-"+suffix+"'; SELECT ROW_COUNT()")=="1"
save_call('login','/auth/login',creds)
save_call('rotate','/auth/refresh',{})
ck='; '.join(c.name+'='+c.value for c in jar if c.name=='outpick_access')
res['admin_queue']=measure('queue',['/admin/place-operating-changes'],ck)
condition="place_id=100003"
cid=sql("INSERT INTO place_operating_change_candidate(place_id,field_name,new_value,previous_source_url,new_source_url,values_hash) VALUES(100003,'operatingHours','fixture','https://example.invalid','https://example.invalid',UNHEX(SHA2(UUID(),256)));SELECT LAST_INSERT_ID()")
barrier=threading.Barrier(2); headers=csrf()
def review(_):
    barrier.wait()
    status,_,ms=request('/admin/place-operating-changes/'+str(int(cid))+'/resolution','PATCH',dict(decision='REJECTED',reason='fixture'),headers)
    return dict(status=status,ms=ms)
with cf.ThreadPoolExecutor(max_workers=2) as pool:res['two_reviews']=list(pool.map(review,range(2)))
res['resolved_rows']=int(sql("SELECT COUNT(*) FROM place_operating_change_candidate WHERE candidate_id="+str(int(cid))+" AND resolved_at IS NOT NULL"))
res['review_sizes']={}
for i in (100001,100005,100020):
    path='/places/'+str(i)+'/reviews'
    size=len(json.loads(get(path)[3]))
    res['review_sizes'][str(size)]=[measure('review_'+str(size),[path],'') for _ in range(3)]
res['locks']=sql("SHOW GLOBAL STATUS WHERE Variable_name IN ('Innodb_deadlocks','Innodb_row_lock_waits','Innodb_row_lock_time','Max_used_connections')").splitlines()
(out/'operations.json').write_text(json.dumps(res,indent=2))
