-- 시설 좌표 변환 상태. 설계 설명은 docs/wiki/data-model.md 참고
ALTER TABLE facility
    ADD COLUMN geocode_status    VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    ADD COLUMN coordinate_source VARCHAR(20),
    ADD COLUMN geocoded_at       TIMESTAMPTZ;

ALTER TABLE facility
    ADD CONSTRAINT ck_facility_geocode_status CHECK (geocode_status IN (
        'PENDING', 'SUCCESS', 'NEEDS_REVIEW', 'NOT_FOUND', 'FAILED')),
    -- 위도와 경도는 둘 다 있거나 둘 다 없다
    ADD CONSTRAINT ck_facility_coordinate_pair CHECK ((latitude IS NULL) = (longitude IS NULL)),
    -- 성공일 때만 좌표가 있다
    ADD CONSTRAINT ck_facility_geocode_success CHECK ((geocode_status = 'SUCCESS') = (latitude IS NOT NULL)),
    -- 좌표가 있으면 출처도 있다. 출처를 알아야 출처별로 좌표를 골라 다시 받을 수 있다
    ADD CONSTRAINT ck_facility_coordinate_source CHECK ((latitude IS NULL) = (coordinate_source IS NULL));
