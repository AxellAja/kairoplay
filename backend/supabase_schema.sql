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
