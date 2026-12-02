package com.outpick.domain.place.importer;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** Reuses saved evidence; no external requests and no blanket category-based guesses. */
public final class PlaceEnvironmentCommand {
    private static final JsonMapper JSON=JsonMapper.builder().build();
    private static final Set<String> KEYS=Set.of("environment","environmenttype","environment_type","indooroutdoor","indoor_outdoor","실내외","실내·실외");
    private static String code(String value){return switch(value.trim().toUpperCase(Locale.ROOT)){case "INDOOR","실내"->"INDOOR";case "OUTDOOR","실외","야외"->"OUTDOOR";case "BOTH","실내외","실내·실외","실내/실외"->"BOTH";default->null;};}
    private static void find(JsonNode node,Set<String> values){
        if(node.isObject()) {
            String label=node.path("field").asString(node.path("fieldName").asString(node.path("label").asString(""))).toLowerCase(Locale.ROOT);
            if(KEYS.contains(label)) {
                String value=code(node.path("value").asString(node.path("currentValue").asString(node.path("text").asString(""))));if(value!=null)values.add(value);
            }
            String site=node.path("siteType").asString("");
            if(Set.of("BEACH","NATURAL_BEACH","ROCKY_COAST","NATURAL_COAST","HARBOR","BREAKWATER","COAST","해수욕장","자연해변","암반 해안","포구","방파제").contains(site))values.add("OUTDOOR");
            for(var entry:node.properties()){
            if(KEYS.contains(entry.getKey().toLowerCase(Locale.ROOT))){String value=code(entry.getValue().isString()?entry.getValue().asString(""):entry.getValue().path("text").asString(""));if(value!=null)values.add(value);}
            find(entry.getValue(),values);
            }
        }
        else if(node.isArray())for(var child:node)find(child,values);
    }
    private static String sql(String value){return value==null?"NULL":"CONVERT(0x"+HexFormat.of().formatHex(value.getBytes(java.nio.charset.StandardCharsets.UTF_8))+" USING utf8mb4)";}
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("Output SQL path required");
        String host=System.getenv().getOrDefault("MYSQL_HOST","127.0.0.1");if(!Set.of("localhost","127.0.0.1").contains(host))throw new IllegalArgumentException("Local database only");
        String url="jdbc:mysql://"+host+":"+System.getenv().getOrDefault("MYSQL_PORT","3306")+"/"+System.getenv("MYSQL_DATABASE");
        try(var c=DriverManager.getConnection(url,System.getenv("MYSQL_USER"),System.getenv("MYSQL_PASSWORD"))){
            Map<Long,Set<String>> evidence=new HashMap<>();
            try(var q=c.createStatement();var rs=q.executeQuery("SELECT place_id,raw_evidence FROM place_import_candidate WHERE place_id IS NOT NULL AND review_status<>'REJECTED'")){
                while(rs.next())find(JSON.readTree(rs.getString(2)),evidence.computeIfAbsent(rs.getLong(1),id->new HashSet<>()));
            }
            try(var q=c.createStatement();var rs=q.executeQuery("SELECT place_id,value_json FROM place_detail_fact WHERE field_key IN ('environment','environmentType','indoorOutdoor','indoor') AND verification_status<>'REJECTED'")){
                while(rs.next()){JsonNode node=JSON.readTree(rs.getString(2));String value=node.isBoolean()&&node.asBoolean()?"INDOOR":code(node.isString()?node.asString(""):node.path("text").asString(""));if(value!=null)evidence.computeIfAbsent(rs.getLong(1),id->new HashSet<>()).add(value);}
            }
            Map<Long,String> documentNames=new HashMap<>();Map<Long,Set<String>> documentValues=new HashMap<>();
            String research=System.getenv("OUTPICK_RESEARCH_MD");
            if(research!=null&&Files.exists(Path.of(research))){
                for(String line:Files.readAllLines(Path.of(research))){
                    String[] fields=line.split("\\|",-1);if(fields.length<7||!fields[1].trim().matches("[0-9]+"))continue;
                    long id=Long.parseLong(fields[1].trim());
                    if(fields.length>=8) documentNames.put(id,fields[2].trim());
                    if(!fields[2].trim().matches("실내외 시설|실내외|실내·실외|실내 여부"))continue;
                    String text=fields[3].trim(),origin=fields[5];
                    if(!origin.matches(".*(공식|공공).*" )||origin.matches(".*(검수|과거|HISTORICAL|PARTIAL|CANDIDATE).*"))continue;
                    boolean indoor=text.contains("실내"),outdoor=text.contains("실외")||text.contains("야외");
                    if(indoor||outdoor) documentValues.computeIfAbsent(id,key->new HashSet<>()).add(indoor&&outdoor?"BOTH":indoor?"INDOOR":"OUTDOOR");
                }
            }
            Set<String> ambiguous=new HashSet<>();
            try(var q=c.createStatement();var rs=q.executeQuery("SELECT name,address FROM place GROUP BY name,address HAVING COUNT(*)>1")){while(rs.next())ambiguous.add(rs.getString(1)+"|"+rs.getString(2));}
            StringBuilder output=new StringBuilder("-- Environment values recovered from existing facility evidence; fills missing values only.\n");
            Map<String,Integer> counts=new TreeMap<>();int pending=0,conflicts=0,updated=0;
            try(var q=c.createStatement();var rs=q.executeQuery("SELECT pa.place_activity_id,p.place_id,p.name,p.address,t.name,pa.environment_type FROM place_activity pa JOIN place p ON p.place_id=pa.place_id JOIN activity_type t ON t.activity_type_id=pa.activity_type_id WHERE p.publish_status=1 AND t.name IN ('아이스스케이팅','해수욕장','스노클링','워터파크','루지','레일바이크','중력 레이싱','스키','눈썰매')")){
                while(rs.next()){
                    if(rs.getString(6)!=null&&!rs.getString(6).isBlank())continue;
                    Set<String> values=new HashSet<>(evidence.getOrDefault(rs.getLong(2),Set.of()));
                    String name=rs.getString(3),type=rs.getString(5);
                    if(ambiguous.contains(name+"|"+rs.getString(4))){conflicts++;continue;}
                    String documentName=documentNames.get(rs.getLong(2));
                    if(documentName!=null&&documentName.replaceAll("[\\s()（）·]","").equals(name.replaceAll("[\\s()（）·]",""))) values.addAll(documentValues.getOrDefault(rs.getLong(2),Set.of()));
                    if("해수욕장".equals(type))values.add("OUTDOOR"); // An actual beach is an outdoor geographic facility.
                    if("아이스스케이팅".equals(type)&&name.matches(".*실내\\s*(빙상|아이스|스케이트).*"))values.add("INDOOR");
                    if(values.size()!=1){if(values.size()>1)conflicts++;else pending++;continue;}
                    String value=values.iterator().next();
                    output.append("UPDATE place_activity pa JOIN place p ON p.place_id=pa.place_id JOIN activity_type t ON t.activity_type_id=pa.activity_type_id SET pa.environment_type=").append(sql(value)).append(" WHERE p.name=").append(sql(name)).append(" AND p.address <=> ").append(sql(rs.getString(4))).append(" AND t.name=").append(sql(type)).append(" AND (pa.environment_type IS NULL OR TRIM(pa.environment_type)='') AND (SELECT COUNT(*) FROM place p2 WHERE p2.name=").append(sql(name)).append(" AND p2.address <=> ").append(sql(rs.getString(4))).append(")=1;\n");
                    updated++;counts.merge(type+":"+value,1,Integer::sum);
                }
            }
            Files.writeString(Path.of(args[0]),output);System.out.println("planned="+updated+", pending="+pending+", conflicting="+conflicts+", breakdown="+counts);
        }
    }
}
