-- Shared driver reports for Waypoint. Run once in the Supabase SQL editor.
create table if not exists public.reports (
  id uuid primary key default gen_random_uuid(),
  type text not null check (type in ('police','crash','hazard','camera','closure','traffic','roadworks','fuel','map_issue')),
  lat double precision not null,
  lon double precision not null,
  created_at timestamptz not null default now(),
  confirmed_at timestamptz not null default now(),
  gone_votes int not null default 0
);
create index if not exists reports_position on public.reports (lat, lon);
create index if not exists reports_created on public.reports (created_at);

alter table public.reports enable row level security;

-- Anyone with the app can read recent reports.
create policy "read recent reports" on public.reports
  for select using (created_at > now() - interval '3 hours');

-- Anyone can add a fresh report inside the UK; votes go through vote_report() only.
create policy "add report" on public.reports
  for insert with check (
    gone_votes = 0
    and created_at > now() - interval '1 minute'
    and lat between 49.5 and 61 and lon between -9 and 2.5
  );

create or replace function public.vote_report(report_id uuid, still_there boolean)
returns void language sql security definer set search_path = public as $$
  update reports
     set confirmed_at = case when still_there then now() else confirmed_at end,
         gone_votes   = gone_votes + case when still_there then 0 else 1 end
   where id = report_id;
$$;
grant execute on function public.vote_report(uuid, boolean) to anon;
