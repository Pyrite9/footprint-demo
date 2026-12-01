-- 보고서 파트에 순서 번호를 더합니다(2026.12.01 X-12-3 파트 순서 바꾸기와 합본).

-- sort_order: 보고서 안에서 파트의 순서입니다. 작은 번호가 앞이고, 조장이 순서를 바꾸면 서버가 1부터 다시 매깁니다.
-- 이미 있는 행이 있어서 처음에는 null을 허용하는 칸으로 더하고, 값을 채운 뒤 not null로 바꿉니다.
alter table report_part add column sort_order integer;

-- 기존 파트는 보고서마다 등록한 순서(id 순서)로 1부터 번호를 매깁니다. 지금까지 목록이 보여 주던 순서와 같습니다.
-- row_number() over (partition by ...): 보고서별로 묶어 그 안에서 1, 2, 3...을 붙이는 PostgreSQL 함수입니다.
update report_part
set sort_order = numbered.row_no
from (
    select id, row_number() over (partition by report_id order by id) as row_no
    from report_part
) as numbered
where report_part.id = numbered.id;

alter table report_part alter column sort_order set not null;
