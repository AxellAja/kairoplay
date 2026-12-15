-- =====================================================================================
-- KairoPlay — skema backend Supabase (akun, komentar, Timeline, chat, clan, premium, donasi)
-- Cara pakai: Supabase Dashboard -> SQL Editor -> New query -> tempel seluruh file ini -> Run.
-- Aman dijalankan ulang (idempotent).
-- =====================================================================================

-- ---------- Profil pengguna (1 baris per akun; dibuat otomatis saat daftar) ----------
create table if not exists public.profiles (
  id          uuid primary key references auth.users (id) on delete cascade,
  id_num      bigint generated always as identity (start with 1000001) unique,
  username    text not null check (char_length(username) between 2 and 24),
  avatar_url  text,
  xp          bigint not null default 0 check (xp >= 0),
  is_premium  boolean not null default false,
  premium_until timestamptz,
  is_admin    boolean not null default false,
  created_at  timestamptz not null default now()
);

-- Fungsi bantu: apakah pemanggil adalah admin? (security definer agar tidak memicu rekursi RLS)
create or replace function public.is_admin()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select coalesce((select p.is_admin from public.profiles p where p.id = auth.uid()), false)
$$;

-- Buat profil otomatis saat akun baru terdaftar (username diambil dari metadata, atau dari email).
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  uname text;
begin
  uname := coalesce(nullif(trim(new.raw_user_meta_data ->> 'username'), ''), split_part(new.email, '@', 1));
  uname := left(uname, 24);
  if char_length(uname) < 2 then
    uname := 'user' || floor(random() * 1000)::int;
  end if;
  insert into public.profiles (id, username) values (new.id, uname);
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- Pengguna biasa TIDAK boleh mengubah status premium/admin sendiri, dan XP hanya boleh naik.
-- (Admin mengubahnya lewat SQL Editor / Table Editor di dashboard, di mana auth.uid() kosong.)
create or replace function public.guard_profile_update()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  if auth.uid() is not null then
    new.is_premium := old.is_premium;
    new.premium_until := old.premium_until;
    new.is_admin := old.is_admin;
    new.xp := least(greatest(new.xp, old.xp), old.xp + 100000);
  end if;
  return new;
end;
$$;

drop trigger if exists guard_profile_update on public.profiles;
create trigger guard_profile_update
  before update on public.profiles
  for each row execute function public.guard_profile_update();

alter table public.profiles enable row level security;

drop policy if exists profiles_read on public.profiles;
create policy profiles_read on public.profiles for select using (true);

drop policy if exists profiles_update_own on public.profiles;
create policy profiles_update_own on public.profiles for update to authenticated
  using (auth.uid() = id) with check (auth.uid() = id);

-- ---------- Pembatas kecepatan: cegah spam ----------
create or replace function public.throttle_posts()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  recent boolean;
begin
  execute format(
    'select exists (select 1 from public.%I where user_id = $1 and created_at > now() - make_interval(secs => $2))',
    tg_table_name
  ) into recent using new.user_id, tg_argv[0]::int;
  if recent then
    raise exception 'Terlalu cepat. Tunggu sebentar sebelum mengirim lagi.';
  end if;
  return new;
end;
$$;

-- ---------- Komentar (juga menjadi isi Timeline) ----------
create table if not exists public.comments (
  id          bigint generated always as identity primary key,
  user_id     uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  anime_id    integer not null,
  anime_title text not null default '',
  anime_image text,
  episode     integer not null default 0,
  parent_id   bigint references public.comments (id) on delete cascade,
  body        text not null check (char_length(body) between 1 and 500),
  created_at  timestamptz not null default now()
);

create index if not exists comments_anime_idx on public.comments (anime_id, created_at desc);
create index if not exists comments_parent_idx on public.comments (parent_id);
create index if not exists comments_user_idx on public.comments (user_id, created_at desc);
create index if not exists comments_root_idx on public.comments (created_at desc) where parent_id is null;

drop trigger if exists throttle_comments on public.comments;
create trigger throttle_comments
  before insert on public.comments
  for each row execute function public.throttle_posts('3');

alter table public.comments enable row level security;

drop policy if exists comments_read on public.comments;
create policy comments_read on public.comments for select using (true);

drop policy if exists comments_insert on public.comments;
create policy comments_insert on public.comments for insert to authenticated
  with check (user_id = auth.uid());

drop policy if exists comments_delete on public.comments;
create policy comments_delete on public.comments for delete to authenticated
  using (user_id = auth.uid() or public.is_admin());

-- ---------- Clan ----------
create table if not exists public.clans (
  id          bigint generated always as identity primary key,
  name        text not null check (char_length(name) between 3 and 24),
  tag         text not null check (char_length(tag) between 2 and 5),
  description text not null default '' check (char_length(description) <= 200),
  owner_id    uuid not null references public.profiles (id) on delete cascade,
  created_at  timestamptz not null default now()
);
create unique index if not exists clans_name_unique on public.clans (lower(name));

create table if not exists public.clan_members (
  clan_id   bigint not null references public.clans (id) on delete cascade,
  user_id   uuid not null unique references public.profiles (id) on delete cascade,
  role      text not null default 'member' check (role in ('owner', 'member')),
  joined_at timestamptz not null default now(),
  primary key (clan_id, user_id)
);

alter table public.clans enable row level security;
alter table public.clan_members enable row level security;

drop policy if exists clans_read on public.clans;
create policy clans_read on public.clans for select using (true);

drop policy if exists clan_members_read on public.clan_members;
create policy clan_members_read on public.clan_members for select using (true);

-- Membuat/bergabung/keluar clan hanya lewat fungsi di bawah (tidak ada insert/update/delete langsung).
create or replace function public.create_clan(p_name text, p_tag text, p_description text default '')
returns public.clans
language plpgsql
security definer
set search_path = public
as $$
declare
  c public.clans;
begin
  if auth.uid() is null then
    raise exception 'Masuk dulu untuk membuat clan.';
  end if;
  if exists (select 1 from public.clan_members where user_id = auth.uid()) then
    raise exception 'Anda sudah tergabung di sebuah clan.';
  end if;
  insert into public.clans (name, tag, description, owner_id)
  values (trim(p_name), upper(trim(p_tag)), coalesce(p_description, ''), auth.uid())
  returning * into c;
  insert into public.clan_members (clan_id, user_id, role) values (c.id, auth.uid(), 'owner');
  return c;
exception
  when unique_violation then
    raise exception 'Nama clan sudah dipakai.';
end;
$$;

create or replace function public.join_clan(p_clan_id bigint)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
  if auth.uid() is null then
    raise exception 'Masuk dulu untuk bergabung ke clan.';
  end if;
  if exists (select 1 from public.clan_members where user_id = auth.uid()) then
    raise exception 'Anda sudah tergabung di sebuah clan. Keluar dulu untuk pindah.';
  end if;
  if not exists (select 1 from public.clans where id = p_clan_id) then
    raise exception 'Clan tidak ditemukan.';
  end if;
  if (select count(*) from public.clan_members where clan_id = p_clan_id) >= 50 then
    raise exception 'Clan sudah penuh (maks. 50 anggota).';
  end if;
  insert into public.clan_members (clan_id, user_id, role) values (p_clan_id, auth.uid(), 'member');
end;
$$;

create or replace function public.leave_clan()
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
  my public.clan_members;
  successor uuid;
begin
  if auth.uid() is null then
    raise exception 'Masuk dulu.';
  end if;
  select * into my from public.clan_members where user_id = auth.uid();
  if not found then
    return;
  end if;
  delete from public.clan_members where user_id = auth.uid();
  if my.role = 'owner' then
    select user_id into successor from public.clan_members
      where clan_id = my.clan_id order by joined_at asc limit 1;
    if successor is null then
      delete from public.clans where id = my.clan_id;
    else
      update public.clan_members set role = 'owner' where clan_id = my.clan_id and user_id = successor;
      update public.clans set owner_id = successor where id = my.clan_id;
    end if;
  end if;
end;
$$;

revoke all on function public.create_clan(text, text, text) from public, anon;
revoke all on function public.join_clan(bigint) from public, anon;
revoke all on function public.leave_clan() from public, anon;
grant execute on function public.create_clan(text, text, text) to authenticated;
grant execute on function public.join_clan(bigint) to authenticated;
grant execute on function public.leave_clan() to authenticated;

-- ---------- Chat: ruang 'global' (semua orang) dan 'clan:<id>' (hanya anggota clan) ----------
create table if not exists public.messages (
  id         bigint generated always as identity primary key,
  room       text not null check (room = 'global' or room like 'clan:%'),
  user_id    uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  body       text not null check (char_length(body) between 1 and 300),
  created_at timestamptz not null default now()
);
create index if not exists messages_room_idx on public.messages (room, created_at desc);

drop trigger if exists throttle_messages on public.messages;
create trigger throttle_messages
  before insert on public.messages
  for each row execute function public.throttle_posts('2');

alter table public.messages enable row level security;

drop policy if exists messages_read on public.messages;
create policy messages_read on public.messages for select using (
  room = 'global'
  or exists (
    select 1 from public.clan_members m
    where m.user_id = auth.uid() and room = 'clan:' || m.clan_id::text
  )
);

drop policy if exists messages_insert on public.messages;
create policy messages_insert on public.messages for insert to authenticated with check (
  user_id = auth.uid()
  and (
    room = 'global'
    or exists (
      select 1 from public.clan_members m
      where m.user_id = auth.uid() and room = 'clan:' || m.clan_id::text
    )
  )
);

drop policy if exists messages_delete on public.messages;
create policy messages_delete on public.messages for delete to authenticated
  using (user_id = auth.uid() or public.is_admin());

-- ---------- Laporan pengguna (komentar / pesan chat) ----------
create table if not exists public.reports (
  id          bigint generated always as identity primary key,
  reporter_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  target_type text not null check (target_type in ('comment', 'message')),
  target_id   bigint not null,
  reason      text not null default '' check (char_length(reason) <= 200),
  created_at  timestamptz not null default now()
);

alter table public.reports enable row level security;

drop policy if exists reports_insert on public.reports;
create policy reports_insert on public.reports for insert to authenticated
  with check (reporter_id = auth.uid());

drop policy if exists reports_read_admin on public.reports;
create policy reports_read_admin on public.reports for select to authenticated
  using (public.is_admin());

-- ---------- Konfigurasi aplikasi (diubah admin lewat Table Editor; dibaca semua orang) ----------
create table if not exists public.app_config (
  key   text primary key,
  value text not null default ''
);

alter table public.app_config enable row level security;

drop policy if exists app_config_read on public.app_config;
create policy app_config_read on public.app_config for select using (true);

insert into public.app_config (key, value) values
  ('donation_url',        ''),
  ('donation_text',       'KairoPlay gratis dan tanpa iklan. Kalau Anda suka, dukung pengembangannya lewat donasi sukarela.'),
  ('premium_price',       'Rp12.000'),
  ('premium_text',        'Dukung KairoPlay dan dapatkan lencana Premium di profil, komentar, dan chat.'),
  ('premium_contact_url', '')
on conflict (key) do nothing;

-- ---------- Hapus akun (syarat Google Play: akun harus bisa dihapus dari dalam aplikasi) ----------
-- Menghapus pengguna dari auth.users; profil, komentar, pesan, keanggotaan clan, dan laporan
-- ikut terhapus lewat "on delete cascade". Hanya bisa menghapus akun milik pemanggil sendiri.
create or replace function public.delete_my_account()
returns void
language plpgsql
security definer
set search_path = public, auth
as $$
declare
  uid uuid := auth.uid();
begin
  if uid is null then
    raise exception 'Masuk dulu untuk menghapus akun.';
  end if;
  delete from auth.users where id = uid;
end;
$$;

revoke all on function public.delete_my_account() from public, anon;
grant execute on function public.delete_my_account() to authenticated;

-- =====================================================================================
-- Tahap 3: koin, banner/kosmetik lewat gacha diamond, cek-in mingguan, achievement,
-- leaderboard multi-kategori (EXP, waktu nonton, streak, donatur, kolektor, kontributor).
-- =====================================================================================

-- ---------- Kolom tambahan di profil ----------
alter table public.profiles add column if not exists bio text not null default '';
alter table public.profiles add column if not exists koin bigint not null default 0 check (koin >= 0);
alter table public.profiles add column if not exists watch_minutes bigint not null default 0 check (watch_minutes >= 0);
alter table public.profiles add column if not exists checkin_streak integer not null default 0 check (checkin_streak >= 0);
alter table public.profiles add column if not exists last_checkin_day date;
alter table public.profiles add column if not exists premium_months_total bigint not null default 0 check (premium_months_total >= 0);
alter table public.profiles add column if not exists claimed_achievements text[] not null default '{}';
alter table public.profiles add column if not exists equipped_banner_id bigint;
alter table public.profiles add column if not exists equipped_frame_id bigint;
alter table public.profiles add column if not exists equipped_effect_id bigint;
alter table public.profiles add column if not exists equipped_avatar_id bigint;

-- ---------- Katalog kosmetik (banner/bingkai/efek/avatar). Dikelola admin lewat Table Editor. ----------
create table if not exists public.cosmetics (
  id          bigint generated always as identity primary key,
  type        text not null check (type in ('banner', 'frame', 'effect', 'avatar')),
  title       text not null,
  subtitle    text not null default '',
  rarity      text not null default 'common' check (rarity in ('common', 'rare', 'epic', 'legendary')),
  accent_from text not null default '#5AC8FA',
  accent_to   text not null default '#0A84FF',
  icon        text not null default 'sparkle',
  price_koin  bigint check (price_koin is null or price_koin >= 0),
  gacha_only  boolean not null default false,
  gacha_weight integer not null default 10 check (gacha_weight >= 0),
  limited     boolean not null default false,
  active      boolean not null default true,
  sort_order  integer not null default 0,
  created_at  timestamptz not null default now()
);

alter table public.cosmetics enable row level security;
drop policy if exists cosmetics_read on public.cosmetics;
create policy cosmetics_read on public.cosmetics for select using (true);

-- Banner: HANYA lewat gacha diamond (tidak dijual di Style Shop).
insert into public.cosmetics (type, title, subtitle, rarity, accent_from, accent_to, icon, gacha_only, gacha_weight, limited, sort_order) values
  ('banner', 'Aurora Phantom',  'Edisi Gacha', 'epic',      '#5AC8FA', '#0A84FF', 'aurora',  true, 18, false, 1),
  ('banner', 'Crimson Oni',     'Edisi Gacha', 'rare',      '#FF6B6B', '#8B0000', 'mask',    true, 30, false, 2),
  ('banner', 'Void Sakura',     'Edisi Gacha', 'legendary', '#C77DFF', '#240046', 'petal',   true, 6,  true,  3),
  ('banner', 'Starlit Ronin',   'Edisi Gacha', 'epic',      '#FFD60A', '#1B263B', 'star',    true, 18, false, 4),
  ('banner', 'Ashen Dragon',    'Edisi Gacha', 'legendary', '#FF9F0A', '#3A0CA3', 'dragon',  true, 6,  true,  5),
  ('banner', 'Neon Shrine',     'Edisi Gacha', 'rare',      '#64D2FF', '#0040FF', 'shrine',  true, 30, false, 6)
on conflict do nothing;

-- Bingkai, efek, dekorasi avatar: dibeli di Style Shop pakai koin.
insert into public.cosmetics (type, title, subtitle, rarity, accent_from, accent_to, icon, price_koin, limited, sort_order) values
  ('frame',  'Bingkai Neon Biru',   'Jelajahi koleksi', 'common', '#5AC8FA', '#0A84FF', 'ring',    150,  false, 1),
  ('frame',  'Bingkai Api Ungu',    'Jelajahi koleksi', 'rare',   '#C77DFF', '#7B2CBF', 'ring',    400,  false, 2),
  ('frame',  'Bingkai Emas Retak',  'Terbatas',          'epic',   '#FFD60A', '#FF9F0A', 'ring',    900,  true,  3),
  ('effect', 'Efek Kilau Es',       'Jelajahi koleksi', 'common', '#64D2FF', '#5AC8FA', 'sparkle', 150,  false, 4),
  ('effect', 'Efek Partikel Sakura','Jelajahi koleksi', 'rare',   '#FFADC6', '#C77DFF', 'petal',   400,  false, 5),
  ('effect', 'Efek Petir Ungu',     'Terbatas',          'epic',   '#9D4EDD', '#240046', 'bolt',    900,  true,  6),
  ('avatar', 'Dekorasi Galaksi',    'Jelajahi koleksi', 'rare',   '#3A0CA3', '#240046', 'galaxy',  350,  false, 7),
  ('avatar', 'Dekorasi Ombak Laut', 'Jelajahi koleksi', 'common', '#48CAE4', '#0077B6', 'wave',    150,  false, 8)
on conflict do nothing;

-- ---------- Kepemilikan kosmetik per pengguna ----------
create table if not exists public.user_cosmetics (
  user_id     uuid not null references public.profiles (id) on delete cascade,
  cosmetic_id bigint not null references public.cosmetics (id) on delete cascade,
  acquired_at timestamptz not null default now(),
  primary key (user_id, cosmetic_id)
);
create index if not exists user_cosmetics_user_idx on public.user_cosmetics (user_id, acquired_at desc);

alter table public.user_cosmetics enable row level security;
drop policy if exists user_cosmetics_read on public.user_cosmetics;
create policy user_cosmetics_read on public.user_cosmetics for select using (true);

-- Insert langsung hanya untuk hasil gacha (banner); item Style Shop wajib lewat rpc/buy_cosmetic.
drop policy if exists user_cosmetics_insert_gacha on public.user_cosmetics;
create policy user_cosmetics_insert_gacha on public.user_cosmetics for insert to authenticated
  with check (
    user_id = auth.uid()
    and exists (select 1 from public.cosmetics c where c.id = cosmetic_id and c.gacha_only = true and c.active)
  );

-- Validasi kosmetik yang dipasang (equip) benar milik pengguna & tipenya cocok.
create or replace function public.guard_profile_equip()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
  declare
    v_type text;
  begin
    if new.equipped_banner_id is distinct from old.equipped_banner_id and new.equipped_banner_id is not null then
      select type into v_type from public.cosmetics where id = new.equipped_banner_id;
      if v_type is distinct from 'banner' or not exists (select 1 from public.user_cosmetics where user_id = new.id and cosmetic_id = new.equipped_banner_id) then
        raise exception 'Banner tidak dimiliki.';
      end if;
    end if;
    if new.equipped_frame_id is distinct from old.equipped_frame_id and new.equipped_frame_id is not null then
      select type into v_type from public.cosmetics where id = new.equipped_frame_id;
      if v_type is distinct from 'frame' or not exists (select 1 from public.user_cosmetics where user_id = new.id and cosmetic_id = new.equipped_frame_id) then
        raise exception 'Bingkai tidak dimiliki.';
      end if;
    end if;
    if new.equipped_effect_id is distinct from old.equipped_effect_id and new.equipped_effect_id is not null then
      select type into v_type from public.cosmetics where id = new.equipped_effect_id;
      if v_type is distinct from 'effect' or not exists (select 1 from public.user_cosmetics where user_id = new.id and cosmetic_id = new.equipped_effect_id) then
        raise exception 'Efek tidak dimiliki.';
      end if;
    end if;
    if new.equipped_avatar_id is distinct from old.equipped_avatar_id and new.equipped_avatar_id is not null then
      select type into v_type from public.cosmetics where id = new.equipped_avatar_id;
      if v_type is distinct from 'avatar' or not exists (select 1 from public.user_cosmetics where user_id = new.id and cosmetic_id = new.equipped_avatar_id) then
        raise exception 'Dekorasi avatar tidak dimiliki.';
      end if;
    end if;
    return new;
  end;
$$;

drop trigger if exists guard_profile_equip on public.profiles;
create trigger guard_profile_equip
  before update on public.profiles
  for each row execute function public.guard_profile_equip();

-- Pengguna tidak boleh mengubah koin, streak cek-in, dan achievement langsung (hanya lewat RPC di bawah).
create or replace function public.guard_profile_update_v3()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  if auth.uid() is not null then
    new.koin := least(new.koin, old.koin);
    new.checkin_streak := old.checkin_streak;
    new.last_checkin_day := old.last_checkin_day;
    new.claimed_achievements := old.claimed_achievements;
    new.premium_months_total := old.premium_months_total;
    new.watch_minutes := least(greatest(new.watch_minutes, old.watch_minutes), old.watch_minutes + 100000);
  end if;
  return new;
end;
$$;

drop trigger if exists guard_profile_update_v3 on public.profiles;
create trigger guard_profile_update_v3
  before update on public.profiles
  for each row execute function public.guard_profile_update_v3();

-- ---------- Jejak poin (sumber leaderboard Hari Ini/Minggu Ini/Bulan Ini) ----------
create table if not exists public.point_events (
  id         bigint generated always as identity primary key,
  user_id    uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  kind       text not null check (kind in ('xp', 'watch_minutes')),
  amount     bigint not null check (amount between 0 and 100000),
  created_at timestamptz not null default now()
);
create index if not exists point_events_lookup_idx on public.point_events (kind, created_at desc, user_id);

alter table public.point_events enable row level security;
drop policy if exists point_events_insert on public.point_events;
create policy point_events_insert on public.point_events for insert to authenticated
  with check (user_id = auth.uid());

-- ---------- Skor minigame (opsional, untuk peringkat mingguan di hub Minigame) ----------
create table if not exists public.game_scores (
  id         bigint generated always as identity primary key,
  user_id    uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  game       text not null check (char_length(game) <= 40),
  score      bigint not null check (score between 0 and 100000000),
  created_at timestamptz not null default now()
);
create index if not exists game_scores_lookup_idx on public.game_scores (game, created_at desc, score desc);

alter table public.game_scores enable row level security;
drop policy if exists game_scores_read on public.game_scores;
create policy game_scores_read on public.game_scores for select using (true);
drop policy if exists game_scores_insert on public.game_scores;
create policy game_scores_insert on public.game_scores for insert to authenticated
  with check (user_id = auth.uid());

-- ---------- Leaderboard gabungan: satu fungsi untuk 6 kategori x 4 rentang waktu ----------
create or replace function public.get_leaderboard(p_kind text, p_window text default 'all', p_limit integer default 50)
returns table (user_id uuid, username text, avatar_url text, is_premium boolean, premium_until timestamptz, value bigint)
language plpgsql
stable
security definer
set search_path = public
as $$
declare
  v_since timestamptz;
begin
  v_since := case p_window
    when 'today' then date_trunc('day', now())
    when 'week'  then date_trunc('week', now())
    when 'month' then date_trunc('month', now())
    else '-infinity'::timestamptz
  end;

  if p_kind in ('xp', 'watch_minutes') and p_window <> 'all' then
    return query
      select p.id, p.username, p.avatar_url, p.is_premium, p.premium_until, sum(e.amount)::bigint as value
      from public.profiles p
      join public.point_events e on e.user_id = p.id and e.kind = p_kind and e.created_at >= v_since
      group by p.id
      order by value desc
      limit p_limit;
  elsif p_kind = 'xp' then
    return query select p.id, p.username, p.avatar_url, p.is_premium, p.premium_until, p.xp
      from public.profiles p where p.xp > 0 order by p.xp desc limit p_limit;
  elsif p_kind = 'watch_minutes' then
    return query select p.id, p.username, p.avatar_url, p.is_premium, p.premium_until, p.watch_minutes
      from public.profiles p where p.watch_minutes > 0 order by p.watch_minutes desc limit p_limit;
  elsif p_kind = 'streak' then
    return query select p.id, p.username, p.avatar_url, p.is_premium, p.premium_until, p.checkin_streak::bigint
      from public.profiles p where p.checkin_streak > 0 order by p.checkin_streak desc limit p_limit;
  elsif p_kind = 'donatur' then
    return query select p.id, p.username, p.avatar_url, p.is_premium, p.premium_until, p.premium_months_total
      from public.profiles p where p.premium_months_total > 0 order by p.premium_months_total desc limit p_limit;
  elsif p_kind = 'kolektor' then
    return query
      select p.id, p.username, p.avatar_url, p.is_premium, p.premium_until, count(uc.cosmetic_id)::bigint as value
      from public.profiles p join public.user_cosmetics uc on uc.user_id = p.id
      group by p.id order by value desc limit p_limit;
  elsif p_kind = 'kontributor' then
    return query
      select p.id, p.username, p.avatar_url, p.is_premium, p.premium_until, count(c.id)::bigint as value
      from public.profiles p join public.comments c on c.user_id = p.id
      group by p.id order by value desc limit p_limit;
  else
    raise exception 'Kategori leaderboard tidak dikenal: %', p_kind;
  end if;
end;
$$;

revoke all on function public.get_leaderboard(text, text, integer) from public, anon;
grant execute on function public.get_leaderboard(text, text, integer) to authenticated, anon;

-- Peringkat & skor milik pengguna yang sedang masuk, untuk satu kategori.
create or replace function public.get_my_rank(p_kind text, p_window text default 'all')
returns table (value bigint, rank bigint, total bigint)
language plpgsql
stable
security definer
set search_path = public
as $$
declare
  me uuid := auth.uid();
begin
  if me is null then
    return;
  end if;
  return query
    with board as (
      select lb.user_id, lb.value,
             row_number() over (order by lb.value desc) as rnk,
             count(*) over () as tot
      from public.get_leaderboard(p_kind, p_window, 100000) lb
    )
    select b.value, b.rnk, b.tot from board b where b.user_id = me;
end;
$$;

revoke all on function public.get_my_rank(text, text) from public, anon;
grant execute on function public.get_my_rank(text, text) to authenticated;

-- ---------- Cek-in harian/mingguan (+200 EXP, bonus koin tiap hari ke-7) ----------
create or replace function public.claim_checkin()
returns table (streak integer, xp_gained integer, koin_gained integer, already_claimed boolean)
language plpgsql
security definer
set search_path = public
as $$
declare
  me uuid := auth.uid();
  v_last date;
  v_streak integer;
  v_today date := current_date;
  v_bonus_koin integer;
begin
  if me is null then
    raise exception 'Masuk dulu untuk cek-in.';
  end if;
  select last_checkin_day, checkin_streak into v_last, v_streak from public.profiles where id = me;
  if v_last is not null and v_last >= v_today then
    return query select v_streak, 0, 0, true;
    return;
  end if;
  v_streak := case when v_last = v_today - 1 then coalesce(v_streak, 0) + 1 else 1 end;
  v_bonus_koin := case when v_streak % 7 = 0 then 100 else 0 end;

  update public.profiles
    set checkin_streak = v_streak,
        last_checkin_day = v_today,
        koin = koin + v_bonus_koin,
        xp = least(xp + 200, xp + 100000)
    where id = me;

  insert into public.point_events (user_id, kind, amount) values (me, 'xp', 200);

  return query select v_streak, 200, v_bonus_koin, false;
end;
$$;

revoke all on function public.claim_checkin() from public, anon;
grant execute on function public.claim_checkin() to authenticated;

-- ---------- Achievement: daftar tetap & jumlah koin divalidasi di server, bukan dari klien ----------
create or replace function public.claim_achievement(p_id text)
returns table (koin_gained integer, already_claimed boolean)
language plpgsql
security definer
set search_path = public
as $$
declare
  me uuid := auth.uid();
  v_koin integer;
  v_claimed text[];
begin
  if me is null then
    raise exception 'Masuk dulu.';
  end if;
  v_koin := case p_id
    when 'nonton_10_episode'  then 100
    when 'streak_7_hari'      then 150
    when 'komentator_pertama' then 50
    when 'kolektor_pemula'    then 100
    when 'leveling_5'         then 150
    when 'anggota_clan'       then 80
    else null
  end;
  if v_koin is null then
    raise exception 'Achievement tidak dikenal: %', p_id;
  end if;

  select claimed_achievements into v_claimed from public.profiles where id = me;
  if p_id = any(v_claimed) then
    return query select 0, true;
    return;
  end if;

  update public.profiles
    set koin = koin + v_koin,
        claimed_achievements = array_append(claimed_achievements, p_id)
    where id = me;

  return query select v_koin, false;
end;
$$;

revoke all on function public.claim_achievement(text) from public, anon;
grant execute on function public.claim_achievement(text) to authenticated;

-- ---------- Beli item Style Shop pakai koin (atomik; banner TIDAK dijual di sini) ----------
create or replace function public.buy_cosmetic(p_cosmetic_id bigint)
returns table (ok boolean, message text)
language plpgsql
security definer
set search_path = public
as $$
declare
  me uuid := auth.uid();
  v_price bigint;
  v_gacha_only boolean;
  v_active boolean;
  v_koin bigint;
begin
  if me is null then
    raise exception 'Masuk dulu untuk belanja.';
  end if;
  select price_koin, gacha_only, active into v_price, v_gacha_only, v_active
    from public.cosmetics where id = p_cosmetic_id;
  if v_price is null or v_gacha_only or not coalesce(v_active, false) then
    return query select false, 'Item ini tidak dijual di Style Shop.';
    return;
  end if;
  if exists (select 1 from public.user_cosmetics where user_id = me and cosmetic_id = p_cosmetic_id) then
    return query select false, 'Sudah dimiliki.';
    return;
  end if;
  select koin into v_koin from public.profiles where id = me;
  if v_koin < v_price then
    return query select false, 'Koin tidak cukup.';
    return;
  end if;
  update public.profiles set koin = koin - v_price where id = me;
  insert into public.user_cosmetics (user_id, cosmetic_id) values (me, p_cosmetic_id);
  return query select true, 'Berhasil dibeli.';
end;
$$;

revoke all on function public.buy_cosmetic(bigint) from public, anon;
grant execute on function public.buy_cosmetic(bigint) to authenticated;

-- ---------- Catat pembelian Premium (untuk kategori leaderboard "Donatur") ----------
create or replace function public.record_premium_purchase(p_months integer)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
  if auth.uid() is null or p_months <= 0 then
    return;
  end if;
  update public.profiles set premium_months_total = premium_months_total + p_months where id = auth.uid();
end;
$$;

revoke all on function public.record_premium_purchase(integer) from public, anon;
grant execute on function public.record_premium_purchase(integer) to authenticated;
