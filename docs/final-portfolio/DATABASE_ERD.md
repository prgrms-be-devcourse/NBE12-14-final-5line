# 데이터베이스 ERD · Flyway V64

최종 후보의 마이그레이션을 빈 MySQL 8.4.13에 실행했다. Flyway 64개 적용·검증 후 information_schema에서 기본 테이블 45개, 뷰 3개, 외래 키 제약 51개를 읽었다. 아래에는 업무 데이터 값 없이 구조만 수록했다.

도식은 자식 테이블이 속한 영역에 실제 FK를 한 번씩 표시한다. 왼쪽은 부모, 오른쪽은 자식이다. 원은 선택 관계, 갈퀴는 복수 가능을 뜻한다. 복합 FK는 하나의 선이다. 제약이 없는 테이블과 파생 뷰는 목록에 포함한다. 키의 의미가 특별한 경우는 마지막 절에서 설명한다.

## 장소·분류·해양 규정

```mermaid
erDiagram
  region |o--o{ region : "parent_region_id"
  activity_category ||--o{ activity_type : "activity_category_id"
  region ||--o{ place : "region_id"
  place ||--o{ place_activity : "place_id"
  activity_type ||--o{ place_activity : "activity_type_id"
  place_activity ||--o{ place_activity_season : "place_activity_id"
  place ||--o{ place_duplicate_alias : "canonical_place_id"
  place ||--o| place_duplicate_alias : "duplicate_place_id"
  place ||--o| place_representative_image : "place_id"
  fishery_resource ||--o{ fishery_protection_rule : "resource_id"
  snorkeling_allowed_place
```

| 테이블 또는 뷰 | 역할 | 기본 키 | 주요 열 |
| --- | --- | --- | --- |
| `region` | 상위 지역을 참조하는 지역 코드와 명칭 | region_id | parent_region_id, code, name |
| `activity_category` | 공개 정책과 회원 관심 종목의 대분류 | activity_category_id | name |
| `activity_type` | 대분류 안의 세부 액티비티 | activity_type_id | activity_category_id, name |
| `place` | 장소의 대표 ID, 주소·좌표, 공개·운영 상태와 버전 | place_id | region_id, name, name_alias, introduce, address, latitude, longitude, homepage, publish_status, operation_status, version, reviewed_at |
| `place_activity` | 장소와 세부 종목의 연결 및 해당 활동의 실내외 구분 | place_activity_id | place_id, activity_type_id, environment_type |
| `place_activity_season` | 장소 활동 단위의 이용 시즌 | activity_season_id | place_activity_id, season, created_at |
| `place_duplicate_alias` | 검수로 확인한 중복 장소 ID에서 대표 ID로의 연결 | duplicate_place_id | canonical_place_id, evidence, verified_at |
| `place_representative_image` | 장소별 대표 이미지와 출처·라이선스·확인일 | place_id | url, attribution, source_url, license_type, verified_at |
| `fishery_resource` | 수산자원 종별 기준 정보 | resource_id | name, scientific_name, category |
| `fishery_protection_rule` | 자원별 기간·크기·무게·해역 예외 및 법적 출처 | rule_id | resource_id, rule_kind, start_month, start_day, end_month, end_day, crosses_year, threshold_value, threshold_unit, measurement_method, compare_operator, region_name, excluded_region, area_description, applicability, exception_text, legal_basis, notice_number, effective_date, source_basis_date, source_document, source_excerpt, official_url, verification_status, last_verified_at |
| `snorkeling_allowed_place` (뷰) | 입수 허용 조건에 해당하는 장소를 선별하는 뷰. 공개 카테고리 노출은 별도 정책 | — | place_id |

## 수집·검수·공개 근거

```mermaid
erDiagram
  place ||--o{ source_record : "place_id"
  source_record ||--o| tour_api_import : "source_record_id, place_id"
  tour_api_import_lock
  tour_operating_scan_progress
  place |o--o{ place_import_candidate : "place_id"
  tour_api_import |o--o| place_operating_info : "source_content_id"
  place ||--o| place_operating_info : "place_id"
  place_operating_info ||--o{ place_operating_change_candidate : "place_id"
  user |o--o{ place_operating_change_candidate : "resolved_by"
  place ||--o{ place_detail_fact : "place_id"
  place ||--o{ place_price : "place_id"
  place ||--o{ place_tag : "place_id"
  place_verification_audit
  place_fact_review_state
  place_price_review_state
```

| 테이블 또는 뷰 | 역할 | 기본 키 | 주요 열 |
| --- | --- | --- | --- |
| `source_record` | 장소별 원천 식별자·확인 필드·사용 조건 | source_record_id | place_id, type, origin_id, url, verified_fields, origin_updated_at, verified_at, verifier_id, usage_terms_memo |
| `tour_api_import` | TourAPI content ID와 출처·장소 연결 및 수집 시각 | content_id | place_id, source_record_id, collected_at |
| `tour_api_import_lock` | 수집 작업의 DB 잠금 기준 행 | lock_id |  |
| `tour_operating_scan_progress` | 운영 정보 순회 시 마지막 처리 장소를 기억하는 커서 | scan_id | after_place_id |
| `place_import_candidate` | 원본 근거와 등록·추천 검수 상태를 보존하는 조사 후보 | candidate_id | place_id, category_name, facility_name, content_id, review_status, recommendable, raw_evidence, imported_at |
| `place_operating_info` | 장소별 시간·휴무·요금 원문, 예약·제한과 대조·검수 기한 | place_id | source_content_id, operating_hours, rest_days, fee_info, contact_phone, source_url, collected_at, verification_status, verified_at, review_note, official_source_url, compared_at, opening_period, review_due_at, booking_info, restriction_info |
| `place_operating_change_candidate` | 필드별 이전 값과 새 값, 출처 및 승인·반려 기록 | candidate_id | place_id, field_name, previous_value, new_value, previous_source_url, new_source_url, detected_at, resolved_at, values_hash, pending_hash, decision, resolved_by, resolution_reason |
| `place_detail_fact` | 종목별 상세 사실과 항목별 근거·유효 기간 | fact_id | place_id, field_key, value_json, source_kind, source_url, source_content_id, checked_at, verified_at, verification_status, valid_from, valid_until, evidence_key, review_due_at |
| `place_price` | 정상 요금의 금액·단위·조건과 적용 기간, 무료 여부 및 검수 상태 | price_id | place_id, price_kind, price_basis, age_band, day_type, season_label, amount_krw, free_of_charge, source_kind, source_url, source_content_id, checked_at, verified_at, verification_status, valid_from, valid_until, evidence_key, ticket_name, price_type, price_unit, duration_minutes, use_count, passenger_count, equipment_type, equipment_included, mandatory_extra_cost, residency_condition, raw_price_text, additional_conditions, review_due_at |
| `place_tag` | 장소 추천 태그와 유효 기간·출처 | tag_id | place_id, tag, source_kind, source_url, verification_status, verified_at, valid_from, valid_until, evidence_key |
| `place_verification_audit` | 검수 대상 종류·ID, 결정, 처리 시각 및 재검수 기한 이력 | audit_id | place_id, entity_kind, entity_id, field_key, action, actor_id, source_url, checked_at, verified_at, review_due_at, recorded_at |
| `place_fact_review_state` (뷰) | 상세 사실에 검수 리비전을 함께 노출하는 뷰 | — | fact_id, place_id, field_key, value_json, source_kind, source_url, source_content_id, checked_at, verified_at, verification_status, valid_from, valid_until, evidence_key, review_due_at, review_revision |
| `place_price_review_state` (뷰) | 요금에 검수 리비전을 함께 노출하는 뷰 | — | price_id, place_id, price_kind, price_basis, age_band, day_type, season_label, amount_krw, free_of_charge, source_kind, source_url, source_content_id, checked_at, verified_at, verification_status, valid_from, valid_until, evidence_key, ticket_name, price_type, price_unit, duration_minutes, use_count, passenger_count, equipment_type, equipment_included, mandatory_extra_cost, residency_condition, raw_price_text, additional_conditions, review_due_at, review_revision |

## 회원·보안·실시간

```mermaid
erDiagram
  user ||--o{ member_interest : "user_id"
  activity_category ||--o{ member_interest : "activity_category_id"
  place ||--o{ favorite : "place_id"
  user ||--o{ favorite : "user_id"
  user ||--o{ password_reset_token : "user_id"
  user ||--o{ refresh_token : "user_id"
  auth_request_window
  social_unlink_job
  place ||--o{ place_view_day : "place_id"
  place ||--o{ place_view_receipt : "place_id"
  flyway_schema_history
```

| 테이블 또는 뷰 | 역할 | 기본 키 | 주요 열 |
| --- | --- | --- | --- |
| `user` | 이메일 또는 공급자 식별자 기반 회원, 역할·상태·인증 버전 | user_id | email, nickname, password_hash, role, status, created_at, updated_at, auth_version, social_provider, social_subject |
| `member_interest` | 회원과 관심 대분류의 다대다 연결 | user_id, activity_category_id | created_at |
| `favorite` | 관심 장소 저장과 알림 수신 설정 | favorite_id | user_id, place_id, created_at, is_notified, notified_enabled_at |
| `password_reset_token` | 재설정 토큰 해시·사용 시각·만료 | token_id | user_id, token_hash, created_at, expires_at, used_at |
| `refresh_token` | 갱신 토큰의 해시, 폐기 계열, 인증 버전 및 만료 | refresh_token_id | user_id, token_hash, family_id, auth_version, expires_at, revoked_at |
| `auth_request_window` | 인증 요청 제한용 버킷과 만료 시각 | bucket_key | request_count, expires_at |
| `social_unlink_job` | 탈퇴 후 외부 연결 해제 실행권·암호화된 작업 내용·만료 | id | provider, encrypted_payload, attempts, status, available_at, expires_at |
| `place_view_day` | 한국 날짜별 장소 고유 브라우저 조회수 합계 | place_id, view_day | views |
| `place_view_receipt` | 날짜·장소·브라우저 다이제스트의 중복 집계 방지 영수증 | view_day, place_id, browser_digest |  |
| `flyway_schema_history` | 적용된 마이그레이션 버전·체크섬과 성공 여부 | installed_rank | version, description, type, script, checksum, installed_by, installed_on, execution_time, success |

## 후기·사진·제보

```mermaid
erDiagram
  place ||--o{ review : "place_id"
  user ||--o{ review : "user_id"
  user |o--o{ review_report : "processor_id"
  user |o--o{ review_report : "reporter_id"
  review ||--o{ review_report : "review_id"
  user ||--o{ media_asset : "uploaded_by"
  media_asset ||--o| review_image : "media_asset_id"
  media_asset ||--o| review_image_data : "media_asset_id"
  media_asset ||--o| review_media : "media_asset_id"
  review ||--o{ review_media : "review_id"
  place ||--o{ correction_request : "place_id"
  user |o--o{ correction_request : "processor_id"
  user |o--o{ correction_request : "requester_id"
  user ||--o{ place_report_receipt : "requester_id"
  correction_request ||--o{ place_report_receipt : "correction_request_id"
```

| 테이블 또는 뷰 | 역할 | 기본 키 | 주요 열 |
| --- | --- | --- | --- |
| `review` | 장소와 작성자에 연결된 후기 본문·방문일·공개 상태·버전 | review_id | place_id, user_id, content, visited_at, version, publish_status, created_at, updated_at |
| `review_report` | 후기 신고 및 처리 상태와 담당자 | review_report_id | review_id, reporter_id, processor_id, reason, process_status, process_result_memo, created_at |
| `media_asset` | 업로더·저장 키·검증 상태를 담는 미디어 공통 레코드 | media_asset_id | media_type, verification_status, uploaded_by, storage_key, created_at |
| `review_image` | 후기 이미지의 형식·크기 메타데이터 | media_asset_id | width, height, content_type |
| `review_image_data` | 이미지 바이트와 개인정보 제거 처리 여부 | media_asset_id | image_bytes, sanitized |
| `review_media` | 후기와 미디어의 연결 및 표시 순서 | review_media_id | media_asset_id, review_id, sort_order |
| `correction_request` | 장소 정보 오류 제보와 처리 상태·결과 | correction_request_id | place_id, requester_id, processor_id, reason, process_status, process_result_memo, created_at |
| `place_report_receipt` | 회원별 제보 요청 키와 실제 제보를 연결하는 멱등성 기록 | requester_id, request_key | correction_request_id, created_at |

## 공지·알림

```mermaid
erDiagram
  place ||--o{ place_notice : "place_id"
  source_record ||--o{ place_notice : "source_record_id, place_id"
  place_notice ||--o| place_change_event : "place_notice_id"
  place_change_event ||--o{ notification : "place_change_event_id"
  user ||--o{ notification : "user_id"
  admin_notification_event ||--o{ admin_notification : "event_id"
  user ||--o{ admin_notification : "recipient_user_id"
  admin_notification ||--o| admin_notification_email_job : "notification_id"
```

| 테이블 또는 뷰 | 역할 | 기본 키 | 주요 열 |
| --- | --- | --- | --- |
| `place_notice` | 장소별 공지·근거·게시 요청 키와 유효 기간 | place_notice_id | place_id, source_record_id, title, content, valid_from, valid_until, publish_status, publication_request_id |
| `place_change_event` | 공개 공지에서 파생되는 변경 이벤트 및 전달 진행 상태 | place_change_event_id | place_notice_id, task_status, processed_at, eligible_at |
| `notification` | 장소 변경 이벤트의 사용자별 알림과 읽음 시각 | notification_id | place_change_event_id, user_id, created_at, read_at |
| `admin_notification_event` | 관리자 업무 이벤트와 대상 식별자·처리 상태 | event_id | event_type, target_id, task_status, created_at, processed_at |
| `admin_notification` | 관리자 이벤트의 수신자별 알림 및 읽음 시각 | notification_id | event_id, recipient_user_id, created_at, read_at |
| `admin_notification_email_job` | 관리자 알림의 메일 전달 시도·재시도 가능 시각 | notification_id | status, attempts, available_at, sent_at |

## 설계 해석

- 장소와 종목을 연결하는 단위는 place_activity다. 한 장소에 복수 활동과 활동별 복수 계절이 가능하므로 장소 수를 셀 때 조인 결과의 행 수를 그대로 쓰면 부풀 수 있다.
- place_notice와 tour_api_import의 복합 FK에는 출처와 장소가 함께 들어간다. 유효한 출처 ID여도 다른 장소의 근거를 가리키는 조합은 제약을 통과할 수 없다.
- social_unlink_job은 탈퇴한 회원 행을 계속 필요로 하지 않는다. 작업 만료·최종 실패 시 암호문을 제거하는 책임은 작업자에게 있다.
- place_verification_audit의 대상 종류·ID와 admin_notification_event의 target_id 등 다형적 참조는 물리 FK로 그리지 않았다. review_revision은 검수 뷰의 열이다.
- V63은 공개 검색용 보조 인덱스, V64는 일별 조회 합계와 중복 영수증을 추가한다. 운영 DB의 실제 적용 버전은 별도 확인 대상이다.

근거 경로는 backend/src/main/resources/db/migration, Java 기반 Flyway 마이그레이션, FINAL_RELEASE_RESULT.md다. 서비스 사용 흐름은 [시스템 아키텍처](SYSTEM_ARCHITECTURE.md)를 참조한다.

## 실제 인덱스에서 확인한 불변 조건

| 인덱스 | 컬럼 순서 | 의미 |
| --- | --- | --- |
| user.uk_user_social_identity | social_provider, social_subject | 공급자별 동일 소셜 계정의 동시 이중 등록 방지 |
| refresh_token.uk_refresh_token_hash | token_hash | 갱신 시 원문 토큰을 저장하지 않고 단일 행 조회 |
| place.ix_place_public_name | publish_status, name, place_id | 공개 목록 이름순·동률 ID 정렬 |
| place.ix_place_public_coordinates | publish_status, latitude, longitude | 공개 상태와 좌표 조건의 보조 인덱스. 공간 인덱스와 구별 |
| place_price.ix_place_price_public | place_id, verification_status, valid_from, valid_until | 장소별 검증 상태와 적용 기간의 가격 조회 |
| place_view_receipt.PRIMARY | view_day, place_id, browser_digest | 같은 브라우저·날짜·장소의 재방문 중복 차단 |
| social_unlink_job.ix_unlink_due | status, available_at | 처리 가능한 상태에서 재시도 시점이 도래한 작업 조회 |
