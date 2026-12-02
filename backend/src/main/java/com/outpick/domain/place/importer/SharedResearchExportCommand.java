package com.outpick.domain.place.importer;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
/** Exports only accepted research evidence; no credentials or user tables. */
public final class SharedResearchExportCommand {
 static String lit(Object v){if(v instanceof Boolean b)return b?"1":"0";return v==null?"NULL":"CONVERT(0x"+HexFormat.of().formatHex(v.toString().getBytes(StandardCharsets.UTF_8))+" USING utf8mb4)";}
 public static void main(String[] args)throws Exception{
  String host=System.getenv().getOrDefault("MYSQL_HOST","127.0.0.1");if(!Set.of("127.0.0.1","localhost").contains(host))throw new IllegalArgumentException("Local only");
  try(var c=DriverManager.getConnection("jdbc:mysql://"+host+":"+System.getenv().getOrDefault("MYSQL_PORT","3306")+"/"+System.getenv("MYSQL_DATABASE"),System.getenv("MYSQL_USER"),System.getenv("MYSQL_PASSWORD"))){
   c.setReadOnly(true);var sql=new StringBuilder("-- Accepted final research and existing cache only. V36 candidate identity mapping; preserves existing values.\n-- Review state is retained. No user data, API keys, or historic seed included.\n");int facts=0,prices=0;
   String origin="JSON_UNQUOTE(JSON_EXTRACT(f.value_json,'$.importOrigin')) IN ('UNIFIED_RESEARCH_20261128','EXISTING_CACHE')";
   try(var q=c.createStatement();var rs=q.executeQuery("SELECT f.*,p.name,c.candidate_id FROM place_detail_fact f JOIN place p ON p.place_id=f.place_id JOIN place_import_candidate c ON c.candidate_id=(SELECT MIN(c2.candidate_id) FROM place_import_candidate c2 WHERE c2.place_id=f.place_id) WHERE "+origin+" ORDER BY f.fact_id")){
    while(rs.next()){
     String candidate=rs.getString("candidate_id"),name=rs.getString("name"),field=rs.getString("field_key"),value=rs.getString("value_json");
     sql.append("SET @research_place=(SELECT CASE WHEN COUNT(DISTINCT c.place_id)=1 THEN MIN(c.place_id) END FROM place_import_candidate c JOIN place p ON p.place_id=c.place_id WHERE c.candidate_id=").append(lit(candidate)).append(" AND p.name=").append(lit(name)).append(");\n");
     sql.append("INSERT INTO place_detail_fact(place_id,field_key,value_json,source_kind,source_url,checked_at,verification_status,evidence_key) SELECT @research_place,").append(lit(field)).append(",CAST(").append(lit(value)).append(" AS JSON),").append(lit(rs.getString("source_kind"))).append(',').append(lit(rs.getString("source_url"))).append(',').append(lit(rs.getObject("checked_at"))).append(",'NEEDS_REVIEW',SHA2(CONCAT('shared-final|',@research_place,'|',").append(lit(rs.getString("evidence_key"))).append("),256) WHERE @research_place IS NOT NULL AND NOT EXISTS(SELECT 1 FROM place_detail_fact WHERE place_id=@research_place AND field_key=").append(lit(field)).append(");\n");
     String column=switch(field){case "address"->"address";case "description"->"introduce";case "homepage"->"homepage";default->null;};
     if(column!=null){var node=tools.jackson.databind.json.JsonMapper.builder().build().readTree(value);String text=node.path("text").asString("");boolean ok=!text.isBlank();if(field.equals("address"))ok&=text.length()<=100&&(text.contains("로")||text.contains("길"));if(field.equals("homepage"))ok&=text.length()<=100&&text.matches("https?://[^\\s]+");if(ok)sql.append("UPDATE place SET ").append(column).append('=').append(lit(text)).append(" WHERE place_id=@research_place AND (").append(column).append(" IS NULL OR TRIM(").append(column).append(")='');\n");}
     facts++;
    }
   }
   try(var q=c.createStatement();var rs=q.executeQuery("SELECT pp.*,p.name,c.candidate_id FROM place_price pp JOIN place p ON p.place_id=pp.place_id JOIN place_import_candidate c ON c.candidate_id=(SELECT MIN(c2.candidate_id) FROM place_import_candidate c2 WHERE c2.place_id=pp.place_id) WHERE EXISTS(SELECT 1 FROM place_detail_fact f WHERE f.place_id=pp.place_id AND "+origin+" AND JSON_UNQUOTE(JSON_EXTRACT(f.value_json,'$.text'))=pp.raw_price_text AND f.source_url=pp.source_url) ORDER BY pp.price_id")){
    while(rs.next()){
     sql.append("SET @research_place=(SELECT CASE WHEN COUNT(DISTINCT c.place_id)=1 THEN MIN(c.place_id) END FROM place_import_candidate c JOIN place p ON p.place_id=c.place_id WHERE c.candidate_id=").append(lit(rs.getString("candidate_id"))).append(" AND p.name=").append(lit(rs.getString("name"))).append(");\n");
     var columns=new ArrayList<String>();var values=new ArrayList<String>();var md=rs.getMetaData();for(int i=1;i<=md.getColumnCount();i++){String col=md.getColumnLabel(i);if(Set.of("price_id","name","candidate_id","place_id","evidence_key").contains(col))continue;columns.add(col);values.add(lit(rs.getObject(i)));}
     String key="SHA2(CONCAT('shared-final-price|',@research_place,'|',"+lit(rs.getString("evidence_key"))+"),256)";
     sql.append("INSERT INTO place_price(place_id,").append(String.join(",",columns)).append(",evidence_key) SELECT @research_place,").append(String.join(",",values)).append(',').append(key).append(" WHERE @research_place IS NOT NULL AND NOT EXISTS(SELECT 1 FROM place_price WHERE place_id=@research_place AND raw_price_text=").append(lit(rs.getString("raw_price_text"))).append(" AND source_url <=> ").append(lit(rs.getString("source_url"))).append(");\n");prices++;
    }
   }
   Files.writeString(Path.of(args[0]),sql);System.out.println("shared facts="+facts+", prices="+prices);
  }
 }
}
