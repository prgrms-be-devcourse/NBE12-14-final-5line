"""Run actual recommendation query, and two representative search predicate plans on fixtures."""
import json,re,sys,pathlib
from dbprobe import sql
src=pathlib.Path(sys.argv[1])/'backend/src/main/java/com/outpick/domain/place'
code=(src/'service/RecommendationService.java').read_text()
query=code.split('String sql="""')[1].split('"""')[0]
policy=(src/'service/PlaceFilterService.java').read_text()
def allowed(name):
    return ','.join("'"+x+"'" for x in re.findall(r'"([^"]+)"',policy.split(name+' = java.util.Set.of(')[1].split(');')[0]))
types=allowed('PUBLIC_ACTIVITY_TYPES')
cats=allowed('PUBLIC_CATEGORIES')
params=dict(ids="-1",publicNames=types,filter="NULL",lat="NULL",lng="NULL",season="'WINTER'",dw=".4",ow=".2",pw=".1",limit="10")
query=re.sub(r":(\w+)",lambda m:params[m[1]],query)
eligible=f"EXISTS (SELECT 1 FROM place_activity pa JOIN activity_type t USING(activity_type_id) JOIN activity_category c USING(activity_category_id) WHERE pa.place_id=p.place_id AND t.name IN ({types}) AND c.name IN ({cats}))"
queries={"recommendation_exact":query,"keyword_count_equivalent":f"SELECT COUNT(*) FROM place p WHERE publish_status=1 AND (name LIKE '%리조트%' OR name_alias LIKE '%리조트%') AND {eligible}",
"map_count_equivalent":f"SELECT COUNT(*) FROM place p WHERE publish_status=1 AND latitude BETWEEN 37 AND 38 AND longitude BETWEEN 127 AND 129 AND {eligible}"}
out=pathlib.Path(sys.argv[2])
(out/'explain.json').write_text(json.dumps({k:sql("EXPLAIN ANALYZE "+q) for k,q in queries.items()},ensure_ascii=False,indent=2))
