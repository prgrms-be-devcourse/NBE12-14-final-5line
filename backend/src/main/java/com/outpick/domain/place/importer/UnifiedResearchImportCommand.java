package com.outpick.domain.place.importer;

import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.regex.*;
import java.security.MessageDigest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Local-only, repeatable import of the supplied final research. Never merges or deletes places. */
public final class UnifiedResearchImportCommand {
    private static final JsonMapper JSON=JsonMapper.builder().build();
    private static final String[] ORDER={"SKI","LUGE_RAILBIKE","SNOW_SLED","WATERPARK","ICE_SKATING","SNORKELING","BEACH"};
    private static final LocalDate TODAY=LocalDate.of(2026,11,28);
    private static final Map<String,String> KEYS=new LinkedHashMap<>();
    static {
        String[][] pairs={{"공식 시설명","officialName"},{"도로명주소","address"},{"위도·경도","coordinates"},{"전화번호","phone"},{"공식 홈페이지","homepage"},{"대표 이미지","image"},{"시설 소개","description"},
            {"운영시간","operatingHours"},{"자유 스케이팅 시간","freeSkatingHours"},{"운영 시즌","season"},{"스키 운영 시즌","season"},{"개장일","openingDate"},{"폐장일","closingDate"},{"주차장·편의시설","facilities"},{"휴무일","restDays"},{"예약 필요 여부","booking"},
            {"리프트권","liftPrices"},{"장비 대여료","equipmentRental"},{"스키 장비 대여","equipmentRental"},{"기본 입장료","admissionPrice"},{"성인 요금","adultPrice"},{"청소년 요금","youthPrice"},{"어린이 요금","childPrice"},{"평일 요금","weekdayPrice"},{"주말 요금","weekendPrice"},{"공휴일 요금","holidayPrice"},{"시간별 요금","hourlyPrice"},{"횟수별 요금","ridePrices"},{"인원별 요금","passengerPrices"},{"이용권 종류·적용 조건","ticketConditions"},{"필수 추가 비용","mandatoryExtraCost"},
            {"이용 횟수","useCount"},{"탑승 인원","passengerCount"},{"탑승 이용시간","duration"},{"탑승 제한","restrictions"},{"스케이팅 이용 제한","restrictions"},{"연령·신장 제한","restrictions"},{"이용 제한","restrictions"},{"눈썰매 장비","equipment"},{"이동시설","movingFacilities"},
            {"해수욕장 개장 기간","season"},{"화장실","restroom"},{"샤워장","showers"},{"안전시설","safetyFacilities"},{"현장 위험요소","siteRisks"},{"입수 통제 이력","entryRestrictionHistory"}};
        for(String[] pair:pairs)KEYS.put(pair[0],pair[1]);
    }
    private record Observation(String ids,String field,String value,String source,String grade){}
    private record Patch(long place,String field,String value,String source,String kind,LocalDate checked,String grade,boolean cache){}
    private static final class Stats {
        Set<String> existing=new HashSet<>(),cache=new HashSet<>(),applied=new HashSet<>(),held=new HashSet<>(),excluded=new HashSet<>();
    }
    private static Connection db;
    private static final Map<String,Set<Long>> TARGETS=new HashMap<>();
    private static String env(String key){String value=System.getenv(key);if(value==null||value.isBlank())throw new IllegalArgumentException(key+" required");return value;}
    private static String str(Object value){return value==null?"":value.toString();}
    private static String clean(String value){return value.replaceAll("<[^>]*>"," ").replace("&nbsp;"," ").trim();}
    private static String norm(String value){return clean(value).replaceAll("[\\s,·:：–—-]","").toLowerCase(Locale.ROOT);}
    private static String hash(String value)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}
    private static List<Map<String,Object>> rows(String sql,Object... args)throws Exception{
        try(var q=db.prepareStatement(sql)){for(int i=0;i<args.length;i++)q.setObject(i+1,args[i]);try(var rs=q.executeQuery()){var out=new ArrayList<Map<String,Object>>();var meta=rs.getMetaData();while(rs.next()){var row=new LinkedHashMap<String,Object>();for(int i=1;i<=meta.getColumnCount();i++)row.put(meta.getColumnLabel(i),rs.getObject(i));out.add(row);}return out;}}
    }
    private static List<String> split(String line){return Arrays.stream(line.substring(1,line.lastIndexOf('|')).split("(?<!\\\\)\\|",-1)).map(String::trim).toList();}
    private static Map<String,List<Observation>> parse(Path input,Map<Long,String> names)throws Exception{
        Map<String,List<Observation>> result=new LinkedHashMap<>();for(String key:ORDER)result.put(key,new ArrayList<>());
        String category="",section="";
        for(String line:Files.readAllLines(input)){
            Matcher heading=Pattern.compile("^## .+ \\(([A-Z_]+)\\)$").matcher(line);
            if(heading.matches()){category=heading.group(1);section="";}
            if(line.startsWith("### "))section=line.substring(4,5);
            if(!result.containsKey(category)||!line.startsWith("|")||line.lastIndexOf('|')<1)continue;
            var c=split(line);
            if(section.equals("B")&&c.size()>=2&&c.get(0).matches("[0-9]+")){long id=Long.parseLong(c.get(0));names.put(id,c.get(1));TARGETS.computeIfAbsent(category,k->new HashSet<>()).add(id);}
            if(section.equals("A")&&c.size()==5&&c.get(0).matches("[0-9, /·、]+"))result.get(category).add(new Observation(c.get(0),c.get(1),clean(c.get(2)),c.get(3),c.get(4)));
        }
        return result;
    }
    private static boolean allowed(String category,String field){
        if(!KEYS.containsKey(field))return false;
        if(Set.of("SNORKELING","BEACH").contains(category)){
            Set<String> common=Set.of("공식 시설명","도로명주소","위도·경도","대표 이미지","시설 소개","주차장·편의시설","현장 위험요소","입수 통제 이력");
            return common.contains(field)||(category.equals("BEACH")&&Set.of("개장일","폐장일","해수욕장 개장 기간","화장실","샤워장","안전시설").contains(field));
        }
        if(category.equals("ICE_SKATING")&&Set.of("장비 대여료","스케이트 대여","운영 시즌").contains(field))return false;
        if(category.equals("WATERPARK")&&field.contains("장비 대여"))return false;
        return true;
    }
    private static String source(String raw){Matcher m=Pattern.compile("https?://[^\\s;]+",Pattern.CASE_INSENSITIVE).matcher(raw);return m.find()?m.group():"";}
    private static boolean qualified(Observation o){
        String g=o.grade().toLowerCase(Locale.ROOT),v=o.value();
        if(g.matches("(?s).*(historical|partial|candidate|reuse|review|secondary|2차|과거|지난|후보|충돌|검수|링크만|간접).*"))return false;
        if(v.matches("(?s).*(미확인|확인 필요|확인필요|확인 전|현재 가격.*아님|과거|지난 시즌|재확인|이전 시즌).*"))return false;
        return !source(o.source()).isBlank()&&(g.contains("official")||g.contains("공식")||g.contains("공공기관")||g.contains("public"))&&!v.isBlank();
    }
    private static boolean isPrice(String field){return field.matches(".*(요금|입장료|리프트권|대여료|스키 장비 대여|이용권 종류·적용 조건|필수 추가 비용).*");}
    private static boolean invalidPrice(Observation o){
        if(!isPrice(o.field()))return false;
        if(!o.value().matches("(?s).*(?:[0-9]|무료).*")||o.value().matches("(?s).*(미공개|미게시|가격표.*안내|금액.*확인).*"))return true;
        if(o.value().matches("(?s).*(할인|쿠폰|제휴|특가|프로모션|회원가|인터넷 회원|패키지|시즌권 판매|시즌권:).*"))return true;
        Matcher m=Pattern.compile("20\\d{2}-\\d{2}-\\d{2}").matcher(o.value());var dates=new ArrayList<LocalDate>();
        while(m.find())try{dates.add(LocalDate.parse(m.group()));}catch(Exception ignored){}
        return dates.size()>=2&&dates.getLast().isBefore(TODAY);
    }
    private static List<String> existing(long id,String key)throws Exception{
        var result=new ArrayList<String>();
        var p=rows("SELECT * FROM place WHERE place_id=?",id).getFirst();
        String col=switch(key){case "officialName"->"name";case "address"->"address";case "homepage"->"homepage";case "description"->"introduce";default->null;};
        if(col!=null&&!str(p.get(col)).isBlank())result.add(str(p.get(col)));
        if(key.equals("coordinates")&&p.get("latitude")!=null&&p.get("longitude")!=null)result.add(p.get("latitude")+","+p.get("longitude"));
        for(var f:rows("SELECT value_json FROM place_detail_fact WHERE place_id=? AND field_key=? AND verification_status<>'REJECTED'",id,key)){
            JsonNode value=JSON.readTree(str(f.get("value_json")));result.add(value.isObject()?value.path("text").asString(value.toString()):value.asString(value.toString()));
        }
        String op=switch(key){case "phone"->"contact_phone";case "operatingHours"->"operating_hours";case "restDays"->"rest_days";case "admissionPrice"->"fee_info";default->null;};
        if(op!=null)for(var o:rows("SELECT "+op+" value FROM place_operating_info WHERE place_id=?",id))if(!str(o.get("value")).isBlank())result.add(str(o.get("value")));
        Map<String,List<String>> aliases=Map.of("freeSkatingHours",List.of("publicSkating","publicHours","weekdaySessions","weekendSessions"),"season",List.of("operatingSeason","seasonal","seasonStart","seasonEnd"),"restrictions",List.of("admissionRule","otherRestrictions","requiredEquipment"),"equipmentRental",List.of("equipmentDailyPrice"));
        for(String alias:aliases.getOrDefault(key,List.of()))for(var f:rows("SELECT value_json FROM place_detail_fact WHERE place_id=? AND field_key=? AND verification_status<>'REJECTED'",id,alias)){
            JsonNode value=JSON.readTree(str(f.get("value_json")));result.add(value.isObject()?value.path("text").asString(value.toString()):value.asString(value.toString()));
        }
        if(Set.of("admissionPrice","adultPrice","youthPrice","childPrice","weekdayPrice","weekendPrice","holidayPrice","equipmentRental").contains(key)){
            for(var price:rows("SELECT * FROM place_price WHERE place_id=? AND verification_status<>'REJECTED' AND price_basis='NORMAL'",id)){
                boolean matches=switch(key){case "admissionPrice"->"ADMISSION".equals(price.get("price_kind"));case "equipmentRental"->"RENTAL".equals(price.get("price_kind"));case "adultPrice"->"ADULT".equals(price.get("age_band"));case "youthPrice"->"YOUTH".equals(price.get("age_band"));case "childPrice"->"CHILD".equals(price.get("age_band"));case "weekdayPrice"->"WEEKDAY".equals(price.get("day_type"));case "weekendPrice"->"WEEKEND".equals(price.get("day_type"));default->"HOLIDAY".equals(price.get("day_type"));};
                if(matches)result.add(str(price.get("raw_price_text")).isBlank()?str(price.get("amount_krw"))+"원":str(price.get("raw_price_text")));
            }
        }
        if(key.equals("image"))for(var image:rows("SELECT url FROM place_representative_image WHERE place_id=?",id))result.add(str(image.get("url")));
        return result;
    }
    private static boolean putFact(Patch patch)throws Exception{
        String content=JSON.writeValueAsString(Map.of("text",patch.value(),"researchGrade",patch.grade(),"researchStatus","PROVIDED_OFFICIAL_VALUE","importOrigin",patch.cache()?"EXISTING_CACHE":"UNIFIED_RESEARCH_20261128"));
        String key=hash(patch.place()+"|"+patch.field()+"|"+patch.source()+"|"+norm(patch.value()));
        try(var q=db.prepareStatement("INSERT INTO place_detail_fact(place_id,field_key,value_json,source_kind,source_url,checked_at,verification_status,evidence_key) SELECT ?,?,?,?,?,?,'NEEDS_REVIEW',? WHERE NOT EXISTS(SELECT 1 FROM place_detail_fact WHERE evidence_key=?)")){
            Object[] args={patch.place(),patch.field(),content,patch.kind(),patch.source(),patch.checked()==null?null:patch.checked().atStartOfDay(),key,key};for(int i=0;i<args.length;i++)q.setObject(i+1,args[i]);return q.executeUpdate()>0;
        }
    }
    private static void fillBasic(Patch patch)throws Exception{
        String col=switch(patch.field()){case "address"->"address";case "description"->"introduce";case "homepage"->"homepage";default->null;};
        if(col==null)return;
        if(col.equals("address")&&(patch.value().length()>100||!patch.value().matches(".*(로|길).*")))return;
        if(col.equals("homepage")&&(!patch.value().matches("https?://[^\\s<>]+")||patch.value().length()>100))return;
        try(var q=db.prepareStatement("UPDATE place SET "+col+"=? WHERE place_id=? AND ("+col+" IS NULL OR TRIM("+col+")='')")){q.setString(1,patch.value());q.setLong(2,patch.place());q.executeUpdate();}
    }
    private static boolean putPrice(Patch patch,String label)throws Exception{
        if(!isPrice(label))return false;
        String value=patch.value();Matcher money=Pattern.compile("(?<![0-9])([0-9]{1,3}(?:,[0-9]{3})+|[0-9]{3,7})\\s*원").matcher(value);
        var amounts=new ArrayList<Integer>();while(money.find())amounts.add(Integer.parseInt(money.group(1).replace(",","")));
        if(amounts.isEmpty()&&!value.contains("무료"))return false;
        Integer amount=value.matches("^[0-9][0-9,]*\\s*원$")&&amounts.size()==1?amounts.getFirst():null;boolean free=value.matches("무료\\s*(?:입장)?");if(free)amount=0;
        String kind=label.contains("대여")?"RENTAL":"ADMISSION";
        String age=label.startsWith("성인")?"ADULT":label.startsWith("청소년")?"YOUTH":label.startsWith("어린이")?"CHILD":null;
        String day=label.startsWith("평일")?"WEEKDAY":label.startsWith("주말")?"WEEKEND":label.startsWith("공휴일")?"HOLIDAY":null;
        String key=hash("research-price|"+patch.place()+"|"+patch.field()+"|"+patch.source()+"|"+norm(value));
        try(var q=db.prepareStatement("INSERT INTO place_price(place_id,price_kind,price_basis,ticket_name,age_band,day_type,amount_krw,free_of_charge,raw_price_text,source_kind,source_url,checked_at,verification_status,evidence_key) SELECT ?,?,'NORMAL',?,?,?,?,?,?,?,?,?,'NEEDS_REVIEW',? WHERE NOT EXISTS(SELECT 1 FROM place_price WHERE evidence_key=?)")){
            Object[] args={patch.place(),kind,label,age,day,amount,free,value,patch.kind(),patch.source(),patch.checked()==null?null:patch.checked().atStartOfDay(),key,key};for(int i=0;i<args.length;i++)q.setObject(i+1,args[i]);return q.executeUpdate()>0;
        }
    }
    private static void recoverCache(long id,JsonNode cache,Stats stats,boolean apply)throws Exception{
        var found=rows("SELECT * FROM place WHERE place_id=?",id);if(found.size()!=1)return;
        Map<String,List<Patch>> choices=new LinkedHashMap<>();
        for(var candidate:rows("SELECT candidate_id,content_id,raw_evidence FROM place_import_candidate WHERE place_id=?",id)){
            String contentId=str(candidate.get("content_id"));if(contentId.isBlank())continue;
            JsonNode evidence=JSON.readTree(str(candidate.get("raw_evidence")));
            List<JsonNode> records=new ArrayList<>();
            for(String part:List.of("common","intro","details"))for(JsonNode item:evidence.path("apiSource").path(part))records.add(item);
            for(String endpoint:List.of("detailCommon2","detailIntro2","detailInfo2")){
                JsonNode response=cache.path(str(candidate.get("candidate_id"))).path("responses").path(endpoint);
                JsonNode items=response.isArray()?response:response.path("response").path("body").path("items").path("item");
                if(items.isArray())items.forEach(records::add);else if(items.isObject())records.add(items);
            }
            for(JsonNode item:records){
                if(!contentId.equals(item.path("contentid").asString("")))continue;
                for(var pair:Map.of("addr1","address","overview","description","homepage","homepage","tel","phone","usetime","operatingHours","usetimeleports","operatingHours","restdate","restDays","restdateleports","restDays").entrySet()){
                    String value=clean(item.path(pair.getKey()).asString(""));if(value.isBlank())continue;
                    Patch patch=new Patch(id,pair.getValue(),value,"https://www.data.go.kr/data/15101578/openapi.do","TOUR_API",null,"EXISTING_TOUR_API_RESPONSE; current validity unverified",true);
                    choices.computeIfAbsent(pair.getValue(),k->new ArrayList<>()).add(patch);
                }
            }
        }
        for(var entry:choices.entrySet()){
            if(!existing(id,entry.getKey()).isEmpty())continue;
            Map<String,Patch> unique=new LinkedHashMap<>();entry.getValue().forEach(patch->unique.putIfAbsent(norm(patch.value()),patch));
            if(unique.size()!=1){stats.held.add(id+"|"+entry.getKey());continue;}
            Patch patch=unique.values().iterator().next();
            if(!apply||putFact(patch)){if(apply)fillBasic(patch);stats.cache.add(id+"|"+entry.getKey());}
        }
    }
    private static List<String> requiredValues(long id,String key)throws Exception{
        String column=switch(key){case "officialName"->"name";case "address"->"address";case "description"->"introduce";case "homepage"->"homepage";default->null;};
        if(column!=null){var found=rows("SELECT "+column+" value FROM place WHERE place_id=?",id);return found.isEmpty()||str(found.getFirst().get("value")).isBlank()?List.of():List.of(str(found.getFirst().get("value")));}
        return existing(id,key);
    }
    private static Set<String> required(String category){
        Set<String> keys=new LinkedHashSet<>(List.of("officialName","address","coordinates","image","description"));
        if(!Set.of("SNORKELING","BEACH").contains(category))keys.addAll(List.of("phone","homepage"));
        switch(category){
            case "SKI"->keys.addAll(List.of("operatingHours","season","liftPrices","equipmentRental","facilities"));
            case "LUGE_RAILBIKE"->keys.addAll(List.of("admissionPrice","passengerCount","duration","restrictions"));
            case "SNOW_SLED"->keys.addAll(List.of("operatingHours","season","admissionPrice","equipment","restrictions","facilities"));
            case "WATERPARK"->keys.addAll(List.of("admissionPrice","operatingHours","season","facilities"));
            case "ICE_SKATING"->keys.addAll(List.of("admissionPrice","freeSkatingHours","restrictions","facilities"));
            case "BEACH"->keys.addAll(List.of("openingDate","closingDate"));
            default->{}
        }
        return keys;
    }
    public static void main(String[] args)throws Exception{
        if(args.length<2||args.length>3)throw new IllegalArgumentException("research.md raw_api_data.json [--apply]");boolean apply=args.length==3&&args[2].equals("--apply");
        String host=System.getenv().getOrDefault("MYSQL_HOST","127.0.0.1");if(!Set.of("localhost","127.0.0.1").contains(host))throw new IllegalArgumentException("Local database only");
        Map<Long,String> names=new HashMap<>();var groups=parse(Path.of(args[0]),names);
        JsonNode rawCache=JSON.readTree(Files.readString(Path.of(args[1])));
        if(groups.values().stream().mapToInt(List::size).sum()!=3142||names.size()!=680)throw new IllegalStateException("Unexpected document structure or target count");
        try(var connection=DriverManager.getConnection("jdbc:mysql://"+host+":"+System.getenv().getOrDefault("MYSQL_PORT","3306")+"/"+env("MYSQL_DATABASE"),env("MYSQL_USER"),env("MYSQL_PASSWORD"))){
            db=connection;db.setReadOnly(!apply);db.setAutoCommit(false);
            for(String category:ORDER){
                Stats stats=new Stats();Map<String,List<Observation>> byField=new LinkedHashMap<>();Set<Long> targets=new HashSet<>(TARGETS.getOrDefault(category,Set.of()));
                for(Observation o:groups.get(category)){
                    String[] ids=o.ids().split("[, /·、]+");if(ids.length!=1){for(String id:ids)stats.held.add(id+"|"+o.field());continue;}
                    long id=Long.parseLong(ids[0]);targets.add(id);String fieldKey=id+"|"+o.field();
                    if(!allowed(category,o.field())){stats.excluded.add(fieldKey);continue;}
                    byField.computeIfAbsent(id+"|"+KEYS.get(o.field()),k->new ArrayList<>()).add(o);
                }
                try{
                    for(long id:targets)recoverCache(id,rawCache,stats,apply);
                    for(var entry:byField.entrySet()){
                        long id=Long.parseLong(entry.getKey().split("\\|",2)[0]);var found=rows("SELECT name FROM place WHERE place_id=?",id);
                        if(found.size()!=1||!norm(str(found.getFirst().get("name"))).equals(norm(names.getOrDefault(id,"")))){stats.held.add(entry.getKey());continue;}
                        List<Observation> qualified=entry.getValue().stream().filter(UnifiedResearchImportCommand::qualified).filter(o->!invalidPrice(o)).toList();
                        if(qualified.isEmpty()){stats.held.add(entry.getKey());continue;}
                        var unique=new LinkedHashMap<String,Observation>();qualified.forEach(o->unique.putIfAbsent(norm(o.value()),o));
                        String field=KEYS.get(qualified.getFirst().field());var old=existing(id,field);
                        if(unique.size()!=1){stats.held.add(entry.getKey());continue;}
                        Observation o=unique.values().iterator().next();
                        if(old.stream().anyMatch(v->norm(v).equals(norm(o.value())))){stats.existing.add(entry.getKey());continue;}
                        if(!old.isEmpty()){stats.held.add(entry.getKey());continue;}
                        // Never apply copied coordinates/images without source identity and rights verification.
                        if(Set.of("coordinates","image","officialName").contains(field)){stats.held.add(entry.getKey());continue;}
                        Matcher date=Pattern.compile("20\\d{2}-\\d{2}-\\d{2}").matcher(o.grade());LocalDate checked=date.find()?LocalDate.parse(date.group()):null;
                        String kind=o.grade().toLowerCase(Locale.ROOT).contains("public")||o.grade().contains("공공기관")?"OFFICIAL_PUBLIC_DATA":"OFFICIAL_WEBSITE";
                        Patch patch=new Patch(id,field,o.value(),source(o.source()),kind,checked,o.grade(),false);
                        if(apply){boolean changed=putFact(patch);if(changed){fillBasic(patch);putPrice(patch,o.field());stats.applied.add(entry.getKey());}else stats.existing.add(entry.getKey());}
                        else stats.applied.add(entry.getKey());
                    }
                    if(apply)db.commit();else db.rollback();
                }catch(Exception error){db.rollback();throw error;}
                int missing=0;for(long id:targets)for(String key:required(category))if(requiredValues(id,key).isEmpty())missing++;
                Map<String,Object> summary=new LinkedHashMap<>();summary.put("missingRequiredFields",missing);summary.putAll(Map.of("category",category,"targets",targets.size(),"existing",stats.existing.size(),"cacheApplied",stats.cache.size(),"newFields",stats.applied.size(),"heldFields",stats.held.size(),"excludedFields",stats.excluded.size(),"apply",apply));System.out.println(JSON.writeValueAsString(summary));
            }
        }
    }
}
