-- 使用客户端显式选择已初始化统一业务库；禁止执行00/01/02重置。
-- 已在本机独立MySQL8.4.13实例执行通过。所有业务测试插入最后ROLLBACK；AUTO_INCREMENT允许留空号。
SELECT VERSION() AS server_version,DATABASE() AS database_name;
-- 固定WGS84夹具：内部/外部/边界分别期望1/0/0，避免长纬轴倒置。
SET @m8_polygon=ST_GeomFromGeoJSON('{"type":"Polygon","coordinates":[[[115.494,40.513],[115.508,40.513],[115.508,40.525],[115.494,40.525],[115.494,40.513]]]}');
SELECT ST_SRID(@m8_polygon) AS srid,
 ST_Contains(@m8_polygon,ST_GeomFromText('POINT(115.501 40.519)',4326,'axis-order=long-lat')) AS inside_expected_1,
 ST_Contains(@m8_polygon,ST_GeomFromText('POINT(116 41)',4326,'axis-order=long-lat')) AS outside_expected_0,
 ST_Contains(@m8_polygon,ST_GeomFromText('POINT(115.494 40.513)',4326,'axis-order=long-lat')) AS boundary_expected_0;
-- 区域/样点真实记录；圆形区域不传入Polygon函数。0须交区域负责人核对，不改坐标。
SELECT a.id AS area_id,s.id AS site_id,ST_SRID(ST_GeomFromGeoJSON(a.boundary_geojson)) AS srid,
 ST_Contains(ST_GeomFromGeoJSON(a.boundary_geojson),ST_GeomFromText(CONCAT('POINT(',s.lng,' ',s.lat,')'),4326,'axis-order=long-lat')) AS contained
 FROM work_area a JOIN survey_site s ON s.area_id=a.id AND s.deleted=0
 WHERE a.deleted=0 AND a.boundary_type IN ('POLYGON','RECTANGLE') AND a.boundary_geojson IS NOT NULL;
SELECT is_nullable,column_type FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='observation' AND column_name='individual_id';
START TRANSACTION;
SET @m8_test_user=(SELECT id FROM sys_user WHERE deleted=0 AND status='ENABLED' ORDER BY id LIMIT 1);
INSERT INTO observation(user_id,individual_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,public_scope)
 VALUES(@m8_test_user,NULL,'M8_ROLLBACK_MYSQL84',NOW(),0,'隔离验收','仅事务内验证NULL插入，随后回滚',115.501,40.519,'WGS84','SIMULATED','MANUAL','PRIVATE');
SET @m8_test_id=LAST_INSERT_ID();
SELECT id,individual_id IS NULL AS nullable_insert_expected_1 FROM observation WHERE id=@m8_test_id;
ROLLBACK;
SELECT COUNT(*) AS after_rollback_expected_0 FROM observation WHERE id=@m8_test_id;
-- 附件跨单位读取拒绝必须走部署后的HTTP策略，不能用SQL越过授权代替，见verify_mysql84.py。
