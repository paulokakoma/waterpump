create table if not exists user_settings (
  id uuid primary key,
  created_at timestamptz not null,
  updated_at timestamptz not null,
  company_id uuid not null references companies(id),
  user_id uuid not null references app_users(id),
  role_scope varchar(30) not null, -- DELIVERY, MANAGEMENT, GENERAL
  preferences_json text not null,
  sync_on_network boolean not null default true,
  backup_on_network boolean not null default true,
  last_network_at timestamptz,
  last_backup_at timestamptz,
  unique(company_id, user_id)
);
create index if not exists idx_user_settings_user on user_settings(user_id);

create table if not exists backup_records (
  id uuid primary key,
  created_at timestamptz not null,
  updated_at timestamptz not null,
  company_id uuid not null references companies(id),
  user_id uuid references app_users(id),
  device_id uuid references devices(id),
  trigger_type varchar(30) not null, -- NETWORK_DETECTED, MANUAL, SCHEDULED
  status varchar(30) not null, -- SUCCESS, FAILED
  snapshot_json text,
  checksum varchar(128),
  size_bytes bigint,
  message varchar(500)
);
create index if not exists idx_backup_records_company_created on backup_records(company_id, created_at desc);
