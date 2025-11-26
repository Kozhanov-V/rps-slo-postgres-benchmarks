insert into status (id, status)
select gen_random_uuid(), (random()*10)::int2
from generate_series(1, 1000000);
